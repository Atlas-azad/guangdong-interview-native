package com.guangdong.interview;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.ActionMode;
import android.view.Gravity;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class QuestionDetailActivity extends Activity {
    private DataStore store;
    private Models.Question q;
    private boolean[] fav;
    private boolean[] wrong;
    private Runnable renderFav, renderWrong;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        store = DataStore.get(this);
        store.load();
        final String qid = getIntent().getStringExtra("qid");
        q = store.question(qid);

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
        FlowLayout tags = Ui.flow(this);
        tags.setGaps(6, 6);
        tags.addFlow(Ui.tag(this, q.category, Ui.BLUE_SOFT, Ui.BLUE), 0, 0);
        addTag(tags, q.examType, Ui.SECONDARY, Ui.TEXT_SOFT);
        addTag(tags, q.province, Ui.SEAL_SOFT, Ui.SEAL);
        if (q.year > 0) addTag(tags, q.year + "年", Ui.SECONDARY, Ui.MUTED);
        if (q.duration != null && !q.duration.isEmpty()) addTag(tags, "参考 " + q.duration, Ui.SECONDARY, Ui.MUTED);
        head.addView(tags, new LinearLayout.LayoutParams(-1, -2));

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

        // 收藏 + 练习按钮
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER_VERTICAL);

        fav = new boolean[]{store.isFavorite(q.id)};
        LinearLayout favBtn = new LinearLayout(this);
        favBtn.setOrientation(LinearLayout.HORIZONTAL);
        favBtn.setGravity(Gravity.CENTER);
        favBtn.setMinimumHeight(Ui.dp(this, 46));
        favBtn.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        favBtn.setClickable(true);
        favBtn.setFocusable(true);
        ImageView favIcon = Ui.icon(this, R.drawable.ic_star_border, 18, Ui.BLUE);
        favBtn.addView(favIcon, new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18)));
        TextView favLabel = Ui.text(this, "收藏本题", 14, Ui.BLUE_DARK, true);
        favLabel.setSingleLine(true);
        favBtn.addView(favLabel, Ui.lpMargins(-2, -2, Ui.dp(this, 6), 0, 0, 0));
        renderFav = () -> {
            boolean on = fav[0];
            favIcon.setImageResource(on ? R.drawable.ic_star : R.drawable.ic_star_border);
            favIcon.setColorFilter(on ? Ui.ORANGE : Ui.BLUE);
            favLabel.setText(on ? "已收藏" : "收藏本题");
            favLabel.setTextColor(on ? Ui.ORANGE : Ui.BLUE_DARK);
            favBtn.setBackground(on
                    ? Ui.bordered(Ui.ORANGE_LIGHT, Color.parseColor("#F2C98C"), 999, 1, this)
                    : Ui.bordered(Color.WHITE, Color.parseColor("#C9D7F7"), 999, 1, this));
        };
        renderFav.run();
        favBtn.setOnClickListener(v -> {
            fav[0] = store.toggleFavorite(q.id);
            renderFav.run();
            Toast.makeText(this, fav[0] ? "已收藏这道题" : "已取消收藏", Toast.LENGTH_SHORT).show();
        });
        actionRow.addView(favBtn, new LinearLayout.LayoutParams(Ui.dp(this, 116), -2));

        TextView practice = Ui.button(this, "开始单题练习", true);
        practice.setOnClickListener(v -> LaunchGuard.openAnswer(this, new Intent(this, AnswerActivity.class).putExtra("qid", q.id).putExtra("mode", "single")));
        LinearLayout.LayoutParams practiceLp = new LinearLayout.LayoutParams(0, -2, 1);
        practiceLp.leftMargin = Ui.dp(this, 10);
        actionRow.addView(practice, practiceLp);
        head.addView(actionRow, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 14), 0, 0));

        wrong = new boolean[]{store.isWrong(q.id)};
        TextView wrongBtn = Ui.smallButton(this, "", false);
        wrongBtn.setGravity(Gravity.CENTER);
        renderWrong = () -> {
            boolean on = wrong[0];
            wrongBtn.setText(on ? "已加入错题本 · 点击移出" : "加入错题本 · 重练达标后自动移出");
            wrongBtn.setTextColor(on ? Ui.ORANGE : Ui.BLUE_DARK);
            wrongBtn.setBackground(on
                    ? Ui.bordered(Ui.ORANGE_LIGHT, Color.parseColor("#F2C98C"), 999, 1, this)
                    : Ui.bordered(Color.WHITE, Color.parseColor("#C9D7F7"), 999, 1, this));
        };
        renderWrong.run();
        wrongBtn.setOnClickListener(v -> {
            wrong[0] = store.toggleWrong(q.id, "题目详情页手动加入") == 1;
            renderWrong.run();
            Toast.makeText(this, wrong[0] ? "已加入错题本" : "已移出错题本", Toast.LENGTH_SHORT).show();
        });
        head.addView(wrongBtn, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 9), 0, 0));
        addBottom(p, head, 12);

        // 参考要点（默认折叠）
        if (!q.referencePoints.isEmpty()) {
            LinearLayout points = Ui.card(this);
            points.setPadding(Ui.dp(this, 15), Ui.dp(this, 12), Ui.dp(this, 15), Ui.dp(this, 12));
            points.setClickable(true);
            points.setFocusable(true);
            LinearLayout pointsHead = new LinearLayout(this);
            pointsHead.setOrientation(LinearLayout.HORIZONTAL);
            pointsHead.setGravity(Gravity.CENTER_VERTICAL);
            pointsHead.addView(Ui.titleText(this, "参考要点", 16, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1));
            TextView pHint = Ui.text(this, "点击展开", 11, Ui.MUTED, false);
            pointsHead.addView(pHint, new LinearLayout.LayoutParams(-2, -2));
            ImageView pChevron = Ui.icon(this, R.drawable.ic_chevron_down, 18, Color.parseColor("#8292A8"));
            pointsHead.addView(pChevron, Ui.lpMargins(Ui.dp(this, 18), Ui.dp(this, 18), Ui.dp(this, 4), 0, 0, 0));
            points.addView(pointsHead);

            LinearLayout pointsBody = new LinearLayout(this);
            pointsBody.setOrientation(LinearLayout.VERTICAL);
            pointsBody.setVisibility(View.GONE);
            for (String pt : q.referencePoints) {
                TextView t = Ui.text(this, "• " + pt, 13, Ui.TEXT_SOFT, false);
                t.setLineSpacing(Ui.dp(this, 5), 1f);
                t.setPadding(0, Ui.dp(this, 8), 0, 0);
                pointsBody.addView(t);
            }
            points.addView(pointsBody);
            points.setOnClickListener(v -> {
                boolean opening = pointsBody.getVisibility() != View.VISIBLE;
                pointsBody.setVisibility(opening ? View.VISIBLE : View.GONE);
                pHint.setText(opening ? "点击收起" : "点击展开");
                pChevron.setRotation(opening ? 180f : 0f);
            });
            addBottom(p, points, 12);
        }

        // 参考答案与解析（默认折叠）
        LinearLayout answerHead = Ui.card(this);
        answerHead.setOrientation(LinearLayout.HORIZONTAL);
        answerHead.setGravity(Gravity.CENTER_VERTICAL);
        answerHead.setPadding(Ui.dp(this, 15), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 13));
        answerHead.setClickable(true);
        answerHead.setFocusable(true);
        answerHead.addView(Ui.iconTile(this, R.drawable.ic_book, Ui.BLUE_SOFT, Ui.BLUE, 38, 11));
        LinearLayout refTexts = new LinearLayout(this);
        refTexts.setOrientation(LinearLayout.VERTICAL);
        refTexts.setPadding(Ui.dp(this, 11), 0, 0, 0);
        refTexts.addView(Ui.titleText(this, "参考答案与解析", 16, Ui.TEXT));
        TextView refHint = Ui.text(this, "先独立思考，点击展开查看", 11, Ui.MUTED, false);
        refHint.setPadding(0, Ui.dp(this, 2), 0, 0);
        refTexts.addView(refHint);
        answerHead.addView(refTexts, new LinearLayout.LayoutParams(0, -2, 1));
        ImageView refChevron = Ui.icon(this, R.drawable.ic_chevron_down, 18, Color.parseColor("#8292A8"));
        answerHead.addView(refChevron, new LinearLayout.LayoutParams(Ui.dp(this, 18), Ui.dp(this, 18)));

        LinearLayout answerBody = new LinearLayout(this);
        answerBody.setOrientation(LinearLayout.VERTICAL);
        answerBody.setVisibility(View.GONE);
        String[][] parts = {
                {"一", "审题分析", q.answer.analysis, "#2563EB", "#EAF0FE"},
                {"二", "答题思路", q.answer.approach, "#0891B2", "#E6F7FA"},
                {"三", "参考答案", q.answer.answer, "#16845B", "#E8F7EF"},
                {"四", "亮点与易失分点", q.answer.tips, "#C56A07", "#FFF4E5"}
        };
        LinearLayout excerptTip = Ui.softCard(this);
        excerptTip.setPadding(Ui.dp(this, 12), Ui.dp(this, 9), Ui.dp(this, 12), Ui.dp(this, 9));
        TextView excerptTipText = Ui.text(this, "划词摘抄：长按选中答案里的好句，点「加入摘抄」；也可以点每段右上角「摘抄本段」。", 11.5f, Ui.MUTED, false);
        excerptTipText.setLineSpacing(Ui.dp(this, 4), 1f);
        excerptTip.addView(excerptTipText);
        answerBody.addView(excerptTip, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 10)));
        for (String[] part : parts) {
            LinearLayout card = answerCard(part[0], part[1], part[2], Color.parseColor(part[3]), Color.parseColor(part[4]));
            LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-1, -2);
            clp.bottomMargin = Ui.dp(this, 10);
            answerBody.addView(card, clp);
        }
        answerHead.setOnClickListener(v -> {
            boolean opening = answerBody.getVisibility() != View.VISIBLE;
            answerBody.setVisibility(opening ? View.VISIBLE : View.GONE);
            refHint.setText(opening ? "点击收起答案与解析" : "先独立思考，点击展开查看");
            refChevron.setRotation(opening ? 180f : 0f);
        });
        addBottom(p, answerHead, 10);
        p.addView(answerBody, new LinearLayout.LayoutParams(-1, -2));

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

    private void addTag(FlowLayout parent, String text, int bg, int color) {
        if (text == null || text.trim().isEmpty()) return;
        parent.addFlow(Ui.tag(this, text, bg, color), 0, 0);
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
        String cleanBody = body == null || body.trim().isEmpty() ? "暂无内容" : body.trim();
        if (!"暂无内容".equals(cleanBody)) {
            TextView clipBtn = Ui.text(this, "摘抄本段", 11, accent, true);
            clipBtn.setGravity(Gravity.CENTER);
            clipBtn.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 6));
            clipBtn.setBackground(Ui.rounded(Color.WHITE, 999, this));
            clipBtn.setClickable(true);
            clipBtn.setFocusable(true);
            clipBtn.setOnClickListener(v -> ExcerptHelper.showSaveDialog(this, store, q, title, cleanBody));
            header.addView(tt, new LinearLayout.LayoutParams(0, -2, 1));
            header.addView(clipBtn, new LinearLayout.LayoutParams(-2, -2));
        } else {
            header.addView(tt, new LinearLayout.LayoutParams(0, -2, 1));
        }
        card.addView(header, Ui.lpMargins(-1, -2, 0, 0, 0, 0));
        TextView b = Ui.text(this, cleanBody, 14, Ui.TEXT_SOFT, false);
        b.setLineSpacing(Ui.dp(this, 6), 1f);
        b.setTextIsSelectable(true);
        b.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 14));
        if (!"暂无内容".equals(cleanBody)) attachExcerptSelection(b, title, cleanBody);
        card.addView(b);
        return card;
    }

    /** 在系统“复制/全选”旁增加“加入摘抄”，把用户划选的文字保存到我的摘抄。 */
    private void attachExcerptSelection(TextView tv, String section, String fullText) {
        final int menuId = 0x7f0fe001;
        tv.setCustomSelectionActionModeCallback(new ActionMode.Callback() {
            @Override public boolean onCreateActionMode(ActionMode mode, Menu menu) {
                MenuItem item = menu.add(Menu.NONE, menuId, 100, "加入摘抄");
                item.setShowAsAction(MenuItem.SHOW_AS_ACTION_ALWAYS);
                return true;
            }
            @Override public boolean onPrepareActionMode(ActionMode mode, Menu menu) { return false; }
            @Override public boolean onActionItemClicked(ActionMode mode, MenuItem item) {
                if (item.getItemId() != menuId) return false;
                int start = tv.getSelectionStart();
                int end = tv.getSelectionEnd();
                if (start > end) { int tmp = start; start = end; end = tmp; }
                if (start < 0 || end <= start || end > tv.getText().length()) {
                    Toast.makeText(QuestionDetailActivity.this, "请先长按选中要摘抄的文字", Toast.LENGTH_SHORT).show();
                    return true;
                }
                String picked = tv.getText().subSequence(start, end).toString().trim();
                mode.finish();
                if (picked.isEmpty()) {
                    Toast.makeText(QuestionDetailActivity.this, "选中的内容为空，请重新选择", Toast.LENGTH_SHORT).show();
                } else {
                    ExcerptHelper.showSaveDialog(QuestionDetailActivity.this, store, q, section, picked);
                }
                return true;
            }
            @Override public void onDestroyActionMode(ActionMode mode) {}
        });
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

    @Override protected void onResume() {
        super.onResume();
        // 从练习/报告返回后，错题本可能已自动加入或移出，这里同步真实状态。
        if (store != null && q != null && fav != null && wrong != null) {
            fav[0] = store.isFavorite(q.id);
            wrong[0] = store.isWrong(q.id);
            if (renderFav != null) renderFav.run();
            if (renderWrong != null) renderWrong.run();
        }
    }

    private void addBottom(LinearLayout p, LinearLayout v, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottom);
        p.addView(v, lp);
    }
}