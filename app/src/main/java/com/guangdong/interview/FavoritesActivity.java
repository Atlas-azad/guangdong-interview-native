package com.guangdong.interview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.List;

public class FavoritesActivity extends Activity {
    private DataStore store;
    private ScrollView scrollView;
    private LinearLayout pageHost;
    private String filterGroup = "all";
    private String excerptGroup = "all";
    private boolean showExcerpts = false;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        store = DataStore.get(this);
        store.load();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "收藏与摘抄", true, this::finish));

        scrollView = new ScrollView(this);
        Ui.pageBg(scrollView);
        pageHost = Ui.page(this);
        pageHost.setBackgroundColor(Color.TRANSPARENT);
        scrollView.addView(pageHost);
        root.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    @Override protected void onResume() {
        super.onResume();
        render();
    }

    private void render() {
        final int keepY = scrollView == null ? 0 : scrollView.getScrollY();
        pageHost.removeAllViews();
        LinearLayout p = pageHost;

        addModeSwitch(p);
        if (showExcerpts) renderExcerptList(p);
        else renderFavoriteList(p);

        scrollView.post(() -> scrollView.scrollTo(0, keepY));
    }

    /** 顶部“收藏题目 / 我的摘抄”双标签切换。 */
    private void addModeSwitch(LinearLayout p) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setBackground(Ui.rounded(Ui.SECONDARY, 15, this));
        box.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));

        String[] labels = {"收藏题目 " + store.favoriteCount(), "我的摘抄 " + store.excerptCount()};
        boolean[] vals = {false, true};
        for (int i = 0; i < 2; i++) {
            final boolean val = vals[i];
            boolean active = showExcerpts == val;
            TextView tab = Ui.text(this, labels[i], 13, active ? Color.WHITE : Ui.TEXT_SOFT, true);
            tab.setGravity(Gravity.CENTER);
            tab.setMinHeight(Ui.dp(this, 42));
            tab.setPadding(Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10), Ui.dp(this, 10));
            if (active) {
                tab.setBackground(Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 12, this));
                tab.setElevation(Ui.dp(this, 1));
            } else {
                tab.setBackgroundColor(Color.TRANSPARENT);
            }
            tab.setClickable(true);
            tab.setFocusable(true);
            tab.setOnClickListener(v -> {
                if (showExcerpts != val) {
                    showExcerpts = val;
                    filterGroup = "all";
                    excerptGroup = "all";
                    render();
                }
            });
            box.addView(tab, new LinearLayout.LayoutParams(0, -2, 1));
        }
        p.addView(box, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));
    }

    // ==================== 收藏题目 ====================
    private void renderFavoriteList(LinearLayout p) {
        int total = store.favoriteCount();
        List<Models.Question> list = store.favorites(filterGroup);
        LinearLayout summary = Ui.softCard(this);
        summary.setOrientation(LinearLayout.HORIZONTAL);
        summary.setGravity(Gravity.CENTER_VERTICAL);
        summary.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        summary.addView(Ui.iconTile(this, R.drawable.ic_star, Ui.ORANGE_LIGHT, Ui.ORANGE, 38, 11));
        LinearLayout st = new LinearLayout(this);
        st.setOrientation(LinearLayout.VERTICAL);
        st.setPadding(Ui.dp(this, 11), 0, 0, 0);
        st.addView(Ui.titleText(this, "已收藏 " + total + " 道题", 15, Ui.TEXT));
        TextView ss = Ui.text(this, "可写个人笔记、分组，全部只保存在本机", 11, Ui.MUTED, false);
        ss.setPadding(0, Ui.dp(this, 2), 0, 0);
        st.addView(ss);
        summary.addView(st, new LinearLayout.LayoutParams(0, -2, 1));
        addCard(p, summary, 12);

        // 分组筛选
        String[] groups = {"all", "待背", "已掌握", "考前再看", "未分组"};
        String[] labels = {"全部", "待背", "已掌握", "考前再看", "未分组"};
        FlowLayout filterRow = Ui.flow(this);
        filterRow.setGaps(8, 6);
        for (int i = 0; i < groups.length; i++) {
            final String val = groups[i];
            boolean active = filterGroup.equals(val);
            TextView chip = Ui.text(this, labels[i], 12, active ? Color.WHITE : Ui.TEXT_SOFT, active);
            chip.setGravity(Gravity.CENTER);
            chip.setMinHeight(Ui.dp(this, 36));
            chip.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
            chip.setBackground(active ? Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 999, this) : Ui.rounded(Ui.SECONDARY, 999, this));
            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setOnClickListener(v -> { filterGroup = val; render(); });
            filterRow.addFlow(chip, 0, 0);
        }
        p.addView(filterRow, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

        if (list.isEmpty() && total == 0) {
            LinearLayout empty = Ui.card(this);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setPadding(Ui.dp(this, 18), Ui.dp(this, 30), Ui.dp(this, 18), Ui.dp(this, 28));
            empty.addView(Ui.iconTile(this, R.drawable.ic_star_border, Ui.BLUE_SOFT, Ui.BLUE, 56, 999));
            TextView et = Ui.titleText(this, "还没有收藏的题目", 17, Ui.TEXT);
            et.setGravity(Gravity.CENTER);
            et.setPadding(0, Ui.dp(this, 12), 0, 0);
            empty.addView(et);
            TextView ed = Ui.text(this, "在题目详情页点击“收藏本题”，遇到好题或好解析可以随时回看。", 13, Ui.MUTED, false);
            ed.setGravity(Gravity.CENTER);
            ed.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), 0);
            ed.setLineSpacing(Ui.dp(this, 4), 1f);
            empty.addView(ed);
            addCard(p, empty, 12);
        } else if (list.isEmpty()) {
            LinearLayout empty = Ui.card(this);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView et = Ui.titleText(this, "这个分组暂无收藏", 16, Ui.TEXT);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);
            TextView ed = Ui.text(this, "可以切换“全部”，或把其他题目的分组改到这里。", 12.5f, Ui.MUTED, false);
            ed.setGravity(Gravity.CENTER);
            ed.setPadding(0, Ui.dp(this, 6), 0, 0);
            empty.addView(ed);
            addCard(p, empty, 12);
        } else {
            for (Models.Question q : list) addCard(p, favoriteCard(q), 10);
        }
    }

    private View favoriteCard(final Models.Question q) {
        LinearLayout c = Ui.card(this);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 12));
        c.setClickable(true);
        c.setFocusable(true);

        FlowLayout meta = Ui.flow(this);
        meta.setGaps(6, 5);
        meta.addFlow(Ui.tag(this, q.category == null || q.category.isEmpty() ? "面试题" : q.category, Ui.BLUE_SOFT, Ui.BLUE), 0, 0);
        if (q.examType != null && !q.examType.isEmpty()) meta.addFlow(Ui.tag(this, q.examType, Ui.SECONDARY, Ui.TEXT_SOFT), 0, 0);
        if (q.province != null && !q.province.isEmpty()) meta.addFlow(Ui.tag(this, q.province, Ui.SEAL_SOFT, Ui.SEAL), 0, 0);
        if (q.year > 0) meta.addFlow(Ui.tag(this, q.year + "年", Ui.SECONDARY, Ui.MUTED), 0, 0);
        String group = store.favoriteGroup(q.id);
        if (!group.isEmpty()) meta.addFlow(Ui.tag(this, group, Ui.GREEN_LIGHT, Ui.GREEN), 0, 0);
        c.addView(meta, new LinearLayout.LayoutParams(-1, -2));

        TextView title = Ui.text(this, q.title, 15, Ui.TEXT, true);
        title.setMaxLines(3);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setLineSpacing(Ui.dp(this, 5), 1f);
        title.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 6));
        c.addView(title);

        if (q.source != null && !q.source.isEmpty()) {
            TextView src = Ui.text(this, q.source, 11, Ui.MUTED, false);
            src.setMaxLines(1);
            src.setEllipsize(TextUtils.TruncateAt.END);
            src.setPadding(0, 0, 0, Ui.dp(this, 8));
            c.addView(src);
        }

        String note = store.favoriteNote(q.id);
        if (note != null && !note.trim().isEmpty()) {
            LinearLayout noteBox = Ui.softCard(this);
            noteBox.setPadding(Ui.dp(this, 11), Ui.dp(this, 8), Ui.dp(this, 11), Ui.dp(this, 9));
            noteBox.addView(Ui.text(this, "我的笔记", 11, Ui.BLUE, true));
            TextView nt = Ui.text(this, note.trim(), 13, Ui.TEXT_SOFT, false);
            nt.setLineSpacing(Ui.dp(this, 4), 1f);
            nt.setPadding(0, Ui.dp(this, 4), 0, 0);
            noteBox.addView(nt);
            c.addView(noteBox, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 9)));
        }

        LinearLayout row1 = new LinearLayout(this);
        row1.setOrientation(LinearLayout.HORIZONTAL);
        row1.setGravity(Gravity.CENTER_VERTICAL);
        TextView noteBtn = Ui.smallButton(this, note.isEmpty() ? "写笔记" : "改笔记", false);
        noteBtn.setOnClickListener(v -> editNote(q));
        row1.addView(noteBtn, new LinearLayout.LayoutParams(Ui.dp(this, 82), -2));
        TextView groupBtn = Ui.smallButton(this, "分组", false);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(Ui.dp(this, 72), -2);
        glp.leftMargin = Ui.dp(this, 8);
        groupBtn.setOnClickListener(v -> pickGroup(q));
        row1.addView(groupBtn, glp);
        View spacer = new View(this);
        row1.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
        TextView remove = Ui.text(this, "取消收藏", 12, Ui.MUTED, true);
        remove.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10));
        remove.setOnClickListener(v -> {
            store.toggleFavorite(q.id);
            Toast.makeText(this, "已取消收藏", Toast.LENGTH_SHORT).show();
            render();
        });
        row1.addView(remove);
        c.addView(row1);

        TextView practice = Ui.button(this, "开始练习", true);
        practice.setOnClickListener(v -> LaunchGuard.openAnswer(this, new Intent(this, AnswerActivity.class).putExtra("qid", q.id).putExtra("mode", "single")));
        c.addView(practice, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 9), 0, 0));

        c.setOnClickListener(v -> startActivity(new Intent(this, QuestionDetailActivity.class).putExtra("qid", q.id)));
        return c;
    }

    private void editNote(Models.Question q) {
        EditText input = Ui.input(this, "写下你的思路、易错点或待背关键词…", 4);
        input.setMinLines(4);
        input.setText(store.favoriteNote(q.id));
        input.setSelection(input.getText().length());
        input.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10));
        LinearLayout wrap = new LinearLayout(this);
        wrap.setPadding(Ui.dp(this, 18), Ui.dp(this, 10), Ui.dp(this, 18), 0);
        wrap.addView(input, new LinearLayout.LayoutParams(-1, -2));
        new AlertDialog.Builder(this)
                .setTitle("收藏笔记")
                .setView(wrap)
                .setPositiveButton("保存", (d, w) -> {
                    store.setFavoriteNote(q.id, input.getText().toString());
                    Toast.makeText(this, "笔记已保存", Toast.LENGTH_SHORT).show();
                    render();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void pickGroup(Models.Question q) {
        String[] groups = {"未分组", "待背", "已掌握", "考前再看"};
        String cur = store.favoriteGroup(q.id);
        int checked = 0;
        for (int i = 0; i < groups.length; i++) if (groups[i].equals(cur)) checked = i;
        new AlertDialog.Builder(this).setTitle("选择分组")
                .setSingleChoiceItems(groups, checked, (d, which) -> {
                    store.setFavoriteGroup(q.id, "未分组".equals(groups[which]) ? "" : groups[which]);
                    d.dismiss();
                    render();
                })
                .setNegativeButton("取消", null).show();
    }

    // ==================== 我的摘抄 ====================
    private void renderExcerptList(LinearLayout p) {
        int total = store.excerptCount();
        List<String> groups = store.excerptGroups();
        if (!"all".equals(excerptGroup) && !"未分组".equals(excerptGroup) && !groups.contains(excerptGroup)) excerptGroup = "all";
        List<Models.Excerpt> list = store.excerpts(excerptGroup);

        LinearLayout summary = Ui.softCard(this);
        summary.setOrientation(LinearLayout.HORIZONTAL);
        summary.setGravity(Gravity.CENTER_VERTICAL);
        summary.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        summary.addView(Ui.iconTile(this, R.drawable.ic_book, Ui.BLUE_SOFT, Ui.BLUE, 38, 11));
        LinearLayout st = new LinearLayout(this);
        st.setOrientation(LinearLayout.VERTICAL);
        st.setPadding(Ui.dp(this, 11), 0, 0, 0);
        st.addView(Ui.titleText(this, "我的摘抄 " + total + " 条", 15, Ui.TEXT));
        TextView ss = Ui.text(this, "看到好句好段，长按选字就能存进来；可分组、写批注、回看原题", 11, Ui.MUTED, false);
        ss.setPadding(0, Ui.dp(this, 2), 0, 0);
        ss.setLineSpacing(Ui.dp(this, 3), 1f);
        st.addView(ss);
        summary.addView(st, new LinearLayout.LayoutParams(0, -2, 1));
        addCard(p, summary, 12);

        if (total > 0) {
            List<String> vals = new ArrayList<>();
            List<String> labels = new ArrayList<>();
            vals.add("all"); labels.add("全部");
            vals.add("未分组"); labels.add("未分组");
            for (String g : groups) { vals.add(g); labels.add(g); }
            FlowLayout filterRow = Ui.flow(this);
            filterRow.setGaps(8, 6);
            for (int i = 0; i < vals.size(); i++) {
                final String val = vals.get(i);
                boolean active = excerptGroup.equals(val);
                TextView chip = Ui.text(this, labels.get(i), 12, active ? Color.WHITE : Ui.TEXT_SOFT, active);
                chip.setGravity(Gravity.CENTER);
                chip.setMinHeight(Ui.dp(this, 36));
                chip.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
                chip.setBackground(active ? Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 999, this) : Ui.rounded(Ui.SECONDARY, 999, this));
                chip.setClickable(true);
                chip.setFocusable(true);
                chip.setOnClickListener(v -> { excerptGroup = val; render(); });
                filterRow.addFlow(chip, 0, 0);
            }
            p.addView(filterRow, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));
        }

        if (total == 0) {
            LinearLayout empty = Ui.card(this);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setPadding(Ui.dp(this, 18), Ui.dp(this, 28), Ui.dp(this, 18), Ui.dp(this, 26));
            empty.addView(Ui.iconTile(this, R.drawable.ic_book, Ui.BLUE_SOFT, Ui.BLUE, 56, 999));
            TextView et = Ui.titleText(this, "还没有摘抄", 17, Ui.TEXT);
            et.setGravity(Gravity.CENTER);
            et.setPadding(0, Ui.dp(this, 12), 0, 0);
            empty.addView(et);
            TextView ed = Ui.text(this, "打开任意题目，展开「参考答案与解析」，长按选中好句，点「加入摘抄」；也可以点每段右上角「摘抄本段」。", 13, Ui.MUTED, false);
            ed.setGravity(Gravity.CENTER);
            ed.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), 0);
            ed.setLineSpacing(Ui.dp(this, 4), 1f);
            empty.addView(ed);
            addCard(p, empty, 12);
        } else if (list.isEmpty()) {
            LinearLayout empty = Ui.card(this);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView et = Ui.titleText(this, "这个分组暂无摘抄", 16, Ui.TEXT);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);
            TextView ed = Ui.text(this, "可以切换“全部”，或点摘抄卡片上的“编辑整理”改分组。", 12.5f, Ui.MUTED, false);
            ed.setGravity(Gravity.CENTER);
            ed.setPadding(0, Ui.dp(this, 6), 0, 0);
            empty.addView(ed);
            addCard(p, empty, 12);
        } else {
            for (Models.Excerpt e : list) addCard(p, excerptCard(e), 10);
        }
    }

    private View excerptCard(final Models.Excerpt e) {
        LinearLayout c = Ui.card(this);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 11));

        FlowLayout meta = Ui.flow(this);
        meta.setGaps(6, 5);
        meta.addFlow(Ui.tag(this, e.section == null || e.section.isEmpty() ? "摘抄" : e.section, Ui.BLUE_SOFT, Ui.BLUE), 0, 0);
        if (e.group != null && !e.group.isEmpty()) meta.addFlow(Ui.tag(this, e.group, Ui.GREEN_LIGHT, Ui.GREEN), 0, 0);
        c.addView(meta, new LinearLayout.LayoutParams(-1, -2));

        // 原文摘抄块：大字号、宽行距，方便朗读和背诵
        LinearLayout quoteBox = new LinearLayout(this);
        quoteBox.setOrientation(LinearLayout.VERTICAL);
        quoteBox.setBackground(Ui.rounded(Color.parseColor("#F5F8FE"), 13, this));
        quoteBox.setPadding(Ui.dp(this, 13), Ui.dp(this, 10), Ui.dp(this, 13), Ui.dp(this, 12));
        quoteBox.addView(Ui.text(this, "“ 摘抄原文", 11, Ui.BLUE, true));
        TextView body = Ui.text(this, e.text, 15, Ui.TEXT_SOFT, false);
        body.setLineSpacing(Ui.dp(this, 7), 1f);
        body.setPadding(0, Ui.dp(this, 6), 0, 0);
        quoteBox.addView(body);
        c.addView(quoteBox, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 9), 0, Ui.dp(this, 9)));

        if (e.note != null && !e.note.trim().isEmpty()) {
            LinearLayout noteBox = new LinearLayout(this);
            noteBox.setOrientation(LinearLayout.VERTICAL);
            noteBox.setBackground(Ui.rounded(Ui.ORANGE_LIGHT, 12, this));
            noteBox.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 10));
            noteBox.addView(Ui.text(this, "我的批注", 11, Ui.ORANGE, true));
            TextView nt = Ui.text(this, e.note.trim(), 13, Ui.TEXT_SOFT, false);
            nt.setLineSpacing(Ui.dp(this, 5), 1f);
            nt.setPadding(0, Ui.dp(this, 4), 0, 0);
            noteBox.addView(nt);
            c.addView(noteBox, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 9)));
        }

        String sourceTitle = e.questionTitle == null ? "" : e.questionTitle.trim();
        if (e.source != null && !e.source.trim().isEmpty()) {
            sourceTitle = sourceTitle.isEmpty() ? e.source.trim() : sourceTitle + "\n" + e.source.trim();
        }
        LinearLayout sourceRow = new LinearLayout(this);
        sourceRow.setOrientation(LinearLayout.HORIZONTAL);
        sourceRow.setGravity(Gravity.CENTER_VERTICAL);
        sourceRow.setClickable(true);
        sourceRow.setFocusable(true);
        sourceRow.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 6));
        TextView src = Ui.text(this, "来源：" + (sourceTitle.isEmpty() ? "题目答案" : sourceTitle), 11.5f, Ui.MUTED, false);
        src.setMaxLines(3);
        src.setEllipsize(TextUtils.TruncateAt.END);
        src.setLineSpacing(Ui.dp(this, 3), 1f);
        sourceRow.addView(src, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView chevron = Ui.icon(this, R.drawable.ic_chevron_right, 15, Color.parseColor("#94A3B8"));
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(Ui.dp(this, 15), Ui.dp(this, 15));
        clp.leftMargin = Ui.dp(this, 4);
        sourceRow.addView(chevron, clp);
        sourceRow.setOnClickListener(v -> {
            if (!TextUtils.isEmpty(e.questionId) && store.question(e.questionId) != null) {
                startActivity(new Intent(this, QuestionDetailActivity.class).putExtra("qid", e.questionId));
            } else {
                Toast.makeText(this, "这道原题已不在当前题库中", Toast.LENGTH_SHORT).show();
            }
        });
        c.addView(sourceRow);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView edit = Ui.smallButton(this, "编辑整理", false);
        edit.setOnClickListener(v -> ExcerptHelper.showEditDialog(this, store, e, this::render));
        row.addView(edit, new LinearLayout.LayoutParams(Ui.dp(this, 88), -2));
        TextView copy = Ui.smallButton(this, "复制", false);
        LinearLayout.LayoutParams cpLp = new LinearLayout.LayoutParams(Ui.dp(this, 64), -2);
        cpLp.leftMargin = Ui.dp(this, 8);
        copy.setOnClickListener(v -> {
            ExcerptHelper.copyToClipboard(this, "摘抄", e.text);
            Toast.makeText(this, "摘抄已复制", Toast.LENGTH_SHORT).show();
        });
        row.addView(copy, cpLp);
        View spacer = new View(this);
        row.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
        TextView delete = Ui.text(this, "删除", 12, Ui.RED, true);
        delete.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10));
        delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("删除这条摘抄？")
                .setMessage("删除后无法恢复。")
                .setPositiveButton("删除", (d, w) -> {
                    store.deleteExcerpt(e.id);
                    Toast.makeText(this, "已删除摘抄", Toast.LENGTH_SHORT).show();
                    render();
                })
                .setNegativeButton("取消", null).show());
        row.addView(delete);
        c.addView(row);

        return c;
    }

    private void addCard(LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottomDp);
        parent.addView(child, lp);
    }
}
