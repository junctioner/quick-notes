# 技术设计建议

## 技术栈
- Flutter + Dart：Android 与 Windows 共用 UI 和业务逻辑。
- Riverpod：状态管理与依赖注入。
- GoRouter：路由管理。
- Drift + SQLite：本地关系型数据持久化。
- SQLite FTS：全文搜索（可使用 FTS5，按目标平台验证支持情况）。

## 架构分层
Presentation（页面/组件）
→ Application（用例、状态管理）
→ Domain（实体、规则、仓储接口）
→ Data（Drift DAO、SQLite、文件导入导出）

## 关键原则
- UI 不直接操作 SQL。
- 记录保存由 Repository 统一管理。
- 自动保存需处理防抖、并发写入、页面退出和异常状态。
- 数据库迁移必须有版本号和迁移测试。
- 导出格式应带 schema/version 元信息。
- Android 与 Windows 使用各自本地数据库文件，不进行隐式网络同步。

## 待技术验证
- Windows 与 Android 的文件选择、备份目录和权限差异。
- FTS5 在目标构建环境的可用性。
- SQLite 数据库与附件（未来版本）的备份一致性。
- 自动保存频率、写入队列和异常退出恢复策略。
