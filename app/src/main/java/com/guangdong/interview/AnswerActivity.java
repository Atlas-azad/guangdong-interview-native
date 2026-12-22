package com.guangdong.interview;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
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

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AnswerActivity extends Activity {
    private static final int REQ_AUDIO = 1001;
    private DataStore store;
    private SecurePrefs prefs;
    private Models.Question q;
    private String mode = "single", queueJson = "", sessionId = "";
    private int index = 0;

    private TextView timerText, statusText, recordBtn, transcribeBtn, submitBtn;
    private EditText transcriptView;
    private final Handler timer = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private long thinkingStart = 0, answerStart = 0;
    private int thinkingSec = 0, answerSec = 0;
    private boolean recording = false, answerStopped = false, transcribing = false, submitting = false;
    private Recorder recorder;
    private File audioFile;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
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
        q = store.question(qid);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        String barTitle = "mock".equals(mode) && !queueJson.isEmpty() ? "全真模考 · " + (index + 1) + "/" + queueSize() : "single".equals(mode) ? "单题练习" : "继续练习";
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
        if ("mock".equals(mode) && !queueJson.isEmpty()) {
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
        LinearLayout metaRow = new LinearLayout(this);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(android.view.Gravity.CENTER_VERTICAL);
        if (!pos.isEmpty()) {
            metaRow.addView(Ui.tag(this, pos, Ui.BLUE_SOFT, Ui.BLUE), Ui.lpMargins(-2, -2, 0, 0, Ui.dp(this, 6), 0));
        }
        metaRow.addView(Ui.tag(this, q.category, Ui.SECONDARY, Ui.TEXT_SOFT));
        if (q.examType != null && !q.examType.isEmpty()) metaRow.addView(Ui.tag(this, q.examType, Ui.SECONDARY, Ui.TEXT_SOFT), Ui.lpMargins(-2, -2, Ui.dp(this, 6), 0, 0, 0));
        if (q.province != null && !q.province.isEmpty()) metaRow.addView(Ui.tag(this, q.province, Ui.SEAL_SOFT, Ui.SEAL), Ui.lpMargins(-2, -2, Ui.dp(this, 6), 0, 0, 0));
        qCard.addView(metaRow);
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

        transcribeBtn = Ui.button(this, "AI 语音转写（可选联网）", false);
        transcribeBtn.setOnClickListener(v -> doTranscribe());
        LinearLayout.LayoutParams trp = new LinearLayout.LayoutParams(-1, -2);
        trp.topMargin = Ui.dp(this, 9);
        recCard.addView(transcribeBtn, trp);

        TextView privacyTip = Ui.text(this, "录音仅保存在手机应用目录；只有你点击 AI 转写时才会上传给你配置的服务商。未配置 Key 可直接手动输入作答文字。", 11.5f, Ui.MUTED, false);
        privacyTip.setPadding(Ui.dp(this, 2), Ui.dp(this, 10), Ui.dp(this, 2), 0);
        privacyTip.setLineSpacing(Ui.dp(this, 4), 1f);
        recCard.addView(privacyTip);
        page.addView(recCard, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

        // 转写输入
        LinearLayout textCard = Ui.card(this);
        textCard.addView(Ui.text(this, "作答转写（可校对修改）", 15, Ui.TEXT, true));
        transcriptView = Ui.input(this, "录音后点击 AI 转写，或直接输入/粘贴你的作答文字…", 8);
        transcriptView.setMinLines(8);
        transcriptView.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        transcriptView.setGravity(android.view.Gravity.TOP);
        LinearLayout.LayoutParams edlp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 190));
        edlp.topMargin = Ui.dp(this, 10);
        textCard.addView(transcriptView, edlp);
        page.addView(textCard, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

        sv.addView(page);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.VERTICAL);
        bottom.setBackgroundColor(Color.WHITE);
        bottom.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 12));
        bottom.setElevation(Ui.dp(this, 8));
        submitBtn = Ui.button(this, "提交评分", true);
        submitBtn.setOnClickListener(v -> submit());
        bottom.addView(submitBtn);
        root.addView(bottom);

        setContentView(root);
        audioFile = new File(getCacheDir(), "last_answer.wav");
        thinkingStart = System.currentTimeMillis();
        timer.post(timerRunnable);
        refreshButtons();
    }

    private int queueSize() {
        try { return new org.json.JSONArray(queueJson).length(); } catch (Exception e) { return 1; }
    }

    private final Runnable timerRunnable = new Runnable() {
        @Override public void run() {
            long now = System.currentTimeMillis();
            if (recording || (answerStart > 0 && !answerStopped)) {
                answerSec = (int) ((now - answerStart) / 1000);
            } else if (answerStart == 0) {
                thinkingSec = (int) ((now - thinkingStart) / 1000);
            }
            int showSec = (recording || (answerStart > 0 && !answerStopped)) ? answerSec : (answerStart == 0 ? thinkingSec : thinkingSec);
            String prefix = (recording || (answerStart > 0 && !answerStopped)) ? "作答 " : "思考 ";
            if (answerStart > 0) prefix = "作答 ";
            if (answerStopped) prefix = "已作答 ";
            timerText.setText(prefix + clock(recording || (answerStart > 0 && !answerStopped) ? answerSec : (answerStart > 0 ? answerSec : thinkingSec)));
            timer.postDelayed(this, 500);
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
            if (audioFile.exists()) //noinspection ResultOfMethodCallIgnored
                audioFile.delete();
            recorder = new Recorder(audioFile);
            recorder.start();
            recording = true;
            answerStopped = false;
            if (answerStart == 0) thinkingSec = (int) ((System.currentTimeMillis() - thinkingStart) / 1000);
            answerStart = System.currentTimeMillis();
            answerSec = 0;
            statusText.setText("正在录音作答… 再次点击按钮结束本题作答。");
            recordBtn.setText("停止作答");
            recordBtn.setBackground(Ui.gradient(Color.parseColor("#F87171"), Color.parseColor("#DC2626"), android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, 999, this));
            refreshButtons();
        } catch (Exception e) {
            recording = false;
            Toast.makeText(this, "无法开始录音：" + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void stopRecording() {
        if (!recording) return;
        answerSec = Math.max(1, (int) ((System.currentTimeMillis() - answerStart) / 1000));
        int dur = recorder == null ? answerSec : recorder.stop();
        if (dur > 0) answerSec = dur;
        recorder = null;
        recording = false;
        answerStopped = true;
        statusText.setText("录音已保存（" + Ui.formatDuration(answerSec) + "）。可点击下方 AI 转写，或手动输入后提交。");
        recordBtn.setText("重新作答并录音");
        recordBtn.setBackground(Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM, 999, this));
        refreshButtons();
    }

    private void refreshButtons() {
        if (transcribeBtn == null) return;
        boolean canTranscribe = audioFile != null && audioFile.exists() && !recording && !transcribing && !submitting;
        transcribeBtn.setEnabled(canTranscribe);
        transcribeBtn.setAlpha(canTranscribe ? 1f : 0.5f);
        if (transcribeBtn.getText().toString().startsWith("转写中")) return;
        transcribeBtn.setText(prefs.hasAiKey() ? "AI 语音转写（可选联网）" : "AI 语音转写（需先配置 Key）");
        recordBtn.setEnabled(!submitting && !transcribing);
        submitBtn.setEnabled(!submitting && !transcribing);
    }

    private void doTranscribe() {
        if (transcribing || submitting) return;
        if (!prefs.hasAiKey()) {
            Toast.makeText(this, "请先到“我的—模型与 AI 设置”填写自己的 API Key；不联网也可直接手动输入作答文字", Toast.LENGTH_LONG).show();
            startActivity(new Intent(this, SettingsActivity.class));
            return;
        }
        if (audioFile == null || !audioFile.exists()) {
            Toast.makeText(this, "还没有录音，请先点击开始作答并录音", Toast.LENGTH_SHORT).show();
            return;
        }
        if (recording) stopRecording();
        String existing = transcriptView.getText().toString().trim();
        if (!existing.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("重新转写")
                    .setMessage("将用最新录音的转写结果覆盖当前输入框文字，是否继续？")
                    .setPositiveButton("继续转写", (d, w) -> startTranscribe())
                    .setNegativeButton("取消", null).show();
        } else startTranscribe();
    }

    private void startTranscribe() {
        transcribing = true;
        transcribeBtn.setText("转写中，请稍候…");
        statusText.setText("正在上传录音并转写，请保持网络畅通…");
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
                if (isFinishing()) return;
                transcribing = false;
                if (error == null) {
                    transcriptView.setText(out);
                    transcriptView.setSelection(out.length());
                    statusText.setText("转写完成，请先通读校对，再点击底部“提交评分”。");
                } else {
                    statusText.setText("AI 转写未成功：" + brief(error) + "。录音仍已保留，可重试或直接手动输入。");
                    Toast.makeText(this, "AI 转写未成功：" + brief(error), Toast.LENGTH_LONG).show();
                }
                transcribeBtn.setText("AI 语音转写（可选联网）");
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
                    .setMessage("本地评分和 AI 评分都需要用到作答转写。请先录音后点击 AI 转写，或直接在输入框中输入至少 10 个字的作答内容。")
                    .setPositiveButton("知道了", null).show();
            return;
        }
        int think = thinkingSec;
        int ans = answerSec;
        if (ans <= 0) {
            if (answerStart > 0) ans = Math.max(1, (int) ((System.currentTimeMillis() - answerStart) / 1000));
            else ans = Math.max(30, Math.min(300, transcript.length() / 3));
        }
        submitting = true;
        submitBtn.setText("正在评分，请稍候…");
        refreshButtons();
        statusText.setText(prefs.hasAiKey() ? "正在请求 AI 考官评分；如网络不可用会自动回退本地规则评分…" : "正在使用本地规则评分（离线）…");
        final int finalThink = think, finalAns = ans;
        io.execute(() -> {
            Models.Evaluation eval = Evaluator.local(q, transcript, finalThink, finalAns);
            if (prefs.hasAiKey()) {
                try {
                    eval = Evaluator.ai(prefs.getBaseUrl(), prefs.getApiKey(), prefs.getModel(), q, transcript, finalThink, finalAns);
                } catch (Exception e) {
                    eval.notice = "AI 评分暂时不可用（" + brief(e.getMessage()) + "），已自动使用本地规则评分。";
                    eval.source = "local";
                }
            }
            Models.Attempt a = new Models.Attempt();
            a.questionId = q.id; a.title = q.title; a.category = q.category; a.source = q.source;
            a.mode = mode; a.transcript = transcript; a.thinkingSec = finalThink; a.answerSec = finalAns;
            a.sessionId = sessionId;
            a.totalScore = eval.totalScore; a.contentScore = eval.contentScore; a.speechScore = eval.speechScore;
            a.evaluation = eval; a.createdAt = System.currentTimeMillis();
            store.saveAttempt(a);
            final Models.Evaluation fe = eval;
            runOnUiThread(() -> {
                if (isFinishing()) return;
                submitting = false;
                Intent i = new Intent(this, ReportActivity.class).putExtra("record_id", a.id);
                if (!queueJson.isEmpty()) {
                    i.putExtra("queue", queueJson).putExtra("index", index);
                }
                if (!sessionId.isEmpty()) i.putExtra("session_id", sessionId);
                startActivity(i);
                finish();
            });
        });
    }

    private void confirmExit() {
        if (submitting) { Toast.makeText(this, "正在评分，请稍候", Toast.LENGTH_SHORT).show(); return; }
        if (transcriptView.getText().toString().trim().isEmpty() && answerStart == 0) { finish(); return; }
        new AlertDialog.Builder(this).setTitle("退出本次作答？")
                .setMessage("当前作答尚未提交，退出后本次录音和文字不会保存。")
                .setPositiveButton("退出", (d, w) -> { if (recorder != null) recorder.stop(); finish(); })
                .setNegativeButton("继续作答", null).show();
    }

    @Override public void onBackPressed() { confirmExit(); }

    @Override protected void onDestroy() {
        super.onDestroy();
        timer.removeCallbacksAndMessages(null);
        if (recorder != null && recording) {
            try { recorder.stop(); } catch (Exception ignored) {}
        }
        io.shutdownNow();
    }
}