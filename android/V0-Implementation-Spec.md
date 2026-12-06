# quick-notes V0 工程实施规范

> 本文档是 quick-notes V0 Android 原生版本的实施基线。V0 以快速记录、本地优先和可控的 Git/Gitee 同步为核心。

## 1. 已确认的工程决策

| 项目 | 决策 |
|---|---|
| 平台 | Android 原生，V0 不做 Windows |
| 语言 | Kotlin |
| UI | Jetpack Compose + Material 3 |
| 最低系统 | Android 8.0，API 26 |
| 编译 / Target SDK | API 37 |
| JDK | 17 |
| 架构 | MVVM + Repository + UseCase |
| 数据库 | Room / SQLite |
| 记录文件 | 每条记录一个 Markdown 文件 |
| 本地 Git | JGit |
| 远程仓库 | Gitee，HTTPS + Token |
| Gitee 初始状态 | 已创建、空仓库 |
| 定位 | 保存时尝试获取一次；失败仍允许保存 |
| 同步 | 用户手动批量 Push |
| 账号 | V0 不需要 |

## 2. V0 产品范围

### 记录页面
- 启动应用默认进入记录页面。
- 页面打开即可输入多行文本。
- 保存时记录创建时间，并尝试获取经纬度。
- 定位权限拒绝、定位超时或定位失败均不阻止保存。
- 数据库保存成功后清空输入框。

### 列表页面
- 按创建时间倒序显示。
- 第一行左侧显示精简标题，右侧显示右对齐时间。
- 第二行优先显示地址；地址不可用时显示经纬度；没有位置时显示“未记录位置”。
- 点击记录可以查看完整内容。

### 配置页面
- 配置 Gitee HTTPS 仓库地址、访问 Token 和目标分支（默认 main）。
- 显示待 Push 数量、最近成功 Push 时间和同步结果。
- 提供手动批量 Push。

### V0 不包含
账号登录、云端实时同步、图片/音视频、标签分类、AI、复杂搜索、多人共享、定时 Push、Windows 客户端和多仓库同步。

## 3. 工程结构

采用单 Android App Module，按包分层：

- `ui/`：Compose 页面、组件、导航和主题。
- `viewmodel/`：页面状态管理。
- `domain/`：领域模型和业务用例。
- `data/database/`：Room 数据库和 DAO。
- `data/repository/`：Repository 实现。
- `data/location/`：Android LocationManager 和 Geocoder。
- `data/markdown/`：Markdown 文件生成。
- `data/git/`：JGit 本地仓库、Commit 和 Push。
- `data/settings/`：DataStore 与 Token 安全存储。
- `di/`：依赖组装。

Composable 不直接执行数据库、定位或 Git 操作。

## 4. 数据模型基线

Note 至少包含：

| 字段 | 类型 | 说明 |
|---|---|---|
| id | String | UUID 主键 |
| content | String | 完整原文 |
| title | String | 列表展示标题 |
| createdAt | Long | UTC Unix 毫秒 |
| latitude | Double? | 纬度 |
| longitude | Double? | 经度 |
| address | String? | 反向解析地址 |
| markdownStatus | Enum | PENDING / GENERATED / ERROR |
| gitStatus | Enum | PENDING / COMMITTED / ERROR |
| commitHash | String? | 对应 Commit SHA |
| pushedAt | Long? | 成功 Push 时间 |
| lastError | String? | 最近错误信息 |

Room 是记录数据的权威来源；Markdown 是可读和迁移载体；Git 是版本管理及同步机制。数据库与 Git 不构成同一个原子事务。

## 5. 保存流程和可靠性

1. 校验内容非空。
2. 记录创建时间。
3. 尝试获取本次位置，建议定位超时初始值 8 秒；不申请后台定位。
4. 将记录写入 Room。
5. Room 写入成功即视为用户保存成功，可以清空输入框。
6. 生成 Markdown 文件。
7. Git Add 并为该记录创建独立 Commit。
8. 更新 Markdown / Git 状态和 Commit SHA。

Room 写入失败时提示用户且不清空输入。Markdown 或 Git 失败时保留 Room 数据，标记待处理，下次启动或用户重试时补偿。Git 操作必须串行化，并在重试前检查文件和提交历史，避免重复 Commit。

标题使用确定性规则：取第一段非空内容，去除明显 Markdown 标记，最多 30 个字符并在截断时加省略号。原文不得因标题处理而改变。

## 6. Markdown 与本地仓库

文件路径：

`notes/YYYY/MM/<UUID>.md`

文件包含 id、ISO 8601 创建时间、经纬度、地址和完整正文。空坐标或地址写为 null。文件先写临时文件，再原子替换。

本地 Git 仓库位于应用私有目录。默认分支为 `main`，远程名为 `origin`。每条记录单独 Commit，例如：

`Add note: 2026-12-06 12:30`

不得将数据库文件、Token、日志或临时文件提交到 Git。

## 7. 定位和地址转换

- 使用 Android 原生 LocationManager，不依赖 Google Play Services。
- 仅在保存时尝试获取一次位置。
- 仅申请前台定位权限，不申请后台定位权限。
- 位置失败时仍然保存，坐标为空。
- Geocoder 反向解析异步执行；失败不影响保存，保留经纬度。
- 列表显示优先级：地址 > 经纬度 > 未记录位置。

## 8. Gitee 配置与同步

- 用户提供 Gitee 仓库 HTTPS URL、Token 和目标分支。
- Token 使用 Android Keystore 管理的密钥加密后保存；不写入普通配置表、Markdown、Git remote URL 或日志。
- 首次 Push 面向空仓库：创建本地 main 分支和记录 Commit 后，将 main 推送到 origin/main。
- 后续 Push 只推送已经 Commit 的数据。
- Push 成功后更新相关记录的 pushedAt。
- 网络失败保留本地 Commit，可重试。
- 发现远程存在本地未知提交或分支分歧时停止 Push，提示用户处理。
- 禁止 Force Push、自动 Reset 和静默覆盖远程内容。

## 9. Android 权限

V0 需要：
- ACCESS_FINE_LOCATION：运行时申请精确位置。
- ACCESS_COARSE_LOCATION：运行时申请大致位置。
- INTERNET：Gitee HTTPS 通信，Manifest 声明。

不需要后台定位权限。网络状态权限按实际实现决定是否添加。

## 10. 开发里程碑

- M1：Android 工程骨架、Compose 主题、导航和三个页面。
- [x] M2：Room、保存、读取、列表和详情。
- M3：定位权限、LocationManager、超时和 Geocoder。
- M4：Markdown、JGit 初始化、每条记录 Commit 和失败恢复。
- M5：Token 安全存储、Gitee 配置、首次 Push 和批量 Push。
- M6：异常测试、API 26 兼容性验证、APK 构建和发布。

每个里程碑都必须能够独立编译，并完成对应验收。

## 11. M2 当前实现状态

M2 已实现 Room 数据库、NoteEntity、DAO、Repository、ViewModel、记录保存、时间倒序列表和记录详情。标题按首个非空行生成，去除常见 Markdown 标记后最多 30 个字符。保存时间使用 UTC Unix 毫秒；当前不采集位置，位置字段保持为空，等待 M3。数据库是本阶段唯一持久化来源，Markdown 与 Git 状态字段仅作为后续阶段预留。

M2 尚未完成 Android Studio / Gradle 实际构建验证；合并前需执行 Gradle Sync 与 `:app:assembleDebug`。

## 12. M1 当前实现边界

M1 交付 Kotlin + Compose 工程骨架、Gradle 配置、主题、导航和三个基础页面。M2 已将保存和列表接入 Room；定位、Markdown、Git 和 Push 仍未实现。
