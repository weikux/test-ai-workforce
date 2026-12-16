# tasks：enforce-audit-immutability

> 设计与决策见 [design.md](design.md)；三个 Change 共用的内容见[主设计](../add-audit-trail/design.md)。共 12 条任务、5 个任务组。实现范围以 `.openspec.yaml` 的 `x-allowed-paths` 为准，越界即停。
> 场景名后面的括号是 `specs/audit-trail-immutability/spec.md` 里的 `#### Scenario:` 名称，共 8 个。验收标准 4 的证据只能来自 MySQL 上的运行记录，H2 上的结果不算。

## 0. 落位与上游对齐

- [ ] 0.1 核对基线（主设计 D-2）：本分支基于最新 `origin/main`；`add-audit-trail` 与 `add-audit-trail-view` 已在本分支上交付，测试事件夹具、列表页、`mysqlTest` 任务都在。验证：`git log --oneline` 里能找到前两个 Change 的提交；`./gradlew test` 与 `./scripts/verify-openspec.sh --require-tasks` 通过。缺哪一项就停下回报。
- [ ] 0.2 在 [upstream-alignment.md](../add-audit-trail/upstream-alignment.md) 补三行（主设计 D-2）：MySQL 测试用的环境变量与配置文件的实际名称（与期间关账卡先合入的那份对齐）、运行账号与迁移账号在配置里的键、四种角色的标识（3.1 的用例要用）。验证：三行都有具体名称；与 period-close 的用法冲突时停下回报，不在本卡里另起一套。

本组测试：无代码，不需要测试。

## 1. MySQL 上的数据库一层

- [ ] 1.1 抽象用例 `AuditAppendOnlyContract` 与它的 MySQL 子类（design D-3，场景「应用账号在 MySQL 上直接修改」「应用账号在 MySQL 上直接删除」）。验证（MySQL）：`./gradlew mysqlTest --tests '*AuditAppendOnly*'`——用运行账号的连接对一条已有记录执行 `UPDATE` → 抛出异常，SQLState 是 `42000`；执行 `DELETE` → 同样被拒；`INSERT` 放行；每一步之后用特权连接读回，记录与之前逐列相同。**本机没有 MySQL 时**，推送后在 CI 的 `mysql-test` 任务里运行并取回记录；两处都拿不到结果时如实回报，不得写成已通过。
- [ ] 1.2 收权限的三条语句（design D-2 第一步），先写成用例可以单独调用的类。验证（MySQL）：`test_privileges_are_narrowed_when_a_runtime_account_starts_broad`——用特权连接新建一个随机账号并给它 `audit` 库的全部权限，对它执行三条语句，再以它连接：`UPDATE`、`DELETE` 被拒，`INSERT`、`SELECT` 放行；用例结束时账号已删除。

本组测试：1.1、1.2 的 MySQL 用例。

## 2. 启动时的收权限与自检

- [ ] 2.1 `AuditPrivilegeProvisioner` 与 `AuditPrivilegeSelfCheck`（design D-2）：只在 MySQL 上执行，排在 Liquibase 之后，特权连接用迁移账号。验证：MySQL 上以运行账号启动成功，日志各有一行「已收窄运行账号对 audit 库的权限」和「自检通过」；1.2 的三条语句由 `AuditPrivilegeProvisioner` 提供，用例与启动流程调用的是同一段代码；`mysqlTest` 启动时已自动收过权限，1.1 的用例不需要手工收权限就能通过；用 root 当运行账号启动 → 启动失败，信息写明账号和处置办法（手工验证，日志作为证据）；H2 上启动只有一行「跳过」的日志。
- [ ] 2.2 运行账号与迁移账号分开配置（design D-4）：`application.yml` 去掉 `root/123456` 的默认值，改取 `APP_DB_USER`、`APP_DB_PASSWORD`、`MIGRATION_DB_USER`、`MIGRATION_DB_PASSWORD`；`README.md` 加「本地用 MySQL 启动」一节。验证：不设 `APP_DB_USER` 以 MySQL 启动 → 启动失败，提示指向 README 的那一节；`cd frontend && pnpm test:e2e` 的后端照常就绪（H2，不需要迁移账号）；README 里的语句与 `application.yml` 的键一一对应。

本组测试：2.1 的启动日志与手工验证记录，2.2 的配置检查。

## 3. 业务入口这一层

- [ ] 3.1 接口上做不到（design D-1，场景「经页面和接口尝试修改」「经页面和接口尝试删除」的直接调用部分）。验证（L3）：造三条审计记录并逐列留存；系统管理员、总会计师、会计、财务总监各自登录，对 `/api/audit-records`、`/api/audit-records/{id}`、`/api/audit-trail`、`/api/audit` 发 `POST`（请求体是一条自拟的记录）、`PUT`、`PATCH`、`DELETE`；每一次响应都不是 2xx；全部发完之后审计表的行数不变，三条记录逐列与留存相同。
- [ ] 3.2 只追加（design D-5，场景「创建之后再过账」「限制生效后继续记账」）。验证（L3，H2；同一用例带 `mysql` 标签在 MySQL 上再跑一次）：会计对同一个对象先后触发两次测试事件 → 第一条审计记录逐列不变，多出第二条。
- [ ] 3.3 页面上找不到修改和删除（design D-1，场景的页面部分）。验证（L5）：`e2e/audit-immutability.spec.ts`——总会计师打开列表，每一行和页面的全部操作入口里没有「修改」「删除」；系统管理员直接访问 `/audit-records` 得到没有权限的提示；Playwright 记录到的请求里没有非 `GET` 的审计请求。`pnpm test:e2e audit-immutability`，报告作为证据。
- [ ] 3.4 H2 上的同一组断言（design D-3，场景「测试库上的结果」）。验证（L2）：`./gradlew test --tests '*AuditAppendOnlyH2*'` 通过——建一个只被授予 `SELECT`、`INSERT` 的 H2 账号，改、删被拒（错误码 90096），插入放行；用例的注释与 G2 报告写明它不是验收证据。

本组测试：3.1、3.2 的 L3 用例，3.3 的 L5 用例，3.4 的 L2 用例。

## 4. 收尾

- [ ] 4.1 MySQL 上的运行记录（场景「在 MySQL 上运行自动化用例」）。验证：CI 的 `mysql-test` 任务在本分支的提交上跑过 `./gradlew mysqlTest`，测试报告里有 `test_update_is_rejected_when_connected_as_runtime_account` 与 `test_delete_is_rejected_when_connected_as_runtime_account`，状态都是通过；报告作为证据挂到卡上。拿不到运行记录时停下回报，不以 H2 的结果代替。
- [ ] 4.2 全量回归、勾选、提交并推送。验证：`./gradlew clean build`、`cd frontend && pnpm test && pnpm typecheck`、`./scripts/verify-openspec.sh --require-tasks --require-tasks-done` 零错误；远端分支的提交号与本地 `HEAD` 一致。

本组测试：4.1 的运行记录，4.2 的三条命令。

## Workflow follow-up

- 总账凭证卡交付后，用真实凭证补「创建之后再过账」的端到端证据（本 Change 用测试事件证明的是「之后的动作只追加」）。
- 部署前要建好运行账号与迁移账号并配置环境变量；审计库的名字固定为 `audit`，一套环境一个 MySQL 实例——这两条部署前提已由 S3 报告提示负责人，部署说明由人确认落到哪个环境。
- 权限高于运行账号的数据库账号、清空表、改表结构、防篡改校验都不在本期范围；以后要做时另立卡。
