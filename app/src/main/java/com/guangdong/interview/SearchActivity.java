package com.guangdong.interview;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SearchActivity extends Activity {
    private DataStore store;
    private ScrollView scrollView;
    private EditText input;
    private LinearLayout resultsHost;
    private String query = "";
    private String[] tokens = new String[0];
    private List<Models.Question> allResults = new ArrayList<>();
    private int limit = 20;
    private boolean unitMode = false;
    private FlowLayout modeRow;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        store = DataStore.get(this);
        store.load();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "真题搜索", true, this::finish));

        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        scrollView = sv;
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);

        p.addView(Ui.titleText(this, "真题搜索", 24, Ui.TEXT));
        TextView sub = Ui.text(this, "覆盖全部 " + store.questionCount() + " 道真题 · 支持题干关键词，也可按面试单位检索", 12, Ui.MUTED, false);
        sub.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 10));
        p.addView(sub);

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        input = Ui.input(this, "输入题干一句话、关键词或面试单位", 1);
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setTextSize(15);
        searchRow.addView(input, new LinearLayout.LayoutParams(0, -2, 1));
        TextView searchBtn = Ui.button(this, "搜索", true);
        searchBtn.setTextSize(14);
        searchBtn.setOnClickListener(v -> doSearch());
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-2, -2);
        slp.leftMargin = Ui.dp(this, 8);
        searchRow.addView(searchBtn, slp);
        p.addView(searchRow, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 8)));

        LinearLayout modeLine = new LinearLayout(this);
        modeLine.setOrientation(LinearLayout.HORIZONTAL);
        modeLine.setGravity(Gravity.CENTER_VERTICAL);
        TextView modeLabel = Ui.text(this, "搜索范围", 11, Ui.MUTED, false);
        modeLine.addView(modeLabel);
        modeRow = Ui.flow(this);
        modeRow.setGaps(6, 4);
        LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, -2, 1);
        mlp.leftMargin = Ui.dp(this, 8);
        modeLine.addView(modeRow, mlp);
        p.addView(modeLine, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 4)));
        renderModeRow();

        input.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                doSearch();
                return true;
            }
            return false;
        });

        resultsHost = new LinearLayout(this);
        resultsHost.setOrientation(LinearLayout.VERTICAL);
        p.addView(resultsHost);

        sv.addView(p);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        renderEmpty();
    }

    private void renderModeRow() {
        if (modeRow == null) return;
        modeRow.removeAllViews();
        TextView all = Ui.chip(this, "综合搜索", !unitMode);
        all.setOnClickListener(v -> setUnitMode(false));
        modeRow.addFlow(all, 0, 0);
        TextView unit = Ui.chip(this, "面试单位", unitMode);
        unit.setOnClickListener(v -> setUnitMode(true));
        modeRow.addFlow(unit, 0, 0);
    }

    private void setUnitMode(boolean unit) {
        if (unitMode == unit) return;
        unitMode = unit;
        renderModeRow();
        input.setHint(unit
                ? "输入面试单位/系统，如 人社厅、卫健委、林业局、乡镇"
                : "输入题干一句话、关键词或面试单位");
        if (!input.getText().toString().trim().isEmpty()) doSearch();
        else renderEmpty();
    }

    private void doSearch() {
        String raw = input.getText().toString().trim();
        if (raw.length() > 80) raw = raw.substring(0, 80);
        if (raw.isEmpty()) {
            query = "";
            Toast.makeText(this, unitMode ? "请输入面试单位名称或关键词" : "请输入关键词或题目中的一句话", Toast.LENGTH_SHORT).show();
            renderEmpty();
            return;
        }
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
        query = raw;
        limit = 20;
        tokens = tokenize(raw);
        allResults = unitMode ? store.searchByUnit(raw, 0) : store.searchRanked(raw, 0);
        renderResults();
        if (scrollView != null) scrollView.post(() -> scrollView.scrollTo(0, 0));
    }

    private String[] tokenize(String raw) {
        String n = raw.toLowerCase(Locale.ROOT);
        String[] parts = n.split("[\\s，。！？；：、,.!?;:（）()【】\\[\\]“”\"'<>《》]+");
        List<String> out = new ArrayList<>();
        for (String t : parts) if (!t.trim().isEmpty()) out.add(t.trim());
        if (out.isEmpty()) out.add(n);
        return out.toArray(new String[0]);
    }

    private void renderEmpty() {
        resultsHost.removeAllViews();
        LinearLayout card = Ui.card(this);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(Ui.dp(this, 18), Ui.dp(this, 28), Ui.dp(this, 18), Ui.dp(this, 26));
        card.addView(Ui.iconTile(this, R.drawable.ic_search, Ui.BLUE_SOFT, Ui.BLUE, 52, 999));
        TextView title = Ui.titleText(this, unitMode ? "按面试单位搜索真题" : "输入关键词搜索真题", 18, Ui.TEXT);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, Ui.dp(this, 12), 0, 0);
        card.addView(title);
        TextView d = Ui.text(this, unitMode
                ? "输入招录单位、主管部门、招考系统或考区，如 人社厅、卫健委、林业局、乡镇、公安；只匹配题目来源中的单位信息。"
                : "支持按题干或材料中的一句话、几个关键词检索全部真题，并按相关度排序；也可切换上方“面试单位”搜索来源单位。", 13, Ui.MUTED, false);
        d.setGravity(Gravity.CENTER);
        d.setPadding(Ui.dp(this, 6), Ui.dp(this, 7), Ui.dp(this, 6), Ui.dp(this, 14));
        card.addView(d);
        FlowLayout row = Ui.flow(this);
        row.setGaps(8, 8);
        row.setGravity(Gravity.CENTER);
        String[] suggestions = unitMode
                ? new String[]{"人社厅", "卫健委", "林业局", "退役军人", "乡镇", "公安"}
                : new String[]{"群众路线", "乡村振兴", "应急处理", "基层治理"};
        for (String s : suggestions) {
            TextView chip = Ui.chip(this, s, false);
            chip.setOnClickListener(v -> {
                input.setText(s);
                input.setSelection(s.length());
                doSearch();
            });
            row.addFlow(chip, 0, 0);
        }
        card.addView(row, new LinearLayout.LayoutParams(-1, -2));
        resultsHost.addView(card, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 4), 0, 0));
    }

    private void renderResults() {
        resultsHost.removeAllViews();
        if (query.isEmpty()) { renderEmpty(); return; }
        if (allResults.isEmpty()) {
            LinearLayout card = Ui.card(this);
            card.setGravity(Gravity.CENTER_HORIZONTAL);
            card.setPadding(Ui.dp(this, 18), Ui.dp(this, 28), Ui.dp(this, 18), Ui.dp(this, 24));
            card.addView(Ui.iconTile(this, R.drawable.ic_search, Ui.SECONDARY, Ui.MUTED, 52, 999));
            TextView title = Ui.titleText(this, "未找到相关真题", 18, Ui.TEXT);
            title.setGravity(Gravity.CENTER);
            title.setPadding(0, Ui.dp(this, 12), 0, 0);
            card.addView(title);
            TextView d = Ui.text(this, unitMode
                    ? "题目来源里暂时没有找到包含“" + query + "”的面试单位。可以只输入单位简称（如 人社厅、卫健委、林业局、乡镇），或切换到“综合搜索”按题干查找。"
                    : "没有找到包含“" + query + "”的题目，试试减少关键词、换一种表述，或去题库按地区、题型筛选。", 13, Ui.MUTED, false);
            d.setGravity(Gravity.CENTER);
            d.setPadding(Ui.dp(this, 8), Ui.dp(this, 7), Ui.dp(this, 8), Ui.dp(this, 14));
            card.addView(d);
            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            TextView clear = Ui.button(this, "清空搜索", false);
            clear.setOnClickListener(v -> { input.setText(""); query = ""; allResults.clear(); renderEmpty(); if (scrollView != null) scrollView.scrollTo(0, 0); });
            btns.addView(clear, new LinearLayout.LayoutParams(0, -2, 1));
            TextView go = Ui.button(this, "去题库筛选", true);
            go.setOnClickListener(v -> {
                Intent i = new Intent(this, MainActivity.class).putExtra("switch_tab", 1)
                        .putExtra("bankProvince", "all").putExtra("bankCategory", "").putExtra("bankYear", "").putExtra("bankQuery", "").putExtra("bankExam", "")
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(i);
                finish();
            });
            LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(0, -2, 1);
            glp.leftMargin = Ui.dp(this, 8);
            btns.addView(go, glp);
            card.addView(btns, new LinearLayout.LayoutParams(-1, -2));
            resultsHost.addView(card);
            return;
        }

        LinearLayout metaRow = new LinearLayout(this);
        metaRow.setOrientation(LinearLayout.HORIZONTAL);
        metaRow.setGravity(Gravity.CENTER_VERTICAL);
        metaRow.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), Ui.dp(this, 10));
        TextView count = Ui.text(this, unitMode
                ? "找到 " + allResults.size() + " 道面试单位包含“" + query + "”的真题"
                : "找到 " + allResults.size() + " 道与“" + query + "”相关的真题", 12, Ui.MUTED, false);
        count.setMaxLines(2);
        metaRow.addView(count, new LinearLayout.LayoutParams(0, -2, 1));
        metaRow.addView(Ui.text(this, "按相关度排序", 10.5f, Ui.MUTED, false));
        resultsHost.addView(metaRow);

        int show = Math.min(limit, allResults.size());
        for (int i = 0; i < show; i++) {
            LinearLayout card = searchCard(allResults.get(i));
            resultsHost.addView(card, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 10), 0, 0));
        }
        if (show < allResults.size()) {
            int remaining = allResults.size() - show;
            TextView more = Ui.button(this, "加载更多（还有 " + remaining + " 题）", false);
            more.setOnClickListener(v -> { limit += 20; renderResults(); });
            resultsHost.addView(more, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 10), 0, 0));
        } else {
            TextView end = Ui.text(this, "已全部加载，共 " + allResults.size() + " 道题", 11, Ui.MUTED, false);
            end.setGravity(Gravity.CENTER);
            end.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 6));
            resultsHost.addView(end);
        }
    }

    private LinearLayout searchCard(final Models.Question q) {
        LinearLayout c = Ui.card(this);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 12));

        FlowLayout meta = Ui.flow(this);
        meta.setGaps(6, 5);
        meta.addFlow(Ui.tag(this, q.category, Ui.BLUE_SOFT, Ui.BLUE), 0, 0);
        addTag(meta, q.examType, Ui.SECONDARY, Ui.TEXT_SOFT);
        addTag(meta, q.province, Ui.SEAL_SOFT, Ui.SEAL);
        if (q.year > 0) addTag(meta, q.year + "年", Ui.SECONDARY, Ui.MUTED);
        c.addView(meta, new LinearLayout.LayoutParams(-1, -2));

        TextView title = Ui.text(this, "", 15, Ui.TEXT, true);
        title.setText(highlight(q.title));
        title.setMaxLines(3);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setLineSpacing(Ui.dp(this, 5), 1f);
        title.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 5));
        c.addView(title);

        if (!unitMode) {
            TextView snippet = Ui.text(this, snippetFor(q), 12, Ui.MUTED, false);
            snippet.setText(highlight(snippetFor(q)));
            snippet.setMaxLines(2);
            snippet.setEllipsize(TextUtils.TruncateAt.END);
            snippet.setLineSpacing(Ui.dp(this, 4), 1f);
            snippet.setPadding(0, 0, 0, Ui.dp(this, 8));
            c.addView(snippet);
        }

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        TextView metaText = Ui.text(this, "", 11, Ui.MUTED, false);
        String sourceLine = (q.duration.isEmpty() ? "" : "参考 " + q.duration + " · ") + "来源：" + q.source;
        metaText.setText(highlight(sourceLine));
        metaText.setMaxLines(unitMode ? 3 : 2);
        metaText.setEllipsize(TextUtils.TruncateAt.END);
        footer.addView(metaText, new LinearLayout.LayoutParams(0, -2, 1));
        TextView practice = Ui.smallButton(this, "去练习", true);
        practice.setOnClickListener(v -> LaunchGuard.openAnswer(this, new Intent(this, AnswerActivity.class).putExtra("qid", q.id).putExtra("mode", "single")));
        footer.addView(practice);
        c.addView(footer);
        c.setOnClickListener(v -> startActivity(new Intent(this, QuestionDetailActivity.class).putExtra("qid", q.id)));
        return c;
    }

    private void addTag(FlowLayout parent, String text, int bg, int color) {
        if (text == null || text.trim().isEmpty()) return;
        parent.addFlow(Ui.tag(this, text, bg, color), 0, 0);
    }

    private String snippetFor(Models.Question q) {
        String title = q.title == null ? "" : q.title;
        String[] sources = {q.material == null ? "" : q.material,
                q.answer == null ? "" : q.answer.analysis,
                q.answer == null ? "" : q.answer.approach,
                q.answer == null ? "" : q.answer.answer};
        for (String src : sources) {
            if (src == null || src.trim().isEmpty()) continue;
            String low = src.toLowerCase(Locale.ROOT);
            int idx = -1;
            for (String t : tokens) {
                int p = low.indexOf(t.toLowerCase(Locale.ROOT));
                if (p >= 0 && (idx < 0 || p < idx)) idx = p;
            }
            if (idx >= 0) {
                int start = Math.max(0, idx - 26);
                int end = Math.min(src.length(), idx + 64);
                return (start > 0 ? "…" : "") + src.substring(start, end).replaceAll("\\s+", " ").trim() + (end < src.length() ? "…" : "");
            }
        }
        if (!title.isEmpty()) return title;
        return q.source == null ? "" : q.source;
    }

    private CharSequence highlight(String text) {
        if (text == null || query.isEmpty()) return text == null ? "" : text;
        SpannableString sp = new SpannableString(text);
        String low = text.toLowerCase(Locale.ROOT);
        List<String> needles = new ArrayList<>();
        needles.add(query.toLowerCase(Locale.ROOT));
        for (String t : tokens) if (t.length() > 0) needles.add(t.toLowerCase(Locale.ROOT));
        for (String needle : needles) {
            if (needle.isEmpty()) continue;
            int from = 0;
            while (true) {
                int idx = low.indexOf(needle, from);
                if (idx < 0) break;
                int end = Math.min(text.length(), idx + needle.length());
                sp.setSpan(new ForegroundColorSpan(Ui.BLUE), idx, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sp.setSpan(new StyleSpan(Typeface.BOLD), idx, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                sp.setSpan(new BackgroundColorSpan(Color.parseColor("#E2ECFF")), idx, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                from = end;
                if (from >= low.length()) break;
            }
        }
        return sp;
    }
}