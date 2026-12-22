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
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class SearchActivity extends Activity {
    private DataStore store;
    private EditText input;
    private LinearLayout resultsHost;
    private String query = "";
    private String[] tokens = new String[0];
    private List<Models.Question> allResults = new ArrayList<>();
    private int limit = 20;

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
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);

        p.addView(Ui.titleText(this, "真题搜索", 24, Ui.TEXT));
        TextView sub = Ui.text(this, "覆盖全部 " + store.questionCount() + " 道真题 · 支持题干与材料关键词、句子检索", 12, Ui.MUTED, false);
        sub.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 12));
        p.addView(sub);

        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        input = Ui.input(this, "输入题干一句话或关键词", 1);
        input.setSingleLine(true);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        input.setTextSize(15);
        searchRow.addView(input, new LinearLayout.LayoutParams(0, Ui.dp(this, 46), 1));
        TextView searchBtn = Ui.button(this, "搜索", true);
        searchBtn.setTextSize(14);
        searchBtn.setPadding(Ui.dp(this, 16), Ui.dp(this, 11), Ui.dp(this, 16), Ui.dp(this, 11));
        searchBtn.setOnClickListener(v -> doSearch());
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(-2, Ui.dp(this, 44));
        slp.leftMargin = Ui.dp(this, 8);
        searchRow.addView(searchBtn, slp);
        p.addView(searchRow, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 10)));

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

    private void doSearch() {
        String raw = input.getText().toString().trim();
        if (raw.length() > 80) raw = raw.substring(0, 80);
        if (raw.isEmpty()) {
            query = "";
            Toast.makeText(this, "请输入关键词或题目中的一句话", Toast.LENGTH_SHORT).show();
            renderEmpty();
            return;
        }
        InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
        query = raw;
        limit = 20;
        tokens = tokenize(raw);
        allResults = store.searchRanked(raw, 0);
        renderResults();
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
        TextView title = Ui.titleText(this, "输入关键词搜索真题", 18, Ui.TEXT);
        title.setPadding(0, Ui.dp(this, 12), 0, 0);
        card.addView(title);
        TextView d = Ui.text(this, "支持按题干或材料中的一句话、几个关键词检索全部真题，并按相关度排序。", 13, Ui.MUTED, false);
        d.setGravity(Gravity.CENTER);
        d.setPadding(Ui.dp(this, 8), Ui.dp(this, 7), Ui.dp(this, 8), Ui.dp(this, 12));
        card.addView(d);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] suggestions = {"群众路线", "乡村振兴", "应急处理", "基层治理"};
        for (String s : suggestions) {
            TextView chip = Ui.chip(this, s, false);
            chip.setOnClickListener(v -> {
                input.setText(s);
                input.setSelection(s.length());
                doSearch();
            });
            row.addView(chip);
        }
        hs.addView(row);
        card.addView(hs, new LinearLayout.LayoutParams(-1, -2));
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
            title.setPadding(0, Ui.dp(this, 12), 0, 0);
            card.addView(title);
            TextView d = Ui.text(this, "没有找到包含“" + query + "”的题目，试试减少关键词、换一种表述，或去题库按地区、题型筛选。", 13, Ui.MUTED, false);
            d.setGravity(Gravity.CENTER);
            d.setPadding(Ui.dp(this, 8), Ui.dp(this, 7), Ui.dp(this, 8), Ui.dp(this, 14));
            card.addView(d);
            LinearLayout btns = new LinearLayout(this);
            btns.setOrientation(LinearLayout.HORIZONTAL);
            TextView clear = Ui.button(this, "清空搜索", false);
            clear.setOnClickListener(v -> { input.setText(""); query = ""; allResults.clear(); renderEmpty(); });
            btns.addView(clear, new LinearLayout.LayoutParams(0, -2, 1));
            TextView go = Ui.button(this, "去题库筛选", true);
            go.setOnClickListener(v -> {
                Intent i = new Intent(this, MainActivity.class).putExtra("switch_tab", 1)
                        .putExtra("bankProvince", "all").putExtra("bankCategory", "").putExtra("bankYear", "").putExtra("bankQuery", "")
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
        TextView count = Ui.text(this, "找到 " + allResults.size() + " 道与“" + query + "”相关的真题", 12, Ui.MUTED, false);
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

        LinearLayout meta = new LinearLayout(this);
        meta.setOrientation(LinearLayout.HORIZONTAL);
        meta.addView(Ui.tag(this, q.category, Ui.BLUE_SOFT, Ui.BLUE));
        addTag(meta, q.examType, Ui.SECONDARY, Ui.TEXT_SOFT);
        addTag(meta, q.province, Ui.SEAL_SOFT, Ui.SEAL);
        if (q.year > 0) addTag(meta, q.year + "年", Ui.SECONDARY, Ui.MUTED);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(meta);
        c.addView(hs, new LinearLayout.LayoutParams(-1, -2));

        TextView title = Ui.text(this, "", 15, Ui.TEXT, true);
        title.setText(highlight(q.title));
        title.setMaxLines(3);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setLineSpacing(Ui.dp(this, 5), 1f);
        title.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 5));
        c.addView(title);

        TextView snippet = Ui.text(this, snippetFor(q), 12, Ui.MUTED, false);
        snippet.setText(highlight(snippetFor(q)));
        snippet.setMaxLines(2);
        snippet.setEllipsize(TextUtils.TruncateAt.END);
        snippet.setLineSpacing(Ui.dp(this, 4), 1f);
        snippet.setPadding(0, 0, 0, Ui.dp(this, 8));
        c.addView(snippet);

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        TextView metaText = Ui.text(this, (q.duration.isEmpty() ? "" : "参考 " + q.duration + " · ") + q.source, 11, Ui.MUTED, false);
        metaText.setMaxLines(1);
        metaText.setEllipsize(TextUtils.TruncateAt.END);
        footer.addView(metaText, new LinearLayout.LayoutParams(0, -2, 1));
        TextView practice = Ui.smallButton(this, "去练习", true);
        practice.setOnClickListener(v -> startActivity(new Intent(this, AnswerActivity.class).putExtra("qid", q.id).putExtra("mode", "single")));
        footer.addView(practice);
        c.addView(footer);
        c.setOnClickListener(v -> startActivity(new Intent(this, QuestionDetailActivity.class).putExtra("qid", q.id)));
        return c;
    }

    private void addTag(LinearLayout parent, String text, int bg, int color) {
        if (text == null || text.trim().isEmpty()) return;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = Ui.dp(this, 6);
        parent.addView(Ui.tag(this, text, bg, color), lp);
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