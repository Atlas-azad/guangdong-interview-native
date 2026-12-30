package com.guangdong.interview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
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

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class FavoritesActivity extends Activity {
    private static final int TAB_FAV = 0, TAB_EXCERPT = 1, TAB_TEMPLATE = 2;
    private static final int REQ_EXPORT = 4301;

    private DataStore store;
    private ScrollView scrollView;
    private LinearLayout pageHost;
    private LinearLayout selectionBar;
    private TextView selectionInfo;
    private String filterGroup = "all";
    private String excerptGroup = "all";
    private int currentTab = TAB_FAV;

    private boolean selectMode = false;
    private final LinkedHashSet<Long> selectedIds = new LinkedHashSet<>();
    private final Set<Long> expandedTemplates = new HashSet<>();
    private String pendingExportName = "";
    private String pendingExportContent = "";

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

        root.addView(buildSelectionBar(), new LinearLayout.LayoutParams(-1, -2));
        setContentView(root);
    }

    /** 多选摘抄时固定在页面底部的操作栏。 */
    private View buildSelectionBar() {
        selectionBar = new LinearLayout(this);
        selectionBar.setOrientation(LinearLayout.VERTICAL);
        selectionBar.setBackgroundColor(Color.WHITE);
        selectionBar.setElevation(Ui.dp(this, 6));
        selectionBar.setVisibility(View.GONE);
        selectionBar.addView(Ui.divider(this), new LinearLayout.LayoutParams(-1, Ui.dp(this, 1)));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));

        selectionInfo = Ui.text(this, "已选 0 条", 13, Ui.TEXT, true);
        row.addView(selectionInfo, new LinearLayout.LayoutParams(0, -2, 1));

        TextView cancel = Ui.text(this, "取消", 13, Ui.MUTED, true);
        cancel.setGravity(Gravity.CENTER);
        cancel.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
        cancel.setClickable(true);
        cancel.setFocusable(true);
        cancel.setOnClickListener(v -> {
            selectMode = false;
            selectedIds.clear();
            render();
        });
        row.addView(cancel);

        TextView generate = Ui.smallButton(this, "生成模板", true);
        LinearLayout.LayoutParams glp = new LinearLayout.LayoutParams(Ui.dp(this, 102), -2);
        glp.leftMargin = Ui.dp(this, 4);
        generate.setOnClickListener(v -> generateTemplateFromSelection());
        row.addView(generate, glp);

        selectionBar.addView(row);
        return selectionBar;
    }

    @Override protected void onResume() {
        super.onResume();
        render();
    }

    private void updateSelectionBar() {
        if (selectionBar == null) return;
        boolean show = currentTab == TAB_EXCERPT && selectMode && store.excerptCount() > 0;
        selectionBar.setVisibility(show ? View.VISIBLE : View.GONE);
        if (show) selectionInfo.setText("已选 " + selectedIds.size() + " 条");
    }

    private void render() {
        final int keepY = scrollView == null ? 0 : scrollView.getScrollY();
        pageHost.removeAllViews();
        LinearLayout p = pageHost;

        addModeSwitch(p);
        if (currentTab == TAB_FAV) renderFavoriteList(p);
        else if (currentTab == TAB_EXCERPT) renderExcerptList(p);
        else renderTemplateList(p);

        updateSelectionBar();
        scrollView.post(() -> scrollView.scrollTo(0, keepY));
    }

    /** 顶部“收藏题目 / 我的摘抄 / 我的模板”三标签切换。 */
    private void addModeSwitch(LinearLayout p) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setBackground(Ui.rounded(Ui.SECONDARY, 15, this));
        box.setPadding(Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));

        String[] labels = {"收藏 " + store.favoriteCount(), "摘抄 " + store.excerptCount(), "模板 " + store.templateCount()};
        int[] vals = {TAB_FAV, TAB_EXCERPT, TAB_TEMPLATE};
        for (int i = 0; i < vals.length; i++) {
            final int val = vals[i];
            boolean active = currentTab == val;
            TextView tab = Ui.text(this, labels[i], 12.5f, active ? Color.WHITE : Ui.TEXT_SOFT, true);
            tab.setGravity(Gravity.CENTER);
            tab.setSingleLine(true);
            tab.setMinHeight(Ui.dp(this, 42));
            tab.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10));
            if (active) {
                tab.setBackground(Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 12, this));
                tab.setElevation(Ui.dp(this, 1));
            } else {
                tab.setBackgroundColor(Color.TRANSPARENT);
            }
            tab.setClickable(true);
            tab.setFocusable(true);
            tab.setOnClickListener(v -> {
                if (currentTab != val) {
                    currentTab = val;
                    selectMode = false;
                    selectedIds.clear();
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
        if (total == 0) {
            selectMode = false;
            selectedIds.clear();
        }
        List<String> groups = store.excerptGroups();
        if (!"all".equals(excerptGroup) && !"未分组".equals(excerptGroup) && !groups.contains(excerptGroup)) excerptGroup = "all";
        final List<Models.Excerpt> list = store.excerpts(excerptGroup);

        LinearLayout summary = Ui.softCard(this);
        summary.setOrientation(LinearLayout.HORIZONTAL);
        summary.setGravity(Gravity.CENTER_VERTICAL);
        summary.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        summary.addView(Ui.iconTile(this, R.drawable.ic_book, Ui.BLUE_SOFT, Ui.BLUE, 38, 11));
        LinearLayout st = new LinearLayout(this);
        st.setOrientation(LinearLayout.VERTICAL);
        st.setPadding(Ui.dp(this, 11), 0, 0, 0);
        st.addView(Ui.titleText(this, "我的摘抄 " + total + " 条", 15, Ui.TEXT));
        TextView ss = Ui.text(this, "长按选字就能存进来；可分组、写批注、选多条拼成自己的答题模板", 11, Ui.MUTED, false);
        ss.setPadding(0, Ui.dp(this, 2), 0, 0);
        ss.setLineSpacing(Ui.dp(this, 3), 1f);
        st.addView(ss);
        summary.addView(st, new LinearLayout.LayoutParams(0, -2, 1));
        addCard(p, summary, 12);

        if (total > 0) {
            boolean allSelected = !list.isEmpty();
            if (allSelected) {
                for (Models.Excerpt e : list) if (!selectedIds.contains(e.id)) { allSelected = false; break; }
            }
            final boolean allPathsSelected = allSelected;
            LinearLayout actions = new LinearLayout(this);
            actions.setOrientation(LinearLayout.HORIZONTAL);
            actions.setGravity(Gravity.CENTER_VERTICAL);
            TextView selectBtn = Ui.smallButton(this, selectMode ? "退出多选" : "选摘抄拼模板", true);
            selectBtn.setOnClickListener(v -> {
                selectMode = !selectMode;
                selectedIds.clear();
                render();
            });
            actions.addView(selectBtn, new LinearLayout.LayoutParams(-2, -2));
            TextView secondBtn = Ui.smallButton(this, selectMode ? (allPathsSelected ? "清空" : "全选") : "导出全部摘抄", false);
            LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(-2, -2);
            lp2.leftMargin = Ui.dp(this, 8);
            secondBtn.setOnClickListener(v -> {
                if (selectMode) {
                    if (allPathsSelected) selectedIds.clear();
                    else for (Models.Excerpt e : list) selectedIds.add(e.id);
                    render();
                } else {
                    exportAllExcerpts();
                }
            });
            actions.addView(secondBtn, lp2);
            p.addView(actions, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, selectMode ? 8 : 12)));

            if (selectMode) {
                TextView tip = Ui.text(this, "点摘抄卡片勾选，选好后在页面底部点「生成模板」", 11.5f, Ui.BLUE_DARK, true);
                tip.setGravity(Gravity.CENTER_VERTICAL);
                tip.setBackground(Ui.rounded(Ui.BLUE_SOFT, 11, this));
                tip.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
                p.addView(tip, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 10)));
            }
        }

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
        final boolean selected = selectMode && selectedIds.contains(e.id);
        LinearLayout c = Ui.card(this);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 11));
        if (selectMode) {
            c.setBackground(selected
                    ? Ui.bordered(Color.parseColor("#F3F8FF"), Ui.BLUE, 18, 2, this)
                    : Ui.bordered(Color.WHITE, Color.parseColor("#D7DFEC"), 18, 1, this));
            c.setClickable(true);
            c.setFocusable(true);
            c.setOnClickListener(v -> {
                if (selectedIds.contains(e.id)) selectedIds.remove(e.id);
                else selectedIds.add(e.id);
                render();
            });
        }

        LinearLayout topRow = new LinearLayout(this);
        topRow.setOrientation(LinearLayout.HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        FlowLayout meta = Ui.flow(this);
        meta.setGaps(6, 5);
        meta.addFlow(Ui.tag(this, e.section == null || e.section.isEmpty() ? "摘抄" : e.section, Ui.BLUE_SOFT, Ui.BLUE), 0, 0);
        if (e.group != null && !e.group.isEmpty()) meta.addFlow(Ui.tag(this, e.group, Ui.GREEN_LIGHT, Ui.GREEN), 0, 0);
        topRow.addView(meta, new LinearLayout.LayoutParams(0, -2, 1));
        if (selectMode) {
            TextView check = Ui.text(this, selected ? "已选" : "选择", 11.5f, selected ? Color.WHITE : Ui.BLUE, true);
            check.setGravity(Gravity.CENTER);
            check.setMinHeight(Ui.dp(this, 32));
            check.setPadding(Ui.dp(this, 11), Ui.dp(this, 5), Ui.dp(this, 11), Ui.dp(this, 5));
            check.setBackground(selected
                    ? Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 999, this)
                    : Ui.bordered(Color.WHITE, Color.parseColor("#C9D7F7"), 999, 1, this));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
            clp.leftMargin = Ui.dp(this, 8);
            topRow.addView(check, clp);
        }
        c.addView(topRow, new LinearLayout.LayoutParams(-1, -2));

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
        sourceRow.setPadding(0, Ui.dp(this, 2), 0, Ui.dp(this, 6));
        TextView src = Ui.text(this, "来源：" + (sourceTitle.isEmpty() ? "题目答案" : sourceTitle), 11.5f, Ui.MUTED, false);
        src.setMaxLines(3);
        src.setEllipsize(TextUtils.TruncateAt.END);
        src.setLineSpacing(Ui.dp(this, 3), 1f);
        sourceRow.addView(src, new LinearLayout.LayoutParams(0, -2, 1));
        if (!selectMode) {
            ImageView chevron = Ui.icon(this, R.drawable.ic_chevron_right, 15, Color.parseColor("#94A3B8"));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(Ui.dp(this, 15), Ui.dp(this, 15));
            clp.leftMargin = Ui.dp(this, 4);
            sourceRow.addView(chevron, clp);
            sourceRow.setClickable(true);
            sourceRow.setFocusable(true);
            sourceRow.setOnClickListener(v -> {
                if (!TextUtils.isEmpty(e.questionId) && store.question(e.questionId) != null) {
                    startActivity(new Intent(this, QuestionDetailActivity.class).putExtra("qid", e.questionId));
                } else {
                    Toast.makeText(this, "这道原题已不在当前题库中", Toast.LENGTH_SHORT).show();
                }
            });
        }
        c.addView(sourceRow);

        if (!selectMode) {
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
                        selectedIds.remove(e.id);
                        Toast.makeText(this, "已删除摘抄", Toast.LENGTH_SHORT).show();
                        render();
                    })
                    .setNegativeButton("取消", null).show());
            row.addView(delete);
            c.addView(row);
        }
        return c;
    }

    private void generateTemplateFromSelection() {
        if (selectedIds.isEmpty()) {
            Toast.makeText(this, "请先点摘抄卡片选择要拼成模板的内容", Toast.LENGTH_SHORT).show();
            return;
        }
        Map<Long, Models.Excerpt> map = new HashMap<>();
        for (Models.Excerpt e : store.excerpts("all")) map.put(e.id, e);
        List<Models.Excerpt> chosen = new ArrayList<>();
        for (Long id : selectedIds) {
            Models.Excerpt e = map.get(id);
            if (e != null) chosen.add(e);
        }
        if (chosen.isEmpty()) {
            Toast.makeText(this, "选中的摘抄已不存在，请重新选择", Toast.LENGTH_SHORT).show();
            selectedIds.clear();
            render();
            return;
        }
        String firstGroup = chosen.get(0).group == null ? "" : chosen.get(0).group.trim();
        boolean sameGroup = !firstGroup.isEmpty();
        for (Models.Excerpt e : chosen) {
            String g = e.group == null ? "" : e.group.trim();
            if (!firstGroup.equals(g)) { sameGroup = false; break; }
        }
        String defaultTitle = sameGroup ? firstGroup + "答题模板" : "我的答题模板 " + (store.templateCount() + 1);
        String content = buildTemplateFromExcerpts(chosen);
        TemplateHelper.showEditorDialog(this, store, null, defaultTitle, content, () -> {
            selectMode = false;
            selectedIds.clear();
            currentTab = TAB_TEMPLATE;
            excerptGroup = "all";
            render();
        });
    }

    private String buildTemplateFromExcerpts(List<Models.Excerpt> chosen) {
        StringBuilder sb = new StringBuilder();
        int i = 1;
        for (Models.Excerpt e : chosen) {
            if (i > 1) sb.append("\n\n");
            String label = e.group == null || e.group.trim().isEmpty() ? "摘抄" : e.group.trim();
            sb.append("【").append(label).append(" ").append(i).append("】\n");
            sb.append(e.text == null ? "" : e.text.trim());
            if (e.note != null && !e.note.trim().isEmpty()) sb.append("\n我的批注：").append(e.note.trim());
            if (e.questionTitle != null && !e.questionTitle.trim().isEmpty()) sb.append("\n—— 来源：").append(e.questionTitle.trim());
            i++;
        }
        return sb.toString();
    }

    // ==================== 我的模板 ====================
    private void renderTemplateList(LinearLayout p) {
        final List<Models.Template> list = store.templates();
        int total = list.size();

        LinearLayout summary = Ui.softCard(this);
        summary.setOrientation(LinearLayout.HORIZONTAL);
        summary.setGravity(Gravity.CENTER_VERTICAL);
        summary.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        summary.addView(Ui.iconTile(this, R.drawable.ic_file, Ui.ORANGE_LIGHT, Ui.ORANGE, 38, 11));
        LinearLayout st = new LinearLayout(this);
        st.setOrientation(LinearLayout.VERTICAL);
        st.setPadding(Ui.dp(this, 11), 0, 0, 0);
        st.addView(Ui.titleText(this, "我的答题模板 " + total + " 篇", 15, Ui.TEXT));
        TextView ss = Ui.text(this, "把多条摘抄拼成自己的开场、分析、对策、收尾，随时编辑和导出", 11, Ui.MUTED, false);
        ss.setPadding(0, Ui.dp(this, 2), 0, 0);
        ss.setLineSpacing(Ui.dp(this, 3), 1f);
        st.addView(ss);
        summary.addView(st, new LinearLayout.LayoutParams(0, -2, 1));
        addCard(p, summary, 12);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        TextView newBtn = Ui.smallButton(this, "新建空白模板", true);
        newBtn.setOnClickListener(v -> TemplateHelper.showEditorDialog(this, store, null,
                "我的答题模板 " + (store.templateCount() + 1), "", this::render));
        actions.addView(newBtn, new LinearLayout.LayoutParams(-2, -2));
        if (total > 0) {
            TextView exportAll = Ui.smallButton(this, "导出全部模板", false);
            LinearLayout.LayoutParams elp = new LinearLayout.LayoutParams(-2, -2);
            elp.leftMargin = Ui.dp(this, 8);
            exportAll.setOnClickListener(v -> exportAllTemplates());
            actions.addView(exportAll, elp);
        }
        p.addView(actions, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

        if (total == 0) {
            LinearLayout empty = Ui.card(this);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setPadding(Ui.dp(this, 18), Ui.dp(this, 28), Ui.dp(this, 18), Ui.dp(this, 26));
            empty.addView(Ui.iconTile(this, R.drawable.ic_file, Ui.ORANGE_LIGHT, Ui.ORANGE, 56, 999));
            TextView et = Ui.titleText(this, "还没有自己的答题模板", 17, Ui.TEXT);
            et.setGravity(Gravity.CENTER);
            et.setPadding(0, Ui.dp(this, 12), 0, 0);
            empty.addView(et);
            TextView ed = Ui.text(this, "到「摘抄」里点「选摘抄拼模板」，勾选多条好句好段就能合成一篇；也可以直接新建空白模板。", 13, Ui.MUTED, false);
            ed.setGravity(Gravity.CENTER);
            ed.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), 0);
            ed.setLineSpacing(Ui.dp(this, 4), 1f);
            empty.addView(ed);
            addCard(p, empty, 12);
        } else {
            for (Models.Template t : list) addCard(p, templateCard(t), 10);
        }
    }

    private View templateCard(final Models.Template t) {
        LinearLayout c = Ui.card(this);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 11));

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout titles = new LinearLayout(this);
        titles.setOrientation(LinearLayout.VERTICAL);
        TextView title = Ui.titleText(this, t.title == null || t.title.trim().isEmpty() ? "未命名模板" : t.title.trim(), 15.5f, Ui.TEXT);
        title.setLineSpacing(Ui.dp(this, 4), 1f);
        titles.addView(title);
        TextView date = Ui.text(this, "更新于 " + Ui.formatDateTime(t.updatedAt), 11, Ui.MUTED, false);
        date.setPadding(0, Ui.dp(this, 4), 0, 0);
        titles.addView(date);
        titleRow.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
        titleRow.addView(Ui.tag(this, "模板", Ui.ORANGE_LIGHT, Ui.ORANGE));
        c.addView(titleRow);

        final boolean expanded = expandedTemplates.contains(t.id);
        final boolean collapsible = t.content.length() > 140 || t.content.split("\\n").length > 5;
        LinearLayout contentBox = new LinearLayout(this);
        contentBox.setOrientation(LinearLayout.VERTICAL);
        contentBox.setBackground(Ui.rounded(Color.parseColor("#F7F9FD"), 13, this));
        contentBox.setPadding(Ui.dp(this, 13), Ui.dp(this, 11), Ui.dp(this, 13), Ui.dp(this, 11));
        TextView body = Ui.text(this, t.content, 14.5f, Ui.TEXT_SOFT, false);
        body.setLineSpacing(Ui.dp(this, 6), 1f);
        if (collapsible && !expanded) {
            body.setMaxLines(6);
            body.setEllipsize(TextUtils.TruncateAt.END);
        }
        contentBox.addView(body);
        if (collapsible) {
            TextView toggle = Ui.text(this, expanded ? "收起" : "展开阅读全文", 12, Ui.BLUE, true);
            toggle.setGravity(Gravity.END);
            toggle.setPadding(0, Ui.dp(this, 8), 0, 0);
            toggle.setClickable(true);
            toggle.setFocusable(true);
            toggle.setOnClickListener(v -> {
                if (expanded) expandedTemplates.remove(t.id);
                else expandedTemplates.add(t.id);
                render();
            });
            contentBox.addView(toggle);
        }
        c.addView(contentBox, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 10), 0, Ui.dp(this, 10)));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView edit = Ui.smallButton(this, "编辑", false);
        edit.setOnClickListener(v -> TemplateHelper.showEditorDialog(this, store, t, null, null, this::render));
        row.addView(edit, new LinearLayout.LayoutParams(Ui.dp(this, 62), -2));
        TextView copy = Ui.smallButton(this, "复制", false);
        LinearLayout.LayoutParams lpCopy = new LinearLayout.LayoutParams(Ui.dp(this, 62), -2);
        lpCopy.leftMargin = Ui.dp(this, 7);
        copy.setOnClickListener(v -> {
            ExcerptHelper.copyToClipboard(this, "答题模板", t.content);
            Toast.makeText(this, "模板内容已复制", Toast.LENGTH_SHORT).show();
        });
        row.addView(copy, lpCopy);
        TextView export = Ui.smallButton(this, "导出", false);
        LinearLayout.LayoutParams lpExport = new LinearLayout.LayoutParams(Ui.dp(this, 62), -2);
        lpExport.leftMargin = Ui.dp(this, 7);
        export.setOnClickListener(v -> exportTemplate(t));
        row.addView(export, lpExport);
        View spacer = new View(this);
        row.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
        TextView delete = Ui.text(this, "删除", 12, Ui.RED, true);
        delete.setPadding(Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10));
        delete.setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("删除这篇模板？")
                .setMessage("删除后无法恢复，已保存的摘抄不会受影响。")
                .setPositiveButton("删除", (d, w) -> {
                    store.deleteTemplate(t.id);
                    expandedTemplates.remove(t.id);
                    Toast.makeText(this, "已删除模板", Toast.LENGTH_SHORT).show();
                    render();
                })
                .setNegativeButton("取消", null).show());
        row.addView(delete);
        c.addView(row);
        return c;
    }

    // ==================== 导出文档 ====================
    private void exportAllExcerpts() {
        List<Models.Excerpt> all = store.excerpts("all");
        if (all.isEmpty()) {
            Toast.makeText(this, "还没有可导出的摘抄", Toast.LENGTH_SHORT).show();
            return;
        }
        exportTextDocument("广东面试通_我的摘抄_" + stamp(), buildExcerptDocument(all));
    }

    private void exportTemplate(Models.Template t) {
        if (t == null) return;
        exportTextDocument(safeFileName(t.title), buildTemplateDocument(t));
    }

    private void exportAllTemplates() {
        List<Models.Template> all = store.templates();
        if (all.isEmpty()) {
            Toast.makeText(this, "还没有可导出的模板", Toast.LENGTH_SHORT).show();
            return;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("广东面试通 · 我的答题模板\n");
        sb.append("导出时间：").append(Ui.formatDateTime(System.currentTimeMillis())).append("\n");
        sb.append("共 ").append(all.size()).append(" 篇\n\n");
        for (Models.Template t : all) {
            sb.append("============================\n");
            sb.append(t.title == null || t.title.trim().isEmpty() ? "未命名模板" : t.title.trim()).append("\n");
            sb.append("============================\n");
            sb.append(t.content == null ? "" : t.content.trim()).append("\n\n");
        }
        exportTextDocument("广东面试通_我的答题模板_" + stamp(), sb.toString());
    }

    private String buildExcerptDocument(List<Models.Excerpt> list) {
        StringBuilder sb = new StringBuilder();
        sb.append("广东面试通 · 我的摘抄\n");
        sb.append("导出时间：").append(Ui.formatDateTime(System.currentTimeMillis())).append("\n");
        sb.append("共 ").append(list.size()).append(" 条\n");
        sb.append("============================\n\n");
        int i = 1;
        for (Models.Excerpt e : list) {
            sb.append("【").append(i++).append("】");
            if (e.group != null && !e.group.trim().isEmpty()) sb.append("「").append(e.group.trim()).append("」");
            sb.append("\n");
            if (e.section != null && !e.section.trim().isEmpty()) sb.append("来源章节：").append(e.section.trim()).append("\n");
            sb.append(e.text == null ? "" : e.text.trim()).append("\n");
            if (e.note != null && !e.note.trim().isEmpty()) sb.append("\n我的批注：").append(e.note.trim()).append("\n");
            if (e.questionTitle != null && !e.questionTitle.trim().isEmpty()) sb.append("\n来源题目：").append(e.questionTitle.trim()).append("\n");
            sb.append("\n----------------------------\n\n");
        }
        return sb.toString();
    }

    private String buildTemplateDocument(Models.Template t) {
        StringBuilder sb = new StringBuilder();
        sb.append("广东面试通 · 我的答题模板\n\n");
        sb.append(t.title == null || t.title.trim().isEmpty() ? "未命名模板" : t.title.trim()).append("\n\n");
        sb.append(t.content == null ? "" : t.content.trim()).append("\n");
        return sb.toString();
    }

    private void exportTextDocument(String fileName, String content) {
        pendingExportName = fileName;
        pendingExportContent = content;
        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");
        intent.putExtra(Intent.EXTRA_TITLE, pendingExportName.endsWith(".txt") ? pendingExportName : pendingExportName + ".txt");
        try {
            startActivityForResult(intent, REQ_EXPORT);
        } catch (Exception e) {
            pendingExportName = "";
            pendingExportContent = "";
            Toast.makeText(this, "无法打开文件保存窗口，请稍后重试", Toast.LENGTH_LONG).show();
        }
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQ_EXPORT) return;
        if (resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            try (OutputStream os = getContentResolver().openOutputStream(uri)) {
                if (os == null) throw new Exception("无法写入文件");
                os.write(pendingExportContent.getBytes(StandardCharsets.UTF_8));
                os.flush();
                Toast.makeText(this, "已导出到所选位置", Toast.LENGTH_LONG).show();
            } catch (Exception e) {
                Toast.makeText(this, "导出失败，请重试", Toast.LENGTH_LONG).show();
            }
        }
        pendingExportName = "";
        pendingExportContent = "";
    }

    private String safeFileName(String raw) {
        String s = raw == null ? "" : raw.trim();
        if (s.isEmpty()) s = "未命名模板";
        s = s.replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_");
        if (s.length() > 28) s = s.substring(0, 28);
        return s;
    }

    private String stamp() {
        return new SimpleDateFormat("yyyyMMdd_HHmm", Locale.CHINA).format(new Date());
    }

    private void addCard(LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottomDp);
        parent.addView(child, lp);
    }
}
