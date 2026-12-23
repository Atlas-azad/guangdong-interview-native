package com.guangdong.interview;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;

/** 使用 AudioRecord 录制 16kHz 单声道 WAV。边录边写临时文件，避免长录音占用大量内存。 */
public final class Recorder {
    private static final int SAMPLE_RATE = 16000;
    private static final long MAX_PCM_BYTES = 900L * SAMPLE_RATE * 2; // 15 分钟硬上限
    private final File outFile;
    private final File tmpFile;
    private final Object lock = new Object();
    private AudioRecord recorder;
    private RandomAccessFile raf;
    private Thread thread;
    private volatile boolean running = false;
    private volatile long dataBytes = 0;
    private volatile Exception writeError;

    public Recorder(File outFile) {
        this.outFile = outFile;
        this.tmpFile = new File(outFile.getPath() + ".tmp");
    }

    public void start() throws IOException {
        int minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minBuf <= 0) minBuf = 4096;
        recorder = new AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(minBuf, 4096));
        if (recorder.getState() != AudioRecord.STATE_INITIALIZED) {
            recorder.release();
            recorder = null;
            throw new IOException("麦克风初始化失败");
        }
        boolean started = false;
        try {
            recorder.startRecording();
            started = true;
            raf = new RandomAccessFile(tmpFile, "rw");
            raf.setLength(0);
            writeHeader(raf, 0);
            dataBytes = 0;
            writeError = null;
        } catch (Exception e) {
            if (started) { try { recorder.stop(); } catch (Exception ignored) {} }
            try { recorder.release(); } catch (Exception ignored) {}
            recorder = null;
            closeQuietly();
            tmpFile.delete();
            throw new IOException("无法开始录音，请检查麦克风是否被其他应用占用", e);
        }
        // 新录音已经成功开始，使上一次的旧录音失效，避免转写误用旧内容。
        if (outFile.exists()) outFile.delete();
        running = true;
        thread = new Thread(() -> {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO);
            short[] buf = new short[2048];
            byte[] bytes = new byte[4096];
            while (running && dataBytes < MAX_PCM_BYTES) {
                int n;
                try { n = recorder.read(buf, 0, buf.length); }
                catch (RuntimeException e) { if (running) writeError = e; break; }
                if (n > 0) {
                    int len = Math.min(n, bytes.length / 2);
                    for (int i = 0; i < len; i++) {
                        short s = buf[i];
                        bytes[i * 2] = (byte) (s & 0xff);
                        bytes[i * 2 + 1] = (byte) ((s >> 8) & 0xff);
                    }
                    synchronized (lock) {
                        if (raf == null) break;
                        try {
                            raf.write(bytes, 0, len * 2);
                            dataBytes += len * 2;
                        } catch (IOException e) {
                            writeError = e;
                            break;
                        }
                    }
                } else if (n < 0) {
                    break;
                }
            }
        }, "local-audio-recorder");
        thread.start();
    }

    /** 取消录音并丢弃缓存，不写文件；用于退出、失败清理和页面销毁。 */
    public void cancel() {
        running = false;
        stopAudioRecord();
        synchronized (lock) { closeQuietly(); }
        dataBytes = 0;
        tmpFile.delete();
        thread = null;
    }

    /** 停止录音并写入 WAV，返回录音时长（秒）；写入失败返回 0。 */
    public int stop() {
        running = false;
        stopAudioRecord();
        int duration = (int) (dataBytes / (SAMPLE_RATE * 2));
        boolean ok = writeError == null;
        synchronized (lock) {
            if (raf != null) {
                try {
                    raf.seek(0);
                    writeHeader(raf, dataBytes);
                } catch (IOException e) {
                    writeError = e;
                    ok = false;
                }
                closeQuietly();
            } else {
                ok = false;
            }
        }
        if (ok && writeError == null && tmpFile.exists()) {
            if (outFile.exists()) outFile.delete();
            if (!tmpFile.renameTo(outFile)) ok = false;
        } else {
            ok = false;
        }
        if (tmpFile.exists()) tmpFile.delete();
        thread = null;
        return ok ? Math.max(1, duration) : 0;
    }

    private void stopAudioRecord() {
        AudioRecord r = recorder;
        if (r != null) {
            try { if (r.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) r.stop(); } catch (Exception ignored) {}
        }
        if (thread != null) {
            try { thread.join(1500); } catch (InterruptedException ignored) {}
            thread = null;
        }
        if (r != null) {
            try { r.release(); } catch (Exception ignored) {}
            if (recorder == r) recorder = null;
        }
    }

    private void closeQuietly() {
        if (raf != null) {
            try { raf.close(); } catch (Exception ignored) {}
            raf = null;
        }
    }

    public boolean isRecording() { return running && recorder != null; }

    private static void writeHeader(RandomAccessFile o, long pcmBytes) throws IOException {
        int total = (int) Math.min(Integer.MAX_VALUE - 36L, pcmBytes + 36L);
        int byteRate = SAMPLE_RATE * 2;
        o.write(new byte[]{'R','I','F','F'});
        writeIntLE(o, total);
        o.write(new byte[]{'W','A','V','E','f','m','t',' '});
        writeIntLE(o, 16);
        writeShortLE(o, 1);
        writeShortLE(o, 1);
        writeIntLE(o, SAMPLE_RATE);
        writeIntLE(o, byteRate);
        writeShortLE(o, 2);
        writeShortLE(o, 16);
        o.write(new byte[]{'d','a','t','a'});
        writeIntLE(o, (int) Math.min(Integer.MAX_VALUE, pcmBytes));
    }

    private static void writeIntLE(RandomAccessFile o, int v) throws IOException {
        o.write(v & 0xff); o.write((v >> 8) & 0xff); o.write((v >> 16) & 0xff); o.write((v >> 24) & 0xff);
    }

    private static void writeShortLE(RandomAccessFile o, int v) throws IOException {
        o.write(v & 0xff); o.write((v >> 8) & 0xff);
    }
}