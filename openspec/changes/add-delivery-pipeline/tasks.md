# TECH · 合并测试和制品晋级 · 实施清单

[REQ-1 V1](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b) · [设计](design.md) · [delivery-pipeline](specs/delivery-pipeline/spec.md)

## 1. 实现

- [ ] 1.1 实现发布分支 PR 测试、报告完整性门禁、PR 状态展示与发布 SHA 一次打包。
- [ ] 1.2 实现按 ID 取回、摘要与顺序校验、环境部署及可查回执，确保重跑不覆盖既有制品。

## 2. 验证

- [ ] 2.1 以测试夹具核对缺 MySQL、缺报告、跳过用例、摘要错、缺前序和重复构建均被拒绝。
- [ ] 2.2 验证工作流配置和路径，交接 S5 的触发方式与取证字段，分开记录实际 CI 与晋级结论。
