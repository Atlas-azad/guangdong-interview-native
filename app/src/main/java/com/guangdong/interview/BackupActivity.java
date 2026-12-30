package com.guangdong.interview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** 本地备份与恢复：使用系统文件选择器导出/导入 JSON，不联网、不上传。 */
public class BackupActivity extends Activity {
    private static final int REQ_EXPORT = 7001;
    private static final int REQ_IMPORT = 7002;
    private static final int MAX_BACKUP_BYTES = 8 * 1024 * 1024;
    private DataStore store;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        store = DataStore.get(this);
        store.load();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "本地备份与恢复", true, this::finish));

        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(android.graphics.Color.TRANSPARENT);

        LinearLayout info = Ui.card(this);
        LinearLayout head = new LinearLayout(this);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.iconTile(this, R.drawable.ic_file, Ui.BLUE_SOFT, Ui.BLUE, 40, 11));
        LinearLayout ht = new LinearLayout(this);
        ht.setOrientation(LinearLayout.VERTICAL);
        ht.setPadding(Ui.dp(this, 11), 0, 0, 0);
        ht.addView(Ui.titleText(this, "换手机前先备份一份", 16, Ui.TEXT));
        TextView hs = Ui.text(this, "备份文件保存在你选择的位置，不经过任何服务器", 11, Ui.MUTED, false);
        hs.setPadding(0, Ui.dp(this, 3), 0, 0);
        ht.addView(hs);
        head.addView(ht, new LinearLayout.LayoutParams(0, -2, 1));
        info.addView(head);

        String[][] rows = {
                {"会备份", "收藏题目、收藏笔记与分组、我的摘抄与分组、我的答题模板、错题本、全部练习记录与评分、每日学习计划、答题框架星标"},
                {"不会备份", "AI 服务商 API Key（安全考虑）、录音文件（缓存）、题库本身（安装包已内置）"},
                {"恢复方式", "覆盖导入：恢复后本机现有收藏、摘抄、模板、错题、记录和计划会被备份文件替换"}
        };
        for (String[] row : rows) {
            TextView label = Ui.text(this, row[0], 12, row[0].equals("不会备份") ? Ui.ORANGE : Ui.BLUE, true);
            label.setPadding(0, Ui.dp(this, 13), 0, 0);
            info.addView(label);
            TextView body = Ui.text(this, row[1], 13, Ui.TEXT_SOFT, false);
            body.setLineSpacing(Ui.dp(this, 4), 1f);
            body.setPadding(0, Ui.dp(this, 4), 0, 0);
            info.addView(body);
        }
        addBottom(p, info, 12);

        LinearLayout stat = Ui.softCard(this);
        stat.setOrientation(LinearLayout.VERTICAL);
        stat.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        stat.addView(Ui.text(this, "当前本机数据", 12, Ui.MUTED, false));
        Models.Stats st = store.stats();
        TextView count = Ui.titleText(this, "收藏 " + store.favoriteCount() + " · 摘抄 " + store.excerptCount() + " · 模板 " + store.templateCount() + " · 错题 " + store.wrongCount() + " · 练习 " + st.count + " 次", 15, Ui.TEXT);
        count.setPadding(0, Ui.dp(this, 5), 0, 0);
        stat.addView(count);
        String last = StudyPlan.lastBackupAt(this);
        TextView lastTv = Ui.text(this, last.isEmpty() ? "尚未导出过备份" : "上次导出：" + last, 11, Ui.MUTED, false);
        lastTv.setPadding(0, Ui.dp(this, 5), 0, 0);
        stat.addView(lastTv);
        addBottom(p, stat, 12);

        TextView export = Ui.button(this, "导出备份到手机文件", true);
        export.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("application/json");
            String stamp = new SimpleDateFormat("yyyyMMdd_HHmm", Locale.CHINA).format(new Date());
            i.putExtra(Intent.EXTRA_TITLE, "广东面试通备份_" + stamp + ".json");
            startActivityForResult(i, REQ_EXPORT);
        });
        addBottom(p, export, 10);

        TextView imp = Ui.button(this, "从备份文件恢复", false);
        imp.setOnClickListener(v -> {
            Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            i.addCategory(Intent.CATEGORY_OPENABLE);
            i.setType("*/*");
            i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"application/json", "text/plain"});
            startActivityForResult(i, REQ_IMPORT);
        });
        addBottom(p, imp, 12);

        TextView tip = Ui.text(this, "建议把备份文件放到微信文件传输助手、网盘或个人电脑里；导入前请确认文件没有被人改动。", 11, Ui.MUTED, false);
        tip.setLineSpacing(Ui.dp(this, 4), 1f);
        tip.setPadding(Ui.dp(this, 4), 0, Ui.dp(this, 4), 0);
        p.addView(tip);

        sv.addView(p);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (resultCode != RESULT_OK || data == null || data.getData() == null) return;
        Uri uri = data.getData();
        if (requestCode == REQ_EXPORT) doExport(uri);
        else if (requestCode == REQ_IMPORT) askImport(uri);
    }

    private void doExport(Uri uri) {
        try {
            JSONObject root = store.exportBackup();
            root.put("study_plan", exportPlan());
            Set<String> starSet = getSharedPreferences("framework_prefs", Context.MODE_PRIVATE).getStringSet("stars", new HashSet<String>());
            root.put("framework_stars", new JSONArray(starSet));
            String text = root.toString(2);
            OutputStream os = getContentResolver().openOutputStream(uri, "wt");
            if (os == null) throw new Exception("无法打开输出文件");
            try (OutputStream out = os) {
                out.write(text.getBytes(StandardCharsets.UTF_8));
                out.flush();
            }
            String now = Ui.formatDateTime(System.currentTimeMillis());
            StudyPlan.setLastBackupAt(this, now);
            Toast.makeText(this, "备份已导出", Toast.LENGTH_LONG).show();
            recreate();
        } catch (Exception e) {
            Toast.makeText(this, "导出失败：" + (e.getMessage() == null ? "文件无法写入" : e.getMessage()), Toast.LENGTH_LONG).show();
        }
    }

    private JSONObject exportPlan() throws Exception {
        JSONObject p = new JSONObject();
        p.put("daily_goal", StudyPlan.dailyGoal(this));
        p.put("reminder_enabled", StudyPlan.reminderEnabled(this));
        p.put("reminder_hour", StudyPlan.reminderHour(this));
        p.put("reminder_minute", StudyPlan.reminderMinute(this));
        p.put("exam_name", StudyPlan.examName(this));
        p.put("exam_date", StudyPlan.examDate(this));
        p.put("last_backup_at", StudyPlan.lastBackupAt(this));
        return p;
    }

    private void askImport(Uri uri) {
        String text;
        try {
            InputStream is = getContentResolver().openInputStream(uri);
            if (is == null) throw new Exception("无法打开文件");
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n, total = 0;
            try {
                while ((n = is.read(buf)) > 0) {
                    total += n;
                    if (total > MAX_BACKUP_BYTES) throw new Exception("备份文件超过 8MB 上限");
                    bos.write(buf, 0, n);
                }
            } finally {
                try { is.close(); } catch (Exception ignored) {}
            }
            text = new String(bos.toByteArray(), StandardCharsets.UTF_8);
            JSONObject root = new JSONObject(text);
            String appTag = root.optString("app");
            boolean validApp = "广东面试通".equals(appTag) || "粤面通".equals(appTag);
            if (!validApp || root.optInt("schema", 0) != 1) {
                Toast.makeText(this, "这不是有效的广东面试通备份文件", Toast.LENGTH_LONG).show();
                return;
            }
            final int records = root.optJSONArray("records") == null ? 0 : root.optJSONArray("records").length();
            final int favs = root.optJSONArray("favorites") == null ? 0 : root.optJSONArray("favorites").length();
            final int wrong = root.optJSONArray("wrong_questions") == null ? 0 : root.optJSONArray("wrong_questions").length();
            final int excerpts = root.optJSONArray("excerpts") == null ? 0 : root.optJSONArray("excerpts").length();
            final int templates = root.optJSONArray("templates") == null ? 0 : root.optJSONArray("templates").length();
            new AlertDialog.Builder(this)
                    .setTitle("恢复备份？")
                    .setMessage("备份包含 " + favs + " 条收藏、" + excerpts + " 条摘抄、" + templates + " 篇模板、" + wrong + " 道错题、" + records + " 条练习记录。\n\n恢复会覆盖本机现有的收藏、摘抄、模板、错题、练习记录和学习计划，且无法撤销。")
                    .setPositiveButton("覆盖恢复", (d, w) -> doImport(root))
                    .setNegativeButton("取消", null).show();
        } catch (Exception e) {
            String msg = e.getMessage();
            Toast.makeText(this, msg != null && msg.startsWith("备份文件超过") ? msg : "读取失败：备份文件可能已损坏", Toast.LENGTH_LONG).show();
        }
    }

    private void doImport(JSONObject root) {
        try {
            store.importBackup(root);
            JSONObject plan = root.optJSONObject("study_plan");
            if (plan != null) {
                StudyPlan.setDailyGoal(this, plan.optInt("daily_goal", 3));
                StudyPlan.setReminder(this, plan.optBoolean("reminder_enabled", false),
                        plan.optInt("reminder_hour", 20), plan.optInt("reminder_minute", 0));
                StudyPlan.setExam(this, plan.optString("exam_name"), plan.optString("exam_date"));
                StudyPlan.setLastBackupAt(this, plan.optString("last_backup_at", Ui.formatDateTime(System.currentTimeMillis())));
            }
            JSONArray stars = root.optJSONArray("framework_stars");
            Set<String> set = new HashSet<>();
            if (stars != null) for (int i = 0; i < stars.length(); i++) {
                try {
                    int idx = Integer.parseInt(stars.optString(i, "").trim());
                    if (idx >= 0 && idx < 8) set.add(String.valueOf(idx));
                } catch (Exception ignored) {}
            }
            getSharedPreferences("framework_prefs", Context.MODE_PRIVATE).edit().putStringSet("stars", set).apply();
            boolean needNotifyPerm = false;
            if (StudyPlan.reminderEnabled(this)) {
                StudyPlan.scheduleReminder(this);
                needNotifyPerm = android.os.Build.VERSION.SDK_INT >= 33
                        && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED;
            } else StudyPlan.cancelReminder(this);
            Toast.makeText(this, needNotifyPerm ? "恢复完成；提醒已开启，需到计划页允许通知权限后才会弹出" : "恢复完成", Toast.LENGTH_LONG).show();
            recreate();
        } catch (Exception e) {
            Toast.makeText(this, "恢复失败：备份数据不完整", Toast.LENGTH_LONG).show();
        }
    }

    private void addBottom(LinearLayout p, View v, int bottom) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottom);
        p.addView(v, lp);
    }
}