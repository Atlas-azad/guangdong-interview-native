package com.guangdong.interview;

import android.content.Context;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class Ui {
    private Ui() {}
    public static final int BLUE = Color.parseColor("#2563EB"), BLUE_DARK = Color.parseColor("#1D4ED8"), BLUE_LIGHT = Color.parseColor("#EFF6FF");
    public static final int BG = Color.parseColor("#F4F6FB"), TEXT = Color.parseColor("#111827"), MUTED = Color.parseColor("#6B7280"), BORDER = Color.parseColor("#E5E7EB");
    public static final int GREEN = Color.parseColor("#059669"), GREEN_LIGHT = Color.parseColor("#ECFDF5"), ORANGE = Color.parseColor("#D97706"), ORANGE_LIGHT = Color.parseColor("#FFF7ED"), RED = Color.parseColor("#DC2626");
    public static int dp(Context c, int v) { return Math.round(v * c.getResources().getDisplayMetrics().density); }
    public static void bg(View v, int color, float radiusDp) { GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(v.getContext(), (int) radiusDp)); v.setBackground(d); }
    public static void strokeBg(View v, int color, int strokeColor, float radiusDp, int strokeDp) { GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(v.getContext(), (int) radiusDp)); d.setStroke(dp(v.getContext(), strokeDp), strokeColor); v.setBackground(d); }
    public static TextView text(Context c, String s, float sp, int color, boolean bold) { TextView t = new TextView(c); t.setText(s); t.setTextSize(sp); t.setTextColor(color); t.setLineSpacing(dp(c, 4), 1f); if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD); return t; }
    public static LinearLayout card(Context c) { LinearLayout box = new LinearLayout(c); box.setOrientation(LinearLayout.VERTICAL); box.setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16)); bg(box, Color.WHITE, 16); box.setElevation(dp(c, 1)); return box; }
    public static TextView button(Context c, String label, boolean primary) {
        TextView b = text(c, label, 15, primary ? Color.WHITE : BLUE_DARK, true); b.setGravity(Gravity.CENTER); b.setPadding(dp(c, 14), dp(c, 13), dp(c, 14), dp(c, 13));
        if (primary) bg(b, BLUE, 14); else strokeBg(b, Color.WHITE, Color.parseColor("#BFDBFE"), 14, 1); b.setClickable(true); b.setFocusable(true); return b;
    }
    public static TextView chip(Context c, String label, boolean selected) {
        TextView t = text(c, label, 13, selected ? Color.WHITE : Color.parseColor("#374151"), selected); t.setPadding(dp(c, 13), dp(c, 7), dp(c, 13), dp(c, 7)); bg(t, selected ? BLUE : Color.WHITE, 18); if (!selected) t.setBackground(border(BORDER, 18, c));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT); lp.rightMargin = dp(c, 8); t.setLayoutParams(lp); t.setClickable(true); return t;
    }
    private static GradientDrawable border(int color, float radiusDp, Context c) { GradientDrawable d = new GradientDrawable(); d.setColor(Color.WHITE); d.setCornerRadius(dp(c, (int) radiusDp)); d.setStroke(dp(c, 1), color); return d; }
    public static LinearLayout topBar(Context c, String title, boolean back, Runnable onBack) {
        LinearLayout bar = new LinearLayout(c); bar.setOrientation(LinearLayout.HORIZONTAL); bar.setGravity(Gravity.CENTER_VERTICAL); bar.setBackgroundColor(BLUE_DARK); bar.setPadding(dp(c, back ? 8 : 18), 0, dp(c, 16), 0);
        if (back) { TextView b = text(c, "‹", 34, Color.WHITE, false); b.setGravity(Gravity.CENTER); b.setPadding(dp(c, 10), 0, dp(c, 10), dp(c, 4)); b.setOnClickListener(v -> onBack.run()); bar.addView(b, new LinearLayout.LayoutParams(dp(c, 48), -1)); }
        bar.addView(text(c, title, 18, Color.WHITE, true), new LinearLayout.LayoutParams(0, -1, 1)); bar.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(c, 56))); return bar;
    }
    public static LinearLayout page(Context c) { LinearLayout p = new LinearLayout(c); p.setOrientation(LinearLayout.VERTICAL); p.setBackgroundColor(BG); p.setPadding(dp(c, 14), dp(c, 14), dp(c, 14), dp(c, 24)); return p; }
    public static LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    public static LinearLayout.LayoutParams lpMargins(int w, int h, int l, int t, int r, int b) { LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h); p.setMargins(l, t, r, b); return p; }
    public static EditText input(Context c, String hint, int lines) { EditText e = new EditText(c); e.setHint(hint); e.setHintTextColor(Color.parseColor("#9CA3AF")); e.setTextColor(TEXT); e.setTextSize(15); e.setBackground(border(BORDER, 12, c)); e.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10)); if (lines > 1) { e.setInputType(android.text.InputType.TYPE_CLASS_TEXT | android.text.InputType.TYPE_TEXT_FLAG_MULTI_LINE); e.setMinLines(lines); e.setGravity(Gravity.TOP); } return e; }
    public static String scoreColor(int score) { if (score >= 80) return "#059669"; if (score >= 65) return "#2563EB"; if (score >= 50) return "#D97706"; return "#DC2626"; }
    public static String formatDuration(int sec) { if (sec < 60) return sec + " 秒"; return (sec / 60) + " 分 " + (sec % 60) + " 秒"; }
    public static String formatTime(long millis) { return new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.CHINA).format(new java.util.Date(millis)); }
}
