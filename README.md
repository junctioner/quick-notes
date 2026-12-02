# 随手记（Quick Notes）

> 想到什么，马上记下来。先记录，后整理；先简单，后智能。

「随手记」是一款面向 Android 与 Windows 的极简、本地优先记录应用。V1.0 聚焦文字和清单，打开即可记录，无需注册账号，离线可用。

## 产品原则
- 快速记录优先：尽量减少从打开应用到开始输入的步骤。
- 本地优先：数据默认保存在设备本地，不依赖账号、网络或云服务。
- 简单克制：以文字、清单、搜索和轻量标签为核心。
- 数据可控：支持导出、备份和恢复。
- 跨平台一致：Android 与 Windows 共用核心数据模型，分别本地存储，不自动同步。

## V1.0 范围
- 文字记录、清单记录、自动保存
- 首页卡片/列表视图
- 卡片 1/2/3 列布局
- 全文搜索、标签、置顶
- 浅色/深色/跟随系统
- 本地数据导出、备份与恢复
- Android 与 Windows 适配

## 技术方向
Flutter + Dart、Riverpod、GoRouter、Drift/SQLite、SQLite FTS 全文搜索。

## 文档导航
- [产品需求说明](./01-产品需求说明/README.md)
- [产品设计](./02-产品设计/README.md)
- [技术设计](./03-技术设计/README.md)
- [数据模型](./04-数据模型/README.md)
- [项目计划](./05-项目计划/README.md)
- [Google Stitch 设计资料](./06-Stitch设计资料/README.md)

## 当前状态
产品定位、核心范围与页面信息架构已明确；高保真视觉设计、开发、测试和发布尚待完成。本文档不代表软件已经实现。


## Upload design materials to Google Stitch

This repository includes a manual GitHub Actions workflow that uploads the Stitch handoff package for the “随手记 App” project.

1. In repository **Settings → Secrets and variables → Actions**, create a repository secret named `STITCH_API_KEY`.
2. Open **Actions → Upload Quick Notes materials to Stitch**.
3. Click **Run workflow**, enter the target Stitch Project ID, and choose whether to upload the five handoff documents and/or the design assets.
4. Review the run log for each created Stitch screen.

The uploader uses Google's `@google/stitch-sdk` package. PNG/JPG/WEBP/HTML are uploaded through the SDK; Markdown documents are wrapped in a readable HTML document before upload. Re-running the workflow creates new Stitch screens rather than updating existing ones, so avoid running it twice unless duplicate screens are intended.

The API key is stored as a GitHub Actions secret and is never written to this repository.
