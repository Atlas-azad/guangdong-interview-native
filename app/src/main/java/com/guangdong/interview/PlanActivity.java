package com.guangdong.interview;

import android.Manifest;
import android.app.Activity;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;

public class PlanActivity extends Activity {
    private static final int REQ_NOTIFY = 8101;
    private ScrollView scrollView;
    private LinearLayout pageHost;
    private int hour, minute;
    private boolean reminderEnabled;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        hour = StudyPlan.reminderHour(this);
        minute = StudyPlan.reminderMinute(this);
        reminderEnabled = StudyPlan.reminderEnabled(this);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "每日学习计划", true, this::finish));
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

        int done = StudyPlan.todayDone(this), goal = StudyPlan.dailyGoal(this), streak = StudyPlan.streakDays(this);

        // 今日进度
        LinearLayout hero = Ui.card(this);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.iconTile(this, R.drawable.ic_clock, Ui.BLUE_SOFT, Ui.BLUE, 38, 11));
        LinearLayout ht = new LinearLayout(this);
        ht.setOrientation(LinearLayout.VERTICAL);
        ht.setPadding(Ui.dp(this, 10), 0, 0, 0);
        ht.addView(Ui.text(this, "今日练习进度", 12, Ui.MUTED, false));
        ht.addView(Ui.titleText(this, "已练 " + done + " / " + goal + " 题", 19, Ui.TEXT));
        head.addView(ht, new LinearLayout.LayoutParams(0, -2, 1));
        TextView state = Ui.tag(this, done >= goal ? "已完成" : "进行中", done >= goal ? Ui.GREEN_LIGHT : Ui.ORANGE_LIGHT, done >= goal ? Ui.GREEN : Ui.ORANGE);
        head.addView(state);
        hero.addView(head);

        LinearLayout track = new LinearLayout(this);
        track.setOrientation(LinearLayout.HORIZONTAL);
        track.setPadding(0, Ui.dp(this, 14), 0, Ui.dp(this, 4));
        int filled = Math.max(0, Math.min(done, goal));
        int remain = Math.max(0, goal - filled);
        if (filled > 0) {
            View fill = new View(this);
            fill.setBackground(Ui.rounded(Ui.BLUE, 4, this));
            track.addView(fill, new LinearLayout.LayoutParams(0, Ui.dp(this, 7), filled));
        }
        if (remain > 0) {
            View rest = new View(this);
            rest.setBackground(Ui.rounded(Color.parseColor("#DCE4F0"), 4, this));
            track.addView(rest, new LinearLayout.LayoutParams(0, Ui.dp(this, 7), remain));
        }
        hero.addView(track);

        String exam = "";
        int d = StudyPlan.daysToExam(this);
        if (d != Integer.MIN_VALUE) {
            String name = StudyPlan.examName(this);
            if (d >= 0) exam = (name.isEmpty() ? "距离考试" : "距离" + name) + "还有 " + d + " 天";
            else exam = (name.isEmpty() ? "目标考试" : name) + "已过去 " + (-d) + " 天";
        }
        TextView sub = Ui.text(this, "连续打卡 " + streak + " 天" + (exam.isEmpty() ? "" : " · " + exam), 12, Ui.MUTED, false);
        sub.setPadding(0, Ui.dp(this, 8), 0, 0);
        hero.addView(sub);
        addCard(p, hero, 12);

        // 每日题量
        LinearLayout goalCard = Ui.card(this);
        goalCard.addView(Ui.titleText(this, "每天练几题", 16, Ui.TEXT));
        TextView goalSub = Ui.text(this, "按自己的节奏来，完成即可计入连续打卡", 11, Ui.MUTED, false);
        goalSub.setPadding(0, Ui.dp(this, 4), 0, 0);
        goalCard.addView(goalSub);
        FlowLayout goalFlow = Ui.flow(this);
        goalFlow.setGaps(8, 8);
        int[] goals = {3, 5, 10, 15, 20};
        for (int g : goals) {
            boolean active = g == goal;
            TextView pill = Ui.text(this, g + " 题/天", 13, active ? Color.WHITE : Ui.TEXT_SOFT, active);
            pill.setGravity(Gravity.CENTER);
            pill.setMinHeight(Ui.dp(this, 38));
            pill.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
            pill.setBackground(active ? Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 999, this) : Ui.rounded(Ui.SECONDARY, 999, this));
            pill.setClickable(true);
            pill.setOnClickListener(v -> { StudyPlan.setDailyGoal(this, g); render(); });
            goalFlow.addFlow(pill, 0, 0);
        }
        goalCard.addView(goalFlow, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 10), 0, 0));
        addCard(p, goalCard, 12);

        // 目标考试
        LinearLayout examCard = Ui.card(this);
        examCard.addView(Ui.titleText(this, "目标考试与倒计时", 16, Ui.TEXT));
        TextView examSub = Ui.text(this, "设置后首页会显示倒计时，督促自己保持节奏", 11, Ui.MUTED, false);
        examSub.setPadding(0, Ui.dp(this, 4), 0, 0);
        examCard.addView(examSub);
        final EditText nameInput = Ui.input(this, "例如：2026 广东省考", 1);
        nameInput.setText(StudyPlan.examName(this));
        nameInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                StudyPlan.setExam(PlanActivity.this, s == null ? "" : s.toString(), StudyPlan.examDate(PlanActivity.this));
            }
        });
        examCard.addView(nameInput, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 10), 0, 0));
        String[] dateRef = {StudyPlan.examDate(this)};
        TextView dateBtn = Ui.smallButton(this, dateRef[0].isEmpty() ? "选择考试日期" : "考试日期：" + dateRef[0], false);
        dateBtn.setGravity(Gravity.CENTER);
        dateBtn.setOnClickListener(v -> {
            Calendar c = Calendar.getInstance();
            if (!dateRef[0].isEmpty()) {
                try {
                    String[] parts = dateRef[0].split("-");
                    c.set(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]) - 1, Integer.parseInt(parts[2]));
                } catch (Exception ignored) {}
            }
            new DatePickerDialog(this, (view, y, m, day) -> {
                dateRef[0] = String.format(java.util.Locale.CHINA, "%04d-%02d-%02d", y, m + 1, day);
                StudyPlan.setExam(this, nameInput.getText().toString(), dateRef[0]);
                render();
            }, c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH)).show();
        });
        examCard.addView(dateBtn, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 8), 0, 0));
        TextView saveExam = Ui.smallButton(this, "保存考试信息", true);
        saveExam.setOnClickListener(v -> {
            StudyPlan.setExam(this, nameInput.getText().toString(), dateRef[0]);
            Toast.makeText(this, "已保存考试信息", Toast.LENGTH_SHORT).show();
            render();
        });
        examCard.addView(saveExam, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 8), 0, 0));
        addCard(p, examCard, 12);

        // 提醒
        LinearLayout remindCard = Ui.card(this);
        LinearLayout rHead = new LinearLayout(this);
        rHead.setGravity(Gravity.CENTER_VERTICAL);
        LinearLayout rt = new LinearLayout(this);
        rt.setOrientation(LinearLayout.VERTICAL);
        rt.addView(Ui.titleText(this, "每日练习提醒", 16, Ui.TEXT));
        TextView rSub = Ui.text(this, "本地通知，不需要登录，不上传任何数据", 11, Ui.MUTED, false);
        rSub.setPadding(0, Ui.dp(this, 3), 0, 0);
        rt.addView(rSub);
        rHead.addView(rt, new LinearLayout.LayoutParams(0, -2, 1));
        Switch sw = new Switch(this);
        sw.setChecked(reminderEnabled);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            reminderEnabled = isChecked;
            StudyPlan.setReminder(this, reminderEnabled, hour, minute);
            if (reminderEnabled) {
                requestNotificationIfNeeded();
                StudyPlan.scheduleReminder(this);
            } else StudyPlan.cancelReminder(this);
            render();
        });
        rHead.addView(sw);
        remindCard.addView(rHead);

        TextView timeBtn = Ui.smallButton(this, String.format(java.util.Locale.CHINA, "提醒时间：%02d:%02d", hour, minute), false);
        timeBtn.setGravity(Gravity.CENTER);
        timeBtn.setOnClickListener(v -> new TimePickerDialog(this, (view, h, m) -> {
            hour = h; minute = m;
            StudyPlan.setReminder(this, reminderEnabled, hour, minute);
            if (reminderEnabled) StudyPlan.scheduleReminder(this);
            render();
        }, hour, minute, true).show());
        remindCard.addView(timeBtn, Ui.lpMargins(-1, -2, 0, Ui.dp(this, 10), 0, 0));
        if (Build.VERSION.SDK_INT >= 33 && reminderEnabled && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            TextView deny = Ui.text(this, "系统通知权限尚未开启，提醒可能不会弹出。", 11, Ui.ORANGE, false);
            deny.setPadding(0, Ui.dp(this, 8), 0, 0);
            remindCard.addView(deny);
        }
        addCard(p, remindCard, 12);

        TextView tip = Ui.text(this, "提示：计划、打卡记录和提醒设置都只保存在本机；卸载应用会一起删除，建议定期在“我的—本地备份与恢复”导出备份。", 11, Ui.MUTED, false);
        tip.setLineSpacing(Ui.dp(this, 4), 1f);
        tip.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        p.addView(tip);
        scrollView.post(() -> scrollView.scrollTo(0, keepY));
    }

    private void requestNotificationIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFY);
        }
    }

    @Override public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQ_NOTIFY) {
            if (grantResults.length == 0 || grantResults[0] != PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "未开启通知权限，仍可自己按计划练习", Toast.LENGTH_SHORT).show();
                reminderEnabled = false;
                StudyPlan.setReminder(this, false, hour, minute);
                StudyPlan.cancelReminder(this);
                render();
            }
        }
    }

    private void addCard(LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottomDp);
        parent.addView(child, lp);
    }
}