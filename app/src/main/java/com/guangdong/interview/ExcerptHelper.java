package com.guangdong.interview;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.text.TextUtils;
import android.view.Gravity;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** 摘抄保存/整理弹窗与复制工具。 */
public final class ExcerptHelper {
    private ExcerptHelper() {}

    public static void showSaveDialog(Activity activity, DataStore store, Models.Question q, String section, String text) {
        if (q == null || store == null) return;
        String clean = text == null ? "" : text.trim();
        if (clean.isEmpty()) {
            Toast.makeText(activity, "请先选中要摘抄的文字", Toast.LENGTH_SHORT).show();
            return;
        }
        showEditor(activity, "加入摘抄", clean, "", "", "保存到我的摘抄", (updatedText, note, group) -> {
            long id = store.addExcerpt(q.id, q.title, q.source, section, updatedText, note, group);
            if (id > 0) Toast.makeText(activity, "已加入「我的摘抄」", Toast.LENGTH_SHORT).show();
            else Toast.makeText(activity, "保存失败，请检查摘抄内容", Toast.LENGTH_SHORT).show();
        });
    }

    public static void showEditDialog(Activity activity, DataStore store, Models.Excerpt excerpt, Runnable onSaved) {
        if (excerpt == null || store == null) return;
        showEditor(activity, "整理摘抄", excerpt.text, excerpt.note, excerpt.group, "保存整理", (updatedText, note, group) -> {
            store.updateExcerpt(excerpt.id, updatedText, note, group);
            Toast.makeText(activity, "摘抄已更新", Toast.LENGTH_SHORT).show();
            if (onSaved != null) onSaved.run();
        });
    }

    private interface OnSave {
        void save(String text, String note, String group);
    }

    private static void showEditor(Activity activity, String title, String initialText, String initialNote,
                                   String initialGroup, String positiveLabel, OnSave onSave) {
        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(Ui.dp(activity, 20), Ui.dp(activity, 12), Ui.dp(activity, 20), Ui.dp(activity, 4));

        wrap.addView(fieldLabel(activity, "摘抄原文"));
        EditText textInput = Ui.input(activity, "摘抄的原文内容", 6);
        textInput.setMinLines(5);
        textInput.setText(initialText == null ? "" : initialText);
        textInput.setSelection(textInput.getText().length());
        textInput.setPadding(Ui.dp(activity, 12), Ui.dp(activity, 10), Ui.dp(activity, 12), Ui.dp(activity, 10));
        wrap.addView(textInput, fieldLp(activity, 4));

        wrap.addView(fieldLabel(activity, "分组 / 标签（选填）"));
        EditText groupInput = Ui.input(activity, "如：金句、开头结尾、对策素材", 1);
        groupInput.setSingleLine(true);
        groupInput.setText(initialGroup == null ? "" : initialGroup);
        wrap.addView(groupInput, fieldLp(activity, 4));

        wrap.addView(fieldLabel(activity, "我的批注（选填）"));
        EditText noteInput = Ui.input(activity, "写下为什么想摘这句、可以套在哪些题里…", 3);
        noteInput.setMinLines(2);
        noteInput.setText(initialNote == null ? "" : initialNote);
        noteInput.setPadding(Ui.dp(activity, 12), Ui.dp(activity, 10), Ui.dp(activity, 12), Ui.dp(activity, 10));
        wrap.addView(noteInput, fieldLp(activity, 0));

        ScrollView sc = new ScrollView(activity);
        sc.setFillViewport(true);
        sc.addView(wrap);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(title)
                .setView(sc)
                .setPositiveButton(positiveLabel, null)
                .setNegativeButton("取消", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String text = textInput.getText().toString().trim();
            if (TextUtils.isEmpty(text)) {
                Toast.makeText(activity, "摘抄原文不能为空", Toast.LENGTH_SHORT).show();
                textInput.requestFocus();
                return;
            }
            onSave.save(text, noteInput.getText().toString().trim(), groupInput.getText().toString().trim());
            dialog.dismiss();
        }));
        dialog.show();
    }

    private static TextView fieldLabel(Activity a, String label) {
        TextView tv = Ui.text(a, label, 12, Ui.BLUE, true);
        tv.setPadding(0, 0, 0, Ui.dp(a, 5));
        return tv;
    }

    private static LinearLayout.LayoutParams fieldLp(Activity a, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(a, 10 + bottomDp);
        return lp;
    }

    public static void copyToClipboard(Activity activity, String label, String text) {
        if (activity == null || TextUtils.isEmpty(text)) return;
        ClipboardManager cm = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
        if (cm != null) cm.setPrimaryClip(ClipData.newPlainText(label == null ? "摘抄" : label, text));
    }
}
