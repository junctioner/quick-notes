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

- ui/：Compose 页面、组件、导航和主题。
- viewmodel/：页面状态管理。
- domain/：领域模型和业务用例。
- data/database/：Room 数据库和 DAO。
- data/repository/：Repository 实现。
- data/location/：Android LocationManager 和 Geocoder。
- data/markdown/：Markdown 文件生成。
- data/git/：JGit 本地仓库、Commit 和 Push。
- data/settings/：SharedPreferences 配置存储与 Android Keystore Token 加密。
- di/：依赖组装。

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
2. 用户点击保存时立即记录创建时间。
3. 尝试获取本次位置，定位等待上限 8 秒；不申请后台定位。
4. 将记录写入 Room。
5. Room 写入成功即视为用户保存成功，可以清空输入框。
6. 生成 Markdown 文件。
7. Git Add 并为该记录创建独立 Commit。
8. 更新 Markdown / Git 状态和 Commit SHA。

Room 写入失败时提示用户且不清空输入。Markdown 或 Git 失败时保留 Room 数据，记录错误状态；应用启动时重试未完成的导出。Git 操作必须串行化，并在重试前检查 HEAD 中对应文件内容，避免重复 Commit。

标题使用确定性规则：取第一段非空内容，去除明显 Markdown 标记，最多 30 个字符并在截断时加省略号。原文不得因标题处理而改变。

## 6. Markdown 与本地仓库

文件路径：

notes/YYYY/MM/<UUID>.md

年月按 UTC 创建时间计算。文件包含 YAML front matter：id、ISO 8601 创建时间、经纬度、地址；正文保留完整原文。字符串使用 YAML 双引号转义，空坐标或地址写为 null。文件先写临时文件，再原子替换（不支持原子移动时降级为普通替换）。

本地 Git 仓库位于应用私有目录：

files/notes-git/

首次初始化分支为 main，远程未配置。每条记录单独 Commit，例如：

Add note: 2026-12-06 12:30

Commit 时间格式按 UTC 生成。不得将 Room 数据库、Token、日志或临时文件提交到 Git。JGit 操作通过 Mutex 串行化。

若记录对应的 Markdown 内容已经存在于 HEAD 中，重试流程复用该文件最近一次提交的 SHA，不再产生重复 Commit。若文件尚未提交，则 Add 并创建新 Commit。

## 7. 定位和地址转换

- 使用 Android 原生 LocationManager，不依赖 Google Play Services。
- 仅在保存时尝试获取一次位置。
- 仅申请前台定位权限，不申请后台定位权限。
- 同时声明精确位置和大致位置权限，兼容用户仅授权大致位置的情况。
- 用户首次保存时请求权限；拒绝权限仍然保存，位置为空。
- 精确权限下尝试 GPS 和网络 provider；仅有大致位置权限时使用网络 provider。
- 单次定位最多等待 8 秒；超时、provider 不可用或权限异常均返回无位置。
- 定位成功后使用系统 Geocoder 反向解析地址；解析失败保留经纬度。
- 列表显示优先级：地址 > 经纬度 > 未记录位置。
- 时间戳在用户点击保存时生成，不因定位等待而改变。

## 8. Gitee 配置与同步

- 用户提供 Gitee 仓库 HTTPS URL、Gitee 用户名、Token 和目标分支（默认 main）。
- Token 使用 Android Keystore 管理的密钥加密后保存；不写入普通配置表、Markdown、Git remote URL 或日志。
- 首次 Push 面向空仓库：创建本地 main 分支和记录 Commit 后，将 main 推送到 origin/main。
- 后续 Push 只推送已经 Commit 的数据。
- Push 成功后，仅对目标分支 HEAD 文件树中实际包含的记录更新 pushedAt；不同本地分支中的记录不会被误标为已同步。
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

- [x] M1：Android 工程骨架、Compose 主题、导航和三个页面。
- [x] M2：Room、保存、读取、列表和详情。
- [x] M3：定位权限、LocationManager、超时和 Geocoder。
- [x] M4：Markdown、JGit 初始化、每条记录 Commit 和失败恢复。
- [x] M5：Token 安全存储、Gitee 配置、首次 Push 和批量 Push。
- M6：异常测试、API 26 兼容性验证、APK 构建和发布（自动化测试与 CI 已补充，等待构建/设备验证）。

每个里程碑都必须能够独立编译，并完成对应验收。

## 11. M3 当前实现状态

M3 已在 Manifest 中声明精确与大致位置权限，不申请后台定位。保存按钮在未授权时发起运行时权限请求；用户拒绝后仍继续保存。LocationCapture 使用原生 LocationManager 尝试一次前台定位，最多等待 8 秒；精确权限下尝试 GPS 和网络 provider，大致位置权限下使用网络 provider。定位成功后调用系统 Geocoder 反向解析地址。任何定位或地址解析异常均降级为坐标或无位置，不阻止 Room 保存。创建时间在用户点击保存时生成，避免 8 秒等待影响时间戳。

M3 尚未在 Android Studio / 实机环境中完成编译和定位验收；不同设备的网络定位 provider 与 Geocoder 后端可用性可能不同。

## 12. M2 当前实现状态

M2 已实现 Room 数据库、NoteEntity、DAO、Repository、ViewModel、记录保存、时间倒序列表和记录详情。标题按首个非空行生成，去除常见 Markdown 标记后最多 30 个字符。数据库是本阶段唯一持久化来源，Markdown 与 Git 状态字段仅作为后续阶段预留。

M2 尚未完成 Android Studio / Gradle 实际构建验证；合并前需执行 Gradle Sync 与 :app:assembleDebug。

## 13. M1 当前实现边界

M1 交付 Kotlin + Compose 工程骨架、Gradle 配置、主题、导航和三个基础页面。M2 已将保存和列表接入 Room；M3 已接入前台定位与地址转换；M4 已接入 Markdown 和本地 Git Commit。

## 14. M4 当前实现状态

M4 新增 NoteMarkdownWriter、LocalNoteGitRepository 和 NoteExportService。Room 保存后，后台生成 Markdown 并写入应用私有目录的本地 Git 仓库；本地仓库首次初始化为 main 分支，每条记录单独 Add / Commit。DAO 维护 Markdown / Git 状态、Commit SHA 和错误信息。应用启动时查询尚未完成的记录并重试。通过检查 HEAD 中同路径文件的内容实现提交幂等性，避免 Room 状态更新失败后再次生成重复提交。

M4 不配置 Git remote、不申请网络权限、不执行 Push。JGit 依赖版本为 6.10.0.202406032230-r。本阶段代码尚未在 Android Studio / Android 设备上完成 Gradle 构建和运行验证。


## 15. M5 当前实现状态

M5 已实现 Gitee 配置页面，支持 HTTPS 仓库地址、Gitee 用户名、Token 和目标分支（默认 main），显示待推送数量、最近成功 Push 时间和同步结果。Token 由 Android Keystore 中的 AES-256-GCM 密钥加密，密文和 IV 保存在应用私有 SharedPreferences；Token 不会写入 Git remote URL、Git 配置或 Markdown。配置页支持留空保留已有 Token，以及主动清除 Token。

手动 Push 使用 JGit CredentialsProvider 临时提供用户名和 Token，仅推送指定本地分支到同名远程分支。远程更新不是 fast-forward 或被服务器拒绝时停止操作，不使用 Force Push，不自动 Pull / Reset。成功后仅将目标分支 HEAD 文件树中实际包含的待推送记录更新 pushedAt，避免跨分支误标记；失败时保留本地 Commit 和待推送状态。Manifest 增加 INTERNET 权限，并关闭 Auto Backup，避免 Keystore 密钥与加密 Token 数据在备份恢复时失配。

M5 代码尚未在 Android Studio 完成 Gradle 构建，也未连接真实 Gitee 仓库完成端到端验证。首次 Push 预期目标为用户创建的空 Gitee 仓库；若远程分支已有本地未知提交，将按非 fast-forward 规则拒绝 Push。Gitee Token 应选择具有目标仓库读写权限的个人访问令牌。


## 16. M6 当前实现状态

M6 已补充以下代码与工程配置：

1. 定位捕获显式重新抛出 CancellationException，避免协程取消被误判为定位失败。
2. 标题生成逻辑提取到独立 NoteTitleGenerator，保持原文不变，并由保存流程与单元测试共同调用。
3. 新增 JVM 单元测试，覆盖标题规则、Markdown 标记、标题截断、空白输入、UTC 文件路径、Markdown 正文保真、YAML 特殊字符和空位置字段。
4. 新增 GitHub Actions Android CI，在 JDK 17 + Gradle 9.6.0 + Android SDK Platform 37 环境中运行 :app:testDebugUnitTest 和 :app:assembleDebug，并上传 Debug APK 构建产物。
5. API 26 兼容性已进行源码级检查；仍需在 API 26 模拟器或实体设备完成安装、定位权限和本地 Git 实测。

**尚未完成的验收：**当前执行环境没有 Android SDK 和 Gradle，未能实际执行 Gradle Sync、单元测试或 APK 构建。首次 CI 暴露 Compose 1.13.0 要求 compileSdk 37.1、而工程使用 API 37.0 的版本不匹配；已将 Compose BOM 降至 2026.09.00（Compose 1.12.x，要求 compileSdk 37），并重新触发 CI 验证。Debug APK 不是正式签名发布包；正式 Release 需要用户自行配置签名密钥，且密钥不得提交到 Git。


### Android 10 运行时兼容性修复

- 实机日志确认此前 JGit 7.8.1 在 Android 10 上调用 `InputStream.readNBytes(int)` 时抛出 `NoSuchMethodError`，发生在本地 Git 仓库打开阶段；这不是定位权限故障。
- 将 JGit 降级到 6.10.0（Java 8 运行时基线），避免依赖 Android 10 尚未提供的 Java 运行时方法。
- 导出服务对 `LinkageError` 降级为 Git 导出失败状态，Room 笔记仍保留；启动重试不再因该类链接错误直接杀死进程。Gitee Push 同样将链接错误转为界面状态。
- 需重新构建并在 Android 10 真机验证首次保存、应用重启、已有待导出记录恢复及 Gitee Push；CI 通过不能替代该设备验收。
