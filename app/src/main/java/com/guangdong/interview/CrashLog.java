package com.guangdong.interview;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.charset.StandardCharsets;

/** 轻量本地错误记录：只写异常摘要、堆栈和启动阶段到应用私有空间，方便用户复制反馈，不上传任何数据。 */
public final class CrashLog {
    private CrashLog() {}

    public static synchronized void record(Context c, String where, Throwable t) {
        if (c == null || t == null) return;
        try {
            StringBuilder b = new StringBuilder();
            b.append(System.currentTimeMillis()).append(' ').append(where).append('\n');
            b.append(t.getClass().getName()).append(": ").append(t.getMessage()).append('\n');
            StackTraceElement[] st = t.getStackTrace();
            for (int i = 0; st != null && i < st.length && i < 30; i++) b.append("  at ").append(st[i]).append('\n');
            Throwable cause = t.getCause();
            int depth = 0;
            while (cause != null && depth < 3) {
                b.append("Caused by: ").append(cause).append('\n');
                cause = cause.getCause();
                depth++;
            }
            String text = b.toString();
            SharedPreferences sp = c.getApplicationContext().getSharedPreferences("local_crash_log", Context.MODE_PRIVATE);
            // 必须同步落盘：进程随后会被系统结束，apply() 的异步写入可能来不及完成。
            sp.edit().putString("last", text).commit();
            writeFile(c, "last_crash.txt", text);
        } catch (Throwable ignored) {}
    }

    /** 记录“进行到哪一步”，用于排查没有 Java 堆栈的原生闪退。正常离开答题页会清除。 */
    public static synchronized void stage(Context c, String stage) {
        if (c == null) return;
        try {
            c.getApplicationContext().getSharedPreferences("local_crash_log", Context.MODE_PRIVATE)
                    .edit().putString("stage", stage).commit();
            writeFile(c, "last_stage.txt", stage);
        } catch (Throwable ignored) {}
    }

    public static synchronized void clearStage(Context c) {
        if (c == null) return;
        try {
            c.getApplicationContext().getSharedPreferences("local_crash_log", Context.MODE_PRIVATE)
                    .edit().remove("stage").commit();
            File f = new File(c.getApplicationContext().getFilesDir(), "last_stage.txt");
            if (f.exists()) f.delete();
        } catch (Throwable ignored) {}
    }

    public static synchronized String stage(Context c) {
        if (c == null) return "";
        try {
            return c.getApplicationContext().getSharedPreferences("local_crash_log", Context.MODE_PRIVATE).getString("stage", "");
        } catch (Throwable e) { return ""; }
    }

    private static void writeFile(Context c, String name, String text) {
        FileOutputStream out = null;
        try {
            File f = new File(c.getApplicationContext().getFilesDir(), name);
            out = new FileOutputStream(f, false);
            out.write(text.getBytes(StandardCharsets.UTF_8));
            out.flush();
            out.getFD().sync();
        } catch (Throwable ignored) {
        } finally {
            if (out != null) try { out.close(); } catch (Throwable ignored) {}
        }
    }

    public static synchronized String last(Context c) {
        if (c == null) return "";
        try {
            String s = c.getApplicationContext().getSharedPreferences("local_crash_log", Context.MODE_PRIVATE).getString("last", "");
            if (s != null && !s.isEmpty()) return s;
        } catch (Throwable ignored) {}
        try {
            File f = new File(c.getApplicationContext().getFilesDir(), "last_crash.txt");
            if (f.isFile()) {
                byte[] buf = new byte[(int) Math.min(f.length(), 8192)];
                java.io.FileInputStream in = new java.io.FileInputStream(f);
                try {
                    int n = in.read(buf);
                    if (n > 0) return new String(buf, 0, n, StandardCharsets.UTF_8);
                } finally { in.close(); }
            }
        } catch (Throwable ignored) {}
        return "";
    }

    public static synchronized void clear(Context c) {
        if (c == null) return;
        try {
            c.getApplicationContext().getSharedPreferences("local_crash_log", Context.MODE_PRIVATE)
                    .edit().remove("last").commit();
            File f = new File(c.getApplicationContext().getFilesDir(), "last_crash.txt");
            if (f.exists()) f.delete();
        } catch (Throwable ignored) {}
    }
}