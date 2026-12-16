# 上游落位登记：append-only-audit

> 本卡三个 Change 共用。设计里的名称是名义名称（[主设计 Context](design.md)）；S4 在每个 Change 的任务 0.2 把实际名称填进「实际」一列，以这张表为准。
> 只登记名称和对接方式，不在这里改上游的行为。上游没有提供需要的能力时停下回报，不在本卡里补上游实现。

## 1. 上游对接项

| 对接项 | 提供方 | 名义名称 | 实际（S4 填写） | 由谁登记 |
| --- | --- | --- | --- | --- |
| 登录身份里的账号 id（审计操作者的来源） | 登录卡（已在 `main`） | `Authentication` 的主体是账号 id 字符串，`getName()` 取到它 | 待填 | 写入 0.2 |
| 「现在几点」的来源 | 登录卡（已在 `main`） | `AuthenticationConfig` 里的 `Clock` bean；测试源集的 `MutableClock` 以 `@Primary` 覆盖 | 待填 | 写入 0.2 |
| 关账调用的动作与对象类型 | 期间关账卡 | `record(operatorId, occurredAt, action, objectType, objectId)`，动作 `period_close`，对象类型 `accounting_period`；本契约多一个带 `objectLabel` 的重载，传播方式是 `MANDATORY` | 待填 | 写入 0.2 |
| 四种角色在登录身份里的标识 | 权限卡 | `CHIEF_ACCOUNTANT`、`CFO`、`ACCOUNTANT`、`SYSTEM_ADMIN` | 待填 | 列表 0.2；不可变 0.2 |
| 当前登录人的角色（前端判断入口用） | 权限卡 | `GET /api/auth/me` 的响应里带角色列表 | 待填 | 列表 0.2 |
| 403 的 JSON 处理器 | 权限卡或期间关账卡（先合入的为准） | 输出 `{"error_code":"access_denied","message":"…"}` 的 `AccessDeniedHandler` | 待填 | 列表 0.2 |
| MySQL 测试用的环境变量与配置文件 | 本卡（与期间关账卡对齐） | `AI4SE_MYSQL_URL`、`AI4SE_MYSQL_USER`、`AI4SE_MYSQL_PASSWORD`、`AI4SE_MYSQL_ADMIN_USER`、`AI4SE_MYSQL_ADMIN_PASSWORD`；`backend/src/test/resources/application-mysql.yml` | 待填 | 不可变 0.2 |
| 运行账号与迁移账号的配置键 | 本卡 | `APP_DB_USER`、`APP_DB_PASSWORD`、`MIGRATION_DB_USER`、`MIGRATION_DB_PASSWORD` | 待填 | 不可变 0.2 |
| 端到端与功能用例的造数方式（带角色的账号、成批的审计记录） | 本卡 | JDBC 直接写表 | 待填 | 列表 0.2 |
| 在凭证创建、过账的事务里调用审计入口，并提供 FR07 的证据 | 总账凭证卡 | `AuditRecorder.record(…)`，动作 `voucher_create`、`voucher_post`，对象类型 `voucher` | 不在本卡登记；证据挂到卡上后引用 | follow-up |

## 2. `x-allowed-paths` 里补进的上游文件

规则见主设计 D-2：只能补下表列出范围内的文件，补一个记一行，表外的上游文件不得改。路径匹配规则：条目是文件或目录，目录包含它下面的全部文件。

| Change | 允许补的上游文件 | 上限 | 已补的文件（S4 填写） |
| --- | --- | --- | --- |
| `add-audit-trail` | 无 | 0 | 无 |
| `add-audit-trail-view` | `/api/auth/me` 的响应类（带出角色）、`AuditFunctionalTestBase`（加带角色的账号夹具） | 各 1 | 待填 |
| `enforce-audit-immutability` | 无 | 0 | 无 |
