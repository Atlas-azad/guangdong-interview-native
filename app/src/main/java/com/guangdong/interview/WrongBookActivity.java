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
import android.widget.Toast;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class WrongBookActivity extends Activity {
    private DataStore store;
    private ScrollView scrollView;
    private LinearLayout pageHost;
    private String filterCategory = "all";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        store = DataStore.get(this);
        store.load();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "错题本", true, this::finish));
        scrollView = new ScrollView(this);
        Ui.pageBg(scrollView);
        pageHost = Ui.page(this);
        pageHost.setBackgroundColor(Color.TRANSPARENT);
        scrollView.addView(pageHost);
        root.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    @Override protected void onResume() { super.onResume(); render(); }

    private void render() {
        final int keepY = scrollView == null ? 0 : scrollView.getScrollY();
        pageHost.removeAllViews();
        LinearLayout p = pageHost;

        List<Models.WrongEntry> all = store.wrongEntries();
        List<Models.WrongEntry> list = new ArrayList<>();
        Set<String> cats = new LinkedHashSet<>();
        for (Models.WrongEntry w : all) {
            if (w.question == null) continue;
            cats.add(w.question.category);
        }
        if (!"all".equals(filterCategory) && !cats.contains(filterCategory)) filterCategory = "all";
        for (Models.WrongEntry w : all) {
            if (w.question == null) continue;
            if ("all".equals(filterCategory) || filterCategory.equals(w.question.category)) list.add(w);
        }

        LinearLayout summary = Ui.softCard(this);
        summary.setOrientation(LinearLayout.HORIZONTAL);
        summary.setGravity(Gravity.CENTER_VERTICAL);
        summary.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        summary.addView(Ui.iconTile(this, R.drawable.ic_history, Ui.ORANGE_LIGHT, Ui.ORANGE, 38, 11));
        LinearLayout st = new LinearLayout(this);
        st.setOrientation(LinearLayout.VERTICAL);
        st.setPadding(Ui.dp(this, 11), 0, 0, 0);
        st.addView(Ui.titleText(this, "共 " + all.size() + " 道错题", 15, Ui.TEXT));
        TextView ss = Ui.text(this, "评分低于 60 分自动收录；重练达到 75 分连续 2 次自动移出", 11, Ui.MUTED, false);
        ss.setPadding(0, Ui.dp(this, 2), 0, 0);
        ss.setLineSpacing(Ui.dp(this, 3), 1f);
        st.addView(ss);
        summary.addView(st, new LinearLayout.LayoutParams(0, -2, 1));
        addCard(p, summary, 12);

        if (!cats.isEmpty()) {
            FlowLayout filterRow = Ui.flow(this);
            filterRow.setGaps(8, 6);
            List<String> labels = new ArrayList<>();
            List<String> values = new ArrayList<>();
            labels.add("全部"); values.add("all");
            for (String c : cats) { if (c != null && !c.isEmpty()) { labels.add(c); values.add(c); } }
            for (int i = 0; i < labels.size(); i++) {
                final String val = values.get(i);
                boolean active = filterCategory.equals(val);
                TextView chip = Ui.text(this, labels.get(i), 12, active ? Color.WHITE : Ui.TEXT_SOFT, active);
                chip.setGravity(Gravity.CENTER);
                chip.setMinHeight(Ui.dp(this, 36));
                chip.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
                chip.setBackground(active ? Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 999, this) : Ui.rounded(Ui.SECONDARY, 999, this));
                chip.setClickable(true);
                chip.setOnClickListener(v -> { filterCategory = val; render(); });
                filterRow.addFlow(chip, 0, 0);
            }
            p.addView(filterRow, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 10)));
        }

        if (list.isEmpty()) {
            LinearLayout empty = Ui.card(this);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.setPadding(Ui.dp(this, 18), Ui.dp(this, 28), Ui.dp(this, 18), Ui.dp(this, 26));
            empty.addView(Ui.iconTile(this, R.drawable.ic_check, Ui.GREEN_LIGHT, Ui.GREEN, 54, 999));
            TextView et = Ui.titleText(this, all.isEmpty() ? "还没有错题" : "这个题型没有错题", 17, Ui.TEXT);
            et.setGravity(Gravity.CENTER);
            et.setPadding(0, Ui.dp(this, 12), 0, 0);
            empty.addView(et);
            TextView ed = Ui.text(this, all.isEmpty() ? "提交评分低于 60 分会自动加入，也可以在题目详情页手动加入。" : "切换其他题型看看。", 13, Ui.MUTED, false);
            ed.setGravity(Gravity.CENTER);
            ed.setPadding(Ui.dp(this, 8), Ui.dp(this, 6), Ui.dp(this, 8), 0);
            ed.setLineSpacing(Ui.dp(this, 4), 1f);
            empty.addView(ed);
            addCard(p, empty, 12);
        } else {
            for (Models.WrongEntry w : list) addCard(p, wrongCard(w), 10);
        }
        scrollView.post(() -> scrollView.scrollTo(0, keepY));
    }

    private View wrongCard(final Models.WrongEntry w) {
        final Models.Question q = w.question;
        LinearLayout c = Ui.card(this);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 12));
        c.setClickable(true);
        c.setFocusable(true);

        FlowLayout meta = Ui.flow(this);
        meta.setGaps(6, 5);
        meta.addFlow(Ui.tag(this, q.category == null || q.category.isEmpty() ? "面试题" : q.category, Ui.BLUE_SOFT, Ui.BLUE), 0, 0);
        if (q.year > 0) meta.addFlow(Ui.tag(this, q.year + "年", Ui.SECONDARY, Ui.MUTED), 0, 0);
        meta.addFlow(Ui.tag(this, "错 " + w.wrongCount + " 次", Ui.SEAL_SOFT, Ui.RED), 0, 0);
        if (w.streak > 0) meta.addFlow(Ui.tag(this, "已连续答对 " + w.streak + "/2 次", Ui.GREEN_LIGHT, Ui.GREEN), 0, 0);
        c.addView(meta, new LinearLayout.LayoutParams(-1, -2));

        TextView title = Ui.text(this, q.title, 15, Ui.TEXT, true);
        title.setMaxLines(3);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setLineSpacing(Ui.dp(this, 5), 1f);
        title.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 6));
        c.addView(title);

        String reason = w.reason == null || w.reason.isEmpty() ? "手动加入" : w.reason;
        TextView sub = Ui.text(this, "加入原因：" + reason + " · " + Ui.formatDateTime(w.updatedAt), 11, Ui.MUTED, false);
        sub.setPadding(0, 0, 0, Ui.dp(this, 9));
        c.addView(sub);

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER_VERTICAL);
        TextView remove = Ui.smallButton(this, "移出错题本", false);
        remove.setTextColor(Ui.MUTED);
        remove.setBackground(Ui.bordered(Color.WHITE, Color.parseColor("#D8E0EC"), 999, 1, this));
        remove.setOnClickListener(v -> {
            store.removeWrong(q.id);
            Toast.makeText(this, "已移出错题本", Toast.LENGTH_SHORT).show();
            render();
        });
        actions.addView(remove, new LinearLayout.LayoutParams(Ui.dp(this, 104), -2));
        View spacer = new View(this);
        actions.addView(spacer, new LinearLayout.LayoutParams(0, 1, 1));
        TextView detail = Ui.smallButton(this, "看解析", false);
        detail.setOnClickListener(v -> startActivity(new Intent(this, QuestionDetailActivity.class).putExtra("qid", q.id)));
        actions.addView(detail, new LinearLayout.LayoutParams(Ui.dp(this, 82), -2));
        TextView practice = Ui.smallButton(this, "重练", true);
        practice.setOnClickListener(v -> LaunchGuard.openAnswer(this, new Intent(this, AnswerActivity.class).putExtra("qid", q.id).putExtra("mode", "single")));
        LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(Ui.dp(this, 82), -2);
        plp.leftMargin = Ui.dp(this, 8);
        actions.addView(practice, plp);
        c.addView(actions);

        c.setOnClickListener(v -> startActivity(new Intent(this, QuestionDetailActivity.class).putExtra("qid", q.id)));
        return c;
    }

    private void addCard(LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottomDp);
        parent.addView(child, lp);
    }
}