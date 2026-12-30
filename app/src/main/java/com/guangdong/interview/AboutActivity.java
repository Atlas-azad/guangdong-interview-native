package com.guangdong.interview;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class AboutActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        DataStore store = DataStore.get(this);
        store.load();
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "关于应用", true, this::finish));

        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(Color.TRANSPARENT);

        LinearLayout hero = Ui.card(this);
        hero.setGravity(Gravity.CENTER_HORIZONTAL);
        hero.setPadding(Ui.dp(this, 16), Ui.dp(this, 24), Ui.dp(this, 16), Ui.dp(this, 22));
        ImageView logo = new ImageView(this);
        logo.setImageResource(R.mipmap.ic_launcher);
        hero.addView(logo, new LinearLayout.LayoutParams(Ui.dp(this, 76), Ui.dp(this, 76)));
        TextView name = Ui.titleText(this, "广东面试通", 22, Ui.TEXT);
        name.setPadding(0, Ui.dp(this, 12), 0, 0);
        hero.addView(name);
        TextView tag = Ui.text(this, "广东公务员、事业单位面试备考", 12, Ui.MUTED, false);
        tag.setPadding(0, Ui.dp(this, 4), 0, 0);
        hero.addView(tag);
        FlowLayout chips = Ui.flow(this);
        chips.setGaps(7, 6);
        chips.setGravity(Gravity.CENTER_HORIZONTAL);
        chips.setPadding(0, Ui.dp(this, 14), 0, 0);
        String[] labels = {"广东真题", "录音转写", "AI 点评"};
        int[] icons = {R.drawable.ic_book, R.drawable.ic_mic, R.drawable.ic_sparkles};
        for (int i = 0; i < labels.length; i++) {
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(Gravity.CENTER_VERTICAL);
            chip.setBackground(Ui.rounded(Ui.BLUE_SOFT, 999, this));
            chip.setPadding(Ui.dp(this, 9), Ui.dp(this, 5), Ui.dp(this, 9), Ui.dp(this, 5));
            chip.addView(Ui.icon(this, icons[i], 12, Ui.BLUE), new LinearLayout.LayoutParams(Ui.dp(this, 12), Ui.dp(this, 12)));
            TextView t = Ui.text(this, labels[i], 11, Ui.BLUE, true);
            t.setPadding(Ui.dp(this, 4), 0, 0, 0);
            chip.addView(t);
            chips.addFlow(chip, 0, 0);
        }
        hero.addView(chips, new LinearLayout.LayoutParams(-1, -2));
        addBottom(p, hero, 12);

        LinearLayout privacy = Ui.card(this);
        privacy.setOrientation(LinearLayout.HORIZONTAL);
        privacy.setGravity(Gravity.TOP);
        privacy.addView(Ui.iconTile(this, R.drawable.ic_privacy, Ui.BLUE_SOFT, Ui.BLUE, 38, 11));
        LinearLayout pt = new LinearLayout(this);
        pt.setOrientation(LinearLayout.VERTICAL);
        pt.setPadding(Ui.dp(this, 11), 0, 0, 0);
        pt.addView(Ui.text(this, "数据与隐私", 14, Ui.TEXT, true));
        TextView pd = Ui.text(this, "无需注册账号，题库、解析和练习记录仅保存在本机。离线语音转写模型需主动下载（标准版约 78MB 或高精度版约 229MB），下载后转写全程不联网、不上传，可随时删除。AI 评分默认关闭，需你填写 API Key 并在设置中手动开启后，提交答案时才会联网；只有另行填写语音表现分析模型并提交有录音的作答时，才会把该次录音发给对应服务商。云端语音转写也只在点击时联网。Key 使用系统 Keystore 加密保存，页面不回显。", 12, Ui.MUTED, false);
        pd.setPadding(0, Ui.dp(this, 5), 0, 0);
        pd.setLineSpacing(Ui.dp(this, 4), 1f);
        pt.addView(pd);
        privacy.addView(pt, new LinearLayout.LayoutParams(0, -2, 1));
        addBottom(p, privacy, 12);

        LinearLayout features = Ui.card(this);
        features.addView(Ui.text(this, "应用特性", 14, Ui.TEXT, true));
        String[] lines = {
                store.questionCount() + " 道真题及参考解析随安装包内置，断网也能刷题、搜索、看解析",
                "本地规则评分完全离线；可选标准版 78MB 或高精度版 229MB 离线语音模型，断网也能转写",
                "可选 AI 语音表现分析：填写支持音频的模型后，AI 会听作答录音分析语气、流利度与停顿",
                "练习记录保存在手机本地数据库，不收集、不上传",
                "不包含广告、社交、付费或用户上传内容",
                "离线识别组件 sherpa-onnx、Paraformer 采用 Apache 2.0 许可，SenseVoice 采用 MIT 许可",
                "当前版本 " + Ui.appVersionName(this)
        };
        for (String line : lines) {
            TextView t = Ui.text(this, "· " + line, 13, Ui.MUTED, false);
            t.setPadding(0, Ui.dp(this, 8), 0, 0);
            t.setLineSpacing(Ui.dp(this, 4), 1f);
            features.addView(t);
        }
        addBottom(p, features, 12);

        LinearLayout contact = Ui.card(this);
        contact.addView(Ui.text(this, "联系与反馈", 14, Ui.TEXT, true));
        TextView contactText = Ui.text(this,
                "邮箱：gdmst@azad.asia、admin@azad.asia\n" +
                "源码仓库：https://github.com/Atlas-azad/guangdong-interview-native\n" +
                "完整源码公开在该 GitHub 仓库，可自行审查，也可以让 AI 助手按 README 从源码构建 APK。",
                12, Ui.MUTED, false);
        contactText.setPadding(0, Ui.dp(this, 6), 0, 0);
        contactText.setLineSpacing(Ui.dp(this, 4), 1f);
        contactText.setTextIsSelectable(true);
        contactText.setLinkTextColor(Ui.BLUE);
        android.text.util.Linkify.addLinks(contactText, android.text.util.Linkify.ALL);
        contactText.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
        contact.addView(contactText);
        addBottom(p, contact, 12);

        TextView privacyBtn = Ui.button(this, "查看完整隐私政策", false);
        privacyBtn.setOnClickListener(v -> startActivity(new Intent(this, PrivacyActivity.class)));
        addBottom(p, privacyBtn, 8);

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