package com.guangdong.interview;

import android.media.AudioFormat;
import android.media.AudioRecord;
import android.media.MediaRecorder;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

/** 使用 AudioRecord 录制 16kHz 单声道 WAV，离线保存，可选上传转写。 */
public final class Recorder {
    private static final int SAMPLE_RATE = 16000;
    private final File outFile;
    private AudioRecord recorder;
    private Thread thread;
    private volatile boolean running = false;
    private final ByteArrayOutputStream pcm = new ByteArrayOutputStream();

    public Recorder(File outFile) { this.outFile = outFile; }

    public void start() throws IOException {
        int minBuf = AudioRecord.getMinBufferSize(SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT);
        if (minBuf <= 0) minBuf = 4096;
        recorder = new AudioRecord(MediaRecorder.AudioSource.MIC, SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, Math.max(minBuf, 4096));
        if (recorder.getState() != AudioRecord.STATE_INITIALIZED) {
            recorder.release();
            recorder = null;
            throw new IOException("麦克风初始化失败");
        }
        pcm.reset();
        running = true;
        recorder.startRecording();
        thread = new Thread(() -> {
            android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_AUDIO);
            short[] buf = new short[2048];
            while (running) {
                int n = recorder.read(buf, 0, buf.length);
                if (n > 0) {
                    for (int i = 0; i < n; i++) {
                        short s = buf[i];
                        pcm.write(s & 0xff);
                        pcm.write((s >> 8) & 0xff);
                    }
                } else if (n < 0) break;
            }
        }, "local-audio-recorder");
        thread.start();
    }

    /** 停止录音并写入 WAV，返回录音时长（秒）。 */
    public int stop() {
        running = false;
        if (thread != null) {
            try { thread.join(1500); } catch (InterruptedException ignored) {}
        }
        if (recorder != null) {
            try { if (recorder.getRecordingState() == AudioRecord.RECORDSTATE_RECORDING) recorder.stop(); } catch (Exception ignored) {}
            recorder.release();
            recorder = null;
        }
        byte[] data = pcm.toByteArray();
        try {
            writeWav(data);
            return Math.max(1, data.length / (SAMPLE_RATE * 2));
        } catch (IOException e) {
            return Math.max(0, data.length / (SAMPLE_RATE * 2));
        }
    }

    public boolean isRecording() { return running && recorder != null; }

    private void writeWav(byte[] data) throws IOException {
        FileOutputStream o = new FileOutputStream(outFile);
        int total = data.length + 36;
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
        writeIntLE(o, data.length);
        o.write(data);
        o.close();
    }

    private static void writeIntLE(FileOutputStream o, int v) throws IOException {
        o.write(v & 0xff); o.write((v >> 8) & 0xff); o.write((v >> 16) & 0xff); o.write((v >> 24) & 0xff);
    }
    private static void writeShortLE(FileOutputStream o, int v) throws IOException {
        o.write(v & 0xff); o.write((v >> 8) & 0xff);
    }
}