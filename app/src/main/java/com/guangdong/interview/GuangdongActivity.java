package com.guangdong.interview;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GuangdongActivity extends Activity {
    private DataStore store;
    private String examType = "";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        store = DataStore.get(this);
        store.load();
        render();
    }

    private void render() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "广东真题", true, this::finish));

        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);

        int total = store.count("广东", examType, "", "", "");
        Map<String, Integer> yearCounts = new HashMap<>();
        List<Models.CountOption> yearOptions = store.yearOptions("广东", examType);
        for (Models.CountOption o : yearOptions) yearCounts.put(o.value, o.count);
        int latestYear = 0;
        for (int y = 2026; y >= 2013; y--) {
            if (yearCounts.containsKey(String.valueOf(y)) && yearCounts.get(String.valueOf(y)) > 0) { latestYear = y; break; }
        }

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 18));
        Ui.heroBg(hero, 24);
        TextView chip = Ui.text(this, "广东历年真题", 11, Color.WHITE, true);
        chip.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        chip.setBackground(Ui.rounded(Color.parseColor("#47FFFFFF"), 999, this));
        hero.addView(chip, new LinearLayout.LayoutParams(-2, -2));
        TextView title = Ui.titleText(this, "按年份刷广东真题", 27, Color.WHITE);
        title.setPadding(0, Ui.dp(this, 10), 0, 0);
        hero.addView(title);
        TextView desc = Ui.text(this, "2013—2026 · 当前筛选共 " + total + " 道", 12, Color.parseColor("#E7F0FF"), false);
        desc.setPadding(0, Ui.dp(this, 5), 0, 0);
        hero.addView(desc);
        final int finalLatest = latestYear;
        LinearLayout startBtn = new LinearLayout(this);
        startBtn.setOrientation(LinearLayout.HORIZONTAL);
        startBtn.setGravity(Gravity.CENTER);
        startBtn.setBackground(Ui.rounded(Color.WHITE, 999, this));
        startBtn.setPadding(Ui.dp(this, 16), Ui.dp(this, 13), Ui.dp(this, 16), Ui.dp(this, 13));
        startBtn.setElevation(Ui.dp(this, 2));
        startBtn.setMinimumHeight(Ui.dp(this, 48));
        startBtn.addView(Ui.text(this, latestYear > 0 ? "从 " + latestYear + " 年开始" : "查看广东题目", 15, Ui.BLUE_DARK, true), new LinearLayout.LayoutParams(-2, -2));
        startBtn.addView(Ui.icon(this, R.drawable.ic_chevron_right, 18, Ui.BLUE), Ui.lpMargins(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 2), 0, 0, 0));
        startBtn.setOnClickListener(v -> openBank(finalLatest > 0 ? String.valueOf(finalLatest) : ""));
        hero.addView(startBtn, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 16), 0, 0));
        LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, -2);
        hlp.bottomMargin = Ui.dp(this, 14);
        p.addView(hero, hlp);

        // 考试类型 tabs
        FlowLayout tabs = Ui.flow(this);
        tabs.setGaps(6, 6);
        String[] labels = {"全部真题", "公务员面试", "事业单位面试"};
        String[] values = {"", "公务员面试", "事业单位面试"};
        for (int i = 0; i < labels.length; i++) {
            final String val = values[i];
            boolean active = examType.equals(val);
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            col.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 6));
            col.setClickable(true);
            col.setFocusable(true);
            if (active) col.setBackground(Ui.rounded(Ui.BLUE_SOFT, 999, this));
            TextView tabText = Ui.text(this, labels[i], 13, active ? Ui.BLUE : Ui.MUTED, active);
            tabText.setSingleLine(true);
            col.addView(tabText, new LinearLayout.LayoutParams(-2, -2));
            View line = new View(this);
            line.setBackgroundColor(Ui.BLUE);
            line.setAlpha(active ? 1f : 0f);
            col.addView(line, Ui.lpMargins(Ui.dp(this, 22), Ui.dp(this, 2), 0, Ui.dp(this, 4), 0, 0));
            col.setOnClickListener(v -> { examType = val; render(); });
            tabs.addFlow(col, 0, 0);
        }
        p.addView(tabs, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 10)));

        LinearLayout secHead = new LinearLayout(this);
        secHead.setOrientation(LinearLayout.HORIZONTAL);
        secHead.setGravity(Gravity.CENTER_VERTICAL);
        secHead.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), Ui.dp(this, 8));
        secHead.addView(Ui.titleText(this, "年份真题", 18, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1));
        secHead.addView(Ui.text(this, "点击年份查看题目", 11, Ui.MUTED, false));
        p.addView(secHead);

        for (int y = 2026; y >= 2013; y -= 2) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            addYearCard(row, y, yearCounts.containsKey(String.valueOf(y)) ? yearCounts.get(String.valueOf(y)) : 0, true);
            addYearCard(row, y - 1, yearCounts.containsKey(String.valueOf(y - 1)) ? yearCounts.get(String.valueOf(y - 1)) : 0, false);
            p.addView(row, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 10)));
        }

        if (total == 0) {
            TextView none = Ui.text(this, "当前考试类型下暂无广东真题，切换到“全部真题”查看其他年份。", 12, Ui.MUTED, false);
            none.setGravity(Gravity.CENTER);
            none.setPadding(Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12), Ui.dp(this, 12));
            none.setBackground(Ui.rounded(Color.parseColor("#E9EEF6"), 14, this));
            p.addView(none, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 2), 0, Ui.dp(this, 12)));
        }

        TextView allBtn = Ui.button(this, "查看广东全部题目", false);
        allBtn.setOnClickListener(v -> openBank(""));
        addBottom(p, allBtn, 8);

        sv.addView(p);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private void addYearCard(LinearLayout row, int year, int count, boolean left) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(Ui.dp(this, 15), Ui.dp(this, 14), Ui.dp(this, 14), Ui.dp(this, 13));
        if (count > 0) {
            card.setBackground(Ui.bordered(Color.WHITE, Color.parseColor("#E4EAF3"), 16, 1, this));
            card.setElevation(Ui.dp(this, 1));
            card.setClickable(true);
            card.setOnClickListener(v -> openBank(String.valueOf(year)));
        } else {
            card.setBackground(Ui.rounded(Color.parseColor("#F5F7FB"), 16, this));
            card.setAlpha(0.66f);
        }
        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        TextView y = Ui.titleText(this, String.valueOf(year), 25, count > 0 ? Ui.TEXT : Ui.MUTED);
        top.addView(y, new LinearLayout.LayoutParams(0, -2, 1));
        top.addView(Ui.icon(this, R.drawable.ic_chevron_right, 16, Color.parseColor("#94A3B8")));
        card.addView(top);
        TextView c = Ui.text(this, count > 0 ? count + " 道真题" : "暂无题目", 12, count > 0 ? Ui.BLUE : Ui.MUTED, true);
        c.setPadding(0, Ui.dp(this, 10), 0, 0);
        card.addView(c);
        TextView sub = Ui.text(this, count > 0 ? year + " 年广东面试" : "当前考试类型未收录", 11, Ui.MUTED, false);
        sub.setPadding(0, Ui.dp(this, 3), 0, 0);
        card.addView(sub);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
        if (!left) lp.leftMargin = Ui.dp(this, 10);
        row.addView(card, lp);
    }

    private void addBottom(LinearLayout p, View v, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottom);
        p.addView(v, lp);
    }

    private void openBank(String year) {
        Intent i = new Intent(this, MainActivity.class)
                .putExtra("switch_tab", 1)
                .putExtra("bankProvince", "广东")
                .putExtra("bankYear", year)
                .putExtra("bankExam", examType)
                .putExtra("bankCategory", "")
                .putExtra("bankQuery", "")
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(i);
        finish();
    }
}