# 喵喵账本 Miaomiao Ledger

一款以“记账习惯 + 宠物激励”为核心的本地 Android 记账应用。

这是一个可在 Android 真机运行的个人作品项目，而不是单纯的 UI 展示稿。当前 `0.1.0` 版本已经完成手动记账、分类管理、预算提醒、月度汇总和本地持久化，并尝试在 Android 系统权限边界内识别微信、支付宝通知中的支付候选账单。

> 项目状态：持续开发中。手动记账主流程可用；支付通知识别属于实验功能；Live2D、AI 自动记账和云同步尚未实现。

## 项目目标

传统记账工具容易因为输入步骤重复而被放弃。喵喵账本尝试用小鱼干、金币、亲密度和宠物反馈建立轻量正向激励，同时保持账本数据本地存储、界面简单和无广告。

这个项目重点展示：

- 使用 Kotlin 开发原生 Android 应用
- 使用 Jetpack Compose 与 Material 3 构建多页面交互界面
- 设计账单、预算、分类、支付候选和宠物状态等数据模型
- 使用 SharedPreferences 与 JSON 实现本地持久化
- 接入 NotificationListenerService、通知渠道和 Android 敏感权限设置入口
- 处理自动识别的误判风险、人工确认流程和隐私边界

## 功能完成度

| 模块 | 状态 | 当前实现 |
| --- | --- | --- |
| 收支记账 | 已完成 | 新增、修改、删除收入和支出，支持金额、分类、账户与备注 |
| 分类管理 | 已完成 | 可新增、改名和删除收入或支出分类 |
| 预算管理 | 已完成 | 月预算、每日参考金额、提醒阈值和超支提示 |
| 数据报表 | 已完成 | 本月支出、收入、结余、预算进度和分类排行 |
| 本地存储 | 已完成 | 账单、预算、分类、待确认账单与宠物状态保存在应用私有目录 |
| 宠物激励 | 基础版本 | 记账奖励小鱼干和金币，支持点击、喂食、声音与基础状态反馈；当前仍使用图片占位渲染 |
| 支付通知识别 | 实验中 | 从微信、支付宝可见通知文字中尝试提取金额和收支方向，默认进入待确认流程 |
| 无障碍支付识别 | 未实现 | 已保留服务入口，处理逻辑仍为 TODO，不建议开启 |
| Live2D / 2D 骨骼宠物 | 未实现 | 已列入后续架构路线，不以图片切换冒充真实数字宠物 |
| AI 自动记账 | 未实现 | 当前没有接入 AI 模型或第三方 AI 服务 |
| 云同步与备份 | 未实现 | 当前无账号系统、云端接口、导入导出和独立备份 |

## 技术实现

### Android UI

- 单 Activity 原生 Android 应用
- Jetpack Compose 声明式 UI
- Material 3 组件与 Compose Animation 页面过渡
- 首页、记账、宠物、报表和设置五个主要界面
- Compose State 与 Lifecycle 配合刷新本地状态

### 数据与业务模型

- `LedgerEntry`：收入、支出、金额、分类、账户、备注和时间
- `BudgetSettings`：月预算、每日参考金额、提醒阈值和自动入账开关
- `PendingPayment`：通知识别后等待用户确认的候选账单
- `PetState`：小鱼干、金币、亲密度、喂食和互动状态
- `LedgerStore`：SharedPreferences + JSON 序列化、本地读取和保存

### Android 系统能力

- `NotificationListenerService` 接收系统提供的通知内容
- `PaymentNotificationParser` 提取候选金额、收支方向和分类
- `NotificationChannel` 与 Android 13+ 通知权限处理
- 无障碍服务声明与设置入口，当前未实现页面识别逻辑
- 应用清单未申请网络访问权限，核心数据不上传服务器

## 当前数据流

```text
Jetpack Compose UI
        |
        v
   LedgerState --------------> LedgerStore -> SharedPreferences / JSON
        ^
        |
NotificationListenerService -> PaymentNotificationParser
        |
        v
  PendingPayment -> 用户确认或修改 -> LedgerEntry
        |
        v
预算提醒 + 宠物奖励
```

支付识别只能处理 Android 实际提供给通知监听服务的文字，不能读取微信或支付宝数据库。不同 ROM、通知设置和支付场景可能导致缺失或误判，因此当前默认保留人工确认环节。

## 技术栈

| 类别 | 技术 |
| --- | --- |
| 语言 | Kotlin 2.0.21 |
| UI | Jetpack Compose、Material 3、Compose Animation |
| Android | AGP 8.7.3、`compileSdk 35`、`targetSdk 35`、`minSdk 26` |
| 本地数据 | SharedPreferences、JSON |
| 系统集成 | NotificationListenerService、AccessibilityService 预留、系统通知 |
| 构建环境 | Gradle、JDK 17、Android Studio |

## 项目结构

```text
app/src/main/
├── java/com/miaomiao/ledger/
│   ├── MainActivity.kt
│   ├── ui/
│   │   └── MiaomiaoLedgerApp.kt
│   ├── data/
│   │   ├── Models.kt
│   │   └── LedgerStore.kt
│   └── automation/
│       ├── LedgerNotifications.kt
│       ├── PaymentNotificationParser.kt
│       ├── WeChatPaymentNotificationService.kt
│       └── PaymentAccessibilityService.kt
└── res/
    ├── drawable-nodpi/
    ├── raw/
    ├── values/
    └── xml/
```

## 本地运行

环境要求：Android Studio、JDK 17、Android SDK 35。

1. 使用 Android Studio 打开项目根目录。
2. 等待 Gradle 同步完成。Android Studio 会在本机生成不进入版本库的 `local.properties`。
3. 连接已授权 USB 调试的 Android 手机，或创建 Android 8.0 以上模拟器。
4. 选择 `app` 运行配置并启动。

当前版本已完成 Android 真机安装和手动记账主流程测试。支付通知识别仍需要针对不同 vivo/iQOO 系统版本继续验证。

## 权限与隐私

本项目不包含广告、账号系统、统计分析 SDK 或云端服务。通知读取与无障碍权限都属于敏感权限，使用前请阅读 [PRIVACY.md](PRIVACY.md)。

当前没有内置数据导出和恢复功能。卸载应用或清除应用数据会删除本地账本。

## 后续方向

- 提升通知解析、重复账单识别和真机兼容性
- 增加账本导出、导入、备份和自动化测试
- 将宠物从 UI 中抽离为独立 Pet Engine
- 建立 `Ledger System -> Pet Event System -> Pet Engine -> Animation Controller -> Renderer` 架构
- 在可替换 Renderer 基础上评估 Live2D 或 Rive
- 增加主题、壁纸、趋势报表和正式签名版本

完整计划见 [ROADMAP.md](ROADMAP.md)，版本记录见 [CHANGELOG.md](CHANGELOG.md)。项目截图将整理到 `docs/screenshots/`。

## 开源许可

本仓库暂未附带开源许可证。在许可证加入前，代码默认保留全部权利。
