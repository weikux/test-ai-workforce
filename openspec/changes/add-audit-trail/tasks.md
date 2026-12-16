# tasks：add-audit-trail

> 设计与决策见 [design.md](design.md)（本卡的主设计）。共 15 条任务、6 个任务组。实现范围以 `.openspec.yaml` 的 `x-allowed-paths` 为准，越界即停。
> 场景名后面的括号是 `specs/audit-trail/spec.md` 里的 `#### Scenario:` 名称，共 12 个；其中三个（先创建后过账、创建凭证、过账凭证）由总账凭证卡联调并提供证据，见文末 follow-up。

## 0. 落位与上游对齐

- [ ] 0.1 核对基线（design D-2）：把 `origin/main`（已含登录）合入本分支，确认登录身份的主体是账号 id 字符串、应用里有 `Clock` bean。验证：`git merge-base --is-ancestor origin/main HEAD` 返回 0；`./gradlew test` 与 `./scripts/verify-openspec.sh --require-tasks` 通过。上游没有合入时停下回报，不自己补登录实现。
- [ ] 0.2 在 [upstream-alignment.md](upstream-alignment.md) 填「实际」一列（design D-2）：登录身份里账号 id 的取法、`Clock` bean 的名称与所在类、动作 `period_close` 与对象类型 `accounting_period` 是否与期间关账卡的设计一致。验证：每一行都有具体名称；本 Change 没有要补的上游对接文件，表里写「无」。

本组测试：无代码，不需要测试。

## 1. 表与迁移

- [ ] 1.1 新增 Liquibase changeset `V2026_12_16_01__create_audit_record.sql`：建 `audit` 库与 `audit_record` 表、索引 `(occurred_at, id)`，带 `--rollback`（design D-4）。验证（L2）：`./gradlew test --tests '*AuditRecordMigrationTest'`——H2 启动后 `INFORMATION_SCHEMA.COLUMNS` 里有七列，`occurred_at` 的小数位是 6，主键与索引存在；用例另起一个内存库把 changeset 跑一遍再执行回滚，`audit_record` 表消失。
- [ ] 1.2 实体 `AuditRecord`：构造时赋值、没有 setter，表在 `audit` 库（design D-4）。验证（L2）：写入一行带纳秒的发生时间后读回，四项逐列相同；读回的时间等于写入值四舍五入到微秒（探针 D 的结论），用例注释写明 H2 与 MySQL 的舍入以真库为准。

本组测试：1.1、1.2 的 L2 用例，`./gradlew test --tests '*audit*'`。

## 2. 审计写入契约

- [ ] 2.1 `AuditAction`、`AuditObjectType` 两个枚举与参数校验（design D-3 的表）。这是场景「创建凭证」「过账凭证」里属于本卡的那一部分——契约里动作与对象类型的存储值；真实凭证的证据由凭证卡提供，见文末 follow-up。验证（L1）：`./gradlew test --tests '*AuditActionTest*'`——四个动作、三个对象类型的存储值与列表文字与表一致；`operatorId`、`occurredAt`、`action`、`objectType`、`objectId` 任一为空或空白时抛 `IllegalArgumentException`。
- [ ] 2.2 `AuditRecorder.record` 的实现：两个重载、传播方式 `MANDATORY`、操作者必须等于登录身份、插入后立刻 `flush`（design D-3 的四条规则）。验证（L2）：没有开着事务 → `IllegalTransactionStateException`，表里没有新行；没有登录身份、登录的是另一个账号 → `AuditOperatorMismatchException`，没有新行；事务内调用 → 一行，操作者、时间、动作、对象与传入的一致；调用方的事务回滚 → 没有这一行；`grep -r REQUIRES_NEW backend/src/main` 没有命中。

本组测试：2.1 的 L1 用例，2.2 的 L2 用例。

## 3. 测试事件（只在测试源集）

- [ ] 3.1 测试基类与测试事件夹具：`AuditFunctionalTestBase`（`@Primary MutableClock`、只清测试事件表，不删审计记录）、`audit_test_event` 表、`TestEventController` 与它的服务（design D-5、D-7）。验证（L3，场景「用测试事件验证审计写入」「查看一条审计记录」「两者同时成立」）：会计登录后提交一次成功的测试事件 → 2xx；测试事件表多一行；审计表多一行，四项齐全——操作者是这位会计的账号 id，`occurred_at` 等于 `MutableClock` 的时间，动作 `test_event_create`，对象 id 是这次事件的 id。`./gradlew functionalTest --tests '*audit*'`。
- [ ] 3.2 同一个事务（场景「动作没有成功」「业务操作失败」「审计写不进去」）。验证（L3）：`fail-before-audit` → 非 2xx，两张表都没有这次事件的行；`fail-after-audit` → 非 2xx，两张表都没有；用例先用 `CHECK (1 = 0)` 约束让审计表拒绝插入，再提交一次成功的测试事件 → 非 2xx，测试事件表没有行，审计表没有新行，撤销约束后同样的提交成功。
- [ ] 3.3 操作者（场景「请求里写了别的操作者」「未登录的操作不留下审计记录」）。验证（L3）：请求体里 `operator` 写成另一个人的账号 id → 2xx，审计记录的操作者仍是登录的那位；不带 Cookie 提交 → 401 `unauthenticated`，两张表的行数都不变。
- [ ] 3.4 没有写入审计记录的入口（场景「提交一条自拟的审计记录」，design D-6）。验证（L3）：已登录身份与未登录各一遍，对 `/api/audit-records`、`/api/audit-records/{id}`、`/api/audit-trail`、`/api/audit` 逐个发 `POST`（请求体是一条自拟的记录）、`PUT`、`PATCH`、`DELETE`；每一次响应都不是 2xx；全部发完之后审计表的行数不变，已有的记录按 id 读回逐列相同。

本组测试：3.1 到 3.4 的 L3 用例。

## 4. MySQL 测试环境

- [ ] 4.1 Gradle 任务 `mysqlTest`（只跑带 `mysql` 标签的用例，缺环境变量直接失败并说明缺哪个）、`functionalTest` 排除 `mysql` 标签、`application-mysql.yml`（design D-7）。验证：不设 `AI4SE_MYSQL_*` 时 `./gradlew mysqlTest` 以非零退出并列出缺失的变量；变量齐全时任务能启动，Liquibase 以特权账号建出表；`./gradlew clean build` 不依赖 MySQL，仍然通过。
- [ ] 4.2 同一组 L3 用例在 MySQL 上跑通（design D-7）。验证（MySQL）：3.1 到 3.4 的用例用只加了 `@Tag("mysql")` 的子类注册；`./gradlew mysqlTest --tests '*audit*'` 全部通过，其中「审计写不进去」改成用特权连接撤销运行账号对 `audit` 库的 `INSERT`，用例末尾授回去。**本机没有 MySQL 时**，推送后在 CI 的 `mysql-test` 任务里运行并取回记录；两处都拿不到结果时如实回报，不得写成已通过。
- [ ] 4.3 CI：`promote-artifact.yml` 加一个带 MySQL 服务容器的 `mysql-test` 任务，跑 `./gradlew mysqlTest` 并上传测试报告（design D-7）。验证：该任务的日志里有 `mysqlTest` 的通过记录，附件里有测试报告。

本组测试：4.1 的构建检查、4.2 的 MySQL 用例、4.3 的 CI 运行记录。

## 5. 收尾

- [ ] 5.1 全量回归。验证：`./gradlew clean build`、`cd frontend && pnpm test`、`./scripts/verify-openspec.sh --require-tasks --require-tasks-done` 三条命令零错误，本文件的复选框全部勾选。
- [ ] 5.2 提交并推送 `feat/append-only-audit`。验证：`git ls-remote origin feat/append-only-audit` 的提交号与本地 `HEAD` 一致；交付的 `code_change` 里的 `head_sha` 是推送后的提交。

本组测试：5.1 的三条命令。

## Workflow follow-up

- 总账凭证卡在凭证创建、过账的事务里接入 `AuditRecorder.record`，用真实凭证联调场景「先创建后过账」「创建凭证」「过账凭证」，并把 FR07 的验收证据挂到本卡；本卡引用，不等待。
- 期间关账卡按它任务 0.2 的核对结果对齐本契约的签名（多了 `objectLabel` 的重载）与 `MANDATORY` 的传播方式。
- 登录卡或权限卡后续整理 `ControllerAdvice` 时，把「方法不支持」从兜底的 500 改成 405；改了之后 3.4 的断言可以收紧成具体状态码。
- 关账页面、会计期间页面显示带时分的时间时，是否沿用主设计 D-8 的口径（服务端按河内时间排好）。
- 账号资料以后有修改入口时，决定审计记录里是否固化操作者邮箱的快照（主设计 Risks）。
- 把数据库迁移挪到应用进程之外（发布流水线里跑），让运行时的应用进程不再持有迁移账号的凭据。
