# 广东考公考编面试模拟 · 本地原生 Android 版

真正把题库、页面、解析、练习记录放进安装包的本地原生 App，不再依赖 WebView、云端账号或妙搭托管。断网可刷题、搜索、看解析、本地规则评分；AI 评分和语音转写是可选联网功能，用户自带 API Key。

## 功能

- 内置 1609 道结构化面试题及 1609 份四段式解析（审题分析 / 答题思路 / 参考答案 / 亮点与易失分点）
- 离线首页、题库搜索、考试类型与题型筛选、题目详情
- 单题练习、3 题 / 5 题随机模考、麦克风录音（16kHz WAV）
- 本地 9 维度规则评分，完全离线
- 可选联网：OpenAI 兼容的 AI 评分与语音转写，用户自己配置 HTTPS 地址、API Key、模型
- API Key 使用 Android Keystore AES-GCM 加密保存在本机
- 本地 SQLite 保存练习记录和成绩报告，支持清空
- 首次启动隐私说明、应用内完整《隐私政策》

## 项目结构

```
app/src/main/
  AndroidManifest.xml
  assets/questions.json        # 1609 道题 + 四段解析，内置离线
  assets/privacy_policy.txt    # 应用内隐私政策
  java/com/guangdong/interview/
    MainActivity.java          # 首页、题库、模考、记录、我的
    QuestionDetailActivity.java
    AnswerActivity.java        # 计时、录音、转写、提交评分
    ReportActivity.java        # 评分报告
    SettingsActivity.java      # AI 配置
    PrivacyActivity.java
    DataStore.java             # assets 题库加载 + SQLite 记录
    Evaluator.java             # 本地规则评分 + AI 评分解析
    AiClient.java              # HTTPS OpenAI 兼容接口
    Recorder.java              # AudioRecord WAV 录音
    SecurePrefs.java           # Keystore 加密保存 API Key
    Models.java / Ui.java
tools/prepare_questions.py     # 合并题库与解析生成 assets/questions.json
scripts/build.sh               # 构建脚本（aapt + javac + d8 + apksigner）
```

## 离线题库资产

为保证仓库源码便于浏览，3.8MB 的 `app/src/main/assets/questions.json` 没有直接作为文本提交，而是随完整备份归档保存。首次克隆后执行：

```bash
bash tools/restore_assets.sh
```

即可恢复到 `app/src/main/assets/questions.json`。归档内同时包含全部源码、题库与解析，可在断网环境下独立构建。

## 构建

需要 JDK 17、Android SDK build-tools 34.0.0、platform android-34。

```bash
export ANDROID_SDK_ROOT=/path/to/Android/Sdk
export JAVA_HOME=/path/to/jdk17
export KEYSTORE=/path/to/release.jks
export KEY_ALIAS=your_alias
export KEYSTORE_PASS=your_store_password
export KEY_PASS=your_key_password
bash scripts/build.sh
```

不设置签名环境变量时输出未签名 APK。**不要把签名证书和密码提交到仓库。**

## 数据说明

- `questions.json` 由题库与预先编写的参考解析合并生成，构建脚本已随包提供。
- 题目解析为学习参考，不代表任何考试机构或招录单位立场。
- 本应用不运营开发者服务器；联网功能产生的数据仅由用户自行配置的服务商处理。

## 隐私说明

完整文本见 `app/src/main/assets/privacy_policy.txt`。
