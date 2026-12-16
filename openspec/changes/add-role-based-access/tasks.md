# FR02、FR07 · 角色、权限和审计 · 实施清单

[REQ-1 V1](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b) · [设计](design.md) · [role-based-access](specs/role-based-access/spec.md)

## 1. 实现

- [ ] 1.1 实现角色约束、初始化、服务端权限表与当前账号响应，前端按规格处理菜单、页面及按钮。
- [ ] 1.2 实现三项既有审计任务的写入、只读分页及数据库权限，接通各成功动作，保留历史身份。

## 2. 验证

- [ ] 2.1 覆盖角色迁移、全部角色与操作矩阵、直接调用、越权零写入及角色变更下次立即生效。
- [ ] 2.2 用实际 MySQL 应用账号验证审计可追加却不可修改和删除，另验分页无重复及事务回滚。
