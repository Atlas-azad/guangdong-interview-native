package com.guangdong.interview;

import android.app.Activity;
import android.app.AlertDialog;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

/** 新建/编辑“我的答题模板”的弹窗。 */
public final class TemplateHelper {
    private TemplateHelper() {}

    public static void showEditorDialog(Activity activity, DataStore store, Models.Template template,
                                        String initialTitle, String initialContent, Runnable onSaved) {
        if (activity == null || store == null) return;
        boolean editing = template != null;
        LinearLayout wrap = new LinearLayout(activity);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(Ui.dp(activity, 20), Ui.dp(activity, 12), Ui.dp(activity, 20), Ui.dp(activity, 4));

        wrap.addView(fieldLabel(activity, "模板标题"));
        EditText titleInput = Ui.input(activity, "如：我的人际关系万能模板", 1);
        titleInput.setSingleLine(true);
        String titleText = editing ? template.title : (initialTitle == null ? "" : initialTitle);
        titleInput.setText(titleText);
        titleInput.setSelection(titleInput.getText().length());
        wrap.addView(titleInput, fieldLp(activity));

        wrap.addView(fieldLabel(activity, "模板内容（可自由增删、调整顺序）"));
        EditText contentInput = Ui.input(activity, "把摘抄拼成自己的开场、分析、对策、收尾…", 10);
        contentInput.setMinLines(8);
        String contentText = editing ? template.content : (initialContent == null ? "" : initialContent);
        contentInput.setText(contentText);
        contentInput.setSelection(contentInput.getText().length());
        contentInput.setPadding(Ui.dp(activity, 12), Ui.dp(activity, 10), Ui.dp(activity, 12), Ui.dp(activity, 10));
        wrap.addView(contentInput, fieldLp(activity));

        ScrollView sc = new ScrollView(activity);
        sc.setFillViewport(true);
        sc.addView(wrap);

        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(editing ? "编辑答题模板" : "新建答题模板")
                .setView(sc)
                .setPositiveButton(editing ? "保存修改" : "保存模板", null)
                .setNegativeButton("取消", null)
                .create();
        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String title = titleInput.getText().toString().trim();
            String content = contentInput.getText().toString().trim();
            if (TextUtils.isEmpty(content)) {
                Toast.makeText(activity, "模板内容不能为空", Toast.LENGTH_SHORT).show();
                contentInput.requestFocus();
                return;
            }
            if (TextUtils.isEmpty(title)) title = "未命名模板";
            if (editing) {
                store.updateTemplate(template.id, title, content);
                Toast.makeText(activity, "模板已更新", Toast.LENGTH_SHORT).show();
            } else {
                long id = store.addTemplate(title, content);
                if (id > 0) Toast.makeText(activity, "模板已保存，可在「我的模板」查看", Toast.LENGTH_SHORT).show();
                else Toast.makeText(activity, "保存失败，请重试", Toast.LENGTH_SHORT).show();
            }
            dialog.dismiss();
            if (onSaved != null) onSaved.run();
        }));
        dialog.show();
    }

    private static TextView fieldLabel(Activity a, String label) {
        TextView tv = Ui.text(a, label, 12, Ui.BLUE, true);
        tv.setPadding(0, 0, 0, Ui.dp(a, 5));
        return tv;
    }

    private static LinearLayout.LayoutParams fieldLp(Activity a) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(a, 12);
        return lp;
    }
}
