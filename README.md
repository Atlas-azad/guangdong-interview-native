# 粤面通

<p align="center">
  <img src="docs/logo.png" width="128" alt="粤面通应用图标">
</p>

广东公务员、事业单位面试备考 Android 应用。题库、解析、搜索、练习记录与本地评分均内置在安装包中，离线可用；AI 评分和语音转写为可选能力，由用户自行配置服务商与 API Key。

## 功能

- 内置 1609 道结构化面试真题及四段式解析：审题分析、答题思路、参考答案、亮点与易失分点
- 首页：地区切换、考试类型筛选、3 题组卷、题型分类、学习数据条与题目列表
- 题库：考试类型标签、地区 / 题型 / 年份筛选与关键词搜索
- 真题搜索：按题干、材料或句子检索全部题库，按相关度排序并高亮匹配片段
- 广东真题：按年份查看广东历年真题，考试类型筛选
- 题目详情：材料、参考要点、四段式解析与 9 维度评分标准
- 单题练习与整套 3 题模拟，麦克风录音、AI 转写（可选联网）
- 本地 9 维度规则评分，无需联网；评分报告包含维度明细、要点覆盖、失分定位与改进建议
- 记录：练习场次、平均分、最高分、单题 / 整套模拟筛选与历史复盘
- 我的：学习数据、最近练习、备考指南、关于应用、隐私政策与本地记录管理
- 首次启动隐私确认，应用内提供完整隐私说明
- Android Keystore AES-GCM 加密保存 API Key

## 技术栈

- Android 原生 Java，最低 Android 8.0（API 26），目标 Android 14（API 34）
- 原生 Activity 与 View 体系，不使用 WebView、Gradle 或第三方运行时依赖
- 内置题库：`app/src/main/assets/questions.json`
- 本地存储：SQLite + SharedPreferences
- 网络能力：`HttpURLConnection`，仅用于用户主动开启的 AI 功能

## 目录结构

```text
app/src/main/
├── AndroidManifest.xml
├── assets/
│   ├── questions.json          # 离线题库与参考解析
│   └── privacy_policy.txt      # 应用内隐私说明
├── java/com/guangdong/interview/
│   ├── MainActivity.java       # 练习、题库、模考、记录、我的
│   ├── SearchActivity.java     # 真题全文搜索与高亮
│   ├── GuangdongActivity.java  # 广东历年真题（按年份）
│   ├── ProfileActivity.java    # 个人资料与学习数据
│   ├── GuideActivity.java      # 备考指南与评分标准
│   ├── AboutActivity.java      # 关于应用
│   ├── QuestionDetailActivity.java
│   ├── AnswerActivity.java     # 计时、录音、转写、提交评分
│   ├── ReportActivity.java     # 评分报告
│   ├── SettingsActivity.java   # 模型与 AI 配置
│   ├── PrivacyActivity.java
│   ├── DataStore.java          # 题库加载、筛选搜索与 SQLite 记录
│   ├── Evaluator.java          # 本地规则评分与 AI 评分解析
│   ├── AiClient.java           # OpenAI 兼容接口
│   ├── Recorder.java           # 16 kHz WAV 录音
│   ├── SecurePrefs.java        # Keystore 加密存储
│   ├── Models.java
│   └── Ui.java
└── res/                        # 主题、颜色与应用图标
docs/logo.png                   # 应用图标母版
scripts/build.sh                # Android SDK 命令行构建脚本
```

## 构建

环境要求：

- JDK 17
- Android SDK Platform 34
- Android SDK Build-Tools 34.0.0

配置环境变量后执行：

```bash
export ANDROID_SDK_ROOT=/path/to/Android/Sdk
export JAVA_HOME=/path/to/jdk17

# 可选：提供签名证书后输出已签名 APK
export KEYSTORE=/path/to/release.jks
export KEY_ALIAS=your_alias
export KEYSTORE_PASS=your_store_password
export KEY_PASS=your_key_password

bash scripts/build.sh
```

未配置签名环境变量时输出未签名 APK。签名证书与密码不要提交到仓库。

## 数据与隐私

- 题库、解析、练习记录均保存在本机，应用不依赖开发者服务器。
- AI 评分和语音转写默认关闭，仅在用户配置并主动使用后，将相关内容发送至用户选择的服务商。
- 完整说明见 `app/src/main/assets/privacy_policy.txt`。

## 说明

题目与参考解析用于学习备考，不代表任何考试机构或招录单位的立场；AI 评分结果仅供参考。

当前版本：2.2.1（versionCode 6），完成全页面 UI 适配与图标按钮精修。