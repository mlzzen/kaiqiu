# 开球网 Android 原生客户端

参考 [`kaiqiu-web`](../kaiqiu-web) 的功能与设计系统，使用 **Kotlin + Jetpack Compose** 实现的 Android 原生 App。不是 WebView 套壳：网络请求、状态管理、页面导航、图片加载、下拉刷新、积分趋势图等均为原生实现。

> 本项目为独立开发的原生客户端，并非开球网官方发布。赛事、比分、积分与榜单数据均来自开球网公开接口，版权归开球网及相关权利人所有。

## 界面预览

以下截图由项目内的 Robolectric UI 冒烟测试在 720×1560 分辨率下真实渲染（数据来自开球网公开接口）：

| 首页 | 搜索 | 赛事详情 |
| --- | --- | --- |
| ![首页](docs/screenshots/01-home.png) | ![搜索](docs/screenshots/02-search.png) | ![赛事详情](docs/screenshots/03-event-detail.png) |
| **小组循环赛成绩** | **名次荣誉** | **排行榜** |
| ![成绩](docs/screenshots/04-event-results.png) | ![名次](docs/screenshots/05-event-honors.png) | ![排行榜](docs/screenshots/06-ranking.png) |
| **选手搜索** | **我的（未登录）** | **登录页** |
| ![选手搜索](docs/screenshots/08-player-search.png) | ![我的](docs/screenshots/09-profile-guest.png) | ![登录](docs/screenshots/10-login.png) |

更多截图：[球馆详情](docs/screenshots/07-arena-detail.png) · [搜索页向下滚动后自动收起头部](docs/screenshots/12-search-collapsed.png) · [近期战绩（可点击）](docs/screenshots/13-recent-games.png) · [深色模式首页](docs/screenshots/11-home-dark.png)

## 已实现功能

| 模块 | 能力 |
| --- | --- |
| 首页 | 当前城市近期赛事，采用参考开球网移动端的紧凑横向卡片（左侧海报、右侧标题/时间/状态/地点/距离/浏览与参加人数）；本地状态筛选（全部/报名中/比赛中/已结束）、下拉刷新、分页加载、紧凑骨架屏、空态/错误态；城市选择支持按城市名或首字母搜索 |
| 搜索 | 赛事 / 球馆 / 选手三个 Tab；赛事使用与首页一致的紧凑横向卡片；支持关键词、城市、日期范围、距离、赛事标签筛选；向下滚动自动收起搜索与筛选头部为细条，点击关键词或回到顶部展开，收起时仍可直接打开筛选；球馆与选手支持分页；选手最近搜索记录 |
| 排行榜 | 按城市加载全部官方榜单分类；Top 3 领奖台 + 完整榜单；不同榜单自适应主指标（积分/比赛盘数/人气值/地区等） |
| 赛事详情 | 海报头图、基本信息、赛事说明（HTML 转纯文本）、多比赛分项切换、报名进度；**赛程 / 成绩 / 名次 / 积分** 四个页签 |
| 成绩与比分 | 小组循环赛交叉对阵表（可横向滑动、胜场高亮、出线名次红色）、淘汰赛/附加赛对阵列表、点击进入对战详情 |
| 对战详情 | 双方选手与比分、赛前/赛后积分与变化、赛事入口、历史交手记录与胜负统计 |
| 参赛名单 | 报名序号、积分、性别、交费状态；未登录时引导登录，登录后自动重新加载 |
| 球馆 | 球馆搜索列表、详情图、评分、地址、距离、联系方式与球馆介绍 |
| 选手主页 | 当前/年度/最高积分、排名、简介、性别年龄、器材、评价标签、高光交手、苦主/福星、常去城市、近期荣耀、40 场积分趋势折线图；**近期战绩表**按序号/球员/对手/比分/变化/日期展示，点对手看主页、点比分跳转本场对战、点日期跳转赛事（支持双打搭档），分页加载；关注 / 取消关注 |
| 我的 | 登录与退出、资料卡、每日签到、我的主页、我的关注、参赛记录分页 |
| 我的关注 | 关注列表、展开查看关注球友的近期报名赛事、取消关注确认 |
| 通用 | 紧凑 52dp 底部导航；浅色/深色/跟随系统三种外观并持久化；统一的加载、空数据、错误重试、分页尾部和 Snackbar 反馈 |

首版聚焦**浏览、查询与个人中心**。在线报名/支付、比分录入、赛事管理、资讯社区等写操作未包含在本版本中。

## 技术栈

- **语言 / UI**：Kotlin 2.0.21、Jetpack Compose（BOM 2024.12.01）、Material 3、Navigation Compose
- **架构**：单 Activity、按屏幕划分的 ViewModel、`StateFlow` 不可变 UI State、显式 `AppContainer` 手动依赖注入
- **网络**：OkHttp 4.12 + `org.json` 解析（兼容旧接口中字符串/数字混用的字段）；协程调度
- **图片**：Coil Compose 2.7
- **本地存储**：SharedPreferences（登录状态、城市、主题、选手搜索历史）
- **图表**：纯 Compose Canvas 自绘积分折线图，无第三方图表库
- **构建**：Gradle 8.9、Android Gradle Plugin 8.7.3、compileSdk/targetSdk 35、minSdk 26

## 快速开始

环境要求：

- JDK 17 或 21（已验证 JDK 21）
- Android SDK Platform 35、Build-Tools 35.0.0
- 在 `local.properties` 中配置 `sdk.dir`（Android Studio 打开工程时会自动生成）

```powershell
# 构建 Debug APK
./gradlew.bat :app:assembleDebug

# 运行常规单元测试（40 项：39 项通过，线上冒烟测试默认跳过）
./gradlew.bat :app:testDebugUnitTest

# 可选：运行只读的线上接口冒烟测试（Kotlin 数据/网络层）
$env:KAIQIU_LIVE = "1"
./gradlew.bat :app:testDebugUnitTest --tests "*LiveApiSmokeTest"

# 可选：运行 Robolectric UI 测试（首页/搜索全流程 + 近期战绩交互），并重新生成 build/ui-screens/ 下的截图
$env:KAIQIU_LIVE = "1"
./gradlew.bat :app:testDebugUnitTest --tests "*RobolectricTest*"
```

构建完成后，Debug APK 位于 `app/build/outputs/apk/debug/app-debug.apk`（使用 Android 自动生成的调试签名，可直接 `adb install`）；Release 包位于 `app/build/outputs/apk/release/app-release-unsigned.apk`，发布前请使用自己的 keystore 签名。本仓库只提交源码、测试夹具与界面截图，不提交 APK 等构建产物。

> 如果当前网络访问 Maven/Gradle 较慢，可在命令行中为 Gradle 配置 HTTP 代理，或在 Android Studio 中配置代理。本仓库不包含任何代理地址或账号信息。

## 工程结构

```text
app/src/main/java/com/kaiqiu/app/
├── KaiqiuApp.kt                 # Application、AppContainer、依赖组装
├── MainActivity.kt              # 单 Activity，启用 edge-to-edge
├── data/
│   ├── ApiClient.kt             # OkHttp 封装、签名、错误模型
│   ├── KaiqiuRepository.kt      # 官方接口调用与响应解析
│   ├── Models.kt                # 领域模型 + 容错 JSON 映射
│   └── SessionStore.kt          # 登录态、城市、主题、搜索历史
└── ui/
    ├── KaiqiuTheme.kt           # 参考 Web 设计令牌的 Material 3 主题 + 深色模式
    ├── KaiqiuNavigation.kt      # NavHost、路由、底部导航、Snackbar
    ├── Formatters.kt            # 日期、距离、价格、HTML 描述格式化
    ├── UiSupport.kt             # LoadState、ViewModel 工厂
    ├── components/              # 品牌 Logo、卡片、图片、城市选择底栏、积分图表
    └── screens/                 # 每屏 Screen + ViewModel
```

单元测试与接口夹具位于 `app/src/test/`。测试夹具为从真实公开接口取得的脱敏响应快照，不含账号凭据。

## 接口与安全说明

- 基础地址：`https://kaiqiuwang.cc/xcx/public/index.php/api/`（与 Web 端一致）。
- 请求签名复刻 `kaiqiu-web/src/utils/sign.js`：毫秒时间戳末 4 位中的 `1` 替换为 `l`，再与固定串拼接取 MD5；GET 放在 query，POST 放在表单中。登录态放在 `token` HTTP Header，签名参数也名为 `token`，两者互相独立。
- 登录接口不参与签名，与 Web 端一致。
- 用户密码只用于当次登录请求，**不落盘、不写日志**；登录 token 保存在应用私有 `SharedPreferences` 中，并从系统备份/设备迁移中排除。
- 所有网络错误、业务错误（`code != 1`）与登录失效均有统一的用户可读提示；登录失效时清理本地会话。
- 接口为第三方所有且可能变化；若字段/端点有变更，需要同步调整 `KaiqiuRepository` 与测试夹具。

## 测试覆盖

- **签名算法**：MD5 标准向量、固定时间戳签名、末四位 `1 -> l` 全部替换。
- **真实响应解析**：361 个城市分组、23 场首页赛事、赛事详情与比赛分项、9 个小组的赛程与成绩矩阵、6 轮淘汰赛 + 1 场附加赛、8 条名次、57 条积分变化、Top100 榜单、选手主页字段、球馆、对战详情、近期战绩等。
- **网络层**：使用 MockWebServer 校验签名参数位置、登录态 Header 与签名 `token` 的隔离、未签名登录、HTTP 401、业务错误、兼容旧版“未登录”错误码、日期筛选换算为 epoch 秒、城市缓存和列表解析。
- **格式与模型**：日期、积分、距离、价格、HTML 百分比解码、胜/负/轮空/弃权判定、选手视角统计。
- **可选线上冒烟测试**：`LiveApiSmokeTest` 通过真实接口读取首页、赛事详情、赛程、成绩、名次、积分变化、排行榜、选手搜索、球馆、近期战绩与赛事搜索；普通测试运行时自动跳过。
- **可选 UI 冒烟测试**：`AppUiSmokeRobolectricTest` 在 Robolectric 原生图形环境中启动 `MainActivity`，驱动底部导航、搜索、切换赛事页签、排行榜、未登录引导、登录页、球馆、选手搜索、深色主题等 11 个界面并输出真实渲染截图；`RecentGamesUiRobolectricTest` 使用真实接口战绩夹具单独渲染“近期战绩”表，并断言点对手、点比分、点日期分别回调到正确目标；二者需设置 `KAIQIU_LIVE=1`，默认不参与快速单测。
- **验证边界**：公开只读接口均已通过真实线上调用；需要登录后才能访问的个人主页、关注列表、每日签到与参赛名单已实现接口对接、字段解析、登录态失效与登录后自动刷新逻辑，但仓库不包含任何开球网账号凭据，未在自动化流程中执行真实登录操作。

## 设计说明

- 视觉沿用 Web 端 `theme.css` 的祖母绿品牌色、冷调石板灰文字、浅灰蓝页面底色、大圆角卡片与柔和阴影，并补齐深色主题。
- 移动端交互按原生习惯重构：底部四 Tab 导航（首页/搜索/排行/我的）、全宽赛事卡片、底部筛选面板、双日期选择器、可横向滑动的小组循环赛矩阵、自绘趋势图。
- 首屏与长列表使用轻量骨架/加载占位；所有列表具备下拉刷新或顶栏刷新，分页尾部支持加载中、重试和到底提示。
- 状态由 `StateFlow` 驱动、可取消协程处理并发刷新；切换城市或登录/退出时通过 `collectLatest` 避免旧结果覆盖新状态。
