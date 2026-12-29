package com.guangdong.interview;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.HashSet;
import java.util.Set;

/** 答题框架与考前速背卡：可折叠、可收藏。 */
public class FrameworkActivity extends Activity {
    private LinearLayout pageHost;
    private ScrollView scrollView;
    private final Set<Integer> expanded = new HashSet<>();
    private boolean onlyStar = false;
    private SharedPreferences sp;
    private DataStore store;

    private static final String[][] CARDS = {
            {"综合分析 · 社会现象/政策评价", "表态—分析—问题—对策",
                    "【一句话定性】先给明确态度：值得肯定/需要辩证看/必须警惕，但不能止于表态。\n" +
                    "【四步结构】\n" +
                    "1. 亮明观点：这件事的本质是什么，回应题干关键词。\n" +
                    "2. 分析意义/原因：从个人、社会、政府/市场三个层面，讲2—3条，每条先用短句概括再展开。\n" +
                    "3. 指出隐忧：防止“一边倒”，例如形式主义、执行走样、侵害权益、可持续性不足。\n" +
                    "4. 提对策：主体+手段+目的。常用“制度规范、监管执法、技术赋能、宣传引导、服务兜底”。\n" +
                    "【收尾】把话题拉回岗位：作为公职人员，我会……\n" +
                    "【避坑】只唱赞歌、只批评不给办法、对策与问题不对应。"},
            {"综合分析 · 名言/漫画/哲理", "释义—论证—联系实际",
                    "【名言类】\n" +
                    "1. 解释：用自己的话讲清关键词和逻辑关系。\n" +
                    "2. 论证：正面讲道理+反面讲危害，可举一个具体事例（基层、青年、行业）。\n" +
                    "3. 落实：结合报考岗位谈“怎么看、怎么做”，落到可检验的行动。\n" +
                    "【漫画类】\n" +
                    "1. 描述画面：谁、在做什么、文字/夸张点是什么。\n" +
                    "2. 揭示寓意：讽刺/赞扬了什么现象，转化为综合分析题。\n" +
                    "3. 分析+对策：原因、影响、解决办法，最后回扣漫画。\n" +
                    "【避坑】描述画面太久、只讲大道理不联系实际。"},
            {"组织管理 · 调研/宣传/活动/培训", "目的—准备—实施—保障—复盘",
                    "【开头】明确目的：解决什么问题、达到什么效果，不做“为办而办”。\n" +
                    "【五步流程】\n" +
                    "1. 前期：摸需求、定方案、组队伍、备物料、发通知。\n" +
                    "2. 对象：分人群设计（老人/学生/企业/上班族），体现针对性。\n" +
                    "3. 实施：现场流程+互动体验+典型示范，避免念文件。\n" +
                    "4. 保障：安全预案（天气、秩序、医疗、网络）、分工到人、经费合规。\n" +
                    "5. 复盘：收集意见、形成台账、跟踪整改、建立长效机制。\n" +
                    "【调研专项】对象有广度、内容有重点、方式有问卷+访谈+实地、数据真实、成果能转化。\n" +
                    "【避坑】只列环节不解释、没有对象特点、没有风险预案。"},
            {"应急应变 · 轻重缓急", "稳住—处置—联动—复盘",
                    "【总原则】生命安全第一，先控制事态再解决问题，依法依规不越权。\n" +
                    "【四步】\n" +
                    "1. 稳住现场：亮明身份、安抚情绪、疏散围观、防止次生风险。\n" +
                    "2. 快速核实：问清时间地点、涉及人员、原因和诉求，判断性质。\n" +
                    "3. 分类处置：能现场解决的立刻办；需要联动第一时间报告并联系公安/120/技术部门；不能拍板的给明确时限和路径。\n" +
                    "4. 善后复盘：回访、记录、修补漏洞、完善预案。\n" +
                    "【常用句式】“您别急，我现在帮您想办法”“这件事我负责跟进到有结果”。\n" +
                    "【避坑】只道歉不解决、擅自承诺、越过权限。"},
            {"人际关系 · 共情与边界", "先处理情绪，再处理事情",
                    "【四步】\n" +
                    "1. 摆正心态：服从领导、尊重同事、对事不对人，不玻璃心也不迎奉。\n" +
                    "2. 倾听共情：私下沟通，先听对方委屈/顾虑，肯定合理之处。\n" +
                    "3. 反思自身：是否沟通不及时、边界不清、方法不当，主动担责。\n" +
                    "4. 给方案：分工互补、结对帮带、请求协调、建立规则；自己承担的部分明确时间节点。\n" +
                    "【常见场景】老同事不配合、新同事想抢功、领导误解、同事总让你帮忙。\n" +
                    "【避坑】背后抱怨、一味迁就、把矛盾上交却不带方案。"},
            {"情景模拟 · 沟通四步", "称呼—共情—说理—行动",
                    "【开场】先称呼、降对抗：“王哥，您先坐，咱们一起想办法。”\n" +
                    "【共情】说出对方感受和利益：“我知道您着急交材料/担心影响收入。”\n" +
                    "【说理】讲政策、讲利害、讲共同目标，不扣帽子：“这不是卡您，是规定/为了安全。”\n" +
                    "【行动】给2—3个具体选择，约定下一步：“我先帮您列提纲/联系窗口/明天给您答复。”\n" +
                    "【对象不同】\n" +
                    "群众：耐心、通俗、给路径；\n" +
                    "同事：尊重、给面子、谈协作；\n" +
                    "企业/媒体：依法依规、坦诚透明；\n" +
                    "家人：理解、分担、给确定时间。\n" +
                    "【避坑】像背答案、指责对方、只说不做。"},
            {"广东无领导 · 全流程话术", "个人陈述—自由讨论—总结陈词",
                    "【个人陈述（3分钟）】\n" +
                    "“各位考官、各位组员，我的选择标准是……我选第×项，理由是……”。先立标准，再归类选项，选2—3项，最后一句“以上是我的个人陈述”。\n" +
                    "【自由讨论】\n" +
                    "1. 破冰：“我建议先用两分钟统一选择标准，再逐项筛。”\n" +
                    "2. 推进：“我认同×号把选项归为三类，我们可以先定第一类。”\n" +
                    "3. 纠偏：“时间有限，这个分歧先记录，先推进能达成一致的。”\n" +
                    "4. 拉人：“×号刚才的观点很有启发，我们听听您的补充。”\n" +
                    "5. 总结：“目前大家一致的是……保留分歧是……”。\n" +
                    "【总结陈词（2分钟）】感谢组员→说明讨论框架和标准→报告3项结论及理由→说明一致/保留意见→结束。\n" +
                    "【避坑】抢话、只重复自己、不同意就不参与、超时。"},
            {"考前 10 分钟 · 开场与收尾", "万能开场、过渡、收尾",
                    "【万能开场】“各位考官，考生开始作答。关于这道题，我想从三个层面谈谈我的看法。”\n" +
                    "【过渡句】\n" +
                    "“第一，从……来看……”\n" +
                    "“当然，我们也必须看到……”\n" +
                    "“对此，我认为关键要抓好以下几点……”\n" +
                    "“政策好不好，关键看落实，更看群众感受。”\n" +
                    "【岗位收尾】“作为一名报考××岗位的考生，我会把这份责任落到每一次接待、每一件小事上。”\n" +
                    "【无领导收尾】“以上是我们小组的讨论结果，感谢各位组员，也请考官批评指正。”\n" +
                    "【考前自提醒】看题干身份、看清问几问、每题至少3个要点、控制语速、不会的题也要给框架。\n" +
                    "【避坑】开头绕太久、结尾喊口号、时间到了还在展开。"}
    };

    /** 每个框架配 3 道现有题库真题演示；题库缺失的题目会自动跳过。 */
    private static final String[][] DEMO_IDS = {
            {"gd-2026-sy-54", "gd-2026-sy-68", "gd-2026-sy-59"},
            {"gd-2024-x0014", "gdsy-2026-0013", "gd-2023-0020"},
            {"gd-2026-sy-45", "gd-2026-sy-67", "gd-2026-sy-61"},
            {"gd-2026-sy-51", "gd-2026-sy-55", "gd-2026-sy-53"},
            {"gd-2026-sy-22", "gd-2026-sy-03", "gd-2026-sy-70"},
            {"gkz-gd-1210", "gdsy-2026-0019", "gd-2025-sy-33"},
            {"gd-2023-0024", "gd-2023-0026", "gd-2022-0030"},
            {"gd-2026-sy-56", "gd-2026-sy-57", "gd-2026-sy-69"}
    };

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Ui.initWindow(this);
        store = DataStore.get(this);
        store.load();
        sp = getSharedPreferences("framework_prefs", Context.MODE_PRIVATE);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Ui.BG);
        root.addView(Ui.topBar(this, "答题框架与速背", true, this::finish));
        scrollView = new ScrollView(this);
        Ui.pageBg(scrollView);
        pageHost = Ui.page(this);
        pageHost.setBackgroundColor(Color.TRANSPARENT);
        scrollView.addView(pageHost);
        root.addView(scrollView, new LinearLayout.LayoutParams(-1, 0, 1));
        setContentView(root);
        render();
    }

    private Set<String> stars() {
        Set<String> raw = sp.getStringSet("stars", null);
        Set<String> out = new HashSet<>();
        if (raw != null) for (String s : raw) {
            try {
                int idx = Integer.parseInt(s);
                if (idx >= 0 && idx < CARDS.length) out.add(String.valueOf(idx));
            } catch (Exception ignored) {}
        }
        return out;
    }

    private void toggleStar(int idx) {
        Set<String> s = stars();
        String key = String.valueOf(idx);
        if (s.contains(key)) s.remove(key); else s.add(key);
        sp.edit().putStringSet("stars", s).apply();
    }

    private void render() {
        final int keepY = scrollView == null ? 0 : scrollView.getScrollY();
        pageHost.removeAllViews();
        LinearLayout p = pageHost;

        LinearLayout intro = Ui.softCard(this);
        intro.setOrientation(LinearLayout.HORIZONTAL);
        intro.setGravity(Gravity.CENTER_VERTICAL);
        intro.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));
        intro.addView(Ui.iconTile(this, R.drawable.ic_book, Ui.BLUE_SOFT, Ui.BLUE, 38, 11));
        LinearLayout it = new LinearLayout(this);
        it.setOrientation(LinearLayout.VERTICAL);
        it.setPadding(Ui.dp(this, 11), 0, 0, 0);
        it.addView(Ui.titleText(this, "考前速背 · 先框架后表达", 15, Ui.TEXT));
        TextView ids = Ui.text(this, "卡片默认折叠，先自己回忆再看答案；展开后每个框架配 3 道真题演示，点星标可收藏重点。", 11, Ui.MUTED, false);
        ids.setPadding(0, Ui.dp(this, 2), 0, 0);
        ids.setLineSpacing(Ui.dp(this, 3), 1f);
        it.addView(ids);
        intro.addView(it, new LinearLayout.LayoutParams(0, -2, 1));
        addCard(p, intro, 12);

        FlowLayout filter = Ui.flow(this);
        filter.setGaps(8, 6);
        String[] labels = {"全部框架", "只看收藏（" + stars().size() + "）"};
        boolean[] vals = {false, true};
        for (int i = 0; i < 2; i++) {
            final boolean val = vals[i];
            boolean active = onlyStar == val;
            TextView chip = Ui.text(this, labels[i], 12, active ? Color.WHITE : Ui.TEXT_SOFT, active);
            chip.setGravity(Gravity.CENTER);
            chip.setMinHeight(Ui.dp(this, 36));
            chip.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
            chip.setBackground(active ? Ui.gradient(Ui.PRIMARY_LIGHT, Ui.BLUE, GradientDrawable.Orientation.TOP_BOTTOM, 999, this) : Ui.rounded(Ui.SECONDARY, 999, this));
            chip.setClickable(true);
            chip.setOnClickListener(v -> { onlyStar = val; render(); });
            filter.addFlow(chip, 0, 0);
        }
        p.addView(filter, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 11)));

        Set<String> starSet = stars();
        int shown = 0;
        for (int i = 0; i < CARDS.length; i++) {
            final int idx = i;
            boolean starred = starSet.contains(String.valueOf(i));
            if (onlyStar && !starred) continue;
            shown++;
            LinearLayout card = Ui.card(this);
            card.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 12));

            LinearLayout head = new LinearLayout(this);
            head.setOrientation(LinearLayout.HORIZONTAL);
            head.setGravity(Gravity.CENTER_VERTICAL);
            head.setClickable(true);
            head.setFocusable(true);
            LinearLayout titles = new LinearLayout(this);
            titles.setOrientation(LinearLayout.VERTICAL);
            titles.addView(Ui.titleText(this, CARDS[i][0], 15.5f, Ui.TEXT));
            TextView sum = Ui.text(this, CARDS[i][1] + " · 3 道真题演示", 11, Ui.BLUE, true);
            sum.setPadding(0, Ui.dp(this, 3), 0, 0);
            titles.addView(sum);
            head.addView(titles, new LinearLayout.LayoutParams(0, -2, 1));
            ImageView star = Ui.icon(this, starred ? R.drawable.ic_star : R.drawable.ic_star_border, 21, starred ? Ui.ORANGE : Color.parseColor("#94A3B8"));
            star.setClickable(true);
            star.setFocusable(true);
            star.setOnClickListener(v -> { toggleStar(idx); render(); });
            head.addView(star, new LinearLayout.LayoutParams(Ui.dp(this, 38), Ui.dp(this, 38)));
            ImageView chevron = Ui.icon(this, R.drawable.ic_chevron_down, 18, Color.parseColor("#8292A8"));
            head.addView(chevron, new LinearLayout.LayoutParams(Ui.dp(this, 20), Ui.dp(this, 20)));
            card.addView(head);

            boolean isOpen = expanded.contains(idx);
            chevron.setRotation(isOpen ? 180f : 0f);

            // 展开区：分节排版 + 真题演示
            LinearLayout detail = new LinearLayout(this);
            detail.setOrientation(LinearLayout.VERTICAL);
            detail.setVisibility(isOpen ? View.VISIBLE : View.GONE);
            detail.setPadding(0, Ui.dp(this, 10), 0, 0);
            renderFrameworkBody(detail, CARDS[i][2]);
            renderDemoSection(detail, i);
            card.addView(detail);

            head.setOnClickListener(v -> {
                boolean opening = !expanded.contains(idx);
                if (opening) expanded.add(idx); else expanded.remove(idx);
                detail.setVisibility(opening ? View.VISIBLE : View.GONE);
                chevron.setRotation(opening ? 180f : 0f);
            });
            addCard(p, card, 10);
        }
        if (shown == 0) {
            LinearLayout empty = Ui.card(this);
            empty.setGravity(Gravity.CENTER_HORIZONTAL);
            TextView et = Ui.titleText(this, "还没有收藏框架卡", 16, Ui.TEXT);
            et.setGravity(Gravity.CENTER);
            empty.addView(et);
            TextView ed = Ui.text(this, "点卡片右上角的星标，把最常用的框架收藏起来。", 12.5f, Ui.MUTED, false);
            ed.setGravity(Gravity.CENTER);
            ed.setPadding(0, Ui.dp(this, 6), 0, 0);
            empty.addView(ed);
            addCard(p, empty, 10);
        }
        scrollView.post(() -> scrollView.scrollTo(0, keepY));
    }

    /** 把框架正文按【小节】拆开，每节单独成段，避免一整块文字挤在一起。 */
    private void renderFrameworkBody(LinearLayout parent, String raw) {
        String[] lines = raw == null ? new String[0] : raw.split("\n");
        boolean firstSection = true;
        for (String line : lines) {
            String t = line == null ? "" : line.trim();
            if (t.isEmpty()) continue;
            if (t.startsWith("【")) {
                int close = t.indexOf('】');
                if (close > 0) {
                    String label = t.substring(0, close + 1);
                    String rest = t.substring(close + 1).trim();
                    TextView h = Ui.text(this, label, 13, Ui.BLUE, true);
                    h.setPadding(0, Ui.dp(this, firstSection ? 2 : 10), 0, Ui.dp(this, 3));
                    parent.addView(h);
                    firstSection = false;
                    if (!rest.isEmpty()) parent.addView(bodyLine(rest));
                    continue;
                }
            }
            parent.addView(bodyLine(t));
        }
    }

    private TextView bodyLine(String text) {
        TextView b = Ui.text(this, text, 13.5f, Ui.TEXT_SOFT, false);
        b.setLineSpacing(Ui.dp(this, 5), 1f);
        b.setPadding(Ui.dp(this, 2), 0, 0, Ui.dp(this, 4));
        return b;
    }

    private void renderDemoSection(LinearLayout parent, int cardIndex) {
        View sep = Ui.divider(this);
        LinearLayout.LayoutParams sepLp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 1));
        sepLp.topMargin = Ui.dp(this, 8);
        sepLp.bottomMargin = Ui.dp(this, 11);
        parent.addView(sep, sepLp);

        String[] ids = cardIndex >= 0 && cardIndex < DEMO_IDS.length ? DEMO_IDS[cardIndex] : new String[0];
        java.util.List<Models.Question> demos = new java.util.ArrayList<>();
        for (String id : ids) {
            Models.Question q = store == null ? null : store.question(id);
            if (q != null) demos.add(q);
        }
        LinearLayout head = new LinearLayout(this);
        head.setOrientation(LinearLayout.HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        head.addView(Ui.tag(this, "真题演示", Ui.BLUE_SOFT, Ui.BLUE));
        TextView hint = Ui.text(this, " " + demos.size() + " 道 · 从现有题库选取", 11, Ui.MUTED, false);
        head.addView(hint);
        parent.addView(head, Ui.lpMargins(-1, -2, 0, 0, 0, Ui.dp(this, 8)));

        if (demos.isEmpty()) {
            TextView none = Ui.text(this, "当前题库暂未匹配到演示题。", 12, Ui.MUTED, false);
            parent.addView(none);
            return;
        }
        for (int i = 0; i < demos.size(); i++) {
            View demo = demoCard(demos.get(i), i);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.bottomMargin = Ui.dp(this, 9);
            parent.addView(demo, lp);
        }
    }

    private View demoCard(final Models.Question q, int index) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setBackground(Ui.rounded(Color.parseColor("#F7F9FD"), 13, this));
        box.setPadding(Ui.dp(this, 12), Ui.dp(this, 10), Ui.dp(this, 12), Ui.dp(this, 10));
        box.setClickable(true);
        box.setFocusable(true);

        FlowLayout meta = Ui.flow(this);
        meta.setGaps(6, 5);
        meta.addFlow(Ui.tag(this, "演示 " + (index + 1), Ui.BLUE_SOFT, Ui.BLUE), 0, 0);
        if (q.year > 0) meta.addFlow(Ui.tag(this, q.year + "年", Ui.SECONDARY, Ui.TEXT_SOFT), 0, 0);
        if (q.category != null && !q.category.isEmpty()) meta.addFlow(Ui.tag(this, q.category, Ui.SECONDARY, Ui.MUTED), 0, 0);
        if (q.examType != null && !q.examType.isEmpty()) meta.addFlow(Ui.tag(this, q.examType, Ui.SECONDARY, Ui.MUTED), 0, 0);
        box.addView(meta);

        TextView title = Ui.text(this, q.title, 14, Ui.TEXT, true);
        title.setLineSpacing(Ui.dp(this, 5), 1f);
        title.setPadding(0, Ui.dp(this, 7), 0, Ui.dp(this, 7));
        box.addView(title);

        String approach = q.answer == null || q.answer.approach == null ? "" : q.answer.approach.trim();
        if (!approach.isEmpty()) {
            TextView label = Ui.text(this, "怎么套这个框架", 11, Ui.BLUE, true);
            box.addView(label);
            TextView text = Ui.text(this, approach, 13, Ui.TEXT_SOFT, false);
            text.setLineSpacing(Ui.dp(this, 5), 1f);
            text.setPadding(0, Ui.dp(this, 3), 0, Ui.dp(this, 7));
            box.addView(text);
        }

        String tips = q.answer == null || q.answer.tips == null ? "" : q.answer.tips.trim();
        if (!tips.isEmpty()) {
            TextView label = Ui.text(this, "亮点与避坑", 11, Ui.ORANGE, true);
            box.addView(label);
            TextView text = Ui.text(this, tips, 12.5f, Ui.MUTED, false);
            text.setLineSpacing(Ui.dp(this, 4), 1f);
            text.setPadding(0, Ui.dp(this, 3), 0, Ui.dp(this, 4));
            box.addView(text);
        }

        TextView more = Ui.text(this, "查看完整答案 ›", 12, Ui.BLUE, true);
        more.setGravity(Gravity.END);
        more.setPadding(0, Ui.dp(this, 4), 0, 0);
        box.addView(more, new LinearLayout.LayoutParams(-1, -2));

        box.setOnClickListener(v -> {
            if (q == null || q.id == null || q.id.isEmpty()) return;
            startActivity(new Intent(this, QuestionDetailActivity.class).putExtra("qid", q.id));
        });
        return box;
    }

    private void addCard(LinearLayout parent, View child, int bottomDp) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.bottomMargin = Ui.dp(this, bottomDp);
        parent.addView(child, lp);
    }
}