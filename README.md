# 粤面通

<p align="center">
  <img src="docs/logo.png" width="128" alt="粤面通应用图标">
</p>

广东公务员、事业单位面试备考 Android 应用。题库、解析、搜索、练习记录与本地评分均内置在安装包中，离线可用；可另选下载标准版 78MB 或高精度版 229MB 的离线语音模型，实现断网转写；AI 评分和云端语音转写为可选能力，由用户自行配置服务商与 API Key。

## 功能

- 内置 1841 道广东结构化面试真题及四段式解析（已清除批量模板题，每题的答案、解析、思路、亮点均独立撰写）：审题分析、答题思路、参考答案、亮点与易失分点
- 首页：今日学习计划进度卡、地区切换、考试类型筛选、3 题组卷、备考工具区、题型分类、学习数据条与快捷入口
- 题库：考试类型标签、地区 / 题型 / 年份筛选与关键词搜索
- 真题搜索：按题干、材料或句子检索全部题库，按相关度排序并高亮匹配片段
- 广东真题：按年份查看广东历年真题，考试类型筛选
- 题目详情：材料、可折叠参考要点、默认折叠的四段式解析与 9 维度评分标准
- 题目收藏：一键收藏好题或好解析；收藏夹支持个人笔记、分组（待背 / 已掌握 / 考前再看）与分组筛选
- 错题本：评分低于 60 分自动收录，也可在题目详情手动加入；重练达到 75 分连续 2 次自动移出，支持按题型筛选与重练
- 全真模拟（考场模式）：按筛选抽 3 题，每题提交后直接进入下一题，不显示分数与解析；交卷后统一生成平均分与逐题报告
- 每日学习计划：每日题量 3—20 题可选、连续打卡天数、目标考试倒计时，以及本地每日练习提醒（可设时间，重启后自动恢复）
- 答题框架与考前速背：8 张可展开框架卡（综合分析、组织管理、应急应变、人际关系、情景模拟、广东无领导、考前 10 分钟），支持星标收藏与只看收藏
- 本地备份与恢复：通过系统文件选择器导出 / 导入 JSON，备份收藏、笔记分组、错题本、练习记录、学习计划与框架星标；不包含 API Key 与录音文件
- 单题练习与整套 3 题模拟，麦克风录音；离线语音转写（两档可选：标准版 Paraformer 约 78MB；高精度版 SenseVoice 约 229MB，识别更准并自动带标点；下载后断网可用、不上传），并可选用云端 AI 转写（用户自带 Key）
- 本地 9 维度规则评分，无需联网；评分报告包含维度明细、要点覆盖、失分定位与改进建议
- 记录：练习场次、平均分、最高分、单题 / 整套模拟筛选与历史复盘
- 我的：学习数据、错题本、每日学习计划、答题框架、收藏与笔记、本地备份与恢复、备考指南、关于应用、隐私政策与本地记录管理
- 首次启动隐私确认，应用内提供完整隐私说明
- Android Keystore AES-GCM 加密保存 API Key

## 技术栈

- Android 原生 Java，最低 Android 8.0（API 26），目标 Android 14（API 34）
- 原生 Activity 与 View 体系，不使用 WebView、Gradle；离线识别集成 sherpa-onnx（Apache 2.0）+ ONNX Runtime（MIT），模型支持 Paraformer（Apache 2.0）与 SenseVoice（MIT），支持 arm64-v8a 与 armeabi-v7a
- 内置题库：`app/src/main/assets/questions.json`
- 本地存储：SQLite + SharedPreferences
- 网络能力：`HttpURLConnection` 仅用于用户主动开启的 AI 功能；系统 `DownloadManager` 仅用于用户点击下载离线语音模型（仅 Wi-Fi）

## 目录结构

```text
app/src/main/
├── AndroidManifest.xml
├── assets/
│   ├── questions.json          # 离线题库与参考解析
│   ├── privacy_policy.txt      # 应用内隐私说明
│   └── asr/                    # 两档离线识别词表与 Apache 2.0 / MIT 许可说明
├── java/com/guangdong/interview/
│   ├── MainActivity.java       # 首页、题库、模考、记录、我的
│   ├── SearchActivity.java     # 真题全文搜索与高亮
│   ├── GuangdongActivity.java  # 广东历年真题（按年份）
│   ├── ProfileActivity.java    # 个人资料与学习数据
│   ├── GuideActivity.java      # 备考指南与评分标准
│   ├── AboutActivity.java      # 关于应用
│   ├── QuestionDetailActivity.java
│   ├── FavoritesActivity.java  # 我的收藏（笔记与分组）
│   ├── WrongBookActivity.java  # 错题本
│   ├── PlanActivity.java       # 每日学习计划与考试倒计时
│   ├── StudyPlan.java          # 计划偏好、打卡与提醒调度
│   ├── StudyReminderReceiver.java # 每日提醒通知
│   ├── BootReceiver.java       # 开机恢复提醒
│   ├── FrameworkActivity.java  # 答题框架与考前速背
│   ├── BackupActivity.java     # 本地备份与恢复
│   ├── ExamReportActivity.java # 全真模拟交卷报告
│   ├── AnswerActivity.java     # 计时、录音、转写、提交评分（含考场模式）
│   ├── ReportActivity.java     # 评分报告
│   ├── SettingsActivity.java   # 离线语音包与 AI 配置
│   ├── OfflineAsr.java         # 离线模型下载、校验与删除管理
│   ├── OfflineAsrEngine.java   # 本地 Paraformer 离线转写与长音频分段
│   ├── PrivacyActivity.java
│   ├── DataStore.java          # 题库加载、筛选搜索与 SQLite 记录
│   ├── Evaluator.java          # 本地规则评分与 AI 评分解析
│   ├── AiClient.java           # OpenAI 兼容接口
│   ├── Recorder.java           # 16 kHz WAV 录音
│   ├── SecurePrefs.java        # Keystore 加密存储
│   ├── Models.java
│   └── Ui.java
└── res/                        # 主题、颜色与应用图标
libs/                           # sherpa-onnx Java API 与 Kotlin 运行时
app/src/main/jniLibs/           # arm64-v8a / armeabi-v7a 原生识别库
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
- 离线语音模型（标准版约 78MB / 高精度版约 229MB）仅在用户点击下载后从 Hugging Face 或其镜像获取，模型与录音保存在应用专属目录，可随时删除；转写全程不联网、不上传。
- AI 评分默认关闭；云端 AI 评分与转写仅在用户配置 Key 并主动触发后，将相关内容发送至用户选择的服务商。
- 完整说明见 `app/src/main/assets/privacy_policy.txt`。

## 说明

题目与参考解析用于学习备考，不代表任何考试机构或招录单位的立场；AI 评分结果仅供参考。

当前版本：2.2.25（versionCode 30）。① 题库调整为 1841 道纯广东真题：删除 294 道国考及外省残留题，新增 74 道 2026 年广东省事业单位统考真题（珠海金湾、汕尾、清远佛冈、汕头、佛山、汕头金平、湛江吴川、潮州饶平、广州海珠、省级监狱、韶关武江、广州白云、广州荔湾、广州番禺、深圳光明/宝安/罗湖/坪山、河源和平/龙川、韶关新丰/曲江、惠州博罗/市直、揭阳等），逐题独立撰写解析、思路、答案与亮点；全库题干无重复、四字段均唯一；② 2020 年以来真题共 850 道，其中 2024 年 135 道、2025 年 129 道、2026 年 172 道；③ 保留转写框滚动修复、本地规则评分提醒与硅基流动邀请链接、离线语音模型资料库直链；④ 工程中不留题库清洗报告和旧题库备份；⑤ 修复题目详情页“开始单题练习”启动异常：答题页初始化全程异常保护，异常时在页内显示可复制错误信息而不再退回首页，并记录本地崩溃堆栈；⑥ 答题页刷新逻辑与计时器全程隔离异常，离线模型或 Keystore 异常时自动降级为手动输入/普通录音；主页再次启动时自动弹出上次未捕获异常记录并可复制；⑦ 错误记录改为同步落盘并双写本地文件，新增答题页启动阶段面包屑，即使遇到原生闪退也能在下次打开时显示中断位置；所有答题入口统一接入安全启动保护；⑧ 逐包比对 v2.2.17 与 v2.2.18 后，移除 v2.2.18 给转写输入框新增的 OnTouchListener，答题页启动恢复为 v2.2.17 稳定版本写法；⑨ 根据真机堆栈定位 v2.2.18 同时新增的 setVerticalScrollBarEnabled/setScrollbarFadingEnabled 导致 View.onDrawScrollBars 空指针闪退，已一并移除，答题页启动代码与 v2.2.17 一致。
