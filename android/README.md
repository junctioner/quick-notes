# quick-notes Android

Android 原生 V0 工程，采用 Kotlin + Jetpack Compose，最低支持 Android 8.0（API 26）。

## 当前实施状态

- [x] M1：Android 工程骨架、Compose 主题、页面导航、三个基础页面
- [x] M2：Room 本地记录
- [ ] M3：位置获取与地址转换
- [ ] M4：Markdown 与本地 JGit Commit
- [ ] M5：Gitee 配置与批量 Push
- [ ] M6：测试、兼容性验证与发布

## 工程参数

- Application ID / Namespace：`com.junctioner.quicknotes`
- Minimum SDK：26
- Compile / Target SDK：37
- Android Gradle Plugin：9.4.0
- Gradle：9.6.0
- Kotlin / Compose Compiler Plugin：2.5.0
- JDK：17
- Compose BOM：2026.11.01

## 打开项目

使用 Android Studio 打开本目录（`android/`），安装 Android SDK Platform 37 并使用 JDK 17，然后执行 Gradle Sync。

命令行构建需要本机安装 Gradle 9.6.0：

```bash
gradle :app:assembleDebug
```

## M2 实施内容

- Room 2.8.5 + KSP 2.3.4；数据库文件位于应用私有目录 `quick-notes.db`。
- `NoteEntity` 保存原文、自动标题、创建时间、位置预留字段，以及后续 Markdown/Git 同步状态字段。
- `NoteRepository` 负责校验、生成 UUID、生成标题和写入 Room。
- `NotesViewModel` 统一管理保存动作和列表 Flow；Composable 不直接访问数据库。
- 保存成功后清空输入框并提示“已保存到本机”；失败时保留输入内容。
- 列表按创建时间倒序，第一行标题 + 右对齐时间，第二行显示地址/坐标/“未记录位置”。
- 点击列表项进入记录详情页，显示完整原文。
- M2 不获取位置；坐标与地址在 M3 接入前为空，因此列表显示“未记录位置”。

## M1 页面说明

- **记录**：启动默认页面，提供多行输入区域和保存入口。保存动作已接入 M2 Room 本地持久化。
- **列表**：显示空状态，后续接入 Room 数据。
- **配置**：展示 Gitee 仓库、Token、分支和 Push 操作的 UI 占位，后续接入安全存储和 JGit。

M2 已包含 Room 数据库；仍不包含定位、Markdown 文件、Git 或网络同步实现。

## 架构约定

UI 使用 Jetpack Compose；页面入口通过 Navigation Compose 管理。后续业务状态由 ViewModel 管理，数据访问统一放在 Repository 层。不要在 Composable 中直接执行数据库、定位或 Git 操作。

## 版本说明

仓库原有规划文档记录过 Flutter/Windows 方向。当前已确认的 quick-notes V0 决策改为 Android 原生 Kotlin + Jetpack Compose；本目录是 V0 Android 实施入口。原有产品资料继续保留，后续如需更新总览文档再单独调整。
