# quick-notes Android

Android 原生 V0 工程，采用 Kotlin + Jetpack Compose，最低支持 Android 8.0（API 26）。

## 当前实施状态

- [x] M1：Android 工程骨架、Compose 主题、页面导航、三个基础页面
- [x] M2：Room 本地记录
- [x] M3：位置获取与地址转换
- [x] M4：Markdown 文件生成与本地 JGit Commit
- [x] M5：Gitee 配置与批量 Push
- [ ] M6：测试、兼容性验证与发布（测试与 CI 已补充，等待真实构建验证）

## 工程参数

- Application ID / Namespace：com.junctioner.quicknotes
- Minimum SDK：26
- Compile / Target SDK：37
- Android Gradle Plugin：9.4.0
- Gradle：9.6.0
- Kotlin / Compose Compiler Plugin：2.5.0
- JDK：17
- Compose BOM：2026.09.00
- JGit：6.10.0.202406032230-r

## 打开项目

使用 Android Studio 打开本目录（android/），安装 Android SDK Platform 37 并使用 JDK 17，然后执行 Gradle Sync。

命令行构建需要本机安装 Gradle 9.6.0：

```bash
gradle :app:assembleDebug
```

## M4 实施内容

- 每条 Room 记录生成一个 Markdown 文件，路径为 notes/YYYY/MM/<UUID>.md，年月按 UTC 创建时间计算。
- Markdown 使用 YAML front matter 保存记录 ID、ISO 8601 创建时间、经纬度和地址，正文保留原始内容。
- YAML 字符串使用双引号转义，避免地址或字段中的特殊字符破坏 front matter。
- 文件先写入同目录临时文件，再执行原子替换；设备文件系统不支持原子移动时降级为普通替换。
- 本地 Git 仓库位于应用私有目录 files/notes-git/，首次初始化分支为 main。
- 使用 JGit 执行 Add 和 Commit，每条记录独立提交；Commit message 格式为 Add note: yyyy-MM-dd HH:mm（UTC）。
- 本地仓库在 M4 阶段不配置远程地址；M5 在用户手动 Push 时配置 origin URL（不包含 Token）。
- Room 保存成功即视为记录成功，Markdown / Git 处理在保存之后执行，不会因导出失败而撤销 Room 记录。
- DAO 保存 Markdown / Git 状态、Commit SHA 和最近错误；应用启动时自动重试尚未完成的导出。
- 重试会检查 HEAD 中对应 Markdown 文件是否已经是相同内容，避免因数据库状态更新失败而重复 Commit。
- Git 操作使用 Mutex 串行化；数据库文件、Token 和应用日志不写入 Git 仓库。

## M5 实施内容

- 配置页面已接入 Gitee HTTPS 仓库地址、Gitee 用户名、访问 Token 和目标分支（默认 main）。
- Token 使用 Android Keystore 生成的 AES-256-GCM 密钥加密；密钥不离开 Keystore，密文与 IV 保存在应用私有 SharedPreferences。
- 留空 Token 保存配置时保留之前已保存的 Token；提供清除 Token 操作。
- 使用 JGit CredentialsProvider 在 Push 时临时提供用户名和 Token；Token 不写入 Git remote URL、Git 配置、Markdown 或日志。
- Push 前校验 HTTPS Gitee 仓库 URL、用户名和 Git 分支名；只推送配置分支，不使用 Force Push。
- 远程分支非 fast-forward 或服务端拒绝时停止 Push，保留本地 Commit，不自动 Pull、Reset 或覆盖远程内容。
- Push 成功后，仅将目标分支当前文件树中确实包含的待推送记录更新 pushedAt；失败时不更新状态，可再次手动 Push。
- 配置页面显示待推送数量、Push 状态，并提供手动批量 Push 和清除 Token。
- Manifest 增加 INTERNET 权限；关闭 Android Auto Backup，避免 Keystore 密钥与加密 Token 密文在备份恢复时分离。

## M3 实施内容

- Manifest 声明 ACCESS_FINE_LOCATION 与 ACCESS_COARSE_LOCATION，不申请后台定位。
- 用户首次点击保存时请求前台定位权限；拒绝权限不会阻止保存。
- 使用 Android 原生 LocationManager，不依赖 Google Play Services；优先 GPS（精确权限），并尝试网络定位。
- 单次定位最多等待 8 秒；超时、定位服务关闭、权限异常或设备无可用 provider 时，继续保存且位置字段为空。
- 定位成功后使用系统 Geocoder 反向解析地址；地址解析失败仍保留经纬度。
- 时间戳在用户点击保存时生成，不会因定位等待而改变记录时间。
- 列表和详情沿用“地址 > 经纬度 > 未记录位置”的显示优先级。

## M2 实施内容

- Room 2.8.5 + KSP 2.3.4；数据库文件位于应用私有目录 quick-notes.db。
- NoteEntity 保存原文、自动标题、创建时间、位置字段，以及 Markdown/Git 同步状态。
- NoteRepository 负责校验、生成 UUID、生成标题和写入 Room。
- NotesViewModel 统一管理保存动作和列表 Flow；Composable 不直接访问数据库。
- 保存成功后清空输入框并提示“已保存到本机”；失败时保留输入内容。
- 列表按创建时间倒序，第一行标题 + 右对齐时间，第二行显示地址/坐标/“未记录位置”。
- 点击列表项进入记录详情页，显示完整原文。
- M2 阶段尚未获取位置，因此坐标与地址为空，列表显示“未记录位置”。

## 页面说明

- 记录：启动默认页面，提供多行输入区域和保存入口。Room 保存成功后立即反馈，之后在后台生成 Markdown 并执行本地 Commit。
- 列表：读取 Room 记录，按时间倒序显示；点击进入详情。
- 配置：管理 Gitee HTTPS 仓库、用户名、Token 和目标分支；查看待推送数量与结果，手动批量 Push。

M4 已完成本地 Markdown 与 Git Commit；M5 已接入 Gitee 配置、Token 加密存储和手动批量 Push。

M5 当前尚未在 Android Studio、真实 Gitee 仓库或设备上完成构建和端到端 Push 验证。

## 架构约定

UI 使用 Jetpack Compose；页面入口通过 Navigation Compose 管理。业务状态由 ViewModel 管理，数据访问统一放在 Repository 层。Markdown 和 Git 操作位于 data 层，不在 Composable 中直接执行。

## 版本说明

仓库原有规划文档记录过 Flutter/Windows 方向。当前已确认的 quick-notes V0 决策改为 Android 原生 Kotlin + Jetpack Compose；本目录是 V0 Android 实施入口。原有产品资料继续保留，后续如需更新总览文档再单独调整。


## M6 实施内容（构建验证待完成）

- 修复定位捕获在协程取消时将 CancellationException 当作普通定位失败吞掉的问题；现在会正确向上抛出取消信号。
- 将标题生成规则提取为独立的 NoteTitleGenerator，保存流程和测试共用同一实现。
- 新增 JVM 单元测试，覆盖标题提取、Markdown 标记清理、标题截断、空白内容、UTC 文件目录、正文保真、YAML 特殊字符转义和空位置字段。
- 新增 GitHub Actions Android CI：使用 JDK 17、Gradle 9.6.0 和 Android SDK Platform 37，运行单元测试并构建 Debug APK；Compose BOM 固定为 2026.09.00（Compose 1.12.x），避免 1.13.x 对 API 37.1 的额外要求；构建产物保留 14 天供下载。
- API 26 兼容性静态检查：本项目使用的 java.time、java.nio.file 和前台 LocationManager API 均以 API 26 为最低系统基线；仍需在 API 26 模拟器或实体设备上完成运行验收。

### M6 验证状态

当前开发环境无法提供 Android SDK / Gradle 构建环境，因此尚未在本地实际运行 Gradle 编译或测试。首次 CI 因 Compose 1.13.0 的 compileSdk 37.1 要求而失败；现已将 Compose BOM 调整为 2026.09.00（Compose 1.12.x，最低 compileSdk 37），正在重新运行 CI 验证。Debug APK 仅用于安装验收；正式发布还需配置用户自己的签名密钥并生成签名 Release APK。不要将签名密钥或密码提交到仓库。


### Android 10 运行时兼容性修复

- 实机日志确认此前 JGit 7.8.1 在 Android 10 上调用 `InputStream.readNBytes(int)` 时抛出 `NoSuchMethodError`，发生在本地 Git 仓库打开阶段；这不是定位权限故障。
- 将 JGit 降级到 6.10.0（Java 8 运行时基线），避免依赖 Android 10 尚未提供的 Java 运行时方法。
- 导出服务对 `LinkageError` 降级为 Git 导出失败状态，Room 笔记仍保留；启动重试不再因该类链接错误直接杀死进程。Gitee Push 同样将链接错误转为界面状态。
- 需重新构建并在 Android 10 真机验证首次保存、应用重启、已有待导出记录恢复及 Gitee Push；CI 通过不能替代该设备验收。
