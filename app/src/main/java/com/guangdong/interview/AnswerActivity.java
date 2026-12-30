package com.guangdong.interview;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AnswerActivity extends Activity {
    private static final int REQ_AUDIO = 1001;
    private DataStore store;
    private SecurePrefs prefs;
    private Models.Question q;
    private String mode = "single", queueJson = "", sessionId = "", recordsJson = "";
    private int index = 0;

    private TextView timerText, statusText, recordBtn, transcribeBtn, transcribeAltBtn, submitBtn;
    private EditText transcriptView;
    private Handler timer;
    private ExecutorService io;
    private long thinkingStart = 0, answerStart = 0;
    private int thinkingSec = 0, answerSec = 0;
    private boolean recording = false, answerStopped = false, transcribing = false, submitting = false;
    private boolean limitWarned = false;
    private boolean resumed = false;
    private Intent pendingNext;
    private boolean pendingFinish = false;
    private Recorder recorder;
    private File audioFile;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        try {
            CrashLog.stage(this, "答题页：onCreate 开始");
            timer = new Handler(Looper.getMainLooper());
            io = Executors.newSingleThreadExecutor();
            buildContent(state);
            CrashLog.stage(this, "答题页：界面构建完成");
        } catch (Throwable t) {
            android.util.Log.e("YueMianTong", "AnswerActivity launch failed", t);
            try { CrashLog.record(this, "AnswerActivity.onCreate", t); } catch (Throwable ignored) {}
            showLaunchError(t);
            CrashLog.stage(this, "答题页：已显示启动提示");
        }
    }

    private void buildContent(Bundle state) {
        Ui.initWindow(this);
        store = DataStore.get(this);
        prefs = new SecurePrefs(this);
        store.load();
        String qid = getIntent().getStringExtra("qid");
        mode = getIntent().getStringExtra("mode");
        if (mode == null) mode = "single";
        queueJson = getIntent().getStringExtra("queue");
        if (queueJson == null) queueJson = "";
        index = getIntent().getIntExtra("index", 0);
        sessionId = getIntent().getStringExtra("session_id");
        if (sessionId == null) sessionId = "";
        recordsJson = getIntent().getStringExtra("records");
        if (recordsJson == null) recordsJson = "";
        q = store.question(qid);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        String barTitle = "exam".equals(mode) && !queueJson.isEmpty() ? "全真模拟 · " + (index + 1) + "/" + queueSize()
                : "mock".equals(mode) && !queueJson.isEmpty() ? "全真模考 · " + (index + 1) + "/" + queueSize()
                : "single".equals(mode) ? "单题练习" : "继续练习";
        root.addView(Ui.topBar(this, barTitle, true, this::confirmExit));

        if (q == null) {
            TextView t = Ui.text(this, "题目不存在", 16, Ui.MUTED, false);
            t.setGravity(android.view.Gravity.CENTER);
            root.addView(t, new LinearLayout.LayoutParams(-1, 0, 1));
            setContentView(root);
            return;
        }

        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout page = Ui.page(this);
        page.setBackgroundColor(Color.TRANSPARENT);

        // 题目卡
        LinearLayout qCard = Ui.card(this);
        String pos = "";
        if (("mock".equals(mode) || "exam".equals(mode)) && !queueJson.isEmpty()) {
            int total = queueSize();
            pos = "第 " + (index + 1) + " / " + total + " 题";
            LinearLayout prog = new LinearLayout(this);
            prog.setOrientation(LinearLayout.HORIZONTAL);
            prog.setGravity(android.view.Gravity.CENTER_VERTICAL);
            prog.setPadding(0, 0, 0, Ui.dp(this, 10));
            for (int k = 0; k < total; k++) {
                View seg = new View(this);
                int col = k < index ? Ui.GREEN : (k == index ? Ui.BLUE : Color.parseColor("#DCE4F0"));
                seg.setBackground(Ui.rounded(col, 999, this));
                LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(0, Ui.dp(this, 5), 1);
                if (k > 0) slp.leftMargin = Ui.dp(this, 5);
                prog.addView(seg, slp);
            }
            qCard.addView(prog);
        }
        FlowLayout metaRow = Ui.flow(this);
        metaRow.setGaps(6, 5);
        if (!pos.isEmpty()) {
            metaRow.addFlow(Ui.tag(this, pos, Ui.BLUE_SOFT, Ui.BLUE), 0, 0);
        }
        metaRow.addFlow(Ui.tag(this, q.category, Ui.SECONDARY, Ui.TEXT_SOFT), 0, 0);
        if (q.examType != null && !q.examType.isEmpty()) metaRow.addFlow(Ui.tag(this, q.examType, Ui.SECONDARY, Ui.TEXT_SOFT), 0, 0);
        if (q.province != null && !q.province.isEmpty()) metaRow.addFlow(Ui.tag(this, q.province, Ui.SEAL_SOFT, Ui.SEAL), 0, 0);
        qCard.addView(metaRow, new LinearLayout.LayoutParams(-1, -2));
        TextView title = Ui.text(this, q.title, 18, Ui.TEXT, true);
        title.setLineSpacing(Ui.dp(this, 7), 1f);
        title.setPadding(0, Ui.dp(this, 11), 0, Ui.dp(this, 6));
        qCard.addView(title);
        if (q.material != null && !q.material.trim().isEmpty()) {
            LinearLayout matBox = Ui.softCard(this);
            matBox.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 11));
            matBox.addView(Ui.text(this, "材料", 12, Ui.BLUE, true));
            TextView mat = Ui.text(this, q.material.trim(), 14, Ui.TEXT_SOFT, false);
            mat.setLineSpacing(Ui.dp(this, 5), 1f);
            mat.setPadding(0, Ui.dp(this, 5), 0, 0);
            matBox.addView(mat);
            qCard.addView(matBox, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 10), 0, 0));
        }
        TextView refHint = Ui.text(this, "参考作答时长：" + (q.duration == null || q.duration.isEmpty() ? "5 分钟" : q.duration) + " · 先思考可列提纲，准备好后开始录音", 11, Ui.MUTED, false);
        refHint.setPadding(0, Ui.dp(this, 9), 0, 0);
        qCard.addView(refHint);
        page.addView(qCard, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

        if ("exam".equals(mode) && !queueJson.isEmpty()) {
            LinearLayout examTip = Ui.softCard(this);
            examTip.setOrientation(LinearLayout.HORIZONTAL);
            examTip.setGravity(android.view.Gravity.CENTER_VERTICAL);
            examTip.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
            examTip.addView(Ui.icon(this, R.drawable.ic_info, 17, Ui.BLUE));
            TextView et = Ui.text(this, "全真考场模式：本题提交后直接进入下一题，不显示分数和解析；全部答完统一交卷、统一看解析。", 12, Ui.TEXT_SOFT, false);
            et.setLineSpacing(Ui.dp(this, 4), 1f);
            et.setPadding(Ui.dp(this, 8), 0, 0, 0);
            examTip.addView(et, new LinearLayout.LayoutParams(0, -2, 1));
            page.addView(examTip, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));
        }

        // 计时与录音
        LinearLayout recCard = Ui.card(this);
        LinearLayout timerHead = new LinearLayout(this);
        timerHead.setOrientation(LinearLayout.HORIZONTAL);
        timerHead.setGravity(android.view.Gravity.CENTER_VERTICAL);
        timerHead.addView(Ui.iconTile(this, R.drawable.ic_clock, Ui.BLUE_SOFT, Ui.BLUE, 36, 999));
        LinearLayout timerCol = new LinearLayout(this);
        timerCol.setOrientation(LinearLayout.VERTICAL);
        timerCol.setPadding(Ui.dp(this, 10), 0, 0, 0);
        timerCol.addView(Ui.text(this, "作答计时", 12, Ui.MUTED, false));
        timerCol.addView(Ui.text(this, "单题上限 5 分钟", 12, Ui.TEXT_SOFT, true));
        timerHead.addView(timerCol, new LinearLayout.LayoutParams(0, -2, 1));
        recCard.addView(timerHead);

        timerText = Ui.titleText(this, "思考 00:00", 38, Ui.BLUE_DARK);
        timerText.setGravity(android.view.Gravity.CENTER);
        timerText.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 4));
        recCard.addView(timerText);
        statusText = Ui.text(this, "先思考，准备好后点击“开始作答并录音”。", 12, Ui.MUTED, false);
        statusText.setGravity(android.view.Gravity.CENTER);
        statusText.setLineSpacing(Ui.dp(this, 4), 1f);
        statusText.setPadding(Ui.dp(this, 6), Ui.dp(this, 4), Ui.dp(this, 6), Ui.dp(this, 14));
        recCard.addView(statusText);

        recordBtn = Ui.button(this, "开始作答并录音", true);
        recordBtn.setTextSize(16);
        recordBtn.setPadding(Ui.dp(this, 16), Ui.dp(this, 15), Ui.dp(this, 16), Ui.dp(this, 15));
        recordBtn.setOnClickListener(v -> toggleRecording());
        recCard.addView(recordBtn);

        transcribeBtn = Ui.button(this, "语音转写", false);
        transcribeBtn.setOnClickListener(v -> onTranscribeClicked());
        LinearLayout.LayoutParams trp = new LinearLayout.LayoutParams(-1, -2);
        trp.topMargin = Ui.dp(this, 9);
        recCard.addView(transcribeBtn, trp);
        transcribeAltBtn = Ui.button(this, "下载离线语音模型", false);
        transcribeAltBtn.setVisibility(View.GONE);
        transcribeAltBtn.setOnClickListener(v -> onTranscribeAltClicked());
        LinearLayout.LayoutParams altp = new LinearLayout.LayoutParams(-1, -2);
        altp.topMargin = Ui.dp(this, 8);
        recCard.addView(transcribeAltBtn, altp);

        TextView privacyTip = Ui.text(this, "录音仅保存在手机应用目录。离线转写使用下载到本机的模型，不联网、不上传；只有你点击云端 AI 转写，或在设置中开启 AI 评分/语音表现分析后提交时，才会把作答文字或录音发送给你配置的服务商。无需 Key 也可手动输入作答文字。", 11.5f, Ui.MUTED, false);
        privacyTip.setPadding(Ui.dp(this, 2), Ui.dp(this, 10), Ui.dp(this, 2), 0);
        privacyTip.setLineSpacing(Ui.dp(this, 4), 1f);
        recCard.addView(privacyTip);
        page.addView(recCard, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

        // 转写输入
        LinearLayout textCard = Ui.card(this);
        textCard.addView(Ui.text(this, "作答转写（可校对修改）", 15, Ui.TEXT, true));
        transcriptView = Ui.input(this, "录音后点击语音转写，也可直接用输入法语音输入，或手动输入/粘贴作答文字…", 8);
        transcriptView.setMinLines(8);
        transcriptView.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        transcriptView.setGravity(android.view.Gravity.TOP);
        // 重要：不要在答题页启动时调用 EditText 的 setVerticalScrollBarEnabled / setScrollbarFadingEnabled。
        // v2.2.18 新增这两行与 OnTouchListener 后，用户在真机一进入答题页就在 View.onDrawScrollBars 抛
        // NullPointerException（ScrollBarDrawable 为 null）；v2.2.17 没有这几行，可正常进入。这里保持 v2.2.17 写法。
        LinearLayout.LayoutParams edlp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 190));
        edlp.topMargin = Ui.dp(this, 10);
        textCard.addView(transcriptView, edlp);
        TextView inputVoiceTip = Ui.text(this, "小提示：也可以直接用手机输入法自带的语音输入，在这里把作答转成文字。只有通过本页“开始作答并录音”并提交时，AI 语音表现分析才能听到你的语气和停顿；用输入法语音输入或手动打字没有录音，报告会提示本次未分析语音。", 11.5f, Ui.MUTED, false);
        inputVoiceTip.setPadding(Ui.dp(this, 2), Ui.dp(this, 8), Ui.dp(this, 2), 0);
        inputVoiceTip.setLineSpacing(Ui.dp(this, 3), 1f);
        textCard.addView(inputVoiceTip);
        page.addView(textCard, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

        sv.addView(page);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setBackgroundColor(Color.WHITE);
        bottom.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 12));
        bottom.setElevation(Ui.dp(this, 8));
        boolean isExam = "exam".equals(mode) && !queueJson.isEmpty();
        String submitLabel = isExam ? (index + 1 < queueSize() ? "提交本题 · 进入下一题" : "提交本题 · 交卷") : "提交评分";
        submitBtn = Ui.button(this, submitLabel, true);
        submitBtn.setOnClickListener(v -> submit());
        bottom.addView(submitBtn);
        root.addView(bottom);

        setContentView(root);
        audioFile = new File(getCacheDir(), "last_answer.wav");
        thinkingStart = System.currentTimeMillis();
        timer.post(timerRunnable);
        refreshButtons();
    }

    /** 答题页任何初始化异常都在本页给出可读提示并上报，不能再把整个应用带回首页。 */
    private void showLaunchError(Throwable t) {
        try {
            LinearLayout root = new LinearLayout(this);
            root.setOrientation(LinearLayout.VERTICAL);
            root.setBackgroundColor(Ui.BG);
            root.addView(Ui.topBar(this, "练习页启动提示", true, this::finish));
            ScrollView sv = new ScrollView(this);
            LinearLayout page = Ui.page(this);
            LinearLayout card = Ui.card(this);
            card.addView(Ui.titleText(this, "练习页没有正常打开", 18, Ui.TEXT));
            TextView msg = Ui.text(this, "这是本机初始化异常，不是题目或作答内容丢失。请点击下方“复制错误信息”发给开发者，或点“重新进入”再试。", 13, Ui.TEXT_SOFT, false);
            msg.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 8));
            card.addView(msg);
            String detail = t.getClass().getSimpleName() + ": " + String.valueOf(t.getMessage()) + "\n" + joinStack(t.getStackTrace(), 12);
            TextView code = Ui.text(this, detail, 11, Ui.MUTED, false);
            code.setTextIsSelectable(true);
            card.addView(code);
            TextView copy = Ui.button(this, "复制错误信息", false);
            copy.setOnClickListener(v -> {
                ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("广东面试通错误信息", detail));
                Toast.makeText(this, "已复制错误信息", Toast.LENGTH_SHORT).show();
            });
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
            clp.topMargin = Ui.dp(this, 12);
            card.addView(copy, clp);
            TextView retry = Ui.button(this, "重新进入", true);
            retry.setOnClickListener(v -> {
                finish();
                startActivity(new Intent(this, AnswerActivity.class).putExtras(getIntent()));
            });
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            rlp.topMargin = Ui.dp(this, 9);
            card.addView(retry, rlp);
            page.addView(card);
            sv.addView(page);
            root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
            setContentView(root);
        } catch (Throwable ignored) {
            setContentView(Ui.text(this, "练习页启动失败：" + t.getClass().getSimpleName(), 14, Ui.TEXT, false));
        }
    }

    private static String joinStack(StackTraceElement[] stack, int limit) {
        if (stack == null) return "";
        StringBuilder b = new StringBuilder();
        for (int i = 0; i < stack.length && i < limit; i++) {
            if (i > 0) b.append("\n");
            b.append(stack[i].toString());
        }
        return b.toString();
    }

    private int queueSize() {
        try { return new org.json.JSONArray(queueJson).length(); } catch (Exception e) { return 1; }
    }

    private final Runnable timerRunnable = new Runnable() {
        @Override public void run() {
            try { tick(); } catch (Throwable t) { android.util.Log.e("YueMianTong", "timer tick", t); }
            timer.postDelayed(this, 500);
        }

        private void tick() {
            if (timerText == null) return;
            long now = System.currentTimeMillis();
            boolean answerRunning = recording || (answerStart > 0 && !answerStopped);
            if (answerRunning) {
                answerSec = (int) ((now - answerStart) / 1000);
            } else if (answerStart == 0) {
                thinkingSec = (int) ((now - thinkingStart) / 1000);
            }
            String prefix = answerStopped ? "已作答 " : (answerRunning ? "作答 " : "思考 ");
            timerText.setText(prefix + clock(answerRunning ? answerSec : (answerStart > 0 ? answerSec : thinkingSec)));
            if (answerRunning && !limitWarned && answerSec >= 300) {
                limitWarned = true;
                Toast.makeText(AnswerActivity.this, "已超过单题建议时长 5 分钟，建议尽快结束并提交，超时会影响节奏评分", Toast.LENGTH_LONG).show();
                if (statusText != null && !submitting) statusText.setText("已超过单题建议时长 5 分钟，可继续作答；超时会在节奏维度扣分。");
            }
            if (recording && answerSec >= 900) {
                stopRecording();
                Toast.makeText(AnswerActivity.this, "已达到单题 15 分钟上限，已自动结束录音，请校对转写后提交", Toast.LENGTH_LONG).show();
            }
        }
    };

    private static String clock(int sec) {
        return String.format(java.util.Locale.CHINA, "%02d:%02d", sec / 60, sec % 60);
    }

    private void toggleRecording() {
        if (recording) stopRecording();
        else {
            if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{Manifest.permission.RECORD_AUDIO}, REQ_AUDIO);
            } else {
                startRecording();
            }
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_AUDIO) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) startRecording();
            else {
                Toast.makeText(this, "未授予麦克风权限，可直接手动输入作答文字", Toast.LENGTH_LONG).show();
                statusText.setText("未开启麦克风，可直接在下方输入作答文字后提交。");
            }
        }
    }

    private void startRecording() {
        try {
            recorder = new Recorder(audioFile);
            recorder.start();
            recording = true;
            answerStopped = false;
            limitWarned = false;
            if (answerStart == 0) thinkingSec = (int) ((System.currentTimeMillis() - thinkingStart) / 1000);
            answerStart = System.currentTimeMillis();
            answerSec = 0;
            statusText.setText("正在录音作答… 再次点击按钮结束本题作答。");
            recordBtn.setText("停止作答");
            recordBtn.setBackground(Ui.gradient(Color.parseColor("#F87171"), Color.parseColor("#DC2626"), android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, 999, this));
            refreshButtons();
        } catch (Exception e) {
            recording = false;
            if (recorder != null) {
                try { recorder.cancel(); } catch (Exception ignored) {}
                recorder = null;
            }
            String reason = e.getMessage() == null ? "麦克风不可用或权限被占用" : e.getMessage();
            Toast.makeText(this, "无法开始录音：" + reason, Toast.LENGTH_LONG).show();
            if (statusText != null) statusText.setText("无法开始录音，可直接在下方输入作答文字后提交。");
            refreshButtons();
        }
    }

    private void stopRecording() {
        if (!recording) return;
        int elapsed = Math.max(1, (int) ((System.currentTimeMillis() - answerStart) / 1000));
        int dur;
        try { dur = recorder == null ? 0 : recorder.stop(); }
        catch (Exception e) { dur = 0; }
        answerSec = dur > 0 ? dur : elapsed;
        recorder = null;
        recording = false;
        answerStopped = true;
        if (dur > 0) statusText.setText("录音已保存（" + Ui.formatDuration(answerSec) + "）。可点击下方语音转写，或手动输入后提交。");
        else statusText.setText("录音未能保存（可能是存储空间不足）。请重新录音，或直接在下方输入作答文字后提交。");
        recordBtn.setText("重新作答并录音");
        recordBtn.setBackground(Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, 999, this));
        refreshButtons();
    }

    private void refreshButtons() {
        if (transcribeBtn == null || recordBtn == null || submitBtn == null || prefs == null) return;
        try {
            boolean canTranscribe = audioFile != null && audioFile.exists() && !recording && !transcribing && !submitting;
            transcribeBtn.setEnabled(canTranscribe);
            transcribeBtn.setAlpha(canTranscribe ? 1f : 0.5f);
            recordBtn.setEnabled(!submitting && !transcribing);
            submitBtn.setEnabled(!submitting && !transcribing);
            if (transcribing) return;
            int readyModel = OfflineAsr.getReadyModel(this);
            boolean offlineReady = readyModel >= 0;
            boolean supported = OfflineAsr.isDeviceSupported();
            boolean hasKey = prefs.hasAiKey();
            boolean hasCloudAsr = hasKey && prefs.hasAsrModel();
            if (offlineReady) {
                transcribeBtn.setText("本地语音转写（离线·" + OfflineAsr.modelTitle(readyModel) + "）");
                if (transcribeAltBtn != null) {
                    if (hasCloudAsr) {
                        transcribeAltBtn.setText("改用云端 AI 转写（使用已配置 Key，需联网）");
                        transcribeAltBtn.setVisibility(View.VISIBLE);
                    } else transcribeAltBtn.setVisibility(View.GONE);
                }
            } else if (hasCloudAsr) {
                transcribeBtn.setText("AI 语音转写（云端，可选联网）");
                if (transcribeAltBtn != null) {
                    if (supported) {
                        transcribeAltBtn.setText("下载离线语音模型（78MB / 229MB）");
                        transcribeAltBtn.setVisibility(View.VISIBLE);
                    } else transcribeAltBtn.setVisibility(View.GONE);
                }
            } else if (supported) {
                transcribeBtn.setText("离线语音转写（需下载模型）");
                if (transcribeAltBtn != null) transcribeAltBtn.setVisibility(View.GONE);
            } else {
                transcribeBtn.setText(hasKey ? "语音转写（需填写云端转写模型或手动输入）" : "语音转写（需配置云端 Key）");
                if (transcribeAltBtn != null) transcribeAltBtn.setVisibility(View.GONE);
            }
        } catch (Throwable t) {
            // 离线模型/Keystore 等本机组件异常不能拖垮整页；降级为手动输入和普通录音。
            android.util.Log.e("YueMianTong", "refreshButtons fallback", t);
            try { CrashLog.record(this, "AnswerActivity.refreshButtons", t); } catch (Throwable ignored) {}
            boolean canTranscribe = audioFile != null && audioFile.exists() && !recording && !transcribing && !submitting;
            transcribeBtn.setEnabled(canTranscribe);
            transcribeBtn.setAlpha(canTranscribe ? 1f : 0.5f);
            transcribeBtn.setText("语音转写");
            if (transcribeAltBtn != null) transcribeAltBtn.setVisibility(View.GONE);
            recordBtn.setEnabled(!submitting && !transcribing);
            submitBtn.setEnabled(!submitting && !transcribing);
        }
    }

    private void onTranscribeClicked() {
        if (transcribing || submitting) return;
        if (recording) stopRecording();
        if (audioFile == null || !audioFile.exists()) {
            Toast.makeText(this, "还没有录音，请先点击开始作答并录音", Toast.LENGTH_SHORT).show();
            return;
        }
        if (OfflineAsr.isReady(this)) {
            askOverwrite(() -> startOfflineTranscribe());
        } else if (prefs.hasAiKey() && prefs.hasAsrModel()) {
            askOverwrite(() -> startCloudTranscribe());
        } else if (OfflineAsr.isDeviceSupported()) {
            boolean missingAsr = prefs.hasAiKey() && !prefs.hasAsrModel();
            new AlertDialog.Builder(this).setTitle("下载离线语音模型")
                    .setMessage((missingAsr ? "当前只配置了 AI 评分，没有填写云端语音转写模型。\n\n" : "") + "离线语音模型尚未下载：标准版约 78MB（速度快），高精度版约 229MB（更准、自动带标点，适合 5 分钟长作答）。\n\n下载一次后，断网也能在本机转写，无需 API Key，录音不会上传；仅通过 Wi-Fi 下载，可随时在设置页删除。")
                    .setPositiveButton("去设置选择", (d, w) -> {
                        startActivity(new Intent(this, SettingsActivity.class));
                    })
                    .setNegativeButton("先手动输入", null).show();
        } else {
            Toast.makeText(this, prefs.hasAiKey() && !prefs.hasAsrModel()
                    ? "未填写云端语音转写模型，可到设置补充，或直接手动输入"
                    : "当前设备暂不支持离线模型，可到设置填写 Key 使用云端转写，或直接手动输入", Toast.LENGTH_LONG).show();
        }
    }

    private void onTranscribeAltClicked() {
        if (transcribing || submitting) return;
        if (recording) stopRecording();
        if (audioFile == null || !audioFile.exists()) {
            Toast.makeText(this, "还没有录音，请先点击开始作答并录音", Toast.LENGTH_SHORT).show();
            return;
        }
        if (OfflineAsr.isReady(this)) {
            if (!prefs.hasAiKey() || !prefs.hasAsrModel()) { refreshButtons(); return; }
            askOverwrite(() -> startCloudTranscribe());
        } else {
            startActivity(new Intent(this, SettingsActivity.class));
        }
    }

    private void askOverwrite(Runnable action) {
        String existing = transcriptView.getText().toString().trim();
        if (!existing.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("重新转写")
                    .setMessage("将用最新录音的转写结果覆盖当前输入框文字，是否继续？")
                    .setPositiveButton("继续转写", (d, w) -> action.run())
                    .setNegativeButton("取消", null).show();
        } else action.run();
    }

    private void startOfflineTranscribe() {
        transcribing = true;
        int readyModel = OfflineAsr.getReadyModel(this);
        String modelName = readyModel >= 0 ? OfflineAsr.modelTitle(readyModel) : "";
        transcribeBtn.setText("本地转写中 0%…");
        if (transcribeAltBtn != null) transcribeAltBtn.setVisibility(View.GONE);
        statusText.setText("正在校验" + modelName + "模型并准备离线转写（全程不联网、不上传）…");
        refreshButtons();
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(transcriptView.getWindowToken(), 0);
        io.execute(() -> {
            String text = "", err = null;
            try {
                text = OfflineAsrEngine.transcribe(AnswerActivity.this, audioFile, pct -> runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || !transcribing) return;
                    transcribeBtn.setText("本地转写中 " + pct + "%…");
                    statusText.setText("正在离线转写 " + pct + "%（不联网、不上传）…");
                }));
                if (text == null || text.trim().isEmpty()) err = "没有识别到清晰语音";
            } catch (Throwable e) {
                err = e.getMessage() == null ? "本地转写失败" : e.getMessage();
            }
            final String out = text == null ? "" : text.trim();
            final String error = err;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                transcribing = false;
                if (error == null) {
                    transcriptView.setText(out);
                    transcriptView.setSelection(out.length());
                    statusText.setText("本地转写完成（未上传录音）。请先通读校对，再点击底部“提交评分”。");
                } else {
                    statusText.setText("本地转写未成功：" + brief(error) + "。可直接手动输入，或改用云端 AI 转写。");
                    Toast.makeText(this, "本地转写未成功：" + brief(error), Toast.LENGTH_LONG).show();
                }
                refreshButtons();
            });
        });
    }

    private void startCloudTranscribe() {
        if (!prefs.hasAiKey() || !prefs.hasAsrModel()) {
            Toast.makeText(this, prefs.hasAiKey()
                    ? "没有填写云端语音转写模型；已下载离线语音包时会自动用离线转写，也可到设置补充转写模型"
                    : "请先到“我的—离线语音包与 AI 设置”填写自己的 API Key；不联网也可下载离线模型或手动输入", Toast.LENGTH_LONG).show();
            if (!prefs.hasAiKey()) startActivity(new Intent(this, SettingsActivity.class));
            return;
        }
        transcribing = true;
        transcribeBtn.setText("云端转写中，请稍候…");
        if (transcribeAltBtn != null) transcribeAltBtn.setVisibility(View.GONE);
        statusText.setText("正在上传录音并转写，请保持网络畅通（会发送给你配置的服务商）…");
        refreshButtons();
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(transcriptView.getWindowToken(), 0);
        io.execute(() -> {
            String err = null, text = "";
            try {
                text = AiClient.transcribe(audioFile, prefs.getBaseUrl(), prefs.getApiKey(), prefs.getAsrModel());
                if (text.trim().isEmpty()) err = "服务返回了空转写";
            } catch (Exception e) { err = e.getMessage() == null ? "网络或服务异常" : e.getMessage(); }
            final String out = text, error = err;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                transcribing = false;
                if (error == null) {
                    transcriptView.setText(out);
                    transcriptView.setSelection(out.length());
                    statusText.setText("云端转写完成，请先通读校对，再点击底部“提交评分”。");
                } else {
                    statusText.setText("云端 AI 转写未成功：" + brief(error) + "。录音仍已保留，可重试、下载离线模型或手动输入。");
                    Toast.makeText(this, "云端 AI 转写未成功：" + brief(error), Toast.LENGTH_LONG).show();
                }
                refreshButtons();
            });
        });
    }

    private static String brief(String s) {
        if (s == null) return "网络异常";
        String x = s.replaceAll("\\s+", " ").trim();
        return x.length() > 80 ? x.substring(0, 80) + "…" : x;
    }

    private void submit() {
        if (submitting || transcribing) return;
        if (recording) stopRecording();
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(transcriptView.getWindowToken(), 0);
        final String transcript = transcriptView.getText().toString().trim();
        if (transcript.length() < 10) {
            new AlertDialog.Builder(this).setTitle("还缺少作答文字")
                    .setMessage("本地评分和 AI 评分都需要用到作答转写。请先录音后点击语音转写，或直接在输入框中输入至少 10 个字的作答内容。")
                    .setPositiveButton("知道了", null).show();
            return;
        }
        int think = thinkingSec;
        int ans = answerSec;
        if (ans <= 0) {
            if (answerStart > 0) ans = Math.max(1, (int) ((System.currentTimeMillis() - answerStart) / 1000));
            else ans = Math.max(30, Math.min(300, transcript.length() / 3));
        }
        boolean examMode = "exam".equals(mode) && !queueJson.isEmpty();
        final boolean useAi = aiScoringEnabled();
        boolean hasAudio = answerStopped && audioFile != null && audioFile.exists() && audioFile.length() > 44;
        boolean voiceConfigured = useAi && prefs != null && prefs.hasVoiceModel();
        final boolean useVoice = voiceConfigured && hasAudio;
        final boolean missingVoiceAudio = voiceConfigured && !hasAudio;
        startSubmit(transcript, think, ans, useAi, examMode, useVoice, missingVoiceAudio);
    }

    private static void appendNotice(Models.Evaluation e, String line) {
        if (e == null || line == null || line.isEmpty()) return;
        if (e.notice == null || e.notice.isEmpty()) e.notice = line;
        else e.notice = e.notice + "\n" + line;
    }

    private void startSubmit(final String transcript, final int think, final int ans, final boolean useAi, final boolean examMode,
                             final boolean useVoice, final boolean missingVoiceAudio) {
        if (submitting) return;
        submitting = true;
        submitBtn.setText(examMode ? "正在保存本题…" : "正在评分，请稍候…");
        refreshButtons();
        statusText.setText(examMode ? "正在保存本题作答，保存后进入下一题…"
                : useAi && useVoice ? "正在请求 AI 评分与语音表现分析（会分析录音里的语气、停顿）；网络不可用会自动回退…"
                : useAi ? "正在请求 AI 考官评分；如网络不可用会自动回退本地规则评分…"
                : useVoice || missingVoiceAudio ? "正在请求 AI 语音表现分析；网络不可用会自动回退…"
                : "正在使用本地规则评分（离线）…");
        final int finalThink = think, finalAns = ans;
        io.execute(() -> {
            Models.Evaluation eval = Evaluator.local(q, transcript, finalThink, finalAns);
            if (useAi) {
                try {
                    eval = Evaluator.ai(prefs.getBaseUrl(), prefs.getApiKey(), prefs.getModel(), q, transcript, finalThink, finalAns);
                } catch (Exception e) {
                    eval.notice = "AI 评分暂时不可用（" + brief(e.getMessage()) + "），已自动使用本地规则评分。";
                    eval.source = "local";
                }
            }
            if (useVoice) {
                try {
                    eval = Evaluator.aiVoice(prefs.getBaseUrl(), prefs.getApiKey(), prefs.getVoiceModel(), q, audioFile,
                            transcript, finalThink, finalAns, eval);
                } catch (Exception e) {
                    appendNotice(eval, "AI 语音表现分析暂时不可用（" + brief(e.getMessage()) + "），本次语音表达仍按文字线索评分。");
                }
            } else if (missingVoiceAudio) {
                appendNotice(eval, "本次没有作答录音，未进行 AI 语音表现分析，语音表达仅按文字线索评分。");
            }
            Models.Attempt a = new Models.Attempt();
            a.questionId = q.id; a.title = q.title; a.category = q.category; a.source = q.source;
            a.mode = mode; a.transcript = transcript; a.thinkingSec = finalThink; a.answerSec = finalAns;
            a.sessionId = sessionId;
            a.totalScore = eval.totalScore; a.contentScore = eval.contentScore; a.speechScore = eval.speechScore;
            a.evaluation = eval; a.createdAt = System.currentTimeMillis();
            store.saveAttempt(a);
            store.recordScoreForWrongBook(a.questionId, eval.totalScore);
            final Models.Evaluation fe = eval;
            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) return;
                submitting = false;
                if ("exam".equals(mode) && !queueJson.isEmpty()) {
                    JSONArray rec = new JSONArray();
                    try { if (!recordsJson.isEmpty()) rec = new JSONArray(recordsJson); } catch (Exception ignored) {}
                    rec.put(a.id);
                    JSONArray queue = null;
                    try { queue = new JSONArray(queueJson); } catch (Exception ignored) {}
                    if (queue != null && index + 1 < queue.length()) {
                        Intent next = new Intent(this, AnswerActivity.class)
                                .putExtra("qid", queue.optString(index + 1, ""))
                                .putExtra("mode", "exam")
                                .putExtra("queue", queueJson)
                                .putExtra("index", index + 1)
                                .putExtra("records", rec.toString());
                        if (!sessionId.isEmpty()) next.putExtra("session_id", sessionId);
                        goWhenResumed(next);
                        return;
                    }
                    Intent report = new Intent(this, ExamReportActivity.class)
                            .putExtra("records", rec.toString());
                    if (!sessionId.isEmpty()) report.putExtra("session_id", sessionId);
                    goWhenResumed(report);
                    return;
                }
                Intent i = new Intent(this, ReportActivity.class).putExtra("record_id", a.id);
                if (!queueJson.isEmpty()) {
                    i.putExtra("queue", queueJson).putExtra("index", index);
                }
                if (!sessionId.isEmpty()) i.putExtra("session_id", sessionId);
                goWhenResumed(i);
            });
        });
    }

    private boolean aiScoringEnabled() {
        return prefs != null && prefs.isAiEnabled();
    }

    /** 评分在后台完成时若用户暂时切走，回到页面后再跳转，避免后台启动页面失败或重复提交。 */
    private void goWhenResumed(Intent next) {
        if (resumed && !isFinishing() && !isDestroyed()) {
            startActivity(next);
            finish();
        } else {
            pendingNext = next;
            pendingFinish = true;
            if (submitBtn != null) submitBtn.setText("评分完成，正在打开报告…");
            if (statusText != null) statusText.setText("评分已完成，返回本页后将自动打开报告。");
        }
    }

    private void confirmExit() {
        if (q == null) { finish(); return; }
        if (submitting) { Toast.makeText(this, "正在评分，请稍候", Toast.LENGTH_SHORT).show(); return; }
        if (transcriptView == null || (transcriptView.getText().toString().trim().isEmpty() && answerStart == 0)) { finish(); return; }
        new AlertDialog.Builder(this).setTitle("退出本次作答？")
                .setMessage("exam".equals(mode) && !queueJson.isEmpty() ? "已提交的题目会保存在练习记录里；本题尚未提交的作答不会保存。" : "当前作答尚未提交，退出后本次录音和文字不会保存。")
                .setPositiveButton("退出", (d, w) -> {
                    if (recorder != null) {
                        try { recorder.cancel(); } catch (Exception ignored) {}
                        recorder = null;
                    }
                    recording = false;
                    finish();
                })
                .setNegativeButton("继续作答", null).show();
    }

    @Override public void onBackPressed() { confirmExit(); }

    @Override protected void onResume() {
        super.onResume();
        try {
            resumed = true;
            if (pendingNext != null && !isFinishing() && !isDestroyed()) {
                Intent next = pendingNext;
                boolean finishAfter = pendingFinish;
                pendingNext = null;
                pendingFinish = false;
                startActivity(next);
                if (finishAfter) finish();
                return;
            }
            if (transcribeBtn != null) refreshButtons();
            CrashLog.stage(this, "答题页：已显示（onResume 完成）");
        } catch (Throwable t) {
            android.util.Log.e("YueMianTong", "AnswerActivity resume failed", t);
            try { CrashLog.record(this, "AnswerActivity.onResume", t); } catch (Throwable ignored) {}
            try { showLaunchError(t); } catch (Throwable ignored) {}
        }
    }

    @Override protected void onPause() {
        super.onPause();
        resumed = false;
        CrashLog.clearStage(this);
    }

    @Override protected void onStop() {
        super.onStop();
        if (recording) stopRecording();
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        if (timer != null) timer.removeCallbacksAndMessages(null);
        if (recorder != null && recording) {
            try { recorder.cancel(); } catch (Exception ignored) {}
        }
        recorder = null;
        recording = false;
        if (io != null) io.shutdownNow();
    }
}