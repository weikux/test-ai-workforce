# FR05–07 · 凭证和期间守护 · 实施清单

[REQ-1 V1](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b) · [设计](design.md) · [closed-period-guard](specs/closed-period-guard/spec.md) · [journal-voucher](specs/journal-voucher/spec.md)

## 1. 实现

- [ ] 1.1 实现凭证头、行、账务记录、共用期间守护、借贷平衡计算和创建过账事务。
- [ ] 1.2 接通会计和总会计师写入页面、CFO 只读、按号及按期间查询，展示服务端拒绝原因。

## 2. 验证

- [ ] 2.1 验证无所属期间、封闭期间新建和改入改出、封闭期间过账、已过账编辑与重复过账均无副作用。
- [ ] 2.2 验证不平草稿可存、平衡后逐行过账、权限矩阵、双端并发只过账一次及审计失败整体回滚。
