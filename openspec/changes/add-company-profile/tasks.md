# FR03 · 公司资料 · 实施清单

[REQ-1 V1](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b) · [设计](design.md) · [company-profile](specs/company-profile/spec.md)

## 1. 实现

- [ ] 1.1 完成单例迁移、资料读写接口、字段校验和审计。
- [ ] 1.2 实现公司资料查看、受权编辑、标志预览和逐字段错误。

## 2. 验证

- [ ] 2.1 覆盖税号有效和无效边界、空白字段、非月首、图片类型和大小边界，核对失败后旧值不变。
- [ ] 2.2 验证四角色入口及直接调用、并发建年和修改起始日的互斥、成功资料重新读取一致。
