# FR02、FR07 · 角色、权限和审计

## Context

[REQ-1 V1](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b) · specs 第 3 版 · G1 `1a34875`。原账号仅有管理员标识。复用 add-audit-trail、enforce-audit-immutability、add-audit-trail-view 已有设计与未完成任务，三项仍需实现。

## Goals / Non-Goals

四种互斥角色，业务访问按服务端操作表默认拒绝。只登记本卡操作。

## Decisions

1. Liquibase 一次迁移，原管理员映射 Admin，其余 Accountant，保留启用状态与密码。初始化首户为 Admin。每次请求按账号实时取角色。管理员管理账号。四角色读公司和期间，管理员或总会计师可改公司，仅总会计师建年和看审计。总会计师或 CFO 可关账，会计或总会计师可写凭证，另允许 CFO 读凭证。
2. 匿名请求返回 401，已登录越权返回 403 和越南语提示。审计写入复用业务事务和动作时间，操作者取受信身份，保存当时姓名、动作与对象。总会计师按时间和唯一键倒序分页只读浏览。应用运行账号对审计表仅可读和追加。

## Risks / Trade-offs

迁移后复跑不覆盖角色。审计插入失败回滚业务。MySQL 迁移身份与应用身份分离，禁止使用特权连接验证不可改删。
