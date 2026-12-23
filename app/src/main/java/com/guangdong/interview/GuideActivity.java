package com.guangdong.interview;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class GuideActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "备考指南", true, this::finish));

        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);

        // 考场时间
        LinearLayout time = Ui.card(this);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.iconTile(this, R.drawable.ic_clock, Ui.BLUE_SOFT, Ui.BLUE, 38, 11));
        LinearLayout ht = new LinearLayout(this);
        ht.setOrientation(LinearLayout.VERTICAL);
        ht.setPadding(Ui.dp(this, 10), 0, 0, 0);
        ht.addView(Ui.titleText(this, "考场时间", 17, Ui.TEXT), new LinearLayout.LayoutParams(-2, -2));
        ht.addView(Ui.text(this, "按真实面试节奏练习", 11, Ui.MUTED, false), new LinearLayout.LayoutParams(-2, -2));
        head.addView(ht, new LinearLayout.LayoutParams(-2, -2));
        time.addView(head);
        LinearLayout two = new LinearLayout(this);
        two.setOrientation(LinearLayout.HORIZONTAL);
        two.setPadding(0, Ui.dp(this, 12), 0, 0);
        addTimeBox(two, "整套模拟", "3 题 · 15 分钟", true);
        addTimeBox(two, "单题作答", "5 分钟", false);
        time.addView(two);
        TextView tip = Ui.text(this, "单题作答超过 5 分钟会提醒并在节奏维度扣分；整套模拟建议控制在 15 分钟内完成。", 12, Ui.MUTED, false);
        tip.setPadding(0, Ui.dp(this, 12), 0, 0);
        time.addView(tip);
        addBottom(p, time, 12);

        // 评分标准
        LinearLayout score = Ui.card(this);
        LinearLayout scoreHead = new LinearLayout(this);
        scoreHead.setGravity(Gravity.CENTER_VERTICAL);
        scoreHead.addView(Ui.titleText(this, "评分标准", 17, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1));
        scoreHead.addView(Ui.tag(this, "总分 100", Ui.BLUE_SOFT, Ui.BLUE));
        score.addView(scoreHead);
        addDimGroup(score, "内容与逻辑", 60, new String[][]{
                {"审题扣题", "12 分"}, {"要点完整", "15 分"}, {"逻辑结构", "15 分"}, {"对策落地", "12 分"}, {"价值导向", "6 分"}
        });
        addDimGroup(score, "语音表达", 40, new String[][]{
                {"流畅度", "15 分"}, {"节奏停顿", "10 分"}, {"自然度", "10 分"}, {"语气状态", "5 分"}
        });
        addBottom(p, score, 12);

        TextView note = Ui.text(this, "不评仪态、眼神、表情，也不做视频监控；AI 暂时不可用时自动使用本地规则评分，并在报告中标注。", 12, Ui.MUTED, false);
        note.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        note.setBackground(Ui.rounded(Color.parseColor("#F2F5FA"), 14, this));
        addBottom(p, note, 8);

        sv.addView(p);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private void addTimeBox(LinearLayout row, String label, String value, boolean left) {
        LinearLayout box = Ui.softCard(this);
        box.setPadding(Ui.dp(this, 12), Ui.dp(this, 11), Ui.dp(this, 12), Ui.dp(this, 11));
        box.addView(Ui.text(this, label, 11, Ui.MUTED, false));
        TextView v = Ui.text(this, value, 15, Ui.TEXT, true);
        v.setPadding(0, Ui.dp(this, 4), 0, 0);
        box.addView(v);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        if (!left) lp.leftMargin = Ui.dp(this, 8);
        row.addView(box, lp);
    }

    private void addDimGroup(LinearLayout parent, String title, int max, String[][] dims) {
        LinearLayout box = Ui.softCard(this);
        box.setPadding(Ui.dp(this, 13), Ui.dp(this, 12), Ui.dp(this, 13), Ui.dp(this, 12));
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.text(this, title, 14, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(Ui.text(this, max + " 分", 13, Ui.BLUE, true));
        box.addView(head);
        for (String[] d : dims) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Ui.dp(this, 7), 0, 0);
            row.addView(Ui.text(this, d[0], 12, Ui.MUTED, false), new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(Ui.text(this, d[1], 12, Ui.TEXT, true));
            box.addView(row);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 10);
        parent.addView(box, lp);
    }

    private void addBottom(LinearLayout p, View v, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottom);
        p.addView(v, lp);
    }
}