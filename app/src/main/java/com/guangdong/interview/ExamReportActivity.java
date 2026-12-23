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

import java.util.ArrayList;
import java.util.List;

/** 全真模拟交卷页：集中展示平均分与各题入口，解析统一到交卷后查看。 */
public class ExamReportActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        DataStore store = DataStore.get(this);
        List<Models.Attempt> list = new ArrayList<>();
        String records = getIntent().getStringExtra("records");
        if (records != null && !records.isEmpty()) {
            try {
                JSONArray arr = new JSONArray(records);
                for (int i = 0; i < arr.length(); i++) {
                    Models.Attempt a = store.attempt(arr.optLong(i, -1));
                    if (a != null) list.add(a);
                }
            } catch (Exception ignored) {}
        }
        if (list.isEmpty()) {
            String sid = getIntent().getStringExtra("session_id");
            if (sid != null && !sid.isEmpty()) list = store.attemptsBySession(sid);
        }

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "全真模拟交卷", true, this::finish));

        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);

        int sum = 0, n = list.size(), best = 0, low = 100;
        for (Models.Attempt a : list) { sum += a.totalScore; best = Math.max(best, a.totalScore); low = Math.min(low, a.totalScore); }
        int avg = n == 0 ? 0 : Math.round(sum / (float) n);

        LinearLayout hero = Ui.card(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18));
        hero.addView(Ui.tag(this, "已交卷 · 共 " + n + " 题", Ui.BLUE_SOFT, Ui.BLUE));
        LinearLayout circle = new LinearLayout(this);
        circle.setOrientation(LinearLayout.VERTICAL);
        circle.setGravity(Gravity.CENTER);
        circle.setBackground(Ui.bordered(Color.WHITE, Color.parseColor(Ui.scoreColor(avg)), 999, 5, this));
        circle.setElevation(Ui.dp(this, 2));
        TextView score = Ui.titleText(this, String.valueOf(avg), 46, Color.parseColor(Ui.scoreColor(avg)));
        score.setGravity(Gravity.CENTER);
        circle.addView(score);
        TextView fen = Ui.text(this, "平均分", 11, Ui.MUTED, false);
        fen.setGravity(Gravity.CENTER);
        circle.addView(fen);
        hero.addView(circle, Ui.lpMargins(Ui.dp(this, 116), Ui.dp(this, 116), 0, Ui.dp(this, 14), 0, Ui.dp(this, 10)));
        hero.addView(Ui.text(this, Ui.scoreGrade(avg) + " · 满分 100 分/题", 13, Color.parseColor(Ui.scoreColor(avg)), true));
        TextView meta = Ui.text(this, "最高 " + (n == 0 ? "—" : best + " 分") + " · 最低 " + (n == 0 ? "—" : low + " 分") + " · 成绩已保存到练习记录", 11, Ui.MUTED, false);
        meta.setPadding(0, Ui.dp(this, 8), 0, 0);
        hero.addView(meta);
        addBottom(p, hero, 12);

        LinearLayout note = Ui.softCard(this);
        note.setOrientation(LinearLayout.HORIZONTAL);
        note.setGravity(Gravity.CENTER_VERTICAL);
        note.setPadding(Ui.dp(this, 13), Ui.dp(this, 11), Ui.dp(this, 13), Ui.dp(this, 11));
        note.addView(Ui.icon(this, R.drawable.ic_info, 18, Ui.BLUE));
        TextView nt = Ui.text(this, "考场模式已全程不显示得分和解析。现在可以逐题查看评分报告、示范作答和失分定位。", 12, Ui.TEXT_SOFT, false);
        nt.setLineSpacing(Ui.dp(this, 4), 1f);
        nt.setPadding(Ui.dp(this, 8), 0, 0, 0);
        note.addView(nt, new LinearLayout.LayoutParams(0, -2, 1));
        addBottom(p, note, 12);

        for (int i = 0; i < list.size(); i++) {
            final Models.Attempt a = list.get(i);
            LinearLayout c = Ui.card(this);
            c.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 12));
            FlowLayout badges = Ui.flow(this);
            badges.setGaps(6, 5);
            badges.addFlow(Ui.tag(this, "第 " + (i + 1) + " 题", Ui.BLUE_SOFT, Ui.BLUE), 0, 0);
            if (a.category != null && !a.category.isEmpty()) badges.addFlow(Ui.tag(this, a.category, Ui.SECONDARY, Ui.TEXT_SOFT), 0, 0);
            badges.addFlow(Ui.tag(this, "ai".equals(a.evaluation.source) ? "AI 评分" : "本地评分", Ui.SECONDARY, Ui.MUTED), 0, 0);
            c.addView(badges, new LinearLayout.LayoutParams(-1, -2));
            TextView title = Ui.titleText(this, a.title, 15, Ui.TEXT);
            title.setMaxLines(3);
            title.setEllipsize(android.text.TextUtils.TruncateAt.END);
            title.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 6));
            c.addView(title);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            TextView scoreTv = Ui.titleText(this, a.totalScore + " 分", 20, Color.parseColor(Ui.scoreColor(a.totalScore)));
            row.addView(scoreTv);
            TextView sub = Ui.text(this, "  内容 " + a.contentScore + "/60 · 表达 " + a.speechScore + "/40 · " + Ui.formatDurationShort(a.answerSec + a.thinkingSec), 11, Ui.MUTED, false);
            row.addView(sub, new LinearLayout.LayoutParams(0, -2, 1));
            TextView open = Ui.smallButton(this, "看解析", true);
            open.setOnClickListener(v -> startActivity(new Intent(this, ReportActivity.class).putExtra("record_id", a.id)));
            row.addView(open);
            c.addView(row, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 4), 0, 0));
            c.setOnClickListener(v -> startActivity(new Intent(this, ReportActivity.class).putExtra("record_id", a.id)));
            addBottom(p, c, 10);
        }

        if (n == 0) {
            LinearLayout empty = Ui.card(this);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.addView(Ui.titleText(this, "没有找到本次模拟记录", 16, Ui.TEXT));
            TextView sub = Ui.text(this, "可能中途退出了，可以到“记录”里查看已提交的题目。", 12, Ui.MUTED, false);
            sub.setPadding(0, Ui.dp(this, 6), 0, 0);
            empty.addView(sub);
            addBottom(p, empty, 12);
        }

        TextView again = Ui.button(this, "再练一套全真模拟", true);
        again.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class).putExtra("switch_tab", 2)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i); finish();
        });
        addBottom(p, again, 9);

        TextView home = Ui.button(this, "返回首页", false);
        home.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class).putExtra("switch_tab", 0)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i); finish();
        });
        addBottom(p, home, 8);

        sv.addView(p);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private void addBottom(LinearLayout p, View v, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottom);
        p.addView(v, lp);
    }
}