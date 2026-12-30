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
    private EditText baseView, keyView, modelView, asrView, voiceView;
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

        // 三个设置板块合并为一张“AI评分（联网）”长卡片
        LinearLayout aiCard = Ui.card(this);
        LinearLayout aiHead = new LinearLayout(this);
        aiHead.setOrientation(LinearLayout.HORIZONTAL);
        aiHead.setGravity(android.view.Gravity.CENTER_VERTICAL);
        aiHead.addView(Ui.iconTile(this, R.drawable.ic_sparkles, Ui.BLUE_SOFT, Ui.BLUE, 36, 11));
        LinearLayout aiHeadText = new LinearLayout(this);
        aiHeadText.setOrientation(LinearLayout.VERTICAL);
        aiHeadText.setPadding(Ui.dp(this, 11), 0, 0, 0);
        aiHeadText.addView(Ui.titleText(this, "AI评分（联网）", 16, Ui.TEXT));
        TextView aiHeadSub = Ui.text(this, "不填 API Key 也能正常使用本地规则评分", 11.5f, Ui.MUTED, false);
        aiHeadSub.setPadding(0, Ui.dp(this, 2), 0, 0);
        aiHeadText.addView(aiHeadSub);
        aiHead.addView(aiHeadText, new LinearLayout.LayoutParams(0, -2, 1));
        aiHead.addView(Ui.tag(this, prefs.hasAiKey() ? "已配置 Key" : "未配置", prefs.hasAiKey() ? Ui.GREEN_LIGHT : Ui.SECONDARY, prefs.hasAiKey() ? Ui.GREEN : Ui.MUTED));
        aiCard.addView(aiHead);

        TextView aiIntro = Ui.text(this, "软件没有填入 API Key 时，默认使用本地规则评分（完全离线）。填入 API Key 后，AI 会根据作答文字评内容和表达；如果再填写下方的「AI 语音表现分析」模型，还会真正听本次作答录音，分析语气、流利度、语速和停顿。", 12.5f, Ui.MUTED, false);
        aiIntro.setLineSpacing(Ui.dp(this, 4), 1f);
        aiIntro.setPadding(0, Ui.dp(this, 10), 0, 0);
        aiCard.addView(aiIntro);

        TextView safeLine = Ui.text(this, "· API Key 只加密保存在本机；请求由手机直接发给你配置的服务商，不经过开发者服务器", 11.5f, Ui.MUTED, false);
        safeLine.setLineSpacing(Ui.dp(this, 3), 1f);
        safeLine.setPadding(0, Ui.dp(this, 7), 0, 0);
        aiCard.addView(safeLine);

        View promoDivider = Ui.divider(this);
        LinearLayout.LayoutParams pdlp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 1));
        pdlp.topMargin = Ui.dp(this, 14);
        pdlp.bottomMargin = Ui.dp(this, 12);
        aiCard.addView(promoDivider, pdlp);

        LinearLayout promoTitleRow = new LinearLayout(this);
        promoTitleRow.setOrientation(LinearLayout.HORIZONTAL);
        promoTitleRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        promoTitleRow.addView(Ui.text(this, "推荐：硅基流动（作者同款）", 14, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        promoTitleRow.addView(Ui.tag(this, "推荐", Ui.ORANGE_LIGHT, Ui.ORANGE));
        aiCard.addView(promoTitleRow);

        TextView promoSub = Ui.text(this, "OpenAI 兼容接口 · 新用户可领 16 元无门槛代金券", 11.5f, Ui.MUTED, false);
        promoSub.setPadding(0, Ui.dp(this, 4), 0, 0);
        aiCard.addView(promoSub);

        TextView promoDesc = Ui.text(this, "硅基流动新版 API Key 为 pk 开头。注册后在控制台复制 Key，填到下方「API Key」即可；API 地址默认已填 https://api.siliconflow.cn/v1。当然也可以换用其他服务商或模型。", 12, Ui.MUTED, false);
        promoDesc.setLineSpacing(Ui.dp(this, 4), 1f);
        promoDesc.setPadding(0, Ui.dp(this, 7), 0, 0);
        aiCard.addView(promoDesc);

        TextView link = Ui.text(this, "邀请链接：" + AiPromo.SILICONFLOW_INVITE, 11.5f, Ui.BLUE, true);
        link.setLineSpacing(Ui.dp(this, 3), 1f);
        link.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 9));
        link.setTextIsSelectable(true);
        aiCard.addView(link);

        TextView copy = Ui.button(this, "一键复制邀请链接", true);
        copy.setOnClickListener(v -> AiPromo.copyInvite(this));
        aiCard.addView(copy);

        View formDivider = Ui.divider(this);
        LinearLayout.LayoutParams fdlp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 1));
        fdlp.topMargin = Ui.dp(this, 16);
        fdlp.bottomMargin = Ui.dp(this, 12);
        aiCard.addView(formDivider, fdlp);

        aiCard.addView(Ui.titleText(this, "接口配置（OpenAI 兼容）", 14, Ui.TEXT));

        aiCard.addView(sectionLabel("支持的供应商"));
        aiCard.addView(sectionText("任何提供 OpenAI 兼容接口（/chat/completions）的服务商都可以，例如硅基流动、DeepSeek、阿里云百炼（通义千问）、Kimi、OpenAI 等。"));

        aiCard.addView(sectionLabel("评分模型"));
        aiCard.addView(sectionText("填写该服务商支持的对话模型名称即可。硅基流动可用默认的 Qwen/Qwen2.5-72B-Instruct，也可换用 Qwen/Qwen3-32B、deepseek-ai/DeepSeek-V3 等；其他服务商填对应模型名（如 deepseek-chat、qwen-plus、moonshot-v1-8k、gpt-4o-mini）。"));

        aiCard.addView(sectionLabel("语音转写模型（可不填）"));
        aiCard.addView(sectionText("已下载离线语音包时，只填评分模型就够用，录音转写会自动走离线模型。只有想用「云端 AI 转写」时才需要填（服务商需支持 /audio/transcriptions，例如 FunAudioLLM/SenseVoiceSmall）。"));

        aiCard.addView(sectionLabel("AI 语音表现分析（可选）"));
        aiCard.addView(sectionText("填写后，提交评分时会把本次作答录音发给模型，让它真正听录音来评语气、流利度、语速和停顿；留空则不启用。推荐使用硅基流动的 Qwen/Qwen3-Omni-30B-A3B-Instruct（也可用 Qwen/Qwen3-Omni-30B-A3B-Thinking），沿用上方同一个 API 地址和 Key。其他服务商需要支持 audio_url 音频输入，例如阿里云百炼的 Qwen-Omni 系列。"));
        aiCard.addView(sectionText("说明：用输入法语音输入或手动打字时没有录音，不会发送音频，报告会提示本次未分析语音；语音分析和文字评分共用一套地址与 Key，不能分别填两个服务商。分析失败会自动退回文字评分，不影响正常出分。"));

        baseView = field(aiCard, "API 地址（仅支持 HTTPS）", prefs.getBaseUrl(), false);
        boolean hasKey = prefs.hasAiKey();
        keyView = field(aiCard, hasKey ? "API Key（已保存，留空则保持不变）" : "API Key（仅保存在本机）", "", true);
        modelView = field(aiCard, "评分模型", prefs.getModel(), false);
        asrView = field(aiCard, "语音转写模型（可不填，离线语音时留空即可）", prefs.getAsrModel(), false);
        voiceView = field(aiCard, "语音表现分析模型（可选，留空不启用）", prefs.getVoiceModel(), false);
        voiceView.setHint("例如 Qwen/Qwen3-Omni-30B-A3B-Instruct");
        TextView fillVoice = Ui.smallButton(this, "一键填入推荐模型 Qwen3-Omni", false);
        fillVoice.setOnClickListener(v -> {
            voiceView.setText("Qwen/Qwen3-Omni-30B-A3B-Instruct");
            Toast.makeText(this, "已填入推荐语音分析模型", Toast.LENGTH_SHORT).show();
        });
        aiCard.addView(fillVoice, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 8), 0, 0));
        keyView.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
        keyView.setSaveEnabled(false);

        LinearLayout aiRow = new LinearLayout(this);
        aiRow.setOrientation(LinearLayout.HORIZONTAL);
        aiRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        aiRow.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 4));
        LinearLayout aiText = new LinearLayout(this);
        aiText.setOrientation(LinearLayout.VERTICAL);
        aiText.addView(Ui.text(this, "提交评分时使用 AI（联网）", 13.5f, Ui.TEXT, true));
        TextView aiSub = Ui.text(this, "默认关闭；开启后提交答案会把题目、作答文字，以及（如填写了语音分析模型）作答录音发给你配置的 AI 服务商", 11, Ui.MUTED, false);
        aiSub.setLineSpacing(Ui.dp(this, 3), 1f);
        aiSub.setPadding(0, Ui.dp(this, 3), Ui.dp(this, 8), 0);
        aiText.addView(aiSub);
        aiRow.addView(aiText, new LinearLayout.LayoutParams(0, -2, 1));
        aiSwitch = new Switch(this);
        aiSwitch.setChecked(prefs.isAiEnabled());
        aiRow.addView(aiSwitch);
        aiCard.addView(aiRow);

        TextView hint = Ui.text(this, "评分模型应返回 JSON；语音分析模型需能接收音频输入。若接口不兼容、模型不支持音频或网络不可用，应用会自动退回文字评分并在报告中提示，不影响正常出分。", 11.5f, Ui.MUTED, false);
        hint.setLineSpacing(Ui.dp(this, 4), 1f);
        hint.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 14));
        aiCard.addView(hint);

        TextView save = Ui.button(this, "保存设置", true);
        save.setOnClickListener(v -> save());
        aiCard.addView(save);

        if (hasKey) {
            TextView clear = Ui.button(this, "清除 API Key（恢复纯离线）", false);
            clear.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("清除 API Key")
                    .setMessage("清除后将不再联网，AI 评分和云端语音转写不可用，本地刷题、离线语音和规则评分不受影响。")
                    .setPositiveButton("确认清除", (d, w) -> {
                        if (!prefs.saveAi(baseView.getText().toString(), "", modelView.getText().toString(), asrView.getText().toString(), voiceView.getText().toString())) {
                            Toast.makeText(this, "清除失败，请重试", Toast.LENGTH_LONG).show();
                            return;
                        }
                        prefs.setAiEnabled(false);
                        Toast.makeText(this, "已清除 API Key", Toast.LENGTH_SHORT).show();
                        finish();
                    }).setNegativeButton("取消", null).show());
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.topMargin = Ui.dp(this, 8);
            aiCard.addView(clear, lp);
        }
        focusAiAnchor = aiCard;
        p.addView(aiCard, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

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

    private TextView sectionLabel(String text) {
        TextView tv = Ui.text(this, text, 12.5f, Ui.BLUE, true);
        tv.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 4));
        return tv;
    }

    private TextView sectionText(String text) {
        TextView tv = Ui.text(this, text, 12, Ui.MUTED, false);
        tv.setLineSpacing(Ui.dp(this, 4), 1f);
        return tv;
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
        if (model.isEmpty()) {
            Toast.makeText(this, "评分模型不能为空", Toast.LENGTH_SHORT).show();
            return;
        }
        String voice = voiceView.getText().toString().trim();
        if (!prefs.saveAi(base, newKey, model, asr, voice)) {
            Toast.makeText(this, "保存失败：系统加密组件不可用，API Key 未保存", Toast.LENGTH_LONG).show();
            return;
        }
        prefs.setAiEnabled(aiSwitch.isChecked());
        boolean offlineReady = OfflineAsr.getReadyModel(this) >= 0;
        String msg;
        if (aiSwitch.isChecked()) {
            if (!voice.isEmpty()) {
                msg = "已保存：AI 评分和 AI 语音表现分析已开启（有录音时会分析语气、流利度）";
            } else if (asr.isEmpty()) {
                msg = offlineReady ? "已保存：AI 评分已开启，语音转写使用离线语音包；未填写语音表现分析模型" : "已保存：AI 评分已开启；未填转写模型，录音转写请先下载离线语音包或手动输入";
            } else {
                msg = "已保存，AI 评分已开启";
            }
        } else {
            msg = "已保存，AI 评分保持关闭（仅本地评分）";
        }
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
        finish();
    }
}
