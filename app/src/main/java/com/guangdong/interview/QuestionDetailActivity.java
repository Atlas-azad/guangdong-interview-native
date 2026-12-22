package com.guangdong.interview;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class QuestionDetailActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        DataStore store = DataStore.get(this);
        store.load();
        final String qid = getIntent().getStringExtra("qid");
        final Models.Question q = store.question(qid);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "题目详情", true, this::finish));

        if (q == null) {
            TextView t = Ui.text(this, "未找到这道题，可能数据未正确载入。", 15, Ui.MUTED, false);
            t.setGravity(Gravity.CENTER);
            root.addView(t, new LinearLayout.LayoutParams(-1, 0, 1));
            setContentView(root);
            return;
        }

        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);

        LinearLayout head = Ui.card(this);
        head.setPadding(Ui.dp(this, 15), Ui.dp(this, 14), Ui.dp(this, 15), Ui.dp(this, 14));
        LinearLayout tags = new LinearLayout(this);
        tags.setOrientation(LinearLayout.HORIZONTAL);
        tags.addView(Ui.tag(this, q.category, Ui.BLUE_SOFT, Ui.BLUE));
        addTag(tags, q.examType, Ui.SECONDARY, Ui.TEXT_SOFT);
        addTag(tags, q.province, Ui.SEAL_SOFT, Ui.SEAL);
        if (q.year > 0) addTag(tags, q.year + "年", Ui.SECONDARY, Ui.MUTED);
        if (q.duration != null && !q.duration.isEmpty()) addTag(tags, "参考 " + q.duration, Ui.SECONDARY, Ui.MUTED);
        HorizontalScrollView hs = new HorizontalScrollView(this);
        hs.setHorizontalScrollBarEnabled(false);
        hs.addView(tags);
        head.addView(hs, new LinearLayout.LayoutParams(-1, -2));

        TextView source = Ui.text(this, "来源：" + q.source, 11, Ui.MUTED, false);
        source.setPadding(0, Ui.dp(this, 8), 0, 0);
        head.addView(source);

        if (q.material != null && !q.material.trim().isEmpty()) {
            LinearLayout mat = Ui.softCard(this);
            mat.setPadding(Ui.dp(this, 13), Ui.dp(this, 11), Ui.dp(this, 13), Ui.dp(this, 12));
            mat.addView(Ui.text(this, "材料", 12, Ui.BLUE, true));
            TextView mb = Ui.text(this, q.material.trim(), 14, Ui.TEXT_SOFT, false);
            mb.setLineSpacing(Ui.dp(this, 5), 1f);
            mb.setPadding(0, Ui.dp(this, 6), 0, 0);
            mb.setTextIsSelectable(true);
            mat.addView(mb);
            head.addView(mat, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 12), 0, 0));
        }

        TextView title = Ui.text(this, q.title, 19, Ui.TEXT, true);
        title.setLineSpacing(Ui.dp(this, 8), 1f);
        title.setTextIsSelectable(true);
        title.setPadding(0, Ui.dp(this, 13), 0, Ui.dp(this, 14));
        head.addView(title);

        View sep = Ui.divider(this);
        head.addView(sep, new LinearLayout.LayoutParams(-1, Ui.dp(this, 1)));
        TextView practice = Ui.button(this, "开始单题练习", true);
        practice.setOnClickListener(v -> startActivity(new Intent(this, AnswerActivity.class).putExtra("qid", q.id).putExtra("mode", "single")));
        head.addView(practice, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 14), 0, 0));
        addBottom(p, head, 12);

        // 参考要点
        if (!q.referencePoints.isEmpty()) {
            LinearLayout points = Ui.card(this);
            points.addView(Ui.titleText(this, "参考要点", 16, Ui.TEXT));
            for (String pt : q.referencePoints) {
                TextView t = Ui.text(this, "• " + pt, 13, Ui.TEXT_SOFT, false);
                t.setPadding(0, Ui.dp(this, 7), 0, 0);
                points.addView(t);
            }
            addBottom(p, points, 12);
        }

        // 参考答案四段式
        TextView refTitle = Ui.text(this, "参考答案与解析", 13, Ui.TEXT, true);
        refTitle.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 8));
        p.addView(refTitle);
        String[][] parts = {
                {"一", "审题分析", q.answer.analysis, "#2563EB", "#EAF0FE"},
                {"二", "答题思路", q.answer.approach, "#0891B2", "#E6F7FA"},
                {"三", "参考答案", q.answer.answer, "#16845B", "#E8F7EF"},
                {"四", "亮点与易失分点", q.answer.tips, "#C56A07", "#FFF4E5"}
        };
        for (String[] part : parts) {
            addBottom(p, answerCard(part[0], part[1], part[2], Color.parseColor(part[3]), Color.parseColor(part[4])), 10);
        }

        // 评分标准
        LinearLayout scoreCard = Ui.card(this);
        scoreCard.addView(Ui.titleText(this, "本题评分标准", 16, Ui.TEXT));
        TextView scoreSub = Ui.text(this, "内容 60 分 · 表达 40 分 · 不评仪态表情", 11, Ui.MUTED, false);
        scoreSub.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 10));
        scoreCard.addView(scoreSub);
        addDimGroup(scoreCard, "内容与逻辑", 60, new String[][]{{"审题扣题", "12"}, {"要点完整", "15"}, {"逻辑结构", "15"}, {"对策落地", "12"}, {"价值导向", "6"}});
        addDimGroup(scoreCard, "语音表达", 40, new String[][]{{"流畅度", "15"}, {"节奏停顿", "10"}, {"自然度", "10"}, {"语气状态", "5"}});
        addBottom(p, scoreCard, 12);

        sv.addView(p);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private void addTag(LinearLayout parent, String text, int bg, int color) {
        if (text == null || text.trim().isEmpty()) return;
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, -2);
        lp.leftMargin = Ui.dp(this, 6);
        parent.addView(Ui.tag(this, text, bg, color), lp);
    }

    private LinearLayout answerCard(String index, String title, String body, int accent, int headerBg) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(Ui.bordered(Color.WHITE, Color.parseColor("#E4EAF3"), 16, 1, this));
        card.setElevation(Ui.dp(this, 1));
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setBackground(Ui.rounded(headerBg, 14, this));
        header.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
        TextView idx = Ui.text(this, index, 12, accent, true);
        idx.setBackground(Ui.rounded(Color.WHITE, 999, this));
        idx.setPadding(Ui.dp(this, 7), Ui.dp(this, 2), Ui.dp(this, 7), Ui.dp(this, 2));
        header.addView(idx);
        TextView tt = Ui.text(this, title, 14, accent, true);
        tt.setPadding(Ui.dp(this, 9), 0, 0, 0);
        header.addView(tt);
        card.addView(header, Ui.lpMargins(-1, -2, 0, 0, 0, 0));
        TextView b = Ui.text(this, body == null || body.trim().isEmpty() ? "暂无内容" : body.trim(), 14, Ui.TEXT_SOFT, false);
        b.setLineSpacing(Ui.dp(this, 6), 1f);
        b.setTextIsSelectable(true);
        b.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 14));
        card.addView(b);
        return card;
    }

    private void addDimGroup(LinearLayout parent, String label, int max, String[][] dims) {
        LinearLayout box = Ui.softCard(this);
        box.setPadding(Ui.dp(this, 12), Ui.dp(this, 11), Ui.dp(this, 12), Ui.dp(this, 11));
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.text(this, label, 13, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        head.addView(Ui.tag(this, max + " 分", Ui.BLUE_SOFT, Ui.BLUE));
        box.addView(head);
        for (int i = 0; i < dims.length; i++) {
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, Ui.dp(this, 7), 0, 0);
            row.addView(Ui.text(this, dims[i][0], 12, Ui.MUTED, false), new LinearLayout.LayoutParams(0, -2, 1));
            row.addView(Ui.text(this, dims[i][1] + " 分", 12, Ui.TEXT, true));
            box.addView(row);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 8);
        parent.addView(box, lp);
    }

    private void addBottom(LinearLayout p, LinearLayout v, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottom);
        p.addView(v, lp);
    }
}