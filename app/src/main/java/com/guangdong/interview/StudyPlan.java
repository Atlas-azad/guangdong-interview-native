package com.guangdong.interview;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 每日学习计划：本地偏好、打卡统计、提醒调度。全部离线。 */
public final class StudyPlan {
    private StudyPlan() {}

    private static final String PREFS = "study_plan";
    private static final int REQ_CODE = 4201;
    private static final String CHANNEL = "study_plan";
    private static final int NOTIFY_ID = 4201;

    private static SharedPreferences sp(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int dailyGoal(Context c) { return clamp(sp(c).getInt("daily_goal", 3), 1, 365); }
    public static void setDailyGoal(Context c, int goal) { sp(c).edit().putInt("daily_goal", clamp(goal, 1, 365)).apply(); }

    public static boolean reminderEnabled(Context c) { return sp(c).getBoolean("reminder_enabled", false); }
    public static int reminderHour(Context c) { return clamp(sp(c).getInt("reminder_hour", 20), 0, 23); }
    public static int reminderMinute(Context c) { return clamp(sp(c).getInt("reminder_minute", 0), 0, 59); }

    public static void setReminder(Context c, boolean enabled, int hour, int minute) {
        sp(c).edit().putBoolean("reminder_enabled", enabled)
                .putInt("reminder_hour", clamp(hour, 0, 23))
                .putInt("reminder_minute", clamp(minute, 0, 59)).apply();
    }

    public static String examName(Context c) { return sp(c).getString("exam_name", ""); }
    public static String examDate(Context c) { return sp(c).getString("exam_date", ""); }

    public static void setExam(Context c, String name, String date) {
        String n = name == null ? "" : name.trim();
        if (n.length() > 60) n = n.substring(0, 60);
        String d = date == null ? "" : date.trim();
        if (d.length() > 10) d = d.substring(0, 10);
        sp(c).edit().putString("exam_name", n).putString("exam_date", d).apply();
    }

    public static String lastBackupAt(Context c) { return sp(c).getString("last_backup_at", ""); }
    public static void setLastBackupAt(Context c, String value) {
        String v = value == null ? "" : value;
        if (v.length() > 32) v = v.substring(0, 32);
        sp(c).edit().putString("last_backup_at", v).apply();
    }

    private static int clamp(int v, int min, int max) { return Math.max(min, Math.min(max, v)); }

    public static int todayDone(Context c) {
        DataStore store = DataStore.get(c);
        long start = startOfToday();
        int n = 0;
        for (long ts : store.attemptTimestamps()) if (ts >= start) n++;
        return n;
    }

    public static int streakDays(Context c) {
        List<Long> list = DataStore.get(c).attemptTimestamps();
        if (list.isEmpty()) return 0;
        Set<Integer> days = new HashSet<>();
        for (long ts : list) days.add(dayKey(ts));
        Calendar cal = Calendar.getInstance();
        int today = dayKey(cal.getTimeInMillis());
        cal.add(Calendar.DAY_OF_YEAR, -1);
        int yesterday = dayKey(cal.getTimeInMillis());
        int cursor;
        if (days.contains(today)) cursor = today;
        else if (days.contains(yesterday)) cursor = yesterday;
        else return 0;
        int streak = 0;
        Calendar cur = Calendar.getInstance();
        setCalToDayKey(cur, cursor);
        while (days.contains(dayKey(cur.getTimeInMillis()))) {
            streak++;
            cur.add(Calendar.DAY_OF_YEAR, -1);
        }
        return streak;
    }

    /** 距离考试天数；未设置或日期无效返回 Integer.MIN_VALUE。 */
    public static int daysToExam(Context c) {
        String raw = examDate(c);
        if (raw == null || raw.isEmpty()) return Integer.MIN_VALUE;
        try {
            SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA);
            f.setLenient(false);
            java.util.Date d = f.parse(raw);
            if (d == null) return Integer.MIN_VALUE;
            Calendar exam = Calendar.getInstance();
            exam.setTime(d);
            zeroTime(exam);
            Calendar today = Calendar.getInstance();
            zeroTime(today);
            long diff = exam.getTimeInMillis() - today.getTimeInMillis();
            return (int) Math.round(diff / 86400000.0);
        } catch (Exception e) { return Integer.MIN_VALUE; }
    }

    public static String todayString() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.CHINA).format(new java.util.Date());
    }

    private static long startOfToday() {
        Calendar c = Calendar.getInstance();
        zeroTime(c);
        return c.getTimeInMillis();
    }

    private static void zeroTime(Calendar c) {
        c.set(Calendar.HOUR_OF_DAY, 0); c.set(Calendar.MINUTE, 0); c.set(Calendar.SECOND, 0); c.set(Calendar.MILLISECOND, 0);
    }

    private static int dayKey(long ts) {
        Calendar c = Calendar.getInstance();
        c.setTimeInMillis(ts);
        return c.get(Calendar.YEAR) * 10000 + (c.get(Calendar.MONTH) + 1) * 100 + c.get(Calendar.DAY_OF_MONTH);
    }

    private static void setCalToDayKey(Calendar c, int key) {
        c.set(Calendar.YEAR, key / 10000);
        c.set(Calendar.MONTH, (key / 100) % 100 - 1);
        c.set(Calendar.DAY_OF_MONTH, key % 100);
        zeroTime(c);
    }

    public static void scheduleReminder(Context c) { scheduleReminder(c, false); }

    /** 提醒刚弹出后调用，明确排到明天，避免闹钟提前几毫秒触发导致同一天重复提醒。 */
    public static void scheduleNextReminder(Context c) { scheduleReminder(c, true); }

    private static void scheduleReminder(Context c, boolean tomorrow) {
        if (!reminderEnabled(c)) { cancelReminder(c); return; }
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(c, StudyReminderReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(c, REQ_CODE, i, flags);
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, reminderHour(c));
        cal.set(Calendar.MINUTE, reminderMinute(c));
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        if (tomorrow || cal.getTimeInMillis() <= System.currentTimeMillis()) cal.add(Calendar.DAY_OF_YEAR, 1);
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, cal.getTimeInMillis(), pi);
    }

    public static void cancelReminder(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        Intent i = new Intent(c, StudyReminderReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getBroadcast(c, REQ_CODE, i, flags);
        am.cancel(pi);
    }

    public static void showReminderNotification(Context c) {
        if (Build.VERSION.SDK_INT >= 33 && c.checkSelfPermission("android.permission.POST_NOTIFICATIONS") != PackageManager.PERMISSION_GRANTED) return;
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(CHANNEL, "每日练习提醒", NotificationManager.IMPORTANCE_DEFAULT);
            ch.setDescription("每天提醒完成面试练习计划");
            nm.createNotificationChannel(ch);
        }
        int done = todayDone(c), goal = dailyGoal(c);
        String text = done >= goal ? "今日目标已完成，可以再练一题巩固。" : "今日已练 " + done + "/" + goal + " 题，花 15 分钟开口练一练吧。";
        Intent open = new Intent(c, MainActivity.class);
        open.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = PendingIntent.getActivity(c, REQ_CODE + 1, open, flags);
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CHANNEL) : new Notification.Builder(c);
        b.setSmallIcon(R.drawable.ic_clock)
                .setContentTitle("广东面试通 · 每日练习提醒")
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setAutoCancel(true)
                .setContentIntent(pi);
        nm.notify(NOTIFY_ID, b.build());
    }
}