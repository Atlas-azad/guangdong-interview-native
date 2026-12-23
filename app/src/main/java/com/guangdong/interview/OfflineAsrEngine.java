package com.guangdong.interview;

import android.content.Context;

import com.k2fsa.sherpa.onnx.FeatureConfig;
import com.k2fsa.sherpa.onnx.OfflineModelConfig;
import com.k2fsa.sherpa.onnx.OfflineParaformerModelConfig;
import com.k2fsa.sherpa.onnx.OfflineRecognizer;
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig;
import com.k2fsa.sherpa.onnx.OfflineRecognizerResult;
import com.k2fsa.sherpa.onnx.OfflineSenseVoiceModelConfig;
import com.k2fsa.sherpa.onnx.OfflineStream;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** 离线中文语音转写引擎（sherpa-onnx + Paraformer 轻量中文模型），全程不联网。 */
public final class OfflineAsrEngine {
    private OfflineAsrEngine() {}

    public interface Progress { void onProgress(int percent); }

    private static final int SAMPLE_RATE = 16000;
    private static final int MAX_SECONDS_PER_SEGMENT = 20;
    private static final int MIN_CUT_SECONDS = 10;

    /** 没有常驻引擎；每次转写结束即释放，避免长时间占用内存。 */
    public static void release() {}

    public static String transcribe(Context ctx, File wavFile, Progress progress) throws Exception {
        Context app = ctx.getApplicationContext();
        if (!OfflineAsr.isDeviceSupported()) throw new IOException("当前设备架构不支持离线语音模型");
        if (progress != null) progress.onProgress(0);
        int modelType = OfflineAsr.getReadyModel(app);
        if (modelType < 0) throw new IOException("离线语音模型未安装，请到设置页下载");
        if (!OfflineAsr.verifyModel(app, modelType)) throw new IOException("离线语音模型文件已损坏，请到设置页重新下载");
        File tokens = OfflineAsr.ensureTokens(app, modelType);
        File model = OfflineAsr.modelFile(app, modelType);
        if (model == null) throw new IOException("无法访问离线模型文件");

        byte[] pcm = readPcm16kMono(wavFile);
        if (pcm.length < SAMPLE_RATE * 2 / 5) throw new IOException("录音太短，无法转写");
        List<int[]> ranges = segment(pcm);
        if (ranges.isEmpty()) throw new IOException("没有检测到有效语音");

        OfflineRecognizer recognizer = null;
        try {
            OfflineModelConfig modelConfig = new OfflineModelConfig();
            if (modelType == OfflineAsr.MODEL_HIGH) {
                // SenseVoice：中文优先，自动输出标点并做逆文本归一化
                OfflineSenseVoiceModelConfig sv = new OfflineSenseVoiceModelConfig();
                sv.setModel(model.getAbsolutePath());
                sv.setLanguage("zh");
                sv.setUseInverseTextNormalization(true);
                modelConfig.setSenseVoice(sv);
            } else {
                OfflineParaformerModelConfig paraformer = new OfflineParaformerModelConfig();
                paraformer.setModel(model.getAbsolutePath());
                modelConfig.setParaformer(paraformer);
            }
            modelConfig.setTokens(tokens.getAbsolutePath());
            int cores = Runtime.getRuntime().availableProcessors();
            modelConfig.setNumThreads(Math.max(1, Math.min(4, cores / 2)));
            modelConfig.setDebug(false);
            modelConfig.setProvider("cpu");
            OfflineRecognizerConfig config = new OfflineRecognizerConfig();
            config.setFeatConfig(new FeatureConfig());
            config.setModelConfig(modelConfig);
            config.setDecodingMethod("greedy_search");
            recognizer = new OfflineRecognizer(null, config);

            StringBuilder all = new StringBuilder();
            for (int i = 0; i < ranges.size(); i++) {
                int[] r = ranges.get(i);
                float[] samples = toFloat(pcm, r[0], r[1]);
                OfflineStream stream = null;
                try {
                    stream = recognizer.createStream();
                    stream.acceptWaveform(samples, SAMPLE_RATE);
                    recognizer.decode(stream);
                    OfflineRecognizerResult result = recognizer.getResult(stream);
                    String text = result == null ? "" : result.getText();
                    if (text != null) {
                        text = text.replaceAll("\\s+", " ").trim();
                        // 中英文之间补空格，方便阅读（不改动识别内容）
                        text = text.replaceAll("([A-Za-z0-9])([\\u4e00-\\u9fff])", "$1 $2")
                                .replaceAll("([\\u4e00-\\u9fff])([A-Za-z0-9])", "$1 $2");
                    }
                    if (text != null && !text.isEmpty()) {
                        if (all.length() > 0 && !endsWithPunct(all)) all.append("，");
                        all.append(text);
                    }
                } finally {
                    if (stream != null) {
                        try { stream.release(); } catch (Throwable ignored) {}
                    }
                }
                if (progress != null) progress.onProgress((i + 1) * 100 / ranges.size());
            }
            if (all.length() == 0) throw new IOException("没有识别到清晰语音，请靠近麦克风重试或手动输入");
            return all.toString();
        } catch (OutOfMemoryError e) {
            throw new IOException("设备内存不足，本地转写未能完成；可手动输入或改用云端转写");
        } catch (UnsatisfiedLinkError | NoClassDefFoundError e) {
            throw new IOException("此设备无法加载离线识别组件；可手动输入或改用云端转写");
        } catch (IOException e) {
            throw e;
        } catch (Throwable t) {
            String msg = t.getMessage();
            throw new IOException("本地转写失败" + (msg == null || msg.trim().isEmpty() ? "" : "：" + msg));
        } finally {
            if (recognizer != null) {
                try { recognizer.release(); } catch (Throwable ignored) {}
            }
        }
    }

    private static boolean endsWithPunct(StringBuilder sb) {
        if (sb.length() == 0) return false;
        char c = sb.charAt(sb.length() - 1);
        return "，。！？；：、,.!?;:".indexOf(c) >= 0;
    }

    private static float[] toFloat(byte[] pcm, int startSample, int endSample) {
        int n = Math.max(0, endSample - startSample);
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            int idx = (startSample + i) * 2;
            int lo = pcm[idx] & 0xff;
            int hi = pcm[idx + 1];
            short s = (short) ((hi << 8) | lo);
            out[i] = s / 32768f;
        }
        return out;
    }

    /** 超过 20 秒的录音在停顿处切成小段分别转写，避免长音频一次性占用大量内存。 */
    private static List<int[]> segment(byte[] pcm) {
        List<int[]> out = new ArrayList<>();
        int total = pcm.length / 2;
        int max = MAX_SECONDS_PER_SEGMENT * SAMPLE_RATE;
        int minCut = MIN_CUT_SECONDS * SAMPLE_RATE;
        int frame = SAMPLE_RATE / 50; // 20ms
        int start = 0;
        while (start < total) {
            if (total - start <= max) {
                // 丢弃不足 0.4 秒的尾段，避免极短音频导致识别异常
                if (total - start >= SAMPLE_RATE * 2 / 5) out.add(new int[]{start, total});
                break;
            }
            int target = start + max;
            int from = Math.min(target - frame, start + minCut);
            int bestPos = target - frame;
            long bestEnergy = Long.MAX_VALUE;
            for (int pos = from; pos + frame <= target; pos += frame / 2) {
                long energy = 0;
                int end = pos + frame;
                for (int i = pos; i < end; i++) {
                    int idx = i * 2;
                    short s = (short) (((pcm[idx + 1]) << 8) | (pcm[idx] & 0xff));
                    energy += Math.abs((int) s);
                }
                if (energy < bestEnergy) {
                    bestEnergy = energy;
                    bestPos = pos + frame / 2;
                }
            }
            int cut = Math.max(start + SAMPLE_RATE, Math.min(target, bestPos));
            out.add(new int[]{start, cut});
            start = cut;
        }
        return out;
    }

    /** 读取 Recorder 生成的标准 WAV（16kHz/单声道/16bit PCM）。 */
    private static byte[] readPcm16kMono(File wavFile) throws IOException {
        if (wavFile == null || !wavFile.isFile()) throw new IOException("没有可转写的录音文件");
        if (wavFile.length() > 40L * 1024 * 1024) throw new IOException("录音文件过大，无法在本地转写");
        try (RandomAccessFile raf = new RandomAccessFile(wavFile, "r")) {
            byte[] head = new byte[12];
            raf.readFully(head);
            if (!"RIFF".equals(new String(head, 0, 4, StandardCharsets.US_ASCII))
                    || !"WAVE".equals(new String(head, 8, 4, StandardCharsets.US_ASCII))) {
                throw new IOException("录音文件格式不支持");
            }
            int rate = 0, channels = 0, bits = 0;
            byte[] chunk = new byte[8];
            while (raf.getFilePointer() + 8 <= raf.length()) {
                raf.readFully(chunk);
                String id = new String(chunk, 0, 4, StandardCharsets.US_ASCII);
                long size = readIntLE(chunk, 4) & 0xffffffffL;
                if ("fmt ".equals(id) && size >= 16) {
                    byte[] fmt = new byte[16];
                    raf.readFully(fmt);
                    channels = readShortLE(fmt, 2);
                    rate = readIntLE(fmt, 4);
                    bits = readShortLE(fmt, 14);
                    long skip = size - 16;
                    if (skip > 0) raf.seek(raf.getFilePointer() + skip + (skip & 1));
                } else if ("data".equals(id)) {
                    if (channels != 1 || rate != SAMPLE_RATE || bits != 16) {
                        throw new IOException("录音格式不是 16kHz 单声道，无法本地转写");
                    }
                    if (size <= 0 || size > 40L * 1024 * 1024) throw new IOException("录音长度异常");
                    byte[] pcm = new byte[(int) size];
                    int read = 0;
                    while (read < pcm.length) {
                        int n = raf.read(pcm, read, pcm.length - read);
                        if (n < 0) throw new IOException("录音文件不完整");
                        read += n;
                    }
                    return pcm;
                } else {
                    raf.seek(raf.getFilePointer() + size + (size & 1));
                }
            }
            throw new IOException("录音文件缺少音频数据");
        }
    }

    private static int readShortLE(byte[] b, int off) {
        return (b[off] & 0xff) | (b[off + 1] << 8);
    }

    private static int readIntLE(byte[] b, int off) {
        return (b[off] & 0xff) | ((b[off + 1] & 0xff) << 8) | ((b[off + 2] & 0xff) << 16) | (b[off + 3] << 24);
    }
}