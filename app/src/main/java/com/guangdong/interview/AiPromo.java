package com.guangdong.interview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.widget.Toast;

/** AI 设置引导与硅基流动推荐：统一入口，避免用户答完题才看到提醒。 */
public final class AiPromo {
    private AiPromo() {}

    public static final String SILICONFLOW_INVITE = "https://cloud.siliconflow.cn/i/ddWlmzS3";
    public static final String SILICONFLOW_BASE_URL = "https://api.siliconflow.cn/v1";

    public static void copyInvite(Context c) {
        if (c == null) return;
        ClipboardManager cm = (ClipboardManager) c.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) {
            cm.setPrimaryClip(ClipData.newPlainText("硅基流动邀请链接", SILICONFLOW_INVITE));
            Toast.makeText(c, "邀请链接已复制，可在浏览器打开注册", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(c, "复制失败，请长按链接手动复制", Toast.LENGTH_SHORT).show();
        }
    }

    /** 未开启 AI 评分时，在进入练习前提醒；已经开启后不再打扰。 */
    public static boolean shouldRemind(Context c) {
        if (c == null) return false;
        return !new SecurePrefs(c).isAiEnabled();
    }

    /** 进入答题前提醒：可直接去 AI 设置，也可一键复制硅基流动邀请链接后再开始练习。 */
    public static void showBeforePractice(final Activity from, final Runnable onContinue) {
        if (from == null || from.isFinishing()) {
            if (onContinue != null) onContinue.run();
            return;
        }
        String msg = "当前默认使用本地规则评分（离线、不联网），建议较基础。\n\n"
                + "作答前可以先到「离线语音包与 AI 设置」填入 API Key，并开启「提交评分时使用 AI」，获得更细致的点评与改进建议。\n\n"
                + "推荐作者同款的硅基流动（SiliconFlow）OpenAI 兼容平台：新用户注册可得 16 元无门槛代金券，API Key 现在为 pk 开头。\n"
                + "邀请链接：" + SILICONFLOW_INVITE;
        new AlertDialog.Builder(from)
                .setTitle("练习前提醒：开启 AI 评分")
                .setMessage(msg)
                .setPositiveButton("去 AI 设置", (d, w) ->
                        from.startActivity(new Intent(from, SettingsActivity.class).putExtra("focus_ai", true)))
                .setNeutralButton("复制邀请链接", (d, w) -> copyInvite(from))
                .setNegativeButton("开始练习", (d, w) -> {
                    if (onContinue != null) onContinue.run();
                })
                .show();
    }
}