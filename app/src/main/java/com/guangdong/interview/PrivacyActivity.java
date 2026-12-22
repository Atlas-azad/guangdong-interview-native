package com.guangdong.interview;

import android.app.Activity;
import android.os.Bundle;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

public class PrivacyActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "隐私政策", true, this::finish));

        ScrollView sv = new ScrollView(this);
        Ui.pageBg(sv);
        LinearLayout p = Ui.page(this);
        p.setBackgroundColor(android.graphics.Color.TRANSPARENT);
        LinearLayout card = Ui.card(this);
        TextView body = Ui.text(this, readPolicy(), 14, Ui.TEXT, false);
        body.setLineSpacing(Ui.dp(this, 7), 1f);
        body.setTextIsSelectable(true);
        card.addView(body);
        p.addView(card);
        sv.addView(p);
        root.addView(sv, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
    }

    private String readPolicy() {
        try {
            BufferedReader r = new BufferedReader(new InputStreamReader(getAssets().open("privacy_policy.txt"), StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            char[] buf = new char[2048]; int n;
            while ((n = r.read(buf)) > 0) sb.append(buf, 0, n);
            r.close();
            return sb.toString();
        } catch (Exception e) {
            return "隐私政策读取失败。本应用题库、记录仅保存在本机，麦克风仅在录音作答时使用，AI 联网为可选功能。";
        }
    }
}