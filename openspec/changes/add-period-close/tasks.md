# FR04–07 · 关账与并发一致性 · 实施清单

[REQ-1 V1](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b) · [设计](design.md) · [period-close](specs/period-close/spec.md) · [period-close-preconditions](specs/period-close-preconditions/spec.md)

## 1. 实现

- [ ] 1.1 实现预检和确认服务、证据字段迁移、稳定摘要与同事务审计。
- [ ] 1.2 为 Open 月份展示入口，处理权限拒绝、取消和复检失败，Closed 只展示已有证据。

## 2. 验证

- [ ] 2.1 在 H2 验证两角色、空期、无确认、重复提交、草稿及不平双因、摘要稳定及保存失败回滚。
- [ ] 2.2 在实际 MySQL 以双事务同步点验证两种写入顺序、跨期编辑、并发双关账和预检后新增草稿，核对审计条数。
