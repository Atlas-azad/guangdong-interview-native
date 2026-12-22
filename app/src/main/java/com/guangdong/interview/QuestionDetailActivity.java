package com.guangdong.interview;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class QuestionDetailActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state); getWindow().setStatusBarColor(Ui.BLUE_DARK); DataStore store = DataStore.get(this); store.load(); Models.Question q = store.question(getIntent().getStringExtra("qid"));
        LinearLayout root = new LinearLayout(this); root.setOrientation(LinearLayout.VERTICAL); root.setBackgroundColor(Ui.BG); root.addView(Ui.topBar(this, "题目与解析", true, this::finish));
        if (q == null) { TextView t = Ui.text(this, "未找到这道题，可能数据未正确载入。", 15, Ui.MUTED, false); t.setGravity(android.view.Gravity.CENTER); root.addView(t, new LinearLayout.LayoutParams(-1, 0, 1)); setContentView(root); return; }
        ScrollView sv = new ScrollView(this); sv.setBackgroundColor(Ui.BG); LinearLayout p = Ui.page(this);
        LinearLayout head = Ui.card(this); head.addView(Ui.text(this, q.category + " · " + q.examType, 12, Ui.BLUE_DARK, true));
        TextView title = Ui.text(this, q.title, 19, Ui.TEXT, true); title.setLineSpacing(Ui.dp(this, 5), 1f); title.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8)); head.addView(title);
        head.addView(Ui.text(this, q.source + (q.year > 0 ? " · " + q.year + " 年" : "") + (q.duration.isEmpty() ? "" : " · 建议 " + q.duration), 12, Ui.MUTED, false));
        p.addView(head, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));
        if (q.material != null && !q.material.trim().isEmpty()) p.addView(answerSection("材料", q.material, Color.parseColor("#7C3AED"), Color.parseColor("#F5F3FF")));
        p.addView(part("一", "审题分析", q.answer.analysis, "#2563EB")); p.addView(part("二", "答题思路", q.answer.approach, "#0891B2")); p.addView(part("三", "参考答案", q.answer.answer, "#059669")); p.addView(part("四", "亮点与易失分点", q.answer.tips, "#D97706"));
        TextView practice = Ui.button(this, "立即练习这道题", true); practice.setOnClickListener(v -> startActivity(new Intent(this, AnswerActivity.class).putExtra("qid", q.id).putExtra("mode", "single"))); p.addView(practice, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 4), 0, 0));
        sv.addView(p); root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1)); setContentView(root);
    }
    private View part(String index, String name, String body, String colorHex) { return answerSection(index + "、" + name, body == null ? "" : body, Color.parseColor(colorHex), Color.parseColor("#F8FAFC")); }
    private View answerSection(String title, String body, int accent, int headerBg) {
        LinearLayout card = Ui.card(this); card.setPadding(0, 0, 0, 0); TextView h = Ui.text(this, title, 16, accent, true); h.setPadding(Ui.dp(this, 16), Ui.dp(this, 12), Ui.dp(this, 16), Ui.dp(this, 12)); h.setBackgroundColor(headerBg); card.addView(h);
        TextView b = Ui.text(this, body == null || body.trim().isEmpty() ? "暂无内容" : body.trim(), 15, Ui.TEXT, false); b.setLineSpacing(Ui.dp(this, 6), 1f); b.setTextIsSelectable(true); b.setPadding(Ui.dp(this, 16), Ui.dp(this, 13), Ui.dp(this, 16), Ui.dp(this, 16)); card.addView(b);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2); lp.bottomMargin = Ui.dp(this, 12); card.setLayoutParams(lp); return card;
    }
}
