package com.guangdong.interview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.List;

public class FavoritesActivity extends Activity {
    private DataStore store;
    private ScrollView scrollView;
    private LinearLayout pageHost;
    private String filterGroup = "all";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        store = DataStore.get(this);
        store.load();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "我的收藏", true, this::finish));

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
        scrollView.post(() -> scrollView.scrollTo(0, keepY));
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
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setLineSpacing(Ui.dp(this, 5), 1f);
        title.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 6));
        c.addView(title);

        if (q.source != null && !q.source.isEmpty()) {
            TextView src = Ui.text(this, q.source, 11, Ui.MUTED, false);
            src.setMaxLines(1);
            src.setEllipsize(android.text.TextUtils.TruncateAt.END);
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

    private void addCard(LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottomDp);
        parent.addView(child, lp);
    }
}