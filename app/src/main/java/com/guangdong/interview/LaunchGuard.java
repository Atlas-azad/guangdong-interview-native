package com.guangdong.interview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/** 统一打开答题页：进入前先给出 AI 设置提醒，任何启动失败都留在当前页给出可复制提示。 */
public final class LaunchGuard {
    private LaunchGuard() {}

    public static boolean openAnswer(final Activity from, final Intent intent) {
        if (from == null || intent == null) return false;
        // 评分报告里的“下一题/再练一次”属于连续流程，不再打断；首次进入练习和首页组卷前提醒。
        if (!(from instanceof ReportActivity) && AiPromo.shouldRemind(from)) {
            AiPromo.showBeforePractice(from, () -> launch(from, intent));
            return true;
        }
        return launch(from, intent);
    }

    private static boolean launch(Activity from, Intent intent) {
        if (from == null || intent == null || from.isFinishing()) return false;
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
                            if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("广东面试通错误信息", detail));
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