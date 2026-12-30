package com.guangdong.interview;

import android.app.Activity;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public final class Ui {
    private Ui() {}

    public static final int BLUE = Color.parseColor("#2563EB");
    public static final int BLUE_DARK = Color.parseColor("#1D4ED8");
    public static final int BLUE_LIGHT = Color.parseColor("#EAF0FE");
    public static final int BLUE_SOFT = Color.parseColor("#EAF0FE");
    public static final int PRIMARY_LIGHT = Color.parseColor("#4F83F5");
    public static final int BG = Color.parseColor("#F1F4F9");
    public static final int TEXT = Color.parseColor("#172033");
    public static final int TEXT_SOFT = Color.parseColor("#334155");
    public static final int MUTED = Color.parseColor("#687386");
    public static final int BORDER = Color.parseColor("#E3E9F2");
    public static final int INPUT_BG = Color.parseColor("#F3F6FA");
    public static final int SECONDARY = Color.parseColor("#EEF2F8");
    public static final int GREEN = Color.parseColor("#16845B");
    public static final int GREEN_LIGHT = Color.parseColor("#E7F7EF");
    public static final int ORANGE = Color.parseColor("#C56A07");
    public static final int ORANGE_LIGHT = Color.parseColor("#FFF4E5");
    public static final int RED = Color.parseColor("#D83B36");
    public static final int SEAL = Color.parseColor("#D83B36");
    public static final int SEAL_SOFT = Color.parseColor("#FDECEA");
    public static final int WHITE = Color.WHITE;

    /** 从安装包读取真实版本名，避免页面里手写版本号过期。 */
    public static String appVersionName(Context c) {
        try {
            String v = c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
            return v == null ? "" : v;
        } catch (Exception e) {
            return "";
        }
    }

    public static int dp(Context c, int v) {
        return Math.round(v * c.getResources().getDisplayMetrics().density);
    }

    public static float dpf(Context c, float v) {
        return v * c.getResources().getDisplayMetrics().density;
    }

    public static void initWindow(Activity a) {
        Window w = a.getWindow();
        w.setStatusBarColor(Color.WHITE);
        w.setNavigationBarColor(Color.WHITE);
        int flags = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR;
        if (android.os.Build.VERSION.SDK_INT >= 26) flags |= View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
        w.getDecorView().setSystemUiVisibility(flags);
    }

    public static GradientDrawable rounded(int color, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dpf(c, radiusDp));
        return d;
    }

    public static GradientDrawable bordered(int color, int strokeColor, float radiusDp, int strokeDp, Context c) {
        GradientDrawable d = rounded(color, radiusDp, c);
        d.setStroke(Math.max(1, dp(c, strokeDp)), strokeColor);
        return d;
    }

    public static GradientDrawable gradient(int c1, int c2, GradientDrawable.Orientation orientation, float radiusDp, Context c) {
        GradientDrawable d = new GradientDrawable(orientation, new int[]{c1, c2});
        d.setCornerRadius(dpf(c, radiusDp));
        return d;
    }

    public static void bg(View v, int color, float radiusDp) {
        v.setBackground(rounded(color, radiusDp, v.getContext()));
    }

    public static void strokeBg(View v, int color, int strokeColor, float radiusDp, int strokeDp) {
        v.setBackground(bordered(color, strokeColor, radiusDp, strokeDp, v.getContext()));
    }

    public static void gradientBg(View v, int c1, int c2, float radiusDp) {
        v.setBackground(gradient(c1, c2, GradientDrawable.Orientation.TL_BR, radiusDp, v.getContext()));
    }

    public static void heroBg(View v, float radiusDp) {
        v.setBackground(new HeroDrawable(dpf(v.getContext(), radiusDp)));
        v.setElevation(dp(v.getContext(), 3));
        v.setClipToOutline(true);
    }

    public static void pageBg(View v) {
        GradientDrawable d = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{Color.parseColor("#F6F9FE"), Color.parseColor("#EEF2F8")});
        v.setBackground(d);
    }

    public static TextView text(Context c, String s, float sp, int color, boolean bold) {
        TextView t = new TextView(c);
        t.setText(s);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setLineSpacing(dpf(c, 2.5f), 1f);
        t.setIncludeFontPadding(false);
        t.setTypeface(Typeface.create("sans-serif", bold ? Typeface.BOLD : Typeface.NORMAL));
        return t;
    }

    public static TextView titleText(Context c, String s, float sp, int color) {
        TextView t = text(c, s, sp, color, true);
        t.setLetterSpacing(0.005f);
        return t;
    }

    public static LinearLayout card(Context c) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(c, 16), dp(c, 16), dp(c, 16), dp(c, 16));
        box.setBackground(bordered(Color.WHITE, Color.parseColor("#E6ECF5"), 18, 1, c));
        box.setElevation(dp(c, 1));
        box.setClipToOutline(true);
        return box;
    }

    public static LinearLayout softCard(Context c) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(c, 14), dp(c, 14), dp(c, 14), dp(c, 14));
        box.setBackground(rounded(Color.parseColor("#F5F7FB"), 16, c));
        return box;
    }

    public static TextView button(Context c, String label, boolean primary) {
        TextView b = text(c, label, 15, primary ? Color.WHITE : BLUE_DARK, true);
        b.setGravity(Gravity.CENTER);
        b.setIncludeFontPadding(false);
        b.setMinHeight(dp(c, 46));
        b.setPadding(dp(c, 16), dp(c, 12), dp(c, 16), dp(c, 12));
        if (primary) {
            b.setBackground(gradient(PRIMARY_LIGHT, BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 999, c));
            b.setElevation(dp(c, 2));
        } else {
            b.setBackground(bordered(Color.WHITE, Color.parseColor("#C9D7F7"), 999, 1, c));
        }
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    public static TextView heroButton(Context c, String label) {
        TextView b = text(c, label, 16, BLUE_DARK, true);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(c, 48));
        b.setPadding(dp(c, 18), dp(c, 13), dp(c, 18), dp(c, 13));
        b.setBackground(rounded(Color.WHITE, 999, c));
        b.setElevation(dp(c, 2));
        b.setClickable(true);
        return b;
    }

    public static TextView smallButton(Context c, String label, boolean primary) {
        TextView b = text(c, label, 12, primary ? Color.WHITE : BLUE_DARK, true);
        b.setGravity(Gravity.CENTER);
        b.setMinHeight(dp(c, 36));
        b.setPadding(dp(c, 13), dp(c, 8), dp(c, 13), dp(c, 8));
        if (primary) {
            b.setBackground(gradient(PRIMARY_LIGHT, BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 999, c));
            b.setElevation(dp(c, 1));
        } else {
            b.setBackground(bordered(Color.WHITE, Color.parseColor("#C9D7F7"), 999, 1, c));
        }
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }

    public static TextView chip(Context c, String label, boolean selected) {
        TextView t = text(c, label, 12, selected ? Color.WHITE : Color.parseColor("#445066"), selected);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 13), dp(c, 8), dp(c, 13), dp(c, 8));
        if (selected) {
            t.setBackground(gradient(PRIMARY_LIGHT, BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 999, c));
        } else {
            t.setBackground(rounded(SECONDARY, 999, c));
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.rightMargin = dp(c, 8);
        t.setLayoutParams(lp);
        t.setClickable(true);
        return t;
    }

    public static TextView tag(Context c, String label, int bgColor, int textColor) {
        TextView t = text(c, label == null ? "" : label, 11, textColor, true);
        t.setGravity(Gravity.CENTER);
        t.setPadding(dp(c, 8), dp(c, 4), dp(c, 8), dp(c, 4));
        t.setBackground(rounded(bgColor, 999, c));
        return t;
    }

    public static ImageView icon(Context c, int resId, int sizeDp, int tint) {
        ImageView iv = new ImageView(c);
        iv.setImageResource(resId);
        iv.setColorFilter(tint);
        iv.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        iv.setMinimumWidth(dp(c, sizeDp));
        iv.setMinimumHeight(dp(c, sizeDp));
        iv.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return iv;
    }

    public static LinearLayout iconTile(Context c, int resId, int bgColor, int tint, int sizeDp, float radiusDp) {
        LinearLayout box = new LinearLayout(c);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setGravity(Gravity.CENTER);
        box.setBackground(rounded(bgColor, radiusDp, c));
        int iconDp = Math.max(12, Math.round(sizeDp * 0.5f));
        ImageView iv = icon(c, resId, iconDp, tint);
        box.addView(iv, new LinearLayout.LayoutParams(dp(c, iconDp), dp(c, iconDp)));
        box.setMinimumWidth(dp(c, sizeDp));
        box.setMinimumHeight(dp(c, sizeDp));
        box.setLayoutParams(new LinearLayout.LayoutParams(dp(c, sizeDp), dp(c, sizeDp)));
        return box;
    }

    public static LinearLayout topBar(Context c, String title, boolean back, Runnable onBack) {
        LinearLayout bar = new LinearLayout(c);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Color.WHITE);
        bar.setElevation(dpf(c, 1f));
        bar.setPadding(dp(c, back ? 8 : 18), 0, dp(c, 16), 0);
        if (back) {
            LinearLayout backBtn = new LinearLayout(c);
            backBtn.setGravity(Gravity.CENTER);
            backBtn.setBackground(rounded(Color.parseColor("#F2F5FA"), 999, c));
            backBtn.addView(icon(c, R.drawable.ic_arrow_back, 20, TEXT), new LinearLayout.LayoutParams(dp(c, 20), dp(c, 20)));
            backBtn.setOnClickListener(v -> onBack.run());
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(dp(c, 40), dp(c, 40));
            blp.rightMargin = dp(c, 8);
            bar.addView(backBtn, blp);
        }
        TextView t = titleText(c, title, 20, TEXT);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setMaxLines(1);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        bar.addView(t, new LinearLayout.LayoutParams(0, -1, 1));
        bar.setLayoutParams(new LinearLayout.LayoutParams(-1, dp(c, 56)));
        return bar;
    }

    public static ScrollView scroll(Context c, View child) {
        ScrollView s = new ScrollView(c);
        s.setFillViewport(true);
        s.setBackgroundColor(BG);
        pageBg(s);
        s.addView(child, new ViewGroup.LayoutParams(-1, -2));
        return s;
    }

    public static LinearLayout page(Context c) {
        LinearLayout p = new LinearLayout(c);
        p.setOrientation(LinearLayout.VERTICAL);
        p.setPadding(dp(c, 16), dp(c, 14), dp(c, 16), dp(c, 28));
        return p;
    }

    public static LinearLayout.LayoutParams lp(int w, int h) {
        return new LinearLayout.LayoutParams(w, h);
    }

    public static LinearLayout.LayoutParams lpMargins(int w, int h, int l, int t, int r, int b) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(w, h);
        p.setMargins(l, t, r, b);
        return p;
    }

    public static EditText input(Context c, String hint, int lines) {
        EditText e = new EditText(c);
        e.setHint(hint);
        e.setHintTextColor(Color.parseColor("#94A3B8"));
        e.setTextColor(TEXT);
        e.setTextSize(15);
        e.setIncludeFontPadding(false);
        e.setBackground(bordered(INPUT_BG, Color.parseColor("#E7ECF4"), 14, 1, c));
        e.setPadding(dp(c, 12), dp(c, 10), dp(c, 12), dp(c, 10));
        e.setMinHeight(dp(c, 46));
        if (lines > 1) {
            e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
            e.setMinLines(lines);
            e.setGravity(Gravity.TOP);
        } else {
            e.setGravity(Gravity.CENTER_VERTICAL);
        }
        return e;
    }

    public static String scoreColor(int score) {
        if (score >= 85) return "#16845B";
        if (score >= 75) return "#2563EB";
        if (score >= 60) return "#C56A07";
        return "#D83B36";
    }

    public static int scoreColorInt(int score) {
        return Color.parseColor(scoreColor(score));
    }

    public static String scoreGrade(int score) {
        if (score >= 85) return "优秀";
        if (score >= 75) return "良好";
        if (score >= 60) return "合格";
        return "待提升";
    }

    public static String formatDuration(int sec) {
        if (sec < 60) return sec + " 秒";
        return (sec / 60) + " 分 " + (sec % 60) + " 秒";
    }

    public static String formatDurationShort(int sec) {
        if (sec < 60) return sec + "秒";
        int m = sec / 60;
        int s = sec % 60;
        return s == 0 ? m + "分钟" : m + "分" + s + "秒";
    }

    public static String formatTime(long millis) {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("MM-dd HH:mm", java.util.Locale.CHINA);
        return f.format(new java.util.Date(millis));
    }

    public static String formatDateTime(long millis) {
        java.text.SimpleDateFormat f = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.CHINA);
        return f.format(new java.util.Date(millis));
    }

    public static String regionName(String province) {
        if (province == null || province.trim().isEmpty() || "广东".equals(province.trim())) return "广东";
        String[] parts = province.trim().split("·");
        return parts[parts.length - 1];
    }

    public static View divider(Context c) {
        View v = new View(c);
        v.setBackgroundColor(Color.parseColor("#E8EDF5"));
        return v;
    }

    public static FlowLayout flow(Context c) {
        FlowLayout flow = new FlowLayout(c);
        flow.setGaps(6, 6);
        return flow;
    }

    /** 带柔和圆形光斑的蓝色渐变背景，用于首页、模考等主视觉卡片。 */
    public static class HeroDrawable extends Drawable {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Paint spot = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final RectF rect = new RectF();
        private final RectF boundsR = new RectF();
        private final Path clip = new Path();
        private final float radius;

        public HeroDrawable(float radius) {
            this.radius = radius;
            spot.setStyle(Paint.Style.FILL);
        }

        @Override public void onBoundsChange(android.graphics.Rect bounds) {
            super.onBoundsChange(bounds);
            rect.set(bounds);
            boundsR.set(bounds);
            clip.reset();
            clip.addRoundRect(boundsR, radius, radius, Path.Direction.CW);
            paint.setShader(new LinearGradient(bounds.left, bounds.top, bounds.right, bounds.bottom,
                    Color.parseColor("#5A8DFF"), Color.parseColor("#1E5BE6"), Shader.TileMode.CLAMP));
        }

        @Override public void draw(Canvas canvas) {
            if (rect.width() <= 0 || rect.height() <= 0) return;
            canvas.save();
            canvas.clipPath(clip);
            canvas.drawRect(rect, paint);
            spot.setColor(Color.parseColor("#20FFFFFF"));
            canvas.drawCircle(rect.right - rect.width() * 0.08f, rect.top + rect.height() * 0.02f, rect.width() * 0.34f, spot);
            spot.setColor(Color.parseColor("#12FFFFFF"));
            canvas.drawCircle(rect.left + rect.width() * 0.06f, rect.bottom + rect.height() * 0.08f, rect.width() * 0.22f, spot);
            canvas.restore();
        }

        @Override public void getOutline(Outline outline) {
            if (!boundsR.isEmpty()) outline.setRoundRect((int) boundsR.left, (int) boundsR.top, (int) boundsR.right, (int) boundsR.bottom, radius);
        }

        @Override public void setAlpha(int alpha) { paint.setAlpha(alpha); }
        @Override public void setColorFilter(ColorFilter colorFilter) { paint.setColorFilter(colorFilter); }
        @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    }
}