# FR04 · 财年与月份 · 实施清单

[REQ-1 V1](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b) · [设计](design.md) · [accounting-period](specs/accounting-period/spec.md) · [fiscal-year](specs/fiscal-year/spec.md)

## 1. 实现

- [ ] 1.1 实现财年和期间迁移、创建事务及日期定位服务，联动公司起始日冻结。
- [ ] 1.2 实现建年入口、按年列表和 Open/Closed 状态展示，按角色限制创建。

## 2. 验证

- [ ] 2.1 覆盖未配置、非月首、跨年、闰年、边界日、期间外和已关闭月份，核对 12 个月首尾相接。
- [ ] 2.2 验证并发重复建年仅一份、批量插入失败全回滚和未授权建年无数据。
