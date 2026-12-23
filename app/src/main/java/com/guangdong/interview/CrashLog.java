package com.guangdong.interview;

import android.content.Context;
import android.content.SharedPreferences;

/** 轻量本地错误记录：只写异常摘要和堆栈到应用私有空间，方便用户复制反馈，不上传任何数据。 */
public final class CrashLog {
    private CrashLog() {}

    public static synchronized void record(Context c, String where, Throwable t) {
        if (c == null || t == null) return;
        try {
            SharedPreferences sp = c.getApplicationContext().getSharedPreferences("local_crash_log", Context.MODE_PRIVATE);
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
            sp.edit().putString("last", b.toString()).apply();
        } catch (Throwable ignored) {}
    }

    public static synchronized String last(Context c) {
        if (c == null) return "";
        try {
            return c.getApplicationContext().getSharedPreferences("local_crash_log", Context.MODE_PRIVATE).getString("last", "");
        } catch (Throwable e) {
            return "";
        }
    }

    public static synchronized void clear(Context c) {
        if (c == null) return;
        try {
            c.getApplicationContext().getSharedPreferences("local_crash_log", Context.MODE_PRIVATE).edit().remove("last").apply();
        } catch (Throwable ignored) {}
    }
}
