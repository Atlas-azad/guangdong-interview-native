package com.guangdong.interview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/** 统一打开答题页：任何启动失败都留在当前页给出可复制提示，不再让应用闪退。 */
public final class LaunchGuard {
    private LaunchGuard() {}

    public static boolean openAnswer(Activity from, Intent intent) {
        if (from == null || intent == null) return false;
        String mode = intent.getStringExtra("mode");
        CrashLog.stage(from, "准备打开答题页（mode=" + (mode == null ? "" : mode) + "，qid=" + intent.getStringExtra("qid") + "）");
        try {
            from.startActivity(intent);
            return true;
        } catch (Throwable t) {
            CrashLog.record(from, "打开答题页失败", t);
            String raw = t.getClass().getName() + ": " + String.valueOf(t.getMessage());
            try {
                String log = CrashLog.last(from);
                if (log != null && log.length() > raw.length()) raw = log;
                final String detail = raw;
                new AlertDialog.Builder(from)
                        .setTitle("练习页没有打开")
                        .setMessage(detail.length() > 1400 ? detail.substring(0, 1400) + "…" : detail)
                        .setPositiveButton("复制错误信息", (d, w) -> {
                            ClipboardManager cm = (ClipboardManager) from.getSystemService(Context.CLIPBOARD_SERVICE);
                            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("粤面通错误信息", detail));
                            Toast.makeText(from, "已复制错误信息", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("关闭", null)
                        .show();
            } catch (Throwable ignored) {
                Toast.makeText(from, "练习页没有打开，请稍后再试", Toast.LENGTH_LONG).show();
            }
            return false;
        }
    }
}