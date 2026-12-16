# FR01、FR02 · 账号和密码重置 · 实施清单

[REQ-1 V1](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b) · [设计](design.md) · [account-management](specs/account-management/spec.md) · [login-session](specs/login-session/spec.md) · [password-reset](specs/password-reset/spec.md)

## 1. 实现

- [ ] 1.1 实现账号列表、创建、分配角色、启停和重置用例与管理员页面，记录成功操作且不泄露凭据。
- [ ] 1.2 实现公开设密页、一次性消费及旧凭据失效，沿用 8–64 位、大小写字母和数字、无空白规则。

## 2. 验证

- [ ] 2.1 验证重复邮箱、最后管理员并发保护、停用多端即时失效、其他账号不受影响、重新启用后旧会话仍失效。
- [ ] 2.2 覆盖初次设密、本人重置、到期、二次签发、错户、并发单次成功、密码策略与重置后重新登录。
