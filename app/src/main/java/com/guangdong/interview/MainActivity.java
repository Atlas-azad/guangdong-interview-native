package com.guangdong.interview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.function.Consumer;

public class MainActivity extends Activity {
    private DataStore store;
    private SecurePrefs prefs;
    private FrameLayout content;
    private FrameLayout headerHost;
    private LinearLayout nav;
    private final LinearLayout[] navItems = new LinearLayout[5];
    private final TextView[] navLabels = new TextView[5];
    private final ImageView[] navIcons = new ImageView[5];
    private int currentTab = 0;
    private final String[] titles = {"首页", "题库", "模考", "记录", "我的"};
    private final int[] navIconRes = {R.drawable.ic_home, R.drawable.ic_library, R.drawable.ic_layers, R.drawable.ic_history, R.drawable.ic_user};
    private final Handler main = new Handler(Looper.getMainLooper());
    private boolean ready = false;
    private boolean privacyGateShowing = false;
    private boolean routeApplied = false;
    private boolean homeDirty = false;
    private String homeDate = "";

    // Home state
    private String homeProvince = "广东";
    private String homeExam = "";

    // Bank state
    private String bankProvince = "all";
    private String bankExam = "";
    private String bankCategory = "";
    private String bankYear = "";
    private String bankQuery = "";
    private int bankLimit = 12;
    private EditText bankSearchView;
    private TextView bankCountView;
    private LinearLayout bankListHost;

    // Mock state
    private String mockExam = "";
    private String mockCategory = "";
    private String mockYear = "";

    // History state
    private String historyFilter = "";

    private static boolean crashHandlerInstalled = false;

    private void installCrashHandler() {
        if (crashHandlerInstalled) return;
        crashHandlerInstalled = true;
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            try { CrashLog.record(getApplicationContext(), "主进程", error); } catch (Throwable ignored) {}
            if (previous != null) previous.uncaughtException(thread, error);
        });
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        installCrashHandler();
        store = DataStore.get(this);
        prefs = new SecurePrefs(this);
        Ui.initWindow(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);

        headerHost = new FrameLayout(this);
        headerHost.setBackgroundColor(Color.WHITE);
        headerHost.setElevation(Ui.dp(this, 1));
        root.addView(headerHost, new LinearLayout.LayoutParams(-1, Ui.dp(this, 58)));

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));

        nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        nav.setBackgroundColor(Color.WHITE);
        nav.setElevation(Ui.dp(this, 10));
        nav.setPadding(Ui.dp(this, 4), Ui.dp(this, 5), Ui.dp(this, 4), Ui.dp(this, 6));
        for (int i = 0; i < 5; i++) {
            final int idx = i;
            LinearLayout item = new LinearLayout(this);
            item.setOrientation(LinearLayout.VERTICAL);
            item.setGravity(Gravity.CENTER);
            item.setClickable(true);
            item.setFocusable(true);
            item.setOnClickListener(v -> switchTab(idx));
            ImageView icon = new ImageView(this);
            icon.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
            LinearLayout iconWrap = new LinearLayout(this);
            iconWrap.setGravity(Gravity.CENTER);
            iconWrap.addView(icon, new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));
            item.addView(iconWrap, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
            TextView label = Ui.text(this, titles[i], 10.5f, Ui.MUTED, true);
            label.setGravity(Gravity.CENTER);
            label.setIncludeFontPadding(false);
            label.setPadding(0, Ui.dp(this, 4), 0, 0);
            item.addView(label);
            nav.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
            navItems[i] = item;
            navLabels[i] = label;
            navIcons[i] = icon;
        }
        root.addView(nav, new LinearLayout.LayoutParams(-1, Ui.dp(this, 66)));
        setContentView(root);

        showLoading();
        new Thread(() -> {
            store.load();
            runOnUiThread(() -> {
                ready = true;
                if (StudyPlan.reminderEnabled(this)) StudyPlan.scheduleReminder(this);
                if (!prefs.isPrivacyAccepted()) {
                    showPrivacyGate();
                } else {
                    applyInitialRoute();
                }
            });
        }).start();
    }

    private boolean crashDialogShown = false;

    private void showLastCrashIfAny() {
        if (crashDialogShown) return;
        final String log = CrashLog.last(this);
        final String stage = CrashLog.stage(this);
        boolean hasLog = log != null && !log.trim().isEmpty();
        boolean hasStage = stage != null && !stage.trim().isEmpty();
        if (!hasLog && !hasStage) return;
        crashDialogShown = true;
        String full = hasLog ? log : ("上次打开答题页时进程被中断，未捕获到 Java 异常。\n最后阶段：" + stage + "\n请复制以下信息发给开发者。");
        final String copyText = full;
        String shown = full.length() > 1400 ? full.substring(0, 1400) + "…" : full;
        new AlertDialog.Builder(this)
                .setTitle(hasLog ? "上次启动异常记录" : "上次打开练习页中断记录")
                .setMessage(shown)
                .setPositiveButton("复制错误信息", (d, w) -> {
                    ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
                    if (cm != null) cm.setPrimaryClip(ClipData.newPlainText("粤面通错误信息", copyText));
                    Toast.makeText(this, "已复制错误信息", Toast.LENGTH_SHORT).show();
                    CrashLog.clear(this);
                    CrashLog.clearStage(this);
                })
                .setNegativeButton("关闭", (d, w) -> { CrashLog.clear(this); CrashLog.clearStage(this); })
                .show();
    }

    private void applyInitialRoute() {
        if (!ready || routeApplied || !prefs.isPrivacyAccepted()) return;
        routeApplied = true;
        showLastCrashIfAny();
        Intent latest = getIntent();
        if (latest != null && latest.hasExtra("switch_tab")) applyIntent(latest);
        else switchTab(0);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (ready && prefs.isPrivacyAccepted()) {
            routeApplied = true;
            applyIntent(intent);
        }
    }

    private void applyIntent(Intent intent) {
        if (intent == null) return;
        if (intent.hasExtra("switch_tab")) {
            int tab = intent.getIntExtra("switch_tab", 0);
            if (intent.hasExtra("bankProvince")) bankProvince = intent.getStringExtra("bankProvince");
            if (intent.hasExtra("bankYear")) bankYear = intent.getStringExtra("bankYear");
            if (intent.hasExtra("bankCategory")) bankCategory = intent.getStringExtra("bankCategory");
            if (intent.hasExtra("bankExam")) bankExam = intent.getStringExtra("bankExam");
            if (intent.hasExtra("bankQuery")) bankQuery = intent.getStringExtra("bankQuery");
            bankLimit = 12;
            switchTab(tab);
            intent.removeExtra("switch_tab");
        }
    }

    private void showLoading() {
        content.removeAllViews();
        TextView t = Ui.text(this, "正在载入内置题库…", 15, Ui.MUTED, false);
        t.setGravity(Gravity.CENTER);
        content.addView(t, new FrameLayout.LayoutParams(-1, -1));
    }

    private void showPrivacyGate() {
        if (privacyGateShowing || prefs.isPrivacyAccepted() || isFinishing()) return;
        privacyGateShowing = true;
        TextView msg = Ui.text(this, "本应用不注册云端账号，题库、解析和练习记录都只保存在本机。\n\n麦克风仅在你点击录音作答时使用，通知权限仅在你开启每日学习提醒时申请。离线语音转写需你主动下载本机模型（标准版约 78MB，或高精度版约 229MB），下载时只访问模型下载源，转写全程不联网、不上传；AI 评分默认关闭，只有你在设置中填写 API Key 并手动开启 AI 评分，或主动点击云端 AI 转写时，才会把作答文字或录音发送给你配置的服务商。备份文件也只保存在你主动选择的位置。\n\n完整说明请查看《隐私政策》。", 15, Ui.TEXT, false);
        msg.setPadding(Ui.dp(this, 22), Ui.dp(this, 8), Ui.dp(this, 22), 0);
        new AlertDialog.Builder(this)
                .setTitle("隐私与本地数据说明")
                .setView(msg)
                .setCancelable(false)
                .setPositiveButton("同意并继续", (d, w) -> {
                    privacyGateShowing = false;
                    prefs.setPrivacyAccepted(true);
                    applyInitialRoute();
                })
                .setNeutralButton("查看隐私政策", (d, w) -> { privacyGateShowing = false; startActivity(new Intent(this, PrivacyActivity.class)); })
                .setNegativeButton("不同意并退出", (d, w) -> { privacyGateShowing = false; finish(); })
                .show();
    }

    @Override protected void onResume() {
        super.onResume();
        if (!ready) return;
        if (!prefs.isPrivacyAccepted()) {
            main.postDelayed(this::showPrivacyGate, 400);
            return;
        }
        if (!routeApplied) applyInitialRoute();
        if (currentTab == 0) {
            if (homeDirty || !StudyPlan.todayString().equals(homeDate)) { homeDirty = false; switchTab(0); }
        } else if (currentTab == 3 || currentTab == 4) switchTab(currentTab);
    }

    private void switchTab(int idx) {
        if (!ready || !prefs.isPrivacyAccepted()) return;
        if (idx < 0 || idx >= titles.length) idx = 0;
        currentTab = idx;
        if (idx == 0) homeDirty = false;
        renderHeader();
        renderNav();
        content.removeAllViews();
        switch (idx) {
            case 0: showHome(); break;
            case 1: showBank(); break;
            case 2: showMock(); break;
            case 3: showHistory(); break;
            default: showMore();
        }
    }

    private void renderNav() {
        for (int i = 0; i < 5; i++) {
            boolean active = i == currentTab;
            navLabels[i].setTextColor(active ? Ui.BLUE : Ui.MUTED);
            navLabels[i].setTypeface(Typeface.DEFAULT, active ? Typeface.BOLD : Typeface.NORMAL);
            navIcons[i].setImageResource(navIconRes[i]);
            navIcons[i].setColorFilter(active ? Color.WHITE : Color.parseColor("#7A879A"));
            View iconWrap = (View) navIcons[i].getParent();
            if (active) {
                iconWrap.setBackground(Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 999, this));
                iconWrap.setElevation(Ui.dp(this, 2));
            } else {
                iconWrap.setBackgroundColor(Color.TRANSPARENT);
                iconWrap.setElevation(0);
            }
        }
    }

    private void renderHeader() {
        headerHost.removeAllViews();
        LinearLayout bar = new LinearLayout(this);
        bar.setOrientation(LinearLayout.HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackgroundColor(Color.WHITE);
        bar.setPadding(Ui.dp(this, 16), 0, Ui.dp(this, 12), 0);

        if (currentTab == 0) {
            LinearLayout left = new LinearLayout(this);
            left.setOrientation(LinearLayout.HORIZONTAL);
            left.setGravity(Gravity.CENTER_VERTICAL);
            left.setClickable(true);
            TextView region = Ui.titleText(this, Ui.regionName(homeProvince) + "面试", 21, Ui.TEXT);
            region.setSingleLine(true);
            left.addView(region, new LinearLayout.LayoutParams(-2, -2));
            left.addView(Ui.icon(this, R.drawable.ic_chevron_down, 16, Ui.BLUE), new LinearLayout.LayoutParams(Ui.dp(this, 16), Ui.dp(this, 16)));
            LinearLayout.LayoutParams arrowLp = (LinearLayout.LayoutParams) left.getChildAt(1).getLayoutParams();
            arrowLp.leftMargin = Ui.dp(this, 3);
            left.getChildAt(1).setLayoutParams(arrowLp);
            left.setOnClickListener(v -> showRegionPicker());
            bar.addView(left, new LinearLayout.LayoutParams(0, -1, 1));

            LinearLayout right = new LinearLayout(this);
            right.setOrientation(LinearLayout.HORIZONTAL);
            right.setGravity(Gravity.CENTER_VERTICAL);

            View div = Ui.divider(this);
            LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(this, 1), Ui.dp(this, 18));
            dlp.rightMargin = Ui.dp(this, 10);
            right.addView(div, dlp);

            LinearLayout tagWrap = new LinearLayout(this);
            tagWrap.setOrientation(LinearLayout.VERTICAL);
            tagWrap.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView tag = Ui.text(this, "面试", 14, Ui.BLUE, true);
            tag.setSingleLine(true);
            tagWrap.addView(tag, new LinearLayout.LayoutParams(-2, -2));
            View underline = new View(this);
            underline.setBackgroundColor(Ui.BLUE);
            tagWrap.addView(underline, Ui.lpMargins(Ui.dp(this, 22), Ui.dp(this, 2), 0, Ui.dp(this, 4), 0, 0));
            LinearLayout.LayoutParams tagLp = new LinearLayout.LayoutParams(-2, -2);
            tagLp.rightMargin = Ui.dp(this, 12);
            right.addView(tagWrap, tagLp);

            LinearLayout searchBtn = Ui.iconTile(this, R.drawable.ic_search, Color.parseColor("#F1F5FC"), Ui.TEXT, 36, 999);
            searchBtn.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
            right.addView(searchBtn, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));

            LinearLayout avatar = Ui.iconTile(this, R.drawable.ic_user, Color.parseColor("#DCE6F5"), Color.parseColor("#6B7C93"), 36, 999);
            avatar.setBackground(Ui.bordered(Color.parseColor("#E4ECF9"), Color.WHITE, 999, 2, this));
            avatar.setOnClickListener(v -> switchTab(4));
            LinearLayout.LayoutParams alp = new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36));
            alp.leftMargin = Ui.dp(this, 8);
            right.addView(avatar, alp);

            bar.addView(right, new LinearLayout.LayoutParams(-2, -1));
        } else {
            TextView title = Ui.titleText(this, titles[currentTab], 21, Ui.TEXT);
            title.setGravity(Gravity.CENTER_VERTICAL);
            title.setSingleLine(true);
            bar.addView(title, new LinearLayout.LayoutParams(0, -1, 1));
            LinearLayout avatar = Ui.iconTile(this, R.drawable.ic_user, Color.parseColor("#DCE6F5"), Color.parseColor("#6B7C93"), 36, 999);
            avatar.setBackground(Ui.bordered(Color.parseColor("#E4ECF9"), Color.WHITE, 999, 2, this));
            avatar.setOnClickListener(v -> switchTab(4));
            bar.addView(avatar, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
        }
        headerHost.addView(bar, new FrameLayout.LayoutParams(-1, -1));
    }

    private void showRegionPicker() {
        List<Models.CountOption> options = store.provinceOptions();
        String[] labels = new String[options.size()];
        int checked = 0;
        for (int i = 0; i < options.size(); i++) {
            Models.CountOption o = options.get(i);
            labels[i] = o.label + "    " + o.count + " 道";
            if (o.value.equals(homeProvince)) checked = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("切换地区")
                .setSingleChoiceItems(labels, checked, (d, which) -> {
                    homeProvince = options.get(which).value;
                    d.dismiss();
                    switchTab(0);
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void addCard(LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottomDp);
        parent.addView(child, lp);
    }

    private View segmentTab(String label, boolean active, Runnable onClick) {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_HORIZONTAL);
        col.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 6));
        col.setClickable(true);
        col.setFocusable(true);
        col.setOnClickListener(v -> onClick.run());
        if (active) col.setBackground(Ui.rounded(Ui.BLUE_SOFT, 999, this));
        TextView t = Ui.text(this, label, 13, active ? Ui.BLUE : Ui.MUTED, active);
        t.setSingleLine(true);
        col.addView(t, new LinearLayout.LayoutParams(-2, -2));
        View line = new View(this);
        line.setBackgroundColor(Ui.BLUE);
        line.setAlpha(active ? 1f : 0f);
        col.addView(line, Ui.lpMargins(Ui.dp(this, 22), Ui.dp(this, 2), 0, Ui.dp(this, 4), 0, 0));
        return col;
    }

    private FlowLayout segmentRow(String[] labels, String[] values, String current, Consumer<String> onSelect) {
        FlowLayout row = Ui.flow(this);
        row.setGaps(6, 6);
        for (int i = 0; i < labels.length; i++) {
            final String val = values[i];
            View tab = segmentTab(labels[i], current.equals(val), () -> onSelect.accept(val));
            row.addFlow(tab, 0, 0);
        }
        return row;
    }

    // ==================== 练习首页 ====================
    private void showHome() {
        homeDate = StudyPlan.todayString();
        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);

        p.addView(segmentRow(
                new String[]{"全部真题", "公务员面试", "事业单位面试"},
                new String[]{"", "公务员面试", "事业单位面试"},
                homeExam,
                val -> { homeExam = val; switchTab(0); }),
                Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 8)));

        final int regionTotal = store.count(homeProvince, homeExam, "", "", "");
        String regionDisplay = Ui.regionName(homeProvince);

        // 主视觉卡片
        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 18));
        Ui.heroBg(hero, 24);

        LinearLayout chipRow = new LinearLayout(this);
        chipRow.setOrientation(LinearLayout.HORIZONTAL);
        chipRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView regionChip = Ui.text(this, regionDisplay + "面试真题", 11, Color.WHITE, true);
        regionChip.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        regionChip.setBackground(Ui.rounded(Color.parseColor("#47FFFFFF"), 999, this));
        chipRow.addView(regionChip);
        TextView total = Ui.text(this, "共 " + regionTotal + " 道", 11, Color.parseColor("#EAF1FF"), false);
        total.setPadding(Ui.dp(this, 8), 0, 0, 0);
        chipRow.addView(total);
        hero.addView(chipRow);

        TextView heroTitle = Ui.titleText(this, "开口练出高分", 30, Color.WHITE);
        heroTitle.setPadding(0, Ui.dp(this, 12), 0, 0);
        hero.addView(heroTitle);

        TextView heroDesc = Ui.text(this, "按当前地区抽取 3 道真题，完整模拟一套考场", 12, Color.parseColor("#E7F0FF"), false);
        heroDesc.setPadding(0, Ui.dp(this, 5), 0, 0);
        hero.addView(heroDesc);

        boolean canFull = regionTotal >= 3;
        LinearLayout heroBtn = new LinearLayout(this);
        heroBtn.setOrientation(LinearLayout.HORIZONTAL);
        heroBtn.setGravity(Gravity.CENTER);
        heroBtn.setBackground(Ui.rounded(Color.WHITE, 999, this));
        heroBtn.setPadding(Ui.dp(this, 16), Ui.dp(this, 13), Ui.dp(this, 16), Ui.dp(this, 13));
        heroBtn.setElevation(Ui.dp(this, 2));
        heroBtn.setAlpha(canFull ? 1f : 0.55f);
        heroBtn.setMinimumHeight(Ui.dp(this, 48));
        heroBtn.addView(Ui.icon(this, R.drawable.ic_sparkles, 19, Ui.BLUE), Ui.lpMargins(Ui.dp(this, 19), Ui.dp(this, 19), 0, 0, Ui.dp(this, 7), 0));
        TextView heroBtnLabel = Ui.text(this, "开始组卷", 16, Ui.BLUE_DARK, true);
        heroBtnLabel.setGravity(Gravity.CENTER_VERTICAL);
        heroBtn.addView(heroBtnLabel, new LinearLayout.LayoutParams(-2, -2));
        heroBtn.setOnClickListener(v -> {
            if (!canFull) {
                Toast.makeText(this, "当前筛选不足 3 道题，请切换地区或考试类型", Toast.LENGTH_SHORT).show();
                return;
            }
            startMockFiltered(homeProvince, homeExam, "", "", 3);
        });
        hero.addView(heroBtn, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 16), 0, 0));

        TextView heroHint = Ui.text(this, canFull ? "当前地区可抽 " + regionTotal + " 道题" : "当前筛选仅 " + regionTotal + " 题，至少需要 3 题", 11, Color.parseColor("#DDE9FF"), false);
        heroHint.setGravity(Gravity.CENTER);
        heroHint.setPadding(0, Ui.dp(this, 8), 0, 0);
        hero.addView(heroHint);
        addCard(p, hero, 14);

        // 真题搜索入口
        LinearLayout search = Ui.card(this);
        search.setOrientation(LinearLayout.HORIZONTAL);
        search.setGravity(Gravity.CENTER_VERTICAL);
        search.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        search.addView(Ui.iconTile(this, R.drawable.ic_search, Ui.BLUE_SOFT, Ui.BLUE, 40, 999));
        LinearLayout searchText = new LinearLayout(this);
        searchText.setOrientation(LinearLayout.VERTICAL);
        searchText.setPadding(Ui.dp(this, 12), 0, 0, 0);
        searchText.addView(Ui.text(this, "真题搜索", 14, Ui.TEXT, true));
        TextView ss = Ui.text(this, "输入题干关键词或面试单位，快速查找真题与解析", 11, Ui.MUTED, false);
        ss.setPadding(0, Ui.dp(this, 2), 0, 0);
        ss.setSingleLine(true);
        ss.setEllipsize(android.text.TextUtils.TruncateAt.END);
        searchText.addView(ss);
        search.addView(searchText, new LinearLayout.LayoutParams(0, -2, 1));
        search.addView(Ui.icon(this, R.drawable.ic_chevron_right, 18, Color.parseColor("#94A3B8")));
        search.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
        addCard(p, search, 12);

        // 今日学习计划卡
        final int goal = StudyPlan.dailyGoal(this);
        final int doneToday = StudyPlan.todayDone(this);
        final int streak = StudyPlan.streakDays(this);
        final String examName = StudyPlan.examName(this);
        final String examDate = StudyPlan.examDate(this);
        final int daysLeft = StudyPlan.daysToExam(this);
        boolean reached = doneToday >= goal;
        LinearLayout planCard = Ui.card(this);
        planCard.setPadding(Ui.dp(this, 15), Ui.dp(this, 13), Ui.dp(this, 15), Ui.dp(this, 13));
        LinearLayout planHead = new LinearLayout(this);
        planHead.setGravity(Gravity.CENTER_VERTICAL);
        planHead.addView(Ui.iconTile(this, R.drawable.ic_clock, reached ? Ui.GREEN_LIGHT : Ui.BLUE_SOFT, reached ? Ui.GREEN : Ui.BLUE, 34, 11));
        TextView planTitle = Ui.titleText(this, "今日学习计划", 15, Ui.TEXT);
        planTitle.setPadding(Ui.dp(this, 10), 0, 0, 0);
        planHead.addView(planTitle, new LinearLayout.LayoutParams(0, -2, 1));
        TextView planMore = Ui.text(this, reached ? "已达标 ›" : "去设置 ›", 12, reached ? Ui.GREEN : Ui.BLUE, true);
        planHead.addView(planMore);
        planCard.addView(planHead);
        LinearLayout planBar = new LinearLayout(this);
        planBar.setOrientation(LinearLayout.HORIZONTAL);
        planBar.setBackground(Ui.rounded(Color.parseColor("#E6EEFA"), 999, this));
        float ratio = Math.min(1f, doneToday / (float) goal);
        if (ratio > 0f) {
            View planFill = new View(this);
            planFill.setBackground(Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, GradientDrawable.Orientation.LEFT_RIGHT, 999, this));
            planBar.addView(planFill, new LinearLayout.LayoutParams(0, Ui.dp(this, 8), ratio));
        }
        if (ratio < 1f) {
            View planRest = new View(this);
            planBar.addView(planRest, new LinearLayout.LayoutParams(0, Ui.dp(this, 8), 1f - ratio));
        }
        planCard.addView(planBar, Ui.lpMargins(-1, Ui.dp(this, 8), 0, Ui.dp(this, 8), 0, Ui.dp(this, 11)));
        LinearLayout planMeta = new LinearLayout(this);
        planMeta.setGravity(Gravity.CENTER_VERTICAL);
        TextView planProgress = Ui.text(this, "今日已完成 " + doneToday + "/" + goal + " 题", 12.5f, reached ? Ui.GREEN : Ui.TEXT_SOFT, true);
        planMeta.addView(planProgress, new LinearLayout.LayoutParams(0, -2, 1));
        planMeta.addView(Ui.text(this, "连续打卡 " + streak + " 天", 11.5f, Ui.MUTED, false));
        planCard.addView(planMeta);
        TextView planExam = Ui.text(this, examDate.isEmpty()
                ? "还没有设置考试倒计时，点击制定你的备考节奏"
                : daysLeft == Integer.MIN_VALUE ? "考试日期格式无效，点击重新设置"
                : daysLeft >= 0 ? "距离「" + (examName.isEmpty() ? "考试" : examName) + "」还有 " + daysLeft + " 天"
                : "考试日期已过，点击更新考试计划", 11.5f, examDate.isEmpty() ? Ui.MUTED : Ui.ORANGE, !examDate.isEmpty() && daysLeft >= 0);
        planExam.setPadding(0, Ui.dp(this, 6), 0, 0);
        planCard.addView(planExam);
        planCard.setOnClickListener(v -> { homeDirty = true; startActivity(new Intent(this, PlanActivity.class)); });
        addCard(p, planCard, 12);

        // 快捷入口
        LinearLayout quickCard = Ui.card(this);
        quickCard.setPadding(Ui.dp(this, 6), Ui.dp(this, 12), Ui.dp(this, 6), Ui.dp(this, 12));
        LinearLayout quickRow = new LinearLayout(this);
        quickRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] qLabels = {"广东真题", "整套模拟", "题库刷题", "继续练习", "我的记录"};
        int[] qIcons = {R.drawable.ic_book, R.drawable.ic_layers, R.drawable.ic_library, R.drawable.ic_clock, R.drawable.ic_history};
        for (int i = 0; i < qLabels.length; i++) {
            final int idx = i;
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setClickable(true);
            tile.addView(Ui.iconTile(this, qIcons[i], Color.parseColor("#EAF0FE"), Ui.BLUE, 44, 15));
            TextView lab = Ui.text(this, qLabels[i], 11, Ui.TEXT, true);
            lab.setGravity(Gravity.CENTER);
            lab.setMaxLines(1);
            lab.setPadding(0, Ui.dp(this, 6), 0, 0);
            tile.addView(lab);
            tile.setOnClickListener(v -> {
                if (idx == 0) startActivity(new Intent(this, GuangdongActivity.class));
                else if (idx == 1) switchTab(2);
                else if (idx == 2) { bankProvince = "all"; bankExam = ""; bankCategory = ""; bankYear = ""; bankQuery = ""; bankLimit = 12; switchTab(1); }
                else if (idx == 3) continueLatest();
                else switchTab(3);
            });
            quickRow.addView(tile, new LinearLayout.LayoutParams(0, -2, 1));
        }
        quickCard.addView(quickRow);
        addCard(p, quickCard, 12);

        // 备考工具
        LinearLayout toolCard = Ui.card(this);
        toolCard.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 10));
        LinearLayout toolHead = new LinearLayout(this);
        toolHead.setGravity(Gravity.CENTER_VERTICAL);
        toolHead.addView(Ui.titleText(this, "备考工具", 15, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1));
        toolHead.addView(Ui.text(this, "6 项", 11, Ui.MUTED, false));
        toolCard.addView(toolHead);
        String[] tLabels = {"错题本", "每日计划", "答题框架", "全真模拟", "收藏笔记", "备份恢复"};
        String[] tSubs = {"错题 " + store.wrongCount(), "打卡 / 倒计时", "考前速背", "交卷看解析", "笔记 / 分组", "导出 / 恢复"};
        int[] tIcons = {R.drawable.ic_file, R.drawable.ic_clock, R.drawable.ic_book, R.drawable.ic_play, R.drawable.ic_star, R.drawable.ic_history};
        for (int rowIdx = 0; rowIdx < 2; rowIdx++) {
            LinearLayout tr = new LinearLayout(this);
            tr.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 3; col++) {
                final int idx = rowIdx * 3 + col;
                LinearLayout tile = new LinearLayout(this);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setGravity(Gravity.CENTER_HORIZONTAL);
                tile.setClickable(true);
                tile.setFocusable(true);
                tile.setPadding(Ui.dp(this, 3), Ui.dp(this, 9), Ui.dp(this, 3), Ui.dp(this, 8));
                tile.addView(Ui.iconTile(this, tIcons[idx], idx == 0 ? Ui.SEAL_SOFT : Ui.BLUE_SOFT, idx == 0 ? Ui.SEAL : Ui.BLUE, 40, 13));
                TextView lab = Ui.text(this, tLabels[idx], 12.5f, Ui.TEXT, true);
                lab.setPadding(0, Ui.dp(this, 6), 0, 0);
                lab.setGravity(Gravity.CENTER);
                tile.addView(lab);
                TextView sub = Ui.text(this, tSubs[idx], 10, Ui.MUTED, false);
                sub.setPadding(0, Ui.dp(this, 2), 0, 0);
                sub.setGravity(Gravity.CENTER);
                sub.setSingleLine(true);
                tile.addView(sub);
                tile.setOnClickListener(v -> {
                    if (idx == 0) { homeDirty = true; startActivity(new Intent(this, WrongBookActivity.class)); }
                    else if (idx == 1) { homeDirty = true; startActivity(new Intent(this, PlanActivity.class)); }
                    else if (idx == 2) startActivity(new Intent(this, FrameworkActivity.class));
                    else if (idx == 3) { startExamFiltered(homeProvince, homeExam, "", "", 3); }
                    else if (idx == 4) startActivity(new Intent(this, FavoritesActivity.class));
                    else startActivity(new Intent(this, BackupActivity.class));
                });
                tr.addView(tile, new LinearLayout.LayoutParams(0, -2, 1));
            }
            if (rowIdx == 0) {
                View tdiv = Ui.divider(this);
                tr.addView(tdiv, new LinearLayout.LayoutParams(Ui.dp(this, 1), Ui.dp(this, 86)));
            }
            toolCard.addView(tr);
            if (rowIdx == 0) {
                View hdiv = Ui.divider(this);
                LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 1));
                hlp.topMargin = Ui.dp(this, 2);
                hlp.bottomMargin = Ui.dp(this, 2);
                toolCard.addView(hdiv, hlp);
            }
        }
        addCard(p, toolCard, 12);

        // 学习数据条
        Models.Stats stats = store.stats();
        LinearLayout statCard = Ui.card(this);
        statCard.setOrientation(LinearLayout.HORIZONTAL);
        statCard.setGravity(Gravity.CENTER_VERTICAL);
        statCard.setPadding(Ui.dp(this, 8), Ui.dp(this, 12), Ui.dp(this, 8), Ui.dp(this, 12));
        String[][] statItems = {{String.valueOf(stats.count), "练习场次"}, {stats.count == 0 ? "—" : String.valueOf(stats.avg), "平均分"}, {String.valueOf(stats.learned), "已学题数"}};
        for (int i = 0; i < statItems.length; i++) {
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView v = Ui.text(this, statItems[i][0], 18, i == 1 ? Ui.BLUE : Ui.TEXT, true);
            v.setGravity(Gravity.CENTER);
            col.addView(v);
            TextView l = Ui.text(this, statItems[i][1], 11, Ui.MUTED, false);
            l.setGravity(Gravity.CENTER);
            l.setPadding(0, Ui.dp(this, 2), 0, 0);
            col.addView(l);
            statCard.addView(col, new LinearLayout.LayoutParams(0, -2, 1));
            if (i < 2) {
                View div = Ui.divider(this);
                LinearLayout.LayoutParams dlp = new LinearLayout.LayoutParams(Ui.dp(this, 1), Ui.dp(this, 26));
                statCard.addView(div, dlp);
            }
        }
        statCard.addView(Ui.icon(this, R.drawable.ic_chevron_right, 18, Color.parseColor("#94A3B8")));
        statCard.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        addCard(p, statCard, 18);

        if (regionTotal == 0) {
            LinearLayout empty = Ui.card(this);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.addView(Ui.iconTile(this, R.drawable.ic_book, Ui.BLUE_SOFT, Ui.BLUE, 52, 999));
            TextView et = Ui.titleText(this, "该地区暂无题目", 18, Ui.TEXT);
            et.setGravity(Gravity.CENTER);
            et.setPadding(0, Ui.dp(this, 10), 0, 0);
            empty.addView(et);
            TextView ed = Ui.text(this, "当前筛选下还没有收录真题，可以切回广东全省继续练习。", 13, Ui.MUTED, false);
            ed.setGravity(Gravity.CENTER);
            ed.setPadding(Ui.dp(this, 10), Ui.dp(this, 6), Ui.dp(this, 10), Ui.dp(this, 12));
            empty.addView(ed);
            TextView btn = Ui.button(this, "切回广东", true);
            btn.setOnClickListener(v -> { homeProvince = "广东"; homeExam = ""; switchTab(0); });
            empty.addView(btn, new LinearLayout.LayoutParams(-1, -2));
            addCard(p, empty, 12);
        } else {
            // 题型分类
            LinearLayout catHeader = new LinearLayout(this);
            catHeader.setOrientation(LinearLayout.HORIZONTAL);
            catHeader.setGravity(Gravity.CENTER_VERTICAL);
            catHeader.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), Ui.dp(this, 8));
            catHeader.addView(Ui.titleText(this, "题型分类", 18, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1));
            TextView all = Ui.text(this, "全部题目 ›", 12, Ui.BLUE, true);
            all.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8));
            all.setOnClickListener(v -> {
                bankProvince = homeProvince; bankExam = homeExam; bankCategory = ""; bankYear = ""; bankQuery = ""; bankLimit = 12;
                switchTab(1);
            });
            catHeader.addView(all);
            p.addView(catHeader);

            List<Models.CountOption> cats = store.categoryOptions(homeProvince, homeExam);
            for (Models.CountOption cat : cats) {
                if (cat.count <= 0) continue;
                LinearLayout row = Ui.card(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(Ui.dp(this, 16), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 13));
                LinearLayout circle = new LinearLayout(this);
                circle.setGravity(Gravity.CENTER);
                circle.setBackground(Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, GradientDrawable.Orientation.TL_BR, 999, this));
                circle.addView(Ui.icon(this, R.drawable.ic_check, 17, Color.WHITE), new LinearLayout.LayoutParams(Ui.dp(this, 17), Ui.dp(this, 17)));
                row.addView(circle, new LinearLayout.LayoutParams(Ui.dp(this, 36), Ui.dp(this, 36)));
                LinearLayout texts = new LinearLayout(this);
                texts.setOrientation(LinearLayout.VERTICAL);
                texts.setPadding(Ui.dp(this, 12), 0, 0, 0);
                texts.addView(Ui.titleText(this, cat.label, 16, Ui.TEXT));
                TextView cnt = Ui.text(this, cat.count + " 道", 12, Ui.MUTED, false);
                cnt.setPadding(0, Ui.dp(this, 2), 0, 0);
                texts.addView(cnt);
                row.addView(texts, new LinearLayout.LayoutParams(0, -2, 1));
                row.addView(Ui.icon(this, R.drawable.ic_chevron_right, 18, Color.parseColor("#94A3B8")));
                row.setOnClickListener(v -> {
                    bankProvince = homeProvince; bankExam = homeExam; bankCategory = cat.value; bankYear = ""; bankQuery = ""; bankLimit = 12;
                    switchTab(1);
                });
                addCard(p, row, 9);
            }
        }

        sv.addView(p);
        content.addView(sv, new FrameLayout.LayoutParams(-1, -1));
    }

    private View questionCard(final Models.Question q, int index, boolean showIndex, boolean showAction) {
        LinearLayout c = Ui.card(this);
        c.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 12));

        FlowLayout meta = Ui.flow(this);
        meta.setGaps(6, 5);
        if (showIndex) {
            meta.addFlow(tag("第 " + index + " 题", Ui.SECONDARY, Ui.MUTED), 0, 0);
        }
        meta.addFlow(tag(q.category == null || q.category.isEmpty() ? "面试题" : q.category, Ui.BLUE_SOFT, Ui.BLUE), 0, 0);
        if (q.examType != null && !q.examType.isEmpty()) meta.addFlow(tag(q.examType, Ui.SECONDARY, Ui.TEXT_SOFT), 0, 0);
        if (q.province != null && !q.province.isEmpty()) meta.addFlow(tag(q.province, Ui.SEAL_SOFT, Ui.SEAL), 0, 0);
        if (q.year > 0) meta.addFlow(tag(q.year + "年", Ui.SECONDARY, Ui.MUTED), 0, 0);
        c.addView(meta, new LinearLayout.LayoutParams(-1, -2));

        TextView title = Ui.text(this, q.title, 15, Ui.TEXT, true);
        title.setMaxLines(3);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setLineSpacing(Ui.dp(this, 5), 1f);
        title.setPadding(0, Ui.dp(this, 9), 0, Ui.dp(this, 7));
        c.addView(title);

        LinearLayout footer = new LinearLayout(this);
        footer.setOrientation(LinearLayout.HORIZONTAL);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        TextView metaText = Ui.text(this, (q.duration.isEmpty() ? "" : "参考 " + q.duration + " · ") + q.source, 11, Ui.MUTED, false);
        metaText.setMaxLines(1);
        metaText.setEllipsize(TextUtils.TruncateAt.END);
        footer.addView(metaText, new LinearLayout.LayoutParams(0, -2, 1));
        if (showAction) {
            TextView practice = Ui.smallButton(this, "去练习", true);
            practice.setPadding(Ui.dp(this, 13), Ui.dp(this, 7), Ui.dp(this, 13), Ui.dp(this, 7));
            practice.setOnClickListener(v -> startPractice(q.id, "single"));
            LinearLayout.LayoutParams plp = new LinearLayout.LayoutParams(-2, -2);
            plp.leftMargin = Ui.dp(this, 8);
            footer.addView(practice, plp);
        }
        c.addView(footer);
        c.setOnClickListener(v -> openQuestion(q.id));
        return c;
    }

    private TextView tag(String text, int bg, int color) {
        return Ui.tag(this, text, bg, color);
    }

    // ==================== 题库 ====================
    private void showBank() {
        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);

        TextView heading = Ui.titleText(this, "面试题库", 24, Ui.TEXT);
        p.addView(heading);
        TextView sub = Ui.text(this, "共 " + store.questionCount() + " 道 · 可按题型、地区、年份筛选", 12, Ui.MUTED, false);
        sub.setPadding(0, Ui.dp(this, 4), 0, Ui.dp(this, 12));
        p.addView(sub);

        // 真题搜索入口
        LinearLayout searchEntry = Ui.card(this);
        searchEntry.setOrientation(LinearLayout.HORIZONTAL);
        searchEntry.setGravity(Gravity.CENTER_VERTICAL);
        searchEntry.setPadding(Ui.dp(this, 14), Ui.dp(this, 11), Ui.dp(this, 14), Ui.dp(this, 11));
        searchEntry.addView(Ui.iconTile(this, R.drawable.ic_search, Ui.BLUE_SOFT, Ui.BLUE, 38, 999));
        LinearLayout st = new LinearLayout(this);
        st.setOrientation(LinearLayout.VERTICAL);
        st.setPadding(Ui.dp(this, 11), 0, 0, 0);
        st.addView(Ui.text(this, "真题搜索", 14, Ui.TEXT, true));
        TextView bankSearchSub = Ui.text(this, "输入题干、关键词或面试单位，查找全部 " + store.questionCount() + " 道真题", 11, Ui.MUTED, false);
        bankSearchSub.setSingleLine(true);
        bankSearchSub.setEllipsize(android.text.TextUtils.TruncateAt.END);
        st.addView(bankSearchSub);
        searchEntry.addView(st, new LinearLayout.LayoutParams(0, -2, 1));
        searchEntry.addView(Ui.icon(this, R.drawable.ic_chevron_right, 18, Color.parseColor("#94A3B8")));
        searchEntry.setOnClickListener(v -> startActivity(new Intent(this, SearchActivity.class)));
        addCard(p, searchEntry, 12);

        // 考试类型 tabs
        FlowLayout examTabs = segmentRow(
                new String[]{"全部真题", "公务员面试", "事业单位面试"},
                new String[]{"", "公务员面试", "事业单位面试"},
                bankExam,
                val -> { bankExam = val; bankLimit = 12; showBank(); });
        p.addView(examTabs, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 10)));

        // 搜索行
        LinearLayout searchRow = new LinearLayout(this);
        searchRow.setOrientation(LinearLayout.HORIZONTAL);
        searchRow.setGravity(Gravity.CENTER_VERTICAL);
        bankSearchView = Ui.input(this, "搜索题干、面试单位、地区或年份", 1);
        bankSearchView.setSingleLine(true);
        bankSearchView.setTextSize(14);
        bankSearchView.setText(bankQuery);
        searchRow.addView(bankSearchView, new LinearLayout.LayoutParams(0, -2, 1));
        TextView clear = Ui.smallButton(this, "重置", false);
        clear.setPadding(Ui.dp(this, 13), Ui.dp(this, 10), Ui.dp(this, 13), Ui.dp(this, 10));
        clear.setOnClickListener(v -> {
            bankQuery = ""; bankProvince = "all"; bankExam = ""; bankCategory = ""; bankYear = ""; bankLimit = 12;
            showBank();
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(-2, -2);
        clp.leftMargin = Ui.dp(this, 8);
        searchRow.addView(clear, clp);
        addCard(p, searchRow, 8);

        // 筛选行：自动换行，窄屏也不会被截断
        FlowLayout filterRow = Ui.flow(this);
        filterRow.setGaps(8, 6);
        TextView provinceChip = filterDropdown("地区：" + ("all".equals(bankProvince) ? "全部" : Ui.regionName(bankProvince)), !"all".equals(bankProvince));
        provinceChip.setOnClickListener(v -> pickProvinceFilter());
        filterRow.addFlow(provinceChip, 0, 0);
        TextView categoryChip = filterDropdown("题型：" + (bankCategory.isEmpty() ? "全部" : bankCategory), !bankCategory.isEmpty());
        categoryChip.setOnClickListener(v -> pickCategoryFilter());
        filterRow.addFlow(categoryChip, 0, 0);
        TextView yearChip = filterDropdown("年份：" + (bankYear.isEmpty() ? "全部" : bankYear + " 年"), !bankYear.isEmpty());
        yearChip.setOnClickListener(v -> pickYearFilter());
        filterRow.addFlow(yearChip, 0, 0);
        p.addView(filterRow, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 4)));

        LinearLayout listHeader = new LinearLayout(this);
        listHeader.setOrientation(LinearLayout.HORIZONTAL);
        listHeader.setGravity(Gravity.CENTER_VERTICAL);
        listHeader.setPadding(Ui.dp(this, 2), Ui.dp(this, 4), Ui.dp(this, 2), Ui.dp(this, 6));
        listHeader.addView(Ui.titleText(this, "题目列表", 17, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1));
        bankCountView = Ui.text(this, "", 11, Ui.MUTED, false);
        listHeader.addView(bankCountView);
        p.addView(listHeader);

        bankListHost = new LinearLayout(this);
        bankListHost.setOrientation(LinearLayout.VERTICAL);
        p.addView(bankListHost);

        sv.addView(p);
        content.addView(sv, new FrameLayout.LayoutParams(-1, -1));

        bankSearchView.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                bankQuery = s.toString();
                bankLimit = 12;
                refreshBankList();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        refreshBankList();
    }

    private TextView filterDropdown(String label, boolean active) {
        TextView t = Ui.text(this, label + " ▾", 12, active ? Ui.BLUE : Ui.TEXT_SOFT, active);
        t.setGravity(Gravity.CENTER);
        t.setMinHeight(Ui.dp(this, 36));
        t.setPadding(Ui.dp(this, 13), Ui.dp(this, 8), Ui.dp(this, 13), Ui.dp(this, 8));
        t.setBackground(active ? Ui.bordered(Ui.BLUE_SOFT, Color.parseColor("#C7D6F8"), 999, 1, this) : Ui.rounded(Ui.SECONDARY, 999, this));
        t.setClickable(true);
        return t;
    }

    private void pickProvinceFilter() {
        List<Models.CountOption> options = new ArrayList<>();
        options.add(new Models.CountOption("all", "全部地区", store.questionCount()));
        options.addAll(store.provinceOptions());
        String[] labels = new String[options.size()];
        int checked = 0;
        for (int i = 0; i < options.size(); i++) {
            labels[i] = options.get(i).value.equals("all") ? "全部地区" : options.get(i).label + "（" + options.get(i).count + "）";
            if (options.get(i).value.equals(bankProvince)) checked = i;
        }
        new AlertDialog.Builder(this).setTitle("筛选地区").setSingleChoiceItems(labels, checked, (d, which) -> {
            bankProvince = options.get(which).value; bankLimit = 12; d.dismiss(); showBank();
        }).setNegativeButton("取消", null).show();
    }

    private void pickCategoryFilter() {
        List<Models.CountOption> options = store.categoryOptions(bankProvince, bankExam);
        String[] labels = new String[options.size() + 1];
        labels[0] = "全部题型";
        int checked = 0;
        for (int i = 0; i < options.size(); i++) {
            labels[i + 1] = options.get(i).value + "（" + options.get(i).count + "）";
            if (options.get(i).value.equals(bankCategory)) checked = i + 1;
        }
        new AlertDialog.Builder(this).setTitle("筛选题型").setSingleChoiceItems(labels, checked, (d, which) -> {
            bankCategory = which == 0 ? "" : options.get(which - 1).value; bankLimit = 12; d.dismiss(); showBank();
        }).setNegativeButton("取消", null).show();
    }

    private void pickYearFilter() {
        List<Models.CountOption> options = store.yearOptions(bankProvince, bankExam);
        String[] labels = new String[options.size() + 1];
        labels[0] = "全部年份";
        int checked = 0;
        for (int i = 0; i < options.size(); i++) {
            labels[i + 1] = options.get(i).value + " 年（" + options.get(i).count + "）";
            if (options.get(i).value.equals(bankYear)) checked = i + 1;
        }
        new AlertDialog.Builder(this).setTitle("筛选年份").setSingleChoiceItems(labels, checked, (d, which) -> {
            bankYear = which == 0 ? "" : options.get(which - 1).value; bankLimit = 12; d.dismiss(); showBank();
        }).setNegativeButton("取消", null).show();
    }

    private void refreshBankList() {
        if (bankListHost == null || bankCountView == null) return;
        bankListHost.removeAllViews();
        int total = store.count(bankProvince, bankExam, bankCategory, bankYear, bankQuery);
        bankCountView.setText("共 " + total + " 道");
        List<Models.Question> list = store.filter(bankProvince, bankExam, bankCategory, bankYear, bankQuery, bankLimit);
        if (list.isEmpty()) {
            LinearLayout empty = Ui.card(this);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.addView(Ui.iconTile(this, R.drawable.ic_search, Ui.BLUE_SOFT, Ui.BLUE, 48, 999));
            TextView t = Ui.titleText(this, "未找到符合条件的题目", 17, Ui.TEXT);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 10), 0, 0);
            empty.addView(t);
            TextView d = Ui.text(this, "试试放宽筛选条件或清空关键词。", 13, Ui.MUTED, false);
            d.setGravity(Gravity.CENTER);
            d.setPadding(0, Ui.dp(this, 5), 0, Ui.dp(this, 10));
            empty.addView(d);
            addCard(bankListHost, empty, 8);
            return;
        }
        for (int i = 0; i < list.size(); i++) {
            addCard(bankListHost, questionCard(list.get(i), i + 1, true, true), 10);
        }
        if (total > list.size()) {
            int remaining = total - list.size();
            TextView more = Ui.button(this, "加载更多（还有 " + remaining + " 题）", false);
            more.setOnClickListener(v -> { bankLimit += 12; refreshBankList(); });
            addCard(bankListHost, more, 8);
        } else {
            TextView end = Ui.text(this, "已全部加载，共 " + total + " 道题", 11, Ui.MUTED, false);
            end.setGravity(Gravity.CENTER);
            end.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
            bankListHost.addView(end);
        }
    }

    // ==================== 模考 ====================
    private void showMock() {
        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);

        final int matched = store.count("", mockExam, mockCategory, mockYear, "");
        boolean enough = matched >= 3;

        LinearLayout hero = new LinearLayout(this);
        hero.setOrientation(LinearLayout.VERTICAL);
        hero.setPadding(Ui.dp(this, 20), Ui.dp(this, 18), Ui.dp(this, 20), Ui.dp(this, 18));
        Ui.heroBg(hero, 24);
        TextView chip = Ui.text(this, "整套模拟", 11, Color.WHITE, true);
        chip.setPadding(Ui.dp(this, 10), Ui.dp(this, 5), Ui.dp(this, 10), Ui.dp(this, 5));
        chip.setBackground(Ui.rounded(Color.parseColor("#47FFFFFF"), 999, this));
        hero.addView(chip, new LinearLayout.LayoutParams(-2, -2));
        TextView title = Ui.titleText(this, "组一套 3 题模拟", 26, Color.WHITE);
        title.setPadding(0, Ui.dp(this, 10), 0, 0);
        hero.addView(title);
        TextView desc = Ui.text(this, "3 题 · 15 分钟 · 满分 100", 12, Color.parseColor("#E7F0FF"), false);
        desc.setPadding(0, Ui.dp(this, 5), 0, 0);
        hero.addView(desc);
        LinearLayout startBtn = new LinearLayout(this);
        startBtn.setOrientation(LinearLayout.HORIZONTAL);
        startBtn.setGravity(Gravity.CENTER);
        startBtn.setBackground(Ui.rounded(Color.WHITE, 999, this));
        startBtn.setPadding(Ui.dp(this, 16), Ui.dp(this, 13), Ui.dp(this, 16), Ui.dp(this, 13));
        startBtn.setElevation(Ui.dp(this, 2));
        startBtn.setAlpha(enough ? 1f : 0.55f);
        startBtn.setMinimumHeight(Ui.dp(this, 48));
        startBtn.addView(Ui.icon(this, R.drawable.ic_play, 18, Ui.BLUE), Ui.lpMargins(Ui.dp(this, 18), Ui.dp(this, 18), 0, 0, Ui.dp(this, 7), 0));
        TextView startBtnLabel = Ui.text(this, "开始组卷", 16, Ui.BLUE_DARK, true);
        startBtnLabel.setGravity(Gravity.CENTER_VERTICAL);
        startBtn.addView(startBtnLabel, new LinearLayout.LayoutParams(-2, -2));
        startBtn.setOnClickListener(v -> {
            if (matched < 3) {
                Toast.makeText(this, "当前筛选仅 " + matched + " 题，至少需要 3 题", Toast.LENGTH_SHORT).show();
                return;
            }
            startMockFiltered("", mockExam, mockCategory, mockYear, 3);
        });
        hero.addView(startBtn, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 16), 0, 0));
        TextView hint = Ui.text(this, enough ? "当前筛选可抽 " + matched + " 题" : "当前筛选仅 " + matched + " 题，请放宽筛选", 11, Color.parseColor("#DDE9FF"), false);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, Ui.dp(this, 8), 0, 0);
        hero.addView(hint);
        addCard(p, hero, 14);

        // 考试类型
        LinearLayout examCard = Ui.card(this);
        LinearLayout examHead = new LinearLayout(this);
        examHead.setGravity(Gravity.CENTER_VERTICAL);
        examHead.addView(Ui.text(this, "考试类型", 14, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        examHead.addView(Ui.text(this, "单选", 11, Ui.MUTED, false));
        examCard.addView(examHead);
        addPillGroup(examCard, new String[]{"全部真题", "公务员面试", "事业单位面试"}, new String[]{"", "公务员面试", "事业单位面试"}, mockExam, val -> { mockExam = val; showMock(); });
        addCard(p, examCard, 12);

        // 题型
        LinearLayout catCard = Ui.card(this);
        LinearLayout catHead = new LinearLayout(this);
        catHead.setGravity(Gravity.CENTER_VERTICAL);
        catHead.addView(Ui.text(this, "题型", 14, Ui.TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        catHead.addView(Ui.text(this, "单选", 11, Ui.MUTED, false));
        catCard.addView(catHead);
        List<Models.CountOption> catOpts = store.categoryOptions("", mockExam);
        List<String> catLabels = new ArrayList<>();
        List<String> catVals = new ArrayList<>();
        catLabels.add("不限题型"); catVals.add("");
        for (Models.CountOption o : catOpts) { catLabels.add(o.value); catVals.add(o.value); }
        addPillGroup(catCard, catLabels.toArray(new String[0]), catVals.toArray(new String[0]), mockCategory, val -> { mockCategory = val; showMock(); });
        addCard(p, catCard, 12);

        // 年份与计时
        LinearLayout yearCard = Ui.card(this);
        yearCard.addView(Ui.text(this, "年份", 14, Ui.TEXT, true));
        TextView yearSelector = filterDropdown(mockYear.isEmpty() ? "不限年份" : mockYear + " 年", !mockYear.isEmpty());
        yearSelector.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        yearSelector.setOnClickListener(v -> {
            List<Models.CountOption> yOpts = store.yearOptions("", mockExam);
            String[] labels = new String[yOpts.size() + 1];
            labels[0] = "不限年份";
            int checked = 0;
            for (int i = 0; i < yOpts.size(); i++) {
                labels[i + 1] = yOpts.get(i).value + " 年（" + yOpts.get(i).count + " 题）";
                if (yOpts.get(i).value.equals(mockYear)) checked = i + 1;
            }
            new AlertDialog.Builder(this).setTitle("筛选年份").setSingleChoiceItems(labels, checked, (d, which) -> {
                mockYear = which == 0 ? "" : yOpts.get(which - 1).value; d.dismiss(); showMock();
            }).setNegativeButton("取消", null).show();
        });
        yearCard.addView(yearSelector, Ui.lpMargins(-2, -2, 0, Ui.dp(this, 10), 0, 0));
        View sep = Ui.divider(this);
        yearCard.addView(sep, Ui.lpMargins(-1, Ui.dp(this, 1), 0, Ui.dp(this, 14), 0, Ui.dp(this, 14)));
        yearCard.addView(Ui.text(this, "题量与计时", 14, Ui.TEXT, true));
        LinearLayout timing = new LinearLayout(this);
        timing.setOrientation(LinearLayout.HORIZONTAL);
        String[][] tt = {{"3 题", "题量"}, {"15 分钟", "整套用时"}, {"100 分", "满分"}};
        int[] ti = {R.drawable.ic_layers, R.drawable.ic_clock, R.drawable.ic_chart};
        for (int i = 0; i < 3; i++) {
            LinearLayout box = Ui.softCard(this);
            box.setGravity(Gravity.CENTER_HORIZONTAL);
            box.setPadding(Ui.dp(this, 4), Ui.dp(this, 10), Ui.dp(this, 4), Ui.dp(this, 10));
            box.addView(Ui.icon(this, ti[i], 16, Ui.BLUE));
            TextView v = Ui.text(this, tt[i][0], 12, Ui.TEXT, true);
            v.setPadding(0, Ui.dp(this, 5), 0, 0);
            box.addView(v);
            TextView l = Ui.text(this, tt[i][1], 10, Ui.MUTED, false);
            box.addView(l);
            LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) blp.leftMargin = Ui.dp(this, 8);
            timing.addView(box, blp);
        }
        yearCard.addView(timing, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 10), 0, 0));
        TextView tip = Ui.text(this, "单题作答上限 5 分钟，思考时间计入整套计时。", 11, Ui.MUTED, false);
        tip.setPadding(0, Ui.dp(this, 10), 0, 0);
        yearCard.addView(tip);
        addCard(p, yearCard, 12);

        // 全真模拟入口
        LinearLayout examCard2 = Ui.card(this);
        examCard2.setPadding(Ui.dp(this, 15), Ui.dp(this, 13), Ui.dp(this, 15), Ui.dp(this, 13));
        LinearLayout examHead2 = new LinearLayout(this);
        examHead2.setGravity(Gravity.CENTER_VERTICAL);
        examHead2.addView(Ui.iconTile(this, R.drawable.ic_play, Ui.GREEN_LIGHT, Ui.GREEN, 38, 12));
        LinearLayout examTexts = new LinearLayout(this);
        examTexts.setOrientation(LinearLayout.VERTICAL);
        examTexts.setPadding(Ui.dp(this, 11), 0, 0, 0);
        examTexts.addView(Ui.titleText(this, "全真模拟 · 考场模式", 15.5f, Ui.TEXT));
        TextView exSub = Ui.text(this, "按上方筛选抽 3 题，每题提交后直接下一题；交卷后统一出分、统一看解析。", 11.5f, Ui.MUTED, false);
        exSub.setLineSpacing(Ui.dp(this, 3), 1f);
        exSub.setPadding(0, Ui.dp(this, 3), 0, 0);
        examTexts.addView(exSub);
        examHead2.addView(examTexts, new LinearLayout.LayoutParams(0, -2, 1));
        examCard2.addView(examHead2);
        TextView examBtn = Ui.button(this, "开始全真模拟", true);
        examBtn.setOnClickListener(v -> {
            if (matched < 3) {
                Toast.makeText(this, "当前筛选仅 " + matched + " 题，至少需要 3 题", Toast.LENGTH_SHORT).show();
                return;
            }
            startExamFiltered("", mockExam, mockCategory, mockYear, 3);
        });
        examCard2.addView(examBtn, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 12), 0, 0));
        addCard(p, examCard2, 12);

        TextView historyBtn = Ui.button(this, "查看练习记录", false);
        historyBtn.setOnClickListener(v -> switchTab(3));
        addCard(p, historyBtn, 8);

        TextView hintOnline = Ui.text(this, "全程离线可用 · 配置 AI 后可获得更细致的点评", 11, Ui.MUTED, false);
        hintOnline.setGravity(Gravity.CENTER);
        p.addView(hintOnline);

        sv.addView(p);
        content.addView(sv, new FrameLayout.LayoutParams(-1, -1));
    }

    private void addPillGroup(LinearLayout parent, String[] labels, String[] values, String current, Consumer<String> onSelect) {
        FlowLayout flow = Ui.flow(this);
        flow.setGaps(8, 8);
        for (int i = 0; i < labels.length; i++) {
            final String val = values[i];
            boolean active = current.equals(val);
            TextView pill = Ui.text(this, labels[i], 12, active ? Color.WHITE : Ui.TEXT_SOFT, active);
            pill.setGravity(Gravity.CENTER);
            pill.setMinHeight(Ui.dp(this, 36));
            pill.setPadding(Ui.dp(this, 13), Ui.dp(this, 8), Ui.dp(this, 13), Ui.dp(this, 8));
            if (active) pill.setBackground(Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 999, this));
            else pill.setBackground(Ui.rounded(Color.parseColor("#EEF2F8"), 999, this));
            pill.setClickable(true);
            pill.setFocusable(true);
            pill.setOnClickListener(v -> onSelect.accept(val));
            flow.addFlow(pill, 0, 0);
        }
        LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(-1, -2);
        flp.topMargin = Ui.dp(this, 9);
        parent.addView(flow, flp);
    }

    // ==================== 记录 ====================
    private void showHistory() {
        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);

        Models.Stats stats = store.stats();

        // 页头：标题 + 已学徽标 + 一句引导语
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.titleText(this, "练习记录", 22, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1));
        TextView learnedTag = Ui.tag(this, "已学 " + stats.learned + " 题", Ui.BLUE_LIGHT, Ui.BLUE);
        head.addView(learnedTag);
        p.addView(head, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 2), 0, Ui.dp(this, 4)));
        TextView subline = Ui.text(this, "每一次开口练习，都会留下成长的轨迹", 12, Ui.MUTED, false);
        p.addView(subline, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 12)));

        // 概览卡：三枚等宽指标块，去掉重复文案与生硬分隔线
        LinearLayout statsCard = new LinearLayout(this);
        statsCard.setOrientation(LinearLayout.VERTICAL);
        statsCard.setPadding(Ui.dp(this, 14), Ui.dp(this, 13), Ui.dp(this, 14), Ui.dp(this, 14));
        statsCard.setBackground(Ui.bordered(Color.WHITE, Color.parseColor("#DCE7FA"), 20, 1, this));
        statsCard.setElevation(Ui.dp(this, 1));
        statsCard.setClipToOutline(true);
        LinearLayout overviewHead = new LinearLayout(this);
        overviewHead.setOrientation(LinearLayout.HORIZONTAL);
        overviewHead.setGravity(Gravity.CENTER_VERTICAL);
        TextView overviewTitle = Ui.text(this, "练习概览", 12, Ui.TEXT_SOFT, true);
        overviewTitle.setLetterSpacing(0.04f);
        overviewHead.addView(overviewTitle, new LinearLayout.LayoutParams(0, -2, 1));
        overviewHead.addView(Ui.text(this, "数据仅保存在本机", 11, Ui.MUTED, false));
        statsCard.addView(overviewHead, new LinearLayout.LayoutParams(-1, -2));

        LinearLayout tiles = new LinearLayout(this);
        tiles.setOrientation(LinearLayout.HORIZONTAL);
        String[][] items = {
                {String.valueOf(stats.count), "练习场次"},
                {stats.count == 0 ? "—" : String.valueOf(stats.avg), "平均分"},
                {stats.count == 0 ? "—" : String.valueOf(stats.best), "最高分"}
        };
        int[] tileTints = {Color.parseColor("#F5F7FB"), Color.parseColor("#EDF3FF"), Color.parseColor("#EFF9F5")};
        int[] tileColors = {Ui.TEXT, Ui.BLUE, Ui.GREEN};
        for (int i = 0; i < 3; i++) {
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER);
            tile.setMinimumHeight(Ui.dp(this, 74));
            tile.setPadding(Ui.dp(this, 6), Ui.dp(this, 11), Ui.dp(this, 6), Ui.dp(this, 11));
            tile.setBackground(Ui.rounded(tileTints[i], 14, this));
            TextView v = Ui.text(this, items[i][0], 24, tileColors[i], true);
            v.setGravity(Gravity.CENTER);
            tile.addView(v);
            TextView l = Ui.text(this, items[i][1], 11, Ui.MUTED, false);
            l.setGravity(Gravity.CENTER);
            l.setPadding(0, Ui.dp(this, 3), 0, 0);
            tile.addView(l);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) tlp.leftMargin = Ui.dp(this, 8);
            tiles.addView(tile, tlp);
        }
        statsCard.addView(tiles, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 10), 0, 0));
        addCard(p, statsCard, 10);

        LinearLayout listHead = new LinearLayout(this);
        listHead.setOrientation(LinearLayout.HORIZONTAL);
        listHead.setGravity(Gravity.CENTER_VERTICAL);
        listHead.setPadding(Ui.dp(this, 2), 0, Ui.dp(this, 2), Ui.dp(this, 8));
        listHead.addView(Ui.titleText(this, "练习明细", 16, Ui.TEXT), new LinearLayout.LayoutParams(0, -2, 1));
        listHead.addView(Ui.text(this, "按时间倒序", 11, Ui.MUTED, false));
        p.addView(listHead, new LinearLayout.LayoutParams(-1, -2));

        FlowLayout filterRow = Ui.flow(this);
        filterRow.setGaps(8, 6);
        String[] fl = {"全部", "单题练习", "整套模拟"};
        String[] fv = {"", "single", "mock"};
        for (int i = 0; i < 3; i++) {
            final String fval = fv[i];
            boolean active = historyFilter.equals(fval);
            TextView chip = Ui.text(this, fl[i], 12, active ? Color.WHITE : Ui.TEXT_SOFT, active);
            chip.setGravity(Gravity.CENTER);
            chip.setMinHeight(Ui.dp(this, 36));
            chip.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
            chip.setBackground(active ? Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 999, this) : Ui.rounded(Ui.SECONDARY, 999, this));
            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setOnClickListener(v -> { historyFilter = fval; switchTab(3); });
            filterRow.addFlow(chip, 0, 0);
        }
        p.addView(filterRow, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 2), 0, Ui.dp(this, 12)));

        List<Models.Attempt> all = store.attempts(250);
        List<Models.Attempt> list = new ArrayList<>();
        for (Models.Attempt a : all) {
            if (historyFilter.isEmpty() || historyFilter.equals(a.mode)
                    || ("single".equals(historyFilter) && "continue".equals(a.mode))
                    || ("mock".equals(historyFilter) && "exam".equals(a.mode))) list.add(a);
        }
        if (list.isEmpty()) {
            boolean hasAny = stats.count > 0;
            LinearLayout empty = Ui.card(this);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            empty.addView(Ui.iconTile(this, R.drawable.ic_history, Ui.BLUE_SOFT, Ui.BLUE, 50, 999));
            TextView t = Ui.titleText(this, hasAny ? "当前筛选下暂无记录" : "还没有练习记录", 17, Ui.TEXT);
            t.setGravity(Gravity.CENTER);
            t.setPadding(0, Ui.dp(this, 10), 0, 0);
            empty.addView(t);
            TextView d = Ui.text(this, hasAny ? "换一个筛选条件看看，或者去题库继续练一题" : "到“首页”或“题库”里选一道题开始吧", 13, Ui.MUTED, false);
            d.setGravity(Gravity.CENTER);
            d.setPadding(0, Ui.dp(this, 5), 0, Ui.dp(this, 12));
            empty.addView(d);
            TextView go = Ui.button(this, hasAny ? "查看全部记录" : "去题库挑一题", true);
            go.setOnClickListener(v -> {
                if (hasAny) { historyFilter = ""; switchTab(3); }
                else { bankProvince = "all"; bankExam = ""; bankCategory = ""; bankYear = ""; bankQuery = ""; switchTab(1); }
            });
            empty.addView(go, new LinearLayout.LayoutParams(-1, -2));
            addCard(p, empty, 12);
        } else {
            for (Models.Attempt a : list) addCard(p, historyCard(a), 10);
            if (stats.count > all.size()) {
                TextView more = Ui.text(this, "仅展示最近 " + all.size() + " 条记录（共 " + stats.count + " 次练习）", 11, Ui.MUTED, false);
                more.setGravity(Gravity.CENTER);
                more.setPadding(Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 10));
                p.addView(more, new LinearLayout.LayoutParams(-1, -2));
            }
        }

        sv.addView(p);
        content.addView(sv, new FrameLayout.LayoutParams(-1, -1));
    }

    private View historyCard(final Models.Attempt a) {
        LinearLayout c = Ui.card(this);
        c.setPadding(Ui.dp(this, 15), Ui.dp(this, 13), Ui.dp(this, 15), Ui.dp(this, 12));

        LinearLayout top = new LinearLayout(this);
        top.setOrientation(LinearLayout.HORIZONTAL);
        top.setGravity(Gravity.TOP);
        LinearLayout left = new LinearLayout(this);
        left.setOrientation(LinearLayout.VERTICAL);
        FlowLayout badges = Ui.flow(this);
        badges.setGaps(6, 5);
        badges.addFlow(tag("已完成", Ui.GREEN_LIGHT, Ui.GREEN), 0, 0);
        String modeLabel = "exam".equals(a.mode) ? "全真模拟" : "mock".equals(a.mode) ? "整套模拟" : "continue".equals(a.mode) ? "继续练习" : "单题练习";
        badges.addFlow(tag(modeLabel, Ui.BLUE_SOFT, Ui.BLUE), 0, 0);
        badges.addFlow(tag("ai".equals(a.evaluation.source) ? "AI 评分" : "本地评分", Ui.SECONDARY, Ui.MUTED), 0, 0);
        left.addView(badges, new LinearLayout.LayoutParams(-1, -2));
        TextView title = Ui.titleText(this, a.title, 16, Ui.TEXT);
        title.setMaxLines(2);
        title.setEllipsize(TextUtils.TruncateAt.END);
        title.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 5));
        left.addView(title);
        TextView meta = Ui.text(this, Ui.formatDateTime(a.createdAt) + " · 用时 " + Ui.formatDurationShort(a.answerSec + a.thinkingSec), 11, Ui.MUTED, false);
        left.addView(meta);
        top.addView(left, new LinearLayout.LayoutParams(0, -2, 1));

        LinearLayout seal = new LinearLayout(this);
        seal.setOrientation(LinearLayout.VERTICAL);
        seal.setGravity(Gravity.CENTER);
        seal.setBackground(Ui.bordered(Color.WHITE, Color.parseColor(Ui.scoreColor(a.totalScore)), 999, 2, this));
        TextView score = Ui.text(this, String.valueOf(a.totalScore), 17, Color.parseColor(Ui.scoreColor(a.totalScore)), true);
        score.setGravity(Gravity.CENTER);
        seal.addView(score);
        top.addView(seal, new LinearLayout.LayoutParams(Ui.dp(this, 48), Ui.dp(this, 48)));
        c.addView(top);

        TextView sub = Ui.text(this, "内容 " + a.contentScore + " / 60  ·  表达 " + a.speechScore + " / 40", 11, Ui.MUTED, false);
        sub.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 8));
        c.addView(sub);

        View line = Ui.divider(this);
        c.addView(line, new LinearLayout.LayoutParams(-1, Ui.dp(this, 1)));

        LinearLayout bottom = new LinearLayout(this);
        bottom.setOrientation(LinearLayout.HORIZONTAL);
        bottom.setGravity(Gravity.CENTER_VERTICAL);
        bottom.setPadding(0, Ui.dp(this, 9), 0, 0);
        TextView hint = Ui.text(this, "查看完整评分、失分定位与改进建议", 11, Ui.MUTED, false);
        bottom.addView(hint, new LinearLayout.LayoutParams(0, -2, 1));
        TextView viewBtn = Ui.smallButton(this, "查看复盘", false);
        viewBtn.setOnClickListener(v -> startActivity(new Intent(this, ReportActivity.class).putExtra("record_id", a.id)));
        bottom.addView(viewBtn);
        c.addView(bottom);
        c.setOnClickListener(v -> startActivity(new Intent(this, ReportActivity.class).putExtra("record_id", a.id)));
        return c;
    }

    // ==================== 我的 ====================
    private void showMore() {
        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);
        Models.Stats stats = store.stats();

        // 用户资料卡
        LinearLayout profile = new LinearLayout(this);
        profile.setOrientation(LinearLayout.HORIZONTAL);
        profile.setGravity(Gravity.CENTER_VERTICAL);
        profile.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16));
        profile.setBackground(Ui.gradient(Color.parseColor("#E4EDFF"), Color.parseColor("#F4F8FF"), GradientDrawable.Orientation.TL_BR, 20, this));
        profile.setElevation(Ui.dp(this, 1));
        LinearLayout avatar = Ui.iconTile(this, R.drawable.ic_user, Color.parseColor("#D9E5F7"), Color.parseColor("#63748E"), 54, 999);
        profile.addView(avatar, new LinearLayout.LayoutParams(Ui.dp(this, 54), Ui.dp(this, 54)));
        LinearLayout info = new LinearLayout(this);
        info.setOrientation(LinearLayout.VERTICAL);
        info.setPadding(Ui.dp(this, 14), 0, 0, 0);
        LinearLayout nameRow = new LinearLayout(this);
        nameRow.setOrientation(LinearLayout.HORIZONTAL);
        nameRow.setGravity(Gravity.CENTER_VERTICAL);
        nameRow.addView(Ui.titleText(this, "本地学习者", 20, Ui.TEXT));
        TextView status = tag("备考中", Ui.BLUE, Color.WHITE);
        nameRow.addView(status, Ui.lpMargins(-2, -2, Ui.dp(this, 8), 0, 0, 0));
        info.addView(nameRow);
        TextView sub = Ui.text(this, "无需登录 · 数据只保存在本机", 12, Ui.MUTED, false);
        sub.setPadding(0, Ui.dp(this, 4), 0, 0);
        info.addView(sub);
        info.addView(Ui.text(this, "每天开口练一题", 12, Ui.MUTED, false));
        profile.addView(info, new LinearLayout.LayoutParams(0, -2, 1));
        profile.addView(Ui.icon(this, R.drawable.ic_chevron_right, 18, Color.parseColor("#8292A8")));
        profile.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        addCard(p, profile, 12);

        // 我的学习数据 hero
        LinearLayout dataHero = new LinearLayout(this);
        dataHero.setOrientation(LinearLayout.VERTICAL);
        dataHero.setPadding(Ui.dp(this, 16), Ui.dp(this, 14), Ui.dp(this, 16), Ui.dp(this, 14));
        Ui.heroBg(dataHero, 20);
        LinearLayout dataHead = new LinearLayout(this);
        dataHead.setGravity(Gravity.CENTER_VERTICAL);
        dataHead.addView(Ui.text(this, "我的学习数据", 15, Color.WHITE, true), new LinearLayout.LayoutParams(0, -2, 1));
        dataHead.addView(Ui.text(this, "查看详情 ›", 12, Color.parseColor("#E7F0FF"), true));
        dataHero.addView(dataHead);
        LinearLayout nums = new LinearLayout(this);
        nums.setOrientation(LinearLayout.HORIZONTAL);
        nums.setPadding(0, Ui.dp(this, 12), 0, 0);
        String[][] items = {{String.valueOf(stats.count), "练习场次"}, {stats.count == 0 ? "—" : String.valueOf(stats.avg), "平均分"}, {String.valueOf(stats.learned), "已学题数"}};
        for (String[] item : items) {
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.CENTER);
            col.setBackground(Ui.rounded(Color.parseColor("#26FFFFFF"), 14, this));
            col.setPadding(Ui.dp(this, 4), Ui.dp(this, 9), Ui.dp(this, 4), Ui.dp(this, 9));
            TextView v = Ui.text(this, item[0], 20, Color.WHITE, true);
            v.setGravity(Gravity.CENTER);
            col.addView(v);
            TextView l = Ui.text(this, item[1], 11, Color.parseColor("#DDE9FF"), false);
            l.setGravity(Gravity.CENTER);
            l.setPadding(0, Ui.dp(this, 2), 0, 0);
            col.addView(l);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1);
            if (nums.getChildCount() > 0) lp.leftMargin = Ui.dp(this, 8);
            nums.addView(col, lp);
        }
        dataHero.addView(nums);
        dataHero.setOnClickListener(v -> startActivity(new Intent(this, ProfileActivity.class)));
        addCard(p, dataHero, 12);

        // 快捷入口 4 宫格
        LinearLayout quick = Ui.card(this);
        quick.setOrientation(LinearLayout.HORIZONTAL);
        quick.setPadding(Ui.dp(this, 4), Ui.dp(this, 8), Ui.dp(this, 4), Ui.dp(this, 8));
        String[] labels = {"继续练习", "我的记录", "历史复盘", "模型设置"};
        int[] icons = {R.drawable.ic_layers, R.drawable.ic_history, R.drawable.ic_book, R.drawable.ic_sparkles};
        int[][] tones = {{Color.parseColor("#4D91FF"), Color.parseColor("#2467E8")}, {Color.parseColor("#FF9B5A"), Color.parseColor("#F0682F")}, {Color.parseColor("#43BF9A"), Color.parseColor("#25966F")}, {Color.parseColor("#8A73E8"), Color.parseColor("#5B4BD1")}};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            LinearLayout tile = new LinearLayout(this);
            tile.setOrientation(LinearLayout.VERTICAL);
            tile.setGravity(Gravity.CENTER_HORIZONTAL);
            tile.setClickable(true);
            LinearLayout iconBox = new LinearLayout(this);
            iconBox.setGravity(Gravity.CENTER);
            iconBox.setBackground(Ui.gradient(tones[i][0], tones[i][1], GradientDrawable.Orientation.TL_BR, 14, this));
            iconBox.addView(Ui.icon(this, icons[i], 21, Color.WHITE), new LinearLayout.LayoutParams(Ui.dp(this, 21), Ui.dp(this, 21)));
            tile.addView(iconBox, new LinearLayout.LayoutParams(Ui.dp(this, 44), Ui.dp(this, 44)));
            TextView lab = Ui.text(this, labels[i], 11, Ui.TEXT, true);
            lab.setPadding(0, Ui.dp(this, 6), 0, 0);
            lab.setGravity(Gravity.CENTER);
            tile.addView(lab);
            tile.setOnClickListener(v -> {
                if (idx == 0) continueLatest();
                else if (idx == 1) switchTab(3);
                else if (idx == 2) {
                    List<Models.Attempt> list = store.attempts(1);
                    if (list.isEmpty()) {
                        Toast.makeText(this, "还没有可复盘的练习记录", Toast.LENGTH_SHORT).show();
                        switchTab(3);
                    } else startActivity(new Intent(this, ReportActivity.class).putExtra("record_id", list.get(0).id));
                } else startActivity(new Intent(this, SettingsActivity.class));
            });
            quick.addView(tile, new LinearLayout.LayoutParams(0, -2, 1));
        }
        addCard(p, quick, 14);

        // 服务列表
        TextView serviceTitle = Ui.text(this, "服务", 13, Ui.TEXT, true);
        serviceTitle.setPadding(Ui.dp(this, 4), 0, 0, Ui.dp(this, 7));
        p.addView(serviceTitle);
        LinearLayout services = Ui.card(this);
        services.setPadding(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
        addServiceRow(services, R.drawable.ic_file, "错题本（" + store.wrongCount() + "）", false, v -> startActivity(new Intent(this, WrongBookActivity.class)));
        addServiceRow(services, R.drawable.ic_clock, "每日学习计划与提醒", false, v -> startActivity(new Intent(this, PlanActivity.class)));
        addServiceRow(services, R.drawable.ic_book, "答题框架与考前速背", false, v -> startActivity(new Intent(this, FrameworkActivity.class)));
        addServiceRow(services, R.drawable.ic_star, "我的收藏与笔记（" + store.favoriteCount() + "）", false, v -> startActivity(new Intent(this, FavoritesActivity.class)));
        addServiceRow(services, R.drawable.ic_history, "本地备份与恢复", false, v -> startActivity(new Intent(this, BackupActivity.class)));
        addServiceRow(services, R.drawable.ic_sparkles, "离线语音包与 AI 设置", false, v -> startActivity(new Intent(this, SettingsActivity.class)));
        addServiceRow(services, R.drawable.ic_user, "个人资料与学习数据", false, v -> startActivity(new Intent(this, ProfileActivity.class)));
        addServiceRow(services, R.drawable.ic_book, "备考指南与评分标准", false, v -> startActivity(new Intent(this, GuideActivity.class)));
        addServiceRow(services, R.drawable.ic_info, "关于应用", false, v -> startActivity(new Intent(this, AboutActivity.class)));
        addServiceRow(services, R.drawable.ic_privacy, "隐私政策", false, v -> startActivity(new Intent(this, PrivacyActivity.class)));
        addServiceRow(services, R.drawable.ic_trash, "清空本地练习记录", true, v -> new AlertDialog.Builder(this)
                .setTitle("清空练习记录")
                .setMessage("将删除本机全部练习记录和成绩，题库和设置不受影响，且无法恢复。")
                .setPositiveButton("确认清空", (d, w) -> { store.clearHistory(); Toast.makeText(this, "已清空本地练习记录", Toast.LENGTH_SHORT).show(); switchTab(4); })
                .setNegativeButton("取消", null).show());
        if (services.getChildCount() > 0) services.removeViewAt(services.getChildCount() - 1);
        addCard(p, services, 14);

        TextView version = Ui.text(this, "粤面通 v2.2.28 · " + store.questionCount() + " 道真题离线内置", 11, Ui.MUTED, false);
        version.setGravity(Gravity.CENTER);
        p.addView(version);

        sv.addView(p);
        content.addView(sv, new FrameLayout.LayoutParams(-1, -1));
    }

    private void addServiceRow(LinearLayout parent, int iconRes, String label, boolean danger, View.OnClickListener click) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        row.setClickable(true);
        row.setFocusable(true);
        row.setOnClickListener(click);
        int tint = danger ? Ui.RED : Ui.BLUE;
        row.addView(Ui.iconTile(this, iconRes, danger ? Ui.SEAL_SOFT : Ui.BLUE_SOFT, tint, 34, 11));
        TextView t = Ui.text(this, label, 14, danger ? Ui.RED : Ui.TEXT, true);
        t.setPadding(Ui.dp(this, 12), 0, 0, 0);
        row.addView(t, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(Ui.icon(this, R.drawable.ic_chevron_right, 18, Color.parseColor("#94A3B8")));
        parent.addView(row);
        View line = Ui.divider(this);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 1));
        llp.leftMargin = Ui.dp(this, 56);
        parent.addView(line, llp);
    }

    // ==================== 打开练习/模考 ====================
    private void openQuestion(String id) {
        startActivity(new Intent(this, QuestionDetailActivity.class).putExtra("qid", id));
    }

    private void continueLatest() {
        List<Models.Attempt> list = store.attempts(1);
        if (list.isEmpty()) {
            Toast.makeText(this, "还没有练习记录，先从题库挑一题练练吧", Toast.LENGTH_SHORT).show();
            bankProvince = "all"; bankExam = ""; bankCategory = ""; bankYear = ""; bankQuery = ""; bankLimit = 12;
            switchTab(1);
            return;
        }
        Models.Attempt latest = list.get(0);
        if (store.question(latest.questionId) == null) {
            Toast.makeText(this, "上次练习的题目已不在当前题库，请重新选一道题", Toast.LENGTH_SHORT).show();
            bankProvince = "all"; bankExam = ""; bankCategory = ""; bankYear = ""; bankQuery = ""; bankLimit = 12;
            switchTab(1);
            return;
        }
        startPractice(latest.questionId, "continue");
    }

    private void startPractice(String qid, String mode) {
        if (store.question(qid) == null) {
            Toast.makeText(this, "题目不存在或已移除", Toast.LENGTH_SHORT).show();
            return;
        }
        homeDirty = true;
        LaunchGuard.openAnswer(this, new Intent(this, AnswerActivity.class).putExtra("qid", qid).putExtra("mode", mode));
    }

    private void startMockFiltered(String province, String examType, String category, String year, int count) {
        List<Models.Question> list = store.randomFiltered(province, examType, category, year, count);
        if (list.size() < count) {
            Toast.makeText(this, "当前筛选题目不足 " + count + " 道，请放宽筛选条件", Toast.LENGTH_SHORT).show();
            return;
        }
        homeDirty = true;
        JSONArray ids = new JSONArray();
        for (Models.Question q : list) ids.put(q.id);
        String sessionId = UUID.randomUUID().toString();
        Intent i = new Intent(this, AnswerActivity.class)
                .putExtra("qid", list.get(0).id)
                .putExtra("mode", count == 1 ? "single" : "mock")
                .putExtra("queue", ids.toString())
                .putExtra("index", 0)
                .putExtra("session_id", sessionId);
        LaunchGuard.openAnswer(this, i);
    }

    private void startExamFiltered(String province, String examType, String category, String year, int count) {
        List<Models.Question> list = store.randomFiltered(province, examType, category, year, count);
        if (list.size() < count) {
            Toast.makeText(this, "当前筛选题目不足 " + count + " 道，请放宽筛选条件", Toast.LENGTH_SHORT).show();
            return;
        }
        homeDirty = true;
        JSONArray ids = new JSONArray();
        for (Models.Question q : list) ids.put(q.id);
        String sessionId = UUID.randomUUID().toString();
        Intent i = new Intent(this, AnswerActivity.class)
                .putExtra("qid", list.get(0).id)
                .putExtra("mode", "exam")
                .putExtra("queue", ids.toString())
                .putExtra("index", 0)
                .putExtra("records", "[]")
                .putExtra("session_id", sessionId);
        LaunchGuard.openAnswer(this, i);
    }

    @Override protected void onDestroy() {
        super.onDestroy();
        main.removeCallbacksAndMessages(null);
    }
}