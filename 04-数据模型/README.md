# 数据模型设计（V1.0）

建议采用 SQLite。主键使用 UUID；时间统一存储为 UTC 时间戳或 ISO-8601，并在界面按本地时区展示。

## 1. notes
| 字段 | 类型 | 说明 |
|---|---|---|
| id | TEXT PK | UUID |
| title | TEXT | 可为空字符串 |
| content | TEXT | 正文 |
| note_type | TEXT | text / checklist |
| is_pinned | INTEGER | 0/1 |
| is_archived | INTEGER | 0/1，V1.0 可预留 |
| is_deleted | INTEGER | 0/1，建议软删除 |
| created_at | INTEGER | 创建时间 |
| updated_at | INTEGER | 更新时间 |
| version | INTEGER | 记录结构版本/乐观并发辅助 |

## 2. tags
| 字段 | 类型 | 说明 |
|---|---|---|
| id | TEXT PK | UUID |
| name | TEXT | 标签名称 |
| color | TEXT | 标签颜色 |
| created_at | INTEGER | 创建时间 |

## 3. note_tags
- note_id：关联 notes.id
- tag_id：关联 tags.id
- 联合唯一约束 (note_id, tag_id)
- 外键删除策略需明确，删除标签时解除关联。

## 4. checklist_items
| 字段 | 类型 | 说明 |
|---|---|---|
| id | TEXT PK | UUID |
| note_id | TEXT FK | 所属记录 |
| content | TEXT | 项目内容 |
| is_completed | INTEGER | 0/1 |
| sort_order | INTEGER | 排序值 |

## 5. 全文搜索
建议建立 FTS 虚拟表，索引 notes.title、notes.content；清单项是否加入搜索索引需在实现时确定。对软删除记录过滤。

## 6. 约束与索引
- 外键约束开启。
- notes(updated_at)、notes(is_pinned)、note_tags(tag_id) 建索引。
- 清单项目按 note_id、sort_order 查询。
- 删除记录的事务应处理关联清单和标签关系。
