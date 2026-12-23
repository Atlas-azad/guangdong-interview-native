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

import java.util.List;

public class ProfileActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        DataStore store = DataStore.get(this);
        store.load();
        Models.Stats stats = store.stats();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "个人资料", true, this::finish));

        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);

        LinearLayout profile = new LinearLayout(this);
        profile.setOrientation(LinearLayout.HORIZONTAL);
        profile.setGravity(Gravity.CENTER_VERTICAL);
        profile.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        profile.setBackground(Ui.gradient(Color.parseColor("#E3EDFF"), Color.parseColor("#F4F8FF"), GradientDrawable.Orientation.TL_BR, 20, this));
        LinearLayout avatar = Ui.iconTile(this, R.drawable.ic_user, Color.parseColor("#D5E3F8"), Color.parseColor("#5F7290"), 64, 999);
        profile.addView(avatar, new LinearLayout.LayoutParams(Ui.dp(this, 64), Ui.dp(this, 64)));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(Ui.dp(this, 14), 0, 0, 0);
        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        nameRow.addView(Ui.titleText(this, "本地学习者", 20, Ui.TEXT));
        TextView chip = Ui.tag(this, "备考中", Ui.BLUE, Color.WHITE);
        nameRow.addView(chip, Ui.lpMargins(-2, -2, Ui.dp(this, 8), 0, 0, 0));
        info.addView(nameRow);
        TextView sub = Ui.text(this, "无需登录 · 数据只保存在本机", 12, Ui.MUTED, false);
        sub.setPadding(0, Ui.dp(this, 4), 0, 0);
        info.addView(sub);
        info.addView(Ui.text(this, "每天开口练一题", 12, Ui.MUTED, false));
        profile.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        addBottom(p, profile, 12);

        // 学习数据
        LinearLayout data = Ui.card(this);
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.iconTile(this, R.drawable.ic_chart, Ui.BLUE_SOFT, Ui.BLUE, 38, 11));
        TextView title = Ui.titleText(this, "学习数据", 16, Ui.TEXT);
        title.setPadding(Ui.dp(this, 10), 0, 0, 0);
        head.addView(title);
        data.addView(head);
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        grid.setPadding(0, Ui.dp(this, 12), 0, 0);
        String[][] items = {
                {String.valueOf(stats.count), "练习场次"},
                {stats.count == 0 ? "—" : String.valueOf(stats.avg), "平均分"},
                {String.valueOf(stats.learned), "已学题数"},
                {Ui.formatDurationShort(stats.totalSec), "累计练习"}
        };
        for (int r = 0; r < 2; r++) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int c = 0; c < 2; c++) {
                int i = r * 2 + c;
                LinearLayout box = new LinearLayout(this);
                box.setOrientation(LinearLayout.VERTICAL);
                box.setBackground(Ui.rounded(Color.parseColor("#F2F5FA"), 14, this));
                box.setPadding(Ui.dp(this, 13), Ui.dp(this, 12), Ui.dp(this, 13), Ui.dp(this, 12));
                TextView v = Ui.text(this, items[i][0], 21, i == 1 ? Ui.BLUE : Ui.TEXT, true);
                box.addView(v);
                TextView l = Ui.text(this, items[i][1], 11, Ui.MUTED, false);
                l.setPadding(0, Ui.dp(this, 3), 0, 0);
                box.addView(l);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
                if (c == 1) lp.leftMargin = Ui.dp(this, 8);
                row.addView(box, lp);
            }
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(-1, -2);
            if (r > 0) rlp.topMargin = Ui.dp(this, 8);
            grid.addView(row, rlp);
        }
        data.addView(grid);
        addBottom(p, data, 12);

        // 最近练习
        LinearLayout recent = Ui.card(this);
        recent.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        LinearLayout recentHead = new LinearLayout(this);
        recentHead.setGravity(Gravity.CENTER_VERTICAL);
        recentHead.addView(Ui.titleText(this, "最近练习", 16, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1));
        TextView allLink = Ui.text(this, "全部 ›", 12, Ui.BLUE, true);
        allLink.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 4), Ui.dp(this, 4));
        allLink.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class).putExtra("switch_tab", 3)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
            finish();
        });
        recentHead.addView(allLink);
        recent.addView(recentHead);
        List<Models.Attempt> list = store.attempts(4);
        if (list.isEmpty()) {
            TextView empty = Ui.text(this, "还没有练习记录，去题库挑一题开始吧。", 13, Ui.MUTED, false);
            empty.setPadding(0, Ui.dp(this, 12), 0, Ui.dp(this, 6));
            recent.addView(empty);
        } else {
            for (Models.Attempt a : list) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 10));
                row.addView(Ui.iconTile(this, R.drawable.ic_clock, Ui.BLUE_SOFT, Ui.BLUE, 34, 10));
                LinearLayout col = new LinearLayout(this);
                col.setOrientation(LinearLayout.VERTICAL);
                col.setPadding(Ui.dp(this, 10), 0, 0, 0);
                String mode = "exam".equals(a.mode) ? "全真模拟" : "mock".equals(a.mode) ? "整套模拟" : "continue".equals(a.mode) ? "继续练习" : "单题练习";
                col.addView(Ui.text(this, mode + " · " + a.totalScore + " 分", 11, Ui.BLUE, true));
                TextView t = Ui.text(this, a.title, 13, Ui.TEXT, true);
                t.setMaxLines(1);
                t.setEllipsize(android.text.TextUtils.TruncateAt.END);
                col.addView(t);
                col.addView(Ui.text(this, Ui.formatDateTime(a.createdAt), 10.5f, Ui.MUTED, false));
                row.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
                row.addView(Ui.icon(this, R.drawable.ic_chevron_right, 17, Color.parseColor("#94A3B8")));
                row.setClickable(true);
                row.setFocusable(true);
                row.setOnClickListener(v -> startActivity(new Intent(this, ReportActivity.class).putExtra("record_id", a.id)));
                recent.addView(row);
            }
        }
        addBottom(p, recent, 12);

        // 我的收藏
        LinearLayout favCard = Ui.card(this);
        favCard.setOrientation(LinearLayout.HORIZONTAL);
        favCard.setGravity(Gravity.CENTER_VERTICAL);
        favCard.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 13));
        favCard.addView(Ui.iconTile(this, R.drawable.ic_star, Ui.ORANGE_LIGHT, Ui.ORANGE, 38, 11));
        LinearLayout favTexts = new LinearLayout(this);
        favTexts.setOrientation(LinearLayout.VERTICAL);
        favTexts.setPadding(Ui.dp(this, 11), 0, 0, 0);
        favTexts.addView(Ui.titleText(this, "我的收藏", 15, Ui.TEXT));
        TextView favSub = Ui.text(this, "已收藏 " + store.favoriteCount() + " 道题", 11, Ui.MUTED, false);
        favSub.setPadding(0, Ui.dp(this, 2), 0, 0);
        favTexts.addView(favSub);
        favCard.addView(favTexts, new LinearLayout.LayoutParams(0, -2, 1));
        favCard.addView(Ui.icon(this, R.drawable.ic_chevron_right, 18, Color.parseColor("#94A3B8")));
        favCard.setOnClickListener(v -> startActivity(new Intent(this, FavoritesActivity.class)));
        addBottom(p, favCard, 12);

        TextView all = Ui.button(this, "查看全部练习记录", true);
        all.setOnClickListener(v -> {
            Intent i = new Intent(this, MainActivity.class).putExtra("switch_tab", 3)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(i);
            finish();
        });
        addBottom(p, all, 8);

        sv.addView(p);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private void addBottom(LinearLayout p, View v, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottom);
        p.addView(v, lp);
    }
}