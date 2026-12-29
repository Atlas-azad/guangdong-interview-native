package com.guangdong.interview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {
    private SecurePrefs prefs;
    private EditText baseView, keyView, modelView, asrView;
    private Switch aiSwitch;
    private final AsrModelUi[] asrUi = new AsrModelUi[OfflineAsr.MODEL_COUNT];
    private Handler asrPoll;
    private Runnable asrPollTask;
    private ScrollView settingsScroll;
    private View focusAiAnchor;

    private static final class AsrModelUi {
        int model;
        TextView badge, status, downloadBtn, actionBtn;
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        prefs = new SecurePrefs(this);
        asrPoll = new Handler(Looper.getMainLooper());
        asrPollTask = new Runnable() { @Override public void run() { refreshAsr(); } };
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "离线语音包与 AI 设置", true, this::finish));

        ScrollView sv = new ScrollView(this);
        settingsScroll = sv;
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(android.graphics.Color.TRANSPARENT);

        LinearLayout asrCard = Ui.card(this);
        LinearLayout asrHead = new LinearLayout(this);
        asrHead.setOrientation(LinearLayout.HORIZONTAL);
        asrHead.setGravity(android.view.Gravity.CENTER_VERTICAL);
        asrHead.addView(Ui.iconTile(this, R.drawable.ic_mic, Ui.BLUE_SOFT, Ui.BLUE, 36, 11));
        LinearLayout asrTitleCol = new LinearLayout(this);
        asrTitleCol.setOrientation(LinearLayout.VERTICAL);
        asrTitleCol.setPadding(Ui.dp(this, 11), 0, 0, 0);
        asrTitleCol.addView(Ui.text(this, "离线语音转写（两档可选）", 15, Ui.TEXT, true));
        asrTitleCol.addView(Ui.text(this, "一次下载，断网可用，无需 API Key", 11.5f, Ui.MUTED, false));
        asrHead.addView(asrTitleCol, new LinearLayout.LayoutParams(0, -2, 1));
        asrCard.addView(asrHead);
        TextView asrDesc = Ui.text(this, "标准版约 78MB，速度快、适合大多数手机；高精度版约 229MB，识别更准并自动带标点，适合 5 分钟长作答。两档都只在本机转写、不上传，仅通过 Wi-Fi 下载，可随时删除。", 12, Ui.MUTED, false);
        asrDesc.setLineSpacing(Ui.dp(this, 4), 1f);
        asrDesc.setPadding(0, Ui.dp(this, 10), 0, 0);
        asrCard.addView(asrDesc);

        for (int m = 0; m < OfflineAsr.MODEL_COUNT; m++) {
            final int model = m;
            if (m > 0) {
                View divider = new View(this);
                divider.setBackgroundColor(Ui.BORDER);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 1));
                dlp.topMargin = Ui.dp(this, 14);
                dlp.bottomMargin = Ui.dp(this, 2);
                asrCard.addView(divider, dlp);
            }
            LinearLayout sec = new LinearLayout(this);
            sec.setOrientation(LinearLayout.VERTICAL);
            sec.setPadding(0, Ui.dp(this, 12), 0, 0);
            LinearLayout titleRow = new LinearLayout(this);
            titleRow.setOrientation(LinearLayout.HORIZONTAL);
            titleRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
            TextView title = Ui.text(this, OfflineAsr.modelTitle(model) + " · " + OfflineAsr.modelSubtitle(model), 14, Ui.TEXT, true);
            titleRow.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
            TextView badge = Ui.tag(this, "当前使用", Ui.GREEN_LIGHT, Ui.GREEN);
            badge.setVisibility(View.GONE);
            titleRow.addView(badge);
            sec.addView(titleRow);

            TextView summary = Ui.text(this, OfflineAsr.modelSummary(model), 11.5f, Ui.MUTED, false);
            summary.setLineSpacing(Ui.dp(this, 3), 1f);
            summary.setPadding(0, Ui.dp(this, 5), 0, 0);
            sec.addView(summary);

            TextView status = Ui.text(this, "", 12.5f, Ui.BLUE, true);
            status.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
            sec.addView(status);

            TextView downloadBtn = Ui.button(this, OfflineAsr.downloadLabel(model), true);
            downloadBtn.setOnClickListener(v -> onAsrDownloadClicked(model));
            sec.addView(downloadBtn);

            TextView actionBtn = Ui.button(this, "删除模型", false);
            actionBtn.setVisibility(View.GONE);
            actionBtn.setOnClickListener(v -> onAsrActionClicked(model));
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(-1, -2);
            alp.topMargin = Ui.dp(this, 8);
            sec.addView(actionBtn, alp);

            asrCard.addView(sec);
            AsrModelUi ui = new AsrModelUi();
            ui.model = model;
            ui.badge = badge;
            ui.status = status;
            ui.downloadBtn = downloadBtn;
            ui.actionBtn = actionBtn;
            asrUi[model] = ui;
        }
        p.addView(asrCard, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

        LinearLayout info = Ui.card(this);
        info.setOrientation(LinearLayout.HORIZONTAL);
        info.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 14));
        info.addView(Ui.iconTile(this, R.drawable.ic_sparkles, Ui.BLUE_SOFT, Ui.BLUE, 36, 11));
        LinearLayout infoText = new LinearLayout(this);
        infoText.setOrientation(LinearLayout.VERTICAL);
        infoText.setPadding(Ui.dp(this, 11), 0, 0, 0);
        infoText.addView(Ui.text(this, "可选联网功能（默认关闭）", 14, Ui.TEXT, true));
        TextView it = Ui.text(this, "AI 评分默认关闭；离线语音转写下载模型后全程不联网。云端 AI 转写只有在您填写 API Key 并点击云端转写按钮时才会联网。只有您在下方手动开启“提交评分时使用 AI”，提交答案时才会请求 AI 评分；关闭时提交只使用本地规则评分，不发送作答内容。\n\n· 请求由手机直接发给你配置的服务商，不经过开发者服务器\n· API Key 使用 Android Keystore AES-GCM 加密保存在本机\n· 不填写 Key 时：刷题、搜索、解析、本地规则评分和练习记录全部离线可用", 12.5f, Ui.MUTED, false);
        it.setLineSpacing(Ui.dp(this, 4), 1f);
        it.setPadding(0, Ui.dp(this, 6), 0, 0);
        infoText.addView(it);
        info.addView(infoText, new LinearLayout.LayoutParams(0, -2, 1));
        p.addView(info, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

        LinearLayout promoCard = buildAiPromoCard();
        focusAiAnchor = promoCard;
        p.addView(promoCard, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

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
        keyView.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
        keyView.setSaveEnabled(false);

        LinearLayout aiRow = new LinearLayout(this);
        aiRow.setOrientation(LinearLayout.HORIZONTAL);
        aiRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        aiRow.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 4));
        LinearLayout aiText = new LinearLayout(this);
        aiText.setOrientation(LinearLayout.VERTICAL);
        aiText.addView(Ui.text(this, "提交评分时使用 AI（联网）", 13.5f, Ui.TEXT, true));
        TextView aiSub = Ui.text(this, "默认关闭；开启后提交答案会把题目与作答文字发给你配置的 AI 服务商", 11, Ui.MUTED, false);
        aiSub.setLineSpacing(Ui.dp(this, 3), 1f);
        aiSub.setPadding(0, Ui.dp(this, 3), Ui.dp(this, 8), 0);
        aiText.addView(aiSub);
        aiRow.addView(aiText, new LinearLayout.LayoutParams(0, -2, 1));
        aiSwitch = new Switch(this);
        aiSwitch.setChecked(prefs.isAiEnabled());
        aiRow.addView(aiSwitch);
        form.addView(aiRow);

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
                        if (!prefs.saveAi(baseView.getText().toString(), "", modelView.getText().toString(), asrView.getText().toString())) {
                            Toast.makeText(this, "清除失败，请重试", Toast.LENGTH_LONG).show();
                            return;
                        }
                        prefs.setAiEnabled(false);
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
        if (getIntent() != null && getIntent().getBooleanExtra("focus_ai", false)) {
            sv.post(() -> {
                if (settingsScroll != null && focusAiAnchor != null) {
                    settingsScroll.scrollTo(0, Math.max(0, focusAiAnchor.getTop() - Ui.dp(this, 8)));
                }
            });
        }
    }

    private LinearLayout buildAiPromoCard() {
        LinearLayout card = Ui.card(this);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(android.view.Gravity.CENTER_VERTICAL);
        head.addView(Ui.iconTile(this, R.drawable.ic_sparkles, Ui.BLUE_SOFT, Ui.BLUE, 36, 11));
        LinearLayout headText = new LinearLayout(this);
        headText.setOrientation(LinearLayout.VERTICAL);
        headText.setPadding(Ui.dp(this, 11), 0, 0, 0);
        headText.addView(Ui.text(this, "推荐使用：硅基流动（作者同款）", 14.5f, Ui.TEXT, true));
        headText.addView(Ui.text(this, "OpenAI 兼容接口 · 新用户可领 16 元无门槛代金券", 11.5f, Ui.MUTED, false));
        head.addView(headText, new LinearLayout.LayoutParams(0, -2, 1));
        card.addView(head);

        TextView desc = Ui.text(this, "硅基流动已启用新版 API Key，现在为 pk 开头。注册后在控制台复制 Key，填到下方「API Key」里即可；API 地址默认已填好 https://api.siliconflow.cn/v1。", 12, Ui.MUTED, false);
        desc.setLineSpacing(Ui.dp(this, 4), 1f);
        desc.setPadding(0, Ui.dp(this, 10), 0, 0);
        card.addView(desc);

        TextView link = Ui.text(this, "邀请链接：" + AiPromo.SILICONFLOW_INVITE, 11.5f, Ui.BLUE, true);
        link.setLineSpacing(Ui.dp(this, 3), 1f);
        link.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 10));
        link.setTextIsSelectable(true);
        card.addView(link);

        TextView copy = Ui.button(this, "一键复制邀请链接", true);
        copy.setOnClickListener(v -> AiPromo.copyInvite(this));
        card.addView(copy);
        return card;
    }

    @Override protected void onResume() {
        super.onResume();
        refreshAsr();
    }

    @Override protected void onPause() {
        super.onPause();
        if (asrPoll != null) asrPoll.removeCallbacks(asrPollTask);
    }

    @Override protected void onDestroy() {
        if (asrPoll != null) asrPoll.removeCallbacks(asrPollTask);
        super.onDestroy();
    }

    private void refreshAsr() {
        if (asrPoll == null || asrUi[0] == null) return;
        asrPoll.removeCallbacks(asrPollTask);
        int readyModel = OfflineAsr.getReadyModel(this);
        boolean polling = false;
        for (int m = 0; m < OfflineAsr.MODEL_COUNT; m++) {
            AsrModelUi ui = asrUi[m];
            if (ui == null) continue;
            OfflineAsr.Status st = OfflineAsr.status(this, m);
            ui.status.setText(st.message);
            boolean active = readyModel == m;
            ui.badge.setVisibility(active ? View.VISIBLE : View.GONE);
            switch (st.state) {
                case OfflineAsr.STATE_READY:
                    ui.status.setTextColor(Ui.GREEN);
                    if (active) {
                        ui.downloadBtn.setVisibility(View.GONE);
                    } else {
                        ui.downloadBtn.setText("设为当前使用");
                        ui.downloadBtn.setVisibility(View.VISIBLE);
                    }
                    ui.actionBtn.setText("删除模型");
                    ui.actionBtn.setVisibility(View.VISIBLE);
                    break;
                case OfflineAsr.STATE_DOWNLOADING:
                case OfflineAsr.STATE_QUEUED:
                    ui.status.setTextColor(Ui.BLUE);
                    ui.downloadBtn.setVisibility(View.GONE);
                    ui.actionBtn.setText("取消下载");
                    ui.actionBtn.setVisibility(View.VISIBLE);
                    polling = true;
                    break;
                case OfflineAsr.STATE_FAILED:
                    ui.status.setTextColor(android.graphics.Color.parseColor("#DC2626"));
                    ui.downloadBtn.setText("重试下载（自动切换备用源）");
                    ui.downloadBtn.setVisibility(View.VISIBLE);
                    ui.actionBtn.setText("清除下载记录");
                    ui.actionBtn.setVisibility(View.VISIBLE);
                    break;
                case OfflineAsr.STATE_UNSUPPORTED:
                    ui.status.setTextColor(Ui.MUTED);
                    ui.downloadBtn.setVisibility(View.GONE);
                    ui.actionBtn.setVisibility(View.GONE);
                    break;
                default:
                    ui.status.setTextColor(Ui.BLUE);
                    ui.downloadBtn.setText(OfflineAsr.downloadLabel(m));
                    ui.downloadBtn.setVisibility(View.VISIBLE);
                    ui.actionBtn.setVisibility(View.GONE);
                    break;
            }
        }
        if (polling) asrPoll.postDelayed(asrPollTask, 800);
    }

    private void onAsrDownloadClicked(int model) {
        OfflineAsr.Status st = OfflineAsr.status(this, model);
        if (st.state == OfflineAsr.STATE_READY) {
            if (OfflineAsr.setActiveModel(this, model)) {
                Toast.makeText(this, "已切换为" + OfflineAsr.modelTitle(model) + "离线语音", Toast.LENGTH_SHORT).show();
            }
            refreshAsr();
            return;
        }
        if (st.state == OfflineAsr.STATE_UNSUPPORTED) return;
        int other = OfflineAsr.MODEL_COUNT - 1 - model;
        OfflineAsr.Status ost = OfflineAsr.status(this, other);
        if (ost.state == OfflineAsr.STATE_DOWNLOADING || ost.state == OfflineAsr.STATE_QUEUED) {
            Toast.makeText(this, "另一个模型正在下载，请先等待完成或取消后再下载", Toast.LENGTH_LONG).show();
            return;
        }
        boolean ok = st.state == OfflineAsr.STATE_FAILED
                ? OfflineAsr.retryDownload(this, model)
                : OfflineAsr.startDownload(this, model);
        if (!ok) {
            Toast.makeText(this, "无法开始下载，请检查网络或存储空间", Toast.LENGTH_LONG).show();
        } else {
            Toast.makeText(this, "已加入下载队列：仅 Wi-Fi 下载，约 " + OfflineAsr.modelSizeMb(model) + "MB，不会上传任何录音或作答内容", Toast.LENGTH_LONG).show();
        }
        refreshAsr();
    }

    private void onAsrActionClicked(int model) {
        OfflineAsr.Status st = OfflineAsr.status(this, model);
        if (st.state == OfflineAsr.STATE_DOWNLOADING || st.state == OfflineAsr.STATE_QUEUED) {
            new AlertDialog.Builder(this).setTitle("取消下载？")
                    .setMessage("将停止下载并删除未完成的模型文件。")
                    .setPositiveButton("取消下载", (d, w) -> {
                        OfflineAsr.cancelDownload(this, model);
                        Toast.makeText(this, "已取消下载", Toast.LENGTH_SHORT).show();
                        refreshAsr();
                    })
                    .setNegativeButton("继续下载", null).show();
        } else if (st.state == OfflineAsr.STATE_FAILED) {
            OfflineAsr.cancelDownload(this, model);
            Toast.makeText(this, "已清除下载记录与残留文件", Toast.LENGTH_SHORT).show();
            refreshAsr();
        } else if (st.state == OfflineAsr.STATE_READY) {
            int other = OfflineAsr.MODEL_COUNT - 1 - model;
            String extra = OfflineAsr.isInstalled(this, other)
                    ? "另一档模型仍在，会自动切换使用。"
                    : "离线转写暂不可用；手动输入和云端 AI 转写不受影响，之后可随时重新下载。";
            new AlertDialog.Builder(this).setTitle("删除" + OfflineAsr.modelTitle(model) + "离线语音模型？")
                    .setMessage("删除后约 " + OfflineAsr.modelSizeMb(model) + "MB 的本地模型会被移除。" + extra)
                    .setPositiveButton("确认删除", (d, w) -> {
                        OfflineAsr.deleteModel(this, model);
                        Toast.makeText(this, "已删除" + OfflineAsr.modelTitle(model) + "离线语音模型", Toast.LENGTH_SHORT).show();
                        refreshAsr();
                    })
                    .setNegativeButton("取消", null).show();
        }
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
            e.setHint("pk 开头（硅基流动新版 Key）");
        }
        parent.addView(e, new LinearLayout.LayoutParams(-1, -2));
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
        if (!prefs.saveAi(base, newKey, model, asr)) {
            Toast.makeText(this, "保存失败：系统加密组件不可用，API Key 未保存", Toast.LENGTH_LONG).show();
            return;
        }
        prefs.setAiEnabled(aiSwitch.isChecked());
        Toast.makeText(this, aiSwitch.isChecked() ? "已保存，AI 评分已开启" : "已保存，AI 评分保持关闭（仅本地评分）", Toast.LENGTH_SHORT).show();
        finish();
    }
}