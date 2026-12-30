package com.guangdong.interview;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;

public class ReportActivity extends Activity {
    private Models.Attempt attempt;
    private Models.Question question;
    private String queueJson = "", sessionId = "";
    private int index = 0;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        DataStore store = DataStore.get(this);
        long id = getIntent().getLongExtra("record_id", -1);
        attempt = store.attempt(id);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "评分报告", true, this::finish));
        if (attempt == null) {
            TextView t = Ui.text(this, "未找到这份评分记录", 15, Ui.MUTED, false);
            t.setGravity(Gravity.CENTER);
            root.addView(t, new LinearLayout.LayoutParams(-1, 0, 1));
            setContentView(root);
            return;
        }
        question = store.question(attempt.questionId);
        queueJson = getIntent().getStringExtra("queue");
        if (queueJson == null) queueJson = "";
        index = getIntent().getIntExtra("index", 0);
        sessionId = getIntent().getStringExtra("session_id");
        if (sessionId == null) sessionId = attempt.sessionId == null ? "" : attempt.sessionId;

        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);
        Models.Evaluation e = attempt.evaluation;

        // 得分头卡
        LinearLayout hero = Ui.card(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        hero.setBackground(Ui.bordered(Color.WHITE, Color.parseColor("#DFE9FB"), 22, 1, this));

        FlowLayout badges = Ui.flow(this);
        badges.setGaps(6, 5);
        badges.setGravity(Gravity.CENTER_HORIZONTAL);
        badges.addFlow(Ui.tag(this, "ai".equals(e.source) ? "AI 考官评分" : "本地规则评分（离线）", "ai".equals(e.source) ? Ui.BLUE_SOFT : Ui.SECONDARY, "ai".equals(e.source) ? Ui.BLUE : Ui.TEXT_SOFT), 0, 0);
        if (e.voiceAnalyzed) badges.addFlow(Ui.tag(this, "AI 语音分析（已听录音）", Ui.GREEN_LIGHT, Ui.GREEN), 0, 0);
        String modeLabel = "exam".equals(attempt.mode) ? "全真模拟" : "mock".equals(attempt.mode) ? "整套模拟" : "continue".equals(attempt.mode) ? "继续练习" : "单题练习";
        badges.addFlow(Ui.tag(this, modeLabel, Ui.SECONDARY, Ui.MUTED), 0, 0);
        hero.addView(badges, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout scoreCircle = new LinearLayout(this);
        scoreCircle.setOrientation(LinearLayout.VERTICAL);
        scoreCircle.setGravity(Gravity.CENTER);
        scoreCircle.setBackground(Ui.bordered(Color.WHITE, Color.parseColor(Ui.scoreColor(attempt.totalScore)), 999, 5, this));
        scoreCircle.setElevation(Ui.dp(this, 2));
        TextView score = Ui.titleText(this, String.valueOf(attempt.totalScore), 46, Color.parseColor(Ui.scoreColor(attempt.totalScore)));
        score.setGravity(Gravity.CENTER);
        scoreCircle.addView(score);
        TextView fen = Ui.text(this, "总分", 11, Ui.MUTED, false);
        fen.setGravity(Gravity.CENTER);
        scoreCircle.addView(fen);
        hero.addView(scoreCircle, Ui.lpMargins(Ui.dp(this, 118), Ui.dp(this, 118), 0, Ui.dp(this, 14), 0, Ui.dp(this, 10)));

        TextView grade = Ui.text(this, Ui.scoreGrade(attempt.totalScore) + " · 满分 100 分", 13, Color.parseColor(Ui.scoreColor(attempt.totalScore)), true);
        grade.setGravity(Gravity.CENTER);
        hero.addView(grade);
        if (question != null) {
            TextView qmeta = Ui.text(this, question.category + " · " + question.source, 11, Ui.MUTED, false);
            qmeta.setGravity(Gravity.CENTER);
            qmeta.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), 0);
            hero.addView(qmeta);
        }

        LinearLayout split = new LinearLayout(this);
        split.setOrientation(LinearLayout.HORIZONTAL);
        split.setPadding(0, Ui.dp(this, 14), 0, 0);
        addSubScore(split, "内容与逻辑", attempt.contentScore, 60, true);
        addSubScore(split, "语音表达", attempt.speechScore, 40, false);
        hero.addView(split, new LinearLayout.LayoutParams(-1, -2));

        TextView meta = Ui.text(this, Ui.formatDateTime(attempt.createdAt) + " · 思考 " + Ui.formatDurationShort(attempt.thinkingSec) + " · 作答 " + Ui.formatDurationShort(attempt.answerSec), 11, Ui.MUTED, false);
        meta.setGravity(Gravity.CENTER);
        meta.setPadding(0, Ui.dp(this, 12), 0, 0);
        hero.addView(meta);
        addBottom(p, hero, 12);

        if (e.notice != null && !e.notice.isEmpty()) {
            LinearLayout noticeBox = new LinearLayout(this);
            noticeBox.setOrientation(LinearLayout.HORIZONTAL);
            noticeBox.setGravity(Gravity.TOP);
            noticeBox.setPadding(Ui.dp(this, 13), Ui.dp(this, 11), Ui.dp(this, 13), Ui.dp(this, 11));
            Ui.strokeBg(noticeBox, Ui.ORANGE_LIGHT, Color.parseColor("#FED7AA"), 14, 1);
            noticeBox.addView(Ui.icon(this, R.drawable.ic_info, 17, Ui.ORANGE), Ui.lpMargins(Ui.dp(this, 17), Ui.dp(this, 17), 0, Ui.dp(this, 1), Ui.dp(this, 8), 0));
            TextView notice = Ui.text(this, e.notice, 12.5f, Ui.ORANGE, false);
            notice.setLineSpacing(Ui.dp(this, 4), 1f);
            noticeBox.addView(notice, new LinearLayout.LayoutParams(0, -2, 1));
            addBottom(p, noticeBox, 12);
        }

        // 考官总评
        LinearLayout comment = Ui.card(this);
        LinearLayout cHead = new LinearLayout(this);
        cHead.setOrientation(LinearLayout.HORIZONTAL);
        cHead.setGravity(Gravity.CENTER_VERTICAL);
        cHead.addView(Ui.iconTile(this, R.drawable.ic_sparkles, Ui.BLUE_SOFT, Ui.BLUE, 36, 11));
        TextView cTitle = Ui.titleText(this, "考官总评", 16, Ui.TEXT);
        cTitle.setPadding(Ui.dp(this, 10), 0, 0, 0);
        cHead.addView(cTitle);
        comment.addView(cHead);
        TextView ct = Ui.text(this, e.examinerComment, 15, Ui.TEXT_SOFT, false);
        ct.setLineSpacing(Ui.dp(this, 6), 1f);
        ct.setPadding(0, Ui.dp(this, 11), 0, 0);
        comment.addView(ct);
        LinearLayout timeTip = Ui.softCard(this);
        timeTip.setOrientation(LinearLayout.HORIZONTAL);
        timeTip.setGravity(Gravity.CENTER_VERTICAL);
        timeTip.setPadding(Ui.dp(this, 11), Ui.dp(this, 9), Ui.dp(this, 11), Ui.dp(this, 9));
        timeTip.addView(Ui.icon(this, R.drawable.ic_clock, 15, Ui.BLUE));
        TextView tc = Ui.text(this, "时间控制：" + e.timeComment, 12, Ui.TEXT_SOFT, false);
        tc.setPadding(Ui.dp(this, 7), 0, 0, 0);
        timeTip.addView(tc, new LinearLayout.LayoutParams(0, -2, 1));
        comment.addView(timeTip, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 11), 0, 0));
        addBottom(p, comment, 12);

        // AI 语音表现分析（只有真实听过录音才显示）
        if (e.voiceAnalyzed && e.voiceAnalysis != null && !e.voiceAnalysis.trim().isEmpty()) {
            LinearLayout voice = Ui.card(this);
            LinearLayout vHead = new LinearLayout(this);
            vHead.setOrientation(LinearLayout.HORIZONTAL);
            vHead.setGravity(Gravity.CENTER_VERTICAL);
            vHead.addView(Ui.iconTile(this, R.drawable.ic_mic, Ui.GREEN_LIGHT, Ui.GREEN, 36, 11));
            TextView vTitle = Ui.titleText(this, "AI 语音表现分析", 16, Ui.TEXT);
            vTitle.setPadding(Ui.dp(this, 10), 0, 0, 0);
            vHead.addView(vTitle, new LinearLayout.LayoutParams(0, -2, 1));
            vHead.addView(Ui.tag(this, "已听录音", Ui.GREEN_LIGHT, Ui.GREEN));
            voice.addView(vHead);
            TextView vt = Ui.text(this, e.voiceAnalysis.trim(), 14.5f, Ui.TEXT_SOFT, false);
            vt.setLineSpacing(Ui.dp(this, 6), 1f);
            vt.setPadding(0, Ui.dp(this, 11), 0, 0);
            voice.addView(vt);
            TextView vNote = Ui.text(this, "依据本次作答录音分析语气、语速、停顿、流利度与自然度，不评价外貌仪态；结果仅供参考。", 11, Ui.MUTED, false);
            vNote.setLineSpacing(Ui.dp(this, 3), 1f);
            vNote.setPadding(0, Ui.dp(this, 9), 0, 0);
            voice.addView(vNote);
            addBottom(p, voice, 12);
        }

        // 维度明细
        LinearLayout dims = Ui.card(this);
        dims.addView(Ui.titleText(this, "维度明细", 16, Ui.TEXT));
        TextView dimSub = Ui.text(this, e.voiceAnalyzed ? "不评仪态、眼神、表情；语音表达由 AI 结合本次作答录音分析" : "不评仪态、眼神、表情；语音表达仅基于作答文字线索", 11, Ui.MUTED, false);
        dimSub.setPadding(0, Ui.dp(this, 4), 0, 0);
        dims.addView(dimSub);
        addDimGroup(dims, "内容与逻辑", "content", attempt.contentScore, 60, e);
        addDimGroup(dims, "语音表达", "speech", attempt.speechScore, 40, e);
        addBottom(p, dims, 12);

        // 参考要点覆盖
        LinearLayout points = Ui.card(this);
        points.addView(Ui.titleText(this, "参考要点覆盖", 16, Ui.TEXT));
        if (!e.hitPoints.isEmpty()) {
            TextView hitTitle = Ui.text(this, "已踩中 " + e.hitPoints.size() + " 个要点", 12.5f, Ui.GREEN, true);
            hitTitle.setPadding(0, Ui.dp(this, 11), 0, Ui.dp(this, 4));
            points.addView(hitTitle);
            for (String s : e.hitPoints) points.addView(bullet("✓ " + s, Ui.GREEN));
        }
        if (!e.missedPoints.isEmpty()) {
            TextView missTitle = Ui.text(this, "遗漏 " + e.missedPoints.size() + " 个要点", 12.5f, Ui.ORANGE, true);
            missTitle.setPadding(0, Ui.dp(this, 11), 0, Ui.dp(this, 4));
            points.addView(missTitle);
            for (String s : e.missedPoints) points.addView(bullet("· " + s, Ui.ORANGE));
        }
        if (e.hitPoints.isEmpty() && e.missedPoints.isEmpty()) {
            TextView none = Ui.text(this, "暂无要点对照，请参考下方示范作答。", 14, Ui.MUTED, false);
            none.setPadding(0, Ui.dp(this, 8), 0, 0);
            points.addView(none);
        }
        addBottom(p, points, 12);

        // 失分定位
        if (!e.deductions.isEmpty()) {
            LinearLayout ded = Ui.card(this);
            ded.addView(Ui.titleText(this, "失分定位", 16, Ui.TEXT));
            for (Models.Deduction d : e.deductions) {
                LinearLayout item = new LinearLayout(this);
                item.setOrientation(LinearLayout.VERTICAL);
                item.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 11));
                item.setBackground(Ui.rounded(Color.parseColor("#FFF7F6"), 12, this));
                item.addView(Ui.text(this, "【" + d.dimension + "】" + d.issue, 13.5f, Ui.RED, true));
                TextView ev = Ui.text(this, "证据：" + d.evidence + "\n影响：" + d.impact, 12.5f, Ui.MUTED, false);
                ev.setLineSpacing(Ui.dp(this, 4), 1f);
                ev.setPadding(0, Ui.dp(this, 4), 0, 0);
                item.addView(ev);
                ded.addView(item, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 9), 0, 0));
            }
            addBottom(p, ded, 12);
        }

        // 改进建议
        if (!e.suggestions.isEmpty()) {
            LinearLayout sug = Ui.card(this);
            sug.addView(Ui.titleText(this, "改进建议", 16, Ui.TEXT));
            int n = 1;
            for (String s : e.suggestions) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.TOP);
                row.setPadding(0, Ui.dp(this, 9), 0, 0);
                TextView num = Ui.text(this, String.valueOf(n), 12, Color.WHITE, true);
                num.setGravity(Gravity.CENTER);
                num.setBackground(Ui.rounded(Ui.BLUE, 999, this));
                row.addView(num, Ui.lpMargins(Ui.dp(this, 20), Ui.dp(this, 20), 0, Ui.dp(this, 2), Ui.dp(this, 8), 0));
                TextView line = Ui.text(this, s, 14, Ui.TEXT_SOFT, false);
                line.setLineSpacing(Ui.dp(this, 4), 1f);
                row.addView(line, new LinearLayout.LayoutParams(0, -2, 1));
                sug.addView(row);
                n++;
            }
            addBottom(p, sug, 12);
        }

        // 示范作答
        LinearLayout model = Ui.card(this);
        LinearLayout modelHead = new LinearLayout(this);
        modelHead.setOrientation(LinearLayout.HORIZONTAL);
        modelHead.setGravity(Gravity.CENTER_VERTICAL);
        modelHead.addView(Ui.titleText(this, "本题示范作答", 16, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1));
        modelHead.addView(Ui.tag(this, "可复制学习", Ui.BLUE_SOFT, Ui.BLUE));
        model.addView(modelHead);
        LinearLayout modelBox = Ui.softCard(this);
        modelBox.setPadding(Ui.dp(this, 13), Ui.dp(this, 11), Ui.dp(this, 13), Ui.dp(this, 12));
        TextView ma = Ui.text(this, e.modelAnswer, 14, Ui.TEXT_SOFT, false);
        ma.setLineSpacing(Ui.dp(this, 6), 1f);
        ma.setTextIsSelectable(true);
        modelBox.addView(ma);
        model.addView(modelBox, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 10), 0, 0));
        addBottom(p, model, 12);

        // 我的作答转写
        LinearLayout my = Ui.card(this);
        my.addView(Ui.titleText(this, "我的作答转写", 16, Ui.TEXT));
        TextView trans = Ui.text(this, attempt.transcript == null || attempt.transcript.trim().isEmpty() ? "（无文字转写）" : attempt.transcript, 13.5f, Ui.MUTED, false);
        trans.setLineSpacing(Ui.dp(this, 5), 1f);
        trans.setPadding(0, Ui.dp(this, 8), 0, 0);
        trans.setTextIsSelectable(true);
        my.addView(trans);
        addBottom(p, my, 12);

        // 操作按钮
        boolean hasNext = false;
        String nextId = null;
        if ("mock".equals(attempt.mode)) {
            try {
                JSONArray arr = new JSONArray(queueJson);
                if (index + 1 < arr.length()) {
                    String candidate = arr.optString(index + 1, "");
                    if (!candidate.isEmpty() && store.question(candidate) != null) {
                        hasNext = true;
                        nextId = candidate;
                    }
                }
            } catch (Exception ignored) {}
        }
        if (hasNext) {
            final String nid = nextId;
            TextView next = Ui.button(this, "下一题（" + (index + 2) + "/" + queueSize() + "）", true);
            next.setOnClickListener(v -> {
                Intent i = new Intent(this, AnswerActivity.class).putExtra("qid", nid).putExtra("mode", "mock").putExtra("queue", queueJson).putExtra("index", index + 1);
                if (!sessionId.isEmpty()) i.putExtra("session_id", sessionId);
                if (LaunchGuard.openAnswer(this, i)) finish();
            });
            addBottom(p, next, 8);
        }
        if (question != null) {
            TextView detail = Ui.button(this, "查看本题完整解析", false);
            detail.setOnClickListener(v -> startActivity(new Intent(this, QuestionDetailActivity.class).putExtra("qid", question.id)));
            addBottom(p, detail, 8);
            TextView again = Ui.button(this, "再练一次这道题", false);
            again.setOnClickListener(v -> {
                if (LaunchGuard.openAnswer(this, new Intent(this, AnswerActivity.class).putExtra("qid", attempt.questionId).putExtra("mode", "single"))) finish();
            });
            addBottom(p, again, 8);
        } else {
            TextView missing = Ui.text(this, "这道题已不在当前题库中，无法重新练习或查看解析。", 12, Ui.MUTED, false);
            missing.setGravity(Gravity.CENTER);
            missing.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 10));
            p.addView(missing, new LinearLayout.LayoutParams(-1, -2));
        }
        TextView back = Ui.button(this, hasNext ? "暂不继续，返回" : "返回", false);
        back.setOnClickListener(v -> finish());
        addBottom(p, back, 8);

        sv.addView(p);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private int queueSize() {
        try { return new JSONArray(queueJson).length(); } catch (Exception e) { return 1; }
    }

    private void addSubScore(LinearLayout parent, String label, int score, int max, boolean left) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER);
        col.setBackground(Ui.rounded(Color.parseColor("#F3F6FB"), 14, this));
        col.setPadding(Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10));
        TextView v = Ui.text(this, score + " / " + max, 19, Ui.BLUE_DARK, true);
        v.setGravity(Gravity.CENTER);
        col.addView(v);
        TextView l = Ui.text(this, label, 11, Ui.MUTED, false);
        l.setGravity(Gravity.CENTER);
        l.setPadding(0, Ui.dp(this, 2), 0, 0);
        col.addView(l);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        if (!left) lp.leftMargin = Ui.dp(this, 8);
        parent.addView(col, lp);
    }

    private void addDimGroup(LinearLayout parent, String title, String groupKey, int score, int max, Models.Evaluation e) {
        LinearLayout box = Ui.softCard(this);
        box.setPadding(Ui.dp(this, 12), Ui.dp(this, 11), Ui.dp(this, 12), Ui.dp(this, 11));
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.text(this, title, 13, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(Ui.text(this, score + " / " + max, 13, Ui.BLUE, true));
        box.addView(head);
        // 组进度条
        LinearLayout track = new LinearLayout(this);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 2));
        View fill = new View(this);
        Ui.bg(fill, Ui.BLUE, 4);
        track.addView(fill, new LinearLayout.LayoutParams(0, Ui.dp(this, 6), Math.max(1, score)));
        View rest = new View(this);
        Ui.bg(rest, Color.parseColor("#DCE4EF"), 4);
        track.addView(rest, new LinearLayout.LayoutParams(0, Ui.dp(this, 6), Math.max(1, max - score)));
        box.addView(track);
        for (Models.Dimension d : e.dimensions) {
            if (groupKey.equals(d.group)) box.addView(dimensionRow(d));
        }
        parent.addView(box, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 10), 0, 0));
    }

    private View dimensionRow(Models.Dimension d) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(0, Ui.dp(this, 10), 0, 0);
        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.addView(Ui.text(this, d.name, 13.5f, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        TextView sc = Ui.text(this, d.score + " / " + d.maxScore, 13.5f, Color.parseColor(Ui.scoreColor(d.maxScore == 0 ? 0 : d.score * 100 / d.maxScore)), true);
        top.addView(sc);
        box.addView(top);

        LinearLayout track = new LinearLayout(this);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setPadding(0, Ui.dp(this, 5), 0, Ui.dp(this, 2));
        View fill = new View(this);
        Ui.bg(fill, Color.parseColor(Ui.scoreColor(d.maxScore == 0 ? 0 : d.score * 100 / d.maxScore)), 4);
        track.addView(fill, new LinearLayout.LayoutParams(0, Ui.dp(this, 6), Math.max(0, d.score) + 0.001f));
        View rest = new View(this);
        Ui.bg(rest, Color.parseColor("#E7EBF2"), 4);
        track.addView(rest, new LinearLayout.LayoutParams(0, Ui.dp(this, 6), Math.max(0, d.maxScore - d.score) + 0.001f));
        box.addView(track);

        TextView c = Ui.text(this, d.comment, 11.5f, Ui.MUTED, false);
        c.setLineSpacing(Ui.dp(this, 3), 1f);
        c.setPadding(0, Ui.dp(this, 3), 0, 0);
        box.addView(c);
        return box;
    }

    private View bullet(String text, int color) {
        TextView t = Ui.text(this, text, 13.5f, color, false);
        t.setPadding(0, Ui.dp(this, 5), 0, 0);
        return t;
    }

    private void addBottom(LinearLayout p, View v, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottom);
        p.addView(v, lp);
    }
}
