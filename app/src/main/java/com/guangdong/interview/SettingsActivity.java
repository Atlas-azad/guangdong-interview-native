package com.guangdong.interview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {
    private SecurePrefs prefs;
    private EditText baseView, keyView, modelView, asrView;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        prefs = new SecurePrefs(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "模型与 AI 设置", true, this::finish));

        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(android.graphics.Color.TRANSPARENT);

        LinearLayout info = Ui.card(this);
        info.setOrientation(LinearLayout.HORIZONTAL);
        info.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 14));
        info.addView(Ui.iconTile(this, R.drawable.ic_sparkles, Ui.BLUE_SOFT, Ui.BLUE, 36, 11));
        LinearLayout infoText = new LinearLayout(this);
        infoText.setOrientation(LinearLayout.VERTICAL);
        infoText.setPadding(Ui.dp(this, 11), 0, 0, 0);
        infoText.addView(Ui.text(this, "可选联网功能（默认关闭）", 14, Ui.TEXT, true));
        TextView it = Ui.text(this, "AI 评分和语音转写只有在填写 API Key 并主动点击对应按钮时才会联网。\n\n· 请求由手机直接发给你配置的服务商，不经过开发者服务器\n· API Key 使用 Android Keystore AES-GCM 加密保存在本机\n· 不填写 Key 时：刷题、搜索、解析、本地规则评分和练习记录全部离线可用", 12.5f, Ui.MUTED, false);
        it.setLineSpacing(Ui.dp(this, 4), 1f);
        it.setPadding(0, Ui.dp(this, 6), 0, 0);
        infoText.addView(it);
        info.addView(infoText, new LinearLayout.LayoutParams(0, -2, 1));
        p.addView(info, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

        LinearLayout form = Ui.card(this);
        LinearLayout formHead = new LinearLayout(this);
        formHead.setOrientation(LinearLayout.HORIZONTAL);
        formHead.setGravity(android.view.Gravity.CENTER_VERTICAL);
        formHead.addView(Ui.titleText(this, "OpenAI 兼容接口配置", 16, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1));
        formHead.addView(Ui.tag(this, prefs.hasAiKey() ? "已配置 Key" : "未配置", prefs.hasAiKey() ? Ui.GREEN_LIGHT : Ui.SECONDARY, prefs.hasAiKey() ? Ui.GREEN : Ui.MUTED));
        form.addView(formHead);
        baseView = field(form, "API 地址（仅支持 HTTPS）", prefs.getBaseUrl(), false);
        boolean hasKey = prefs.hasAiKey();
        keyView = field(form, hasKey ? "API Key（已保存，留空则保持不变）" : "API Key（仅保存在本机）", "", true);
        modelView = field(form, "评分模型", prefs.getModel(), false);
        asrView = field(form, "语音转写模型", prefs.getAsrModel(), false);
        TextView hint = Ui.text(this, "评分模型应返回 JSON；若服务商接口格式不兼容，应用会自动回退到本地规则评分并在报告中提示。", 11.5f, Ui.MUTED, false);
        hint.setLineSpacing(Ui.dp(this, 4), 1f);
        hint.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 14));
        form.addView(hint);

        TextView save = Ui.button(this, "保存设置", true);
        save.setOnClickListener(v -> save());
        form.addView(save);

        if (hasKey) {
            TextView clear = Ui.button(this, "清除 API Key（恢复纯离线）", false);
            clear.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("清除 API Key")
                    .setMessage("清除后将不再联网，AI 评分和语音转写不可用，本地刷题和规则评分不受影响。")
                    .setPositiveButton("确认清除", (d, w) -> {
                        prefs.saveAi(baseView.getText().toString(), "", modelView.getText().toString(), asrView.getText().toString());
                        Toast.makeText(this, "已清除 API Key", Toast.LENGTH_SHORT).show();
                        finish();
                    }).setNegativeButton("取消", null).show());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = Ui.dp(this, 8);
            form.addView(clear, lp);
        }
        p.addView(form, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

        TextView privacy = Ui.button(this, "查看完整隐私政策", false);
        privacy.setOnClickListener(v -> startActivity(new Intent(this, PrivacyActivity.class)));
        p.addView(privacy);

        sv.addView(p);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private EditText field(LinearLayout parent, String label, String value, boolean password) {
        TextView l = Ui.text(this, label, 13, Ui.MUTED, false);
        l.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 5));
        parent.addView(l);
        EditText e = Ui.input(this, label, 1);
        e.setSingleLine(true);
        e.setText(value);
        if (password) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
            e.setHint("sk-…");
        }
        parent.addView(e, new LinearLayout.LayoutParams(-1, Ui.dp(this, 46)));
        return e;
    }

    private void save() {
        String base = AiClient.normalizeBase(baseView.getText().toString());
        if (!AiClient.isSecureUrl(base)) {
            Toast.makeText(this, "API 地址必须是有效的 HTTPS 地址", Toast.LENGTH_LONG).show();
            return;
        }
        String newKey = keyView.getText().toString().trim();
        if (newKey.isEmpty()) newKey = prefs.getApiKey();
        if (newKey.isEmpty()) {
            Toast.makeText(this, "请填写 API Key；不联网可直接返回，继续使用离线功能", Toast.LENGTH_LONG).show();
            return;
        }
        String model = modelView.getText().toString().trim();
        String asr = asrView.getText().toString().trim();
        if (model.isEmpty() || asr.isEmpty()) {
            Toast.makeText(this, "评分模型和转写模型不能为空", Toast.LENGTH_SHORT).show();
            return;
        }
        prefs.saveAi(base, newKey, model, asr);
        Toast.makeText(this, "已保存，API Key 已加密保存在本机", Toast.LENGTH_SHORT).show();
        finish();
    }
}