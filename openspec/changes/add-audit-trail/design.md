# design：add-audit-trail（本卡三个 Change 的主设计）

> 本文只写实现取舍，不复述需求（见同目录 `proposal.md`、`specs/audit-trail/spec.md`、`g1-review.md`）。
> 另外两个 Change 的设计：[add-audit-trail-view](../add-audit-trail-view/design.md)、[enforce-audit-immutability](../enforce-audit-immutability/design.md)。三个 Change 共用的内容（上游落位、写入契约、表结构、测试环境）只在本文写一次，那两篇按「主设计 D-x」引用。

## Context

**仓库与基线**（2026-12-16 只读核实）

| 项 | 现状 | 对本 Change 的影响 |
| --- | --- | --- |
| 分支 | `feat/append-only-audit` 基于 `main`@`10b537f`，只有三个 Change 的规格文件 | 没有任何实现代码 |
| 登录（操作者的来源） | 已合入 `origin/main`@`6d4de9b`：`SessionCookieFilter` 把账号 id（字符串）放进登录身份，**没有任何角色**；有 `Clock` bean、401 JSON `unauthenticated`、`ErrorResult{error_code, message}` | 操作者可以直接取到；本分支要先把 `origin/main` 合进来（任务 0.1） |
| 角色 | 权限卡的分支不在远端，`main` 上没有四种角色 | 列表的「总会计师」和用例里的四种身份都要等它（任务 0.2 登记） |
| 后端 | Spring Boot 2.3.3、Spring Data JPA（Hibernate 5.4）、`javax.persistence`；Liquibase 3.10.3，`db/migration` 下的 formatted SQL 由 `includeAll` 收录 | 新增一个 changeset 即可 |
| 数据库 | 运行库 MySQL（版本未在仓库里写明，按 5.7 与 8.0 都要能跑来做）；测试库 H2 1.4.200，`MODE=Oracle`，用户是 `root` | 数据库一层的行为只在 MySQL 上算数，见不可变设计 D-2 |
| 运行账号 | `application.yml` 里的数据源是 `root/123456`，Liquibase 用同一个账号 | 「系统自身的数据库账号」现在就是 root，不改配置就没有限制可谈（不可变设计 D-4） |
| CI | `promote-artifact.yml` 只手动触发，跑 `./gradlew clean build` 与前端测试，没有数据库服务 | MySQL 上的用例要另接一个带 MySQL 的任务 |
| 测试基类 | 登录卡的 `FunctionalTestBase` 是包内可见，只清登录的两张表；`MutableClock` 是公开类，可以复用 | 本卡另写测试基类，不改登录卡的文件 |
| 现状缺口 | 没有 403 的 JSON 处理（Spring 默认空体）；`ControllerAdvice` 把一切未单列的异常转成 500，包括「方法不支持」 | 403 在列表 Change 里补；本 Change 的「没有入口」用例只断言非 2xx |

**S3 探针**（只依赖 JDBC，不是业务代码，没有提交；日志见 S3 报告）

| 问的问题 | 结论 |
| --- | --- |
| H2 上只被授予 `SELECT`、`INSERT` 的账号对审计表能做什么 | 两种放行；`UPDATE`、`DELETE`（哪怕 `WHERE 1=0`）、`TRUNCATE`、`ALTER`、`DROP` 一律拒绝（错误码 90096）；没被授权的别的表也读不了；非管理员不能用带 `DB_CLOSE_DELAY` 的 URL 连接 |
| `CREATE SCHEMA IF NOT EXISTS` 在 H2 上可用吗 | 可用 |
| H2 上怎样让表暂时写不进去 | 加一个 `CHECK (1 = 0)` 约束，插入被拒（SQLState 23513），撤掉后恢复 |
| `TIMESTAMP(6)` 写入带纳秒的时间 | H2 会**四舍五入**到微秒（`.123999999` 存成 `.124`） |

MySQL 的两条事实取自官方手册（GRANT Statement，8.0）：各级权限是**并集**，低一级没有授某项权限，不能抵消高一级授过的；8.0.16 起的 `partial_revokes` 只能按库撤销全局权限，不能按表。这两条决定了表放在哪、权限怎么收（主设计 D-4、不可变设计 D-2）。MySQL 上的语句本次**没有**在真库上跑过。

**上游落位表**

下面的名称是本设计的名义名称。上游合入 `main` 之后，任务 0.2 把实际名称填进 [upstream-alignment.md](upstream-alignment.md)，以那张表为准。

| 对接项 | 提供方 | 名义名称 |
| --- | --- | --- |
| 登录身份里的账号 id | 登录卡（已在 `main`） | `Authentication` 的主体是账号 id 字符串，`getName()` 取到它 |
| 四种角色在登录身份里的标识 | 权限卡 | `CHIEF_ACCOUNTANT`（总会计师）、`CFO`（财务总监）、`ACCOUNTANT`（会计）、`SYSTEM_ADMIN`（系统管理员） |
| 当前登录人能不能看审计列表（前端） | 权限卡 | `GET /api/auth/me` 的响应里带角色列表 |
| 凭证的创建、过账调用审计入口 | 凭证卡 | 在各自的业务事务里调用一次主设计 D-3 的 `record` |
| 关账调用审计入口 | 期间关账卡（它的设计已按下面的名义签名写好） | `record(operatorId, occurredAt, action, objectType, objectId)`，动作 `period_close`，对象类型 `accounting_period` |

## Goals / Non-Goals

**Goals**

- 给三个 Change 的 28 个场景各指定一个验证层和承担它的任务。
- 把审计写入入口写成调用方（凭证卡、期间关账卡）可以直接照着写的契约：签名、事务、动作名称、对象类型。
- 把「系统自身的数据库账号不能改、不能删审计记录」做成随系统启动生效，并且配置不对时拒绝启动。
- 说清 MySQL 与 H2 上各自能证明到哪一步。

**Non-Goals**

- 不实现凭证、期间关账、角色与权限矩阵，也不改它们的代码。
- 不做审计记录的检索、筛选、导出、明细页、保留期与归档。
- 不做防篡改校验（逐条摘要、链式签名）。
- 不防备权限高于系统运行账号的数据库账号（数据库管理员）；清空表、改表结构不在验收内。
- 不换掉 H2，不引入新的第三方依赖或日期库；环境变量只加 MySQL 测试和数据库账号用的那几个。

## Decisions

### D-1 三个 Change 串行：写入 → 列表 → 不可变

S2 留下的依赖是「列表与不可变并行，都依赖写入」。S3 给不可变加上对列表的依赖，三个 Change 成为一条链。28 个场景没有任何改动。

**为什么**：不可变的两个「经页面和接口尝试修改 / 删除」场景要求四种身份**在页面上**找不到修改、删除的办法。页面上唯一出现审计记录的地方是列表 Change 交付的列表页；两者并行时，不可变的页面用例要么没有页面可验（空过），要么两个 Change 都要改 `frontend/e2e`，`x-allowed-paths` 就重叠了。串行之后页面用例有确定的对象。

**备选**

| 方案 | 结论 |
| --- | --- |
| 保持并行，不可变的页面用例等列表合入后再补 | 否决：一条勾选的任务依赖另一个并行 Change 的进度，先完成的那个没法自己收尾 |
| 串行（采用） | 代价是不可变不能和列表同时开工；不可变的重点是数据库一层与 CI，排在最后也让「不可变存储」紧接着全部审计代码一起上线 |

### D-2 上游对齐方式

- 每个 Change 的第一条任务都是核对基线：本分支基于最新 `origin/main`，前置 Change 已在本分支上交付。不满足就停下回报，不自己补上游实现。
- 第二条任务把上游落位表填成实际名称，写进 [upstream-alignment.md](upstream-alignment.md)。
- **`x-allowed-paths` 的增补规则**：每个 Change 最多可以补 D-9 表里列出的几个上游对接文件，补一个就在 `upstream-alignment.md` 记一行；表外的上游文件不得改。
- 上游没有提供需要的能力时（例如登录身份里取不到角色、`/api/auth/me` 不带角色），停下回报。

### D-3 审计写入契约（调用方照这一节写）

```java
public interface AuditRecorder {
    void record(String operatorId, Instant occurredAt, AuditAction action, AuditObjectType objectType, String objectId);
    void record(String operatorId, Instant occurredAt, AuditAction action, AuditObjectType objectType, String objectId, String objectLabel);
}
```

**四条规则**（任务 2.2 的用例逐条断言）

1. **只在别人的事务里写。** 实现方法的传播方式是 `MANDATORY`：调用方没有开着事务时抛 `IllegalTransactionStateException`，什么都不写；有事务就加入它，插入后立刻 `flush`。调用方的事务回滚，这条记录一起消失；插入被数据库拒绝，异常在调用点抛出，调用方的事务随之回滚。
2. **操作者必须是登录的那个人。** `operatorId` 必须等于当前登录身份的账号 id，并且已登录；否则抛 `AuditOperatorMismatchException`，什么都不写。没有登录身份（未登录、后台线程）同样拒绝。
3. **一次调用只插入一行**，四项内容原样写入：时间不截断、不改写。动作与对象类型是两个封闭的枚举（见下表），调用方传不进任意字符串。
4. **只有这一个写法。** `AuditRecorder` 没有 update、delete 方法，写入一侧也不暴露通用的仓储接口。

- **为什么传播方式用 `MANDATORY` 而不是默认**：默认传播在没有事务时会悄悄开一个新事务并提交，审计就和业务动作分开了，而且不会有任何报错。`MANDATORY` 把「调用方忘了开事务」变成开发和测试里立刻出现的异常。期间关账卡的设计要求审计入口「加入调用方事务、不是 `REQUIRES_NEW`」，`MANDATORY` 满足这一条，并且更严。
- **为什么插入后立刻 `flush`**：不刷新，插入失败也会在提交时让整个事务回滚，结果一样；但那时异常出现在提交点，离调用处隔了整个业务方法。立刻刷新让「审计写不进去」在 `record` 的调用点抛出，原因明确，也便于用例直接断言。
- **为什么 `operatorId` 既是参数又必须等于登录身份**：期间关账卡的设计已经按带 `operatorId` 的签名写好，保持签名可以少一次跨卡返工；加上「必须相等」的检查之后，参数在这里只是重复确认，谁也没法把别人的账号 id 写进审计。请求体里的「操作者」字段到不了这里：调用方要么不读它，要么读了传进来，后者会被这条检查拒绝，业务动作失败，不会留下错的记录。
- **为什么用封闭枚举**：动作的名称在列表上要显示成人能读的文字，名称和文字只在一处定义；新动作由接入方在枚举里加一个值，调用方传不进拼错的字符串。

**动作与对象类型**（本 Change 定义，接入方按需增加值）

| 枚举值 | 存储值 | 列表上的文字 | 谁用 |
| --- | --- | --- | --- |
| `VOUCHER_CREATE` | `voucher_create` | 创建 | 凭证卡（创建凭证） |
| `VOUCHER_POST` | `voucher_post` | 过账 | 凭证卡（过账凭证） |
| `PERIOD_CLOSE` | `period_close` | 关账 | 期间关账卡 |
| `TEST_EVENT_CREATE` | `test_event_create` | 测试事件 | 只在测试源集的测试事件里用（D-5） |

对象类型：`VOUCHER`（`voucher`，凭证）、`ACCOUNTING_PERIOD`（`accounting_period`，会计期间）、`TEST_EVENT`（`test_event`，测试事件）。对象 id 是业务对象的主键；`objectLabel` 可空，是给人看的对象名称（例如凭证号），没有就显示对象类型加 id。

**给调用方的三条约定**：在业务事务内、业务写入之后、返回之前调用一次；`operatorId` 取登录身份的账号 id，`occurredAt` 取这次业务动作用的那个时间（和写业务列的是同一个 `Instant`）；动作没有成功就不调用（被拒绝的请求走不到这里）。

### D-4 表结构：审计表单独放在 `audit` 库里

一个 Liquibase changeset，两条语句：

```sql
--changeset ai4se:010-create-audit-record
CREATE SCHEMA IF NOT EXISTS audit;
CREATE TABLE audit.audit_record (
    id VARCHAR(32) NOT NULL PRIMARY KEY,
    operator_account_id VARCHAR(32) NOT NULL,
    occurred_at TIMESTAMP(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    action VARCHAR(64) NOT NULL,
    object_type VARCHAR(64) NOT NULL,
    object_id VARCHAR(64) NOT NULL,
    object_label VARCHAR(200) NULL
);
CREATE INDEX idx_audit_record_occurred ON audit.audit_record (occurred_at, id);
--rollback DROP TABLE audit.audit_record
```

- **为什么单独一个库，而不是和业务表放在一起**：MySQL 的权限是并集。系统运行账号对业务库有整库的增删改查，审计表如果也在这个库里，要让它的 `UPDATE`、`DELETE` 不生效，就只能把整库授权拆成逐表授权——现在三张表，之后每张卡加一张表都要补一行授权，漏了只会在 MySQL 环境上暴露。审计表放进自己的库 `audit` 之后，收权限是一句话：`REVOKE ALL PRIVILEGES ON audit.* … ; GRANT SELECT, INSERT ON audit.* …`（不可变设计 D-2）。`CREATE SCHEMA IF NOT EXISTS` 在 MySQL 与 H2 上都可用。
- **备选「审计表留在业务库里」为什么没选**：那样只能把运行账号的整库授权拆成逐表授权（业务表给增删改查，审计表只给查和插），现有三张表都要改，之后每张卡加一张表都要补一行授权，漏了只会在 MySQL 环境上暴露；或者写一段启动时逐表授权的代码，那段代码动的是所有业务表的权限，写错的影响面比一句话大得多。独立库的代价见 Risks 里的两条。
- **不加外键**：审计表在另一个库里，账号本期没有删除入口；加外键会把审计表和登录卡的表在 DDL 层绑在一起。
- **不加触发器**：规格要的是「数据库权限层面」的拒绝。触发器是另一类机制，在 H2 上要写成 Java 类，还得处理 `CREATE TRIGGER` 的分隔符；权限收好之后它没有新增的保护。权限更高的账号本来就不在范围内。
- **不加 CHECK 约束**：MySQL 5.7 对 CHECK 只做语法解析、不生效，写了也证明不了什么。
- **`operator_account_id` 存 `user_account.id`**，显示时关联出邮箱，和期间关账的 `closed_by` 是同一个口径。邮箱是显示属性；本期账号资料没有修改入口，以后有时再评估要不要在审计里固化一份（见 Risks）。
- **`occurred_at` 用 `TIMESTAMP(6)`**，与登录卡、期间关账卡的 `closed_at` 同一类型。H2 会把纳秒四舍五入到微秒，MySQL 的驱动按微秒处理；调用方给业务列和审计列的是同一个 `Instant`、两列类型精度相同，所以存进去相等。`DEFAULT` 显式写出，是为了不让 MySQL 在 `explicit_defaults_for_timestamp=OFF` 时给表里第一列 `TIMESTAMP` 自动加上 `ON UPDATE CURRENT_TIMESTAMP`；应用每次都显式写入这一列，不用默认值。
- **`id` 是 32 位小写十六进制**（去掉横线的 UUID），与 `user_account.id` 同一口径。
- **索引 `(occurred_at, id)`**：列表按发生时间倒序、游标翻页都走它（列表设计 D-2）。发生时间相同的两条记录靠 `id` 定出确定的先后，翻页才不会重复或遗漏。
- **存量数据**：新表，没有存量。

### D-5 测试事件只存在于测试源集

规格要求审计写入不依赖凭证功能即可验证。做法是在 `src/functional-test` 里放一个**只随功能测试编译**的夹具，生产制品里没有它：

- `POST /api/test/audit-events`，请求体 `{"name": "…", "operator": "<任意>", "outcome": "success | fail-before-audit | fail-after-audit"}`。
- 处理过程是一个事务：往 `audit_test_event` 表插入一行（表由夹具启动时用 JDBC 建好，不在 Liquibase 里）；`fail-before-audit` 直接抛异常；然后调用 `record`；`fail-after-audit` 在 `record` 之后抛异常。`operator` 字段夹具读了也不用，专门用来模拟「请求里写了别的操作者」。

**为什么是测试源集，不是生产里的开关**：规格规定审计记录只随业务动作产生、不提供直接写入审计的业务接口。一个只为了写审计而存在的接口放进生产制品，哪怕默认关着，也是这样一个接口；夹具放在测试源集里，生产制品在物理上没有它。代价是坐到部署好的环境里没法用接口触发审计，验收 5 的证据是自动化用例的运行记录，不是在部署环境上的操作。

**为什么「审计写不进去」不做成请求参数**：让审计写不进去的办法是改数据库（H2 加 `CHECK (1 = 0)` 约束，MySQL 撤销运行账号的 `INSERT`），要管理员权限，不应该由一个 HTTP 请求触发。用例在请求之前自己改，断言完自己还原。

### D-6 没有写入、修改、删除审计记录的接口

系统里和审计有关的 HTTP 接口只有一个：列表 Change 的 `GET /api/audit-records`。没有别的路径、别的方法。

- 用例对一组路径（`/api/audit-records`、`/api/audit-records/{id}`、`/api/audit-trail`、`/api/audit`）逐个发 `POST`、`PUT`、`PATCH`、`DELETE`，断言两点：响应不是 2xx；审计表的行数和已有内容不变。
- **为什么不断言具体的状态码**：未登录是 401；已登录时，路径存在而方法不支持会被现有的 `ControllerAdvice` 兜底成 500，路径不存在是 404。对「做不到」来说都成立，状态码归登录卡的异常处理管，本卡不改它（见 follow-up）。

### D-7 测试分层与 MySQL 测试环境

| 层 | 位置 | 验证什么 | 时间怎么控 |
| --- | --- | --- | --- |
| L1 单元 | `src/test`，不起 Spring | 枚举的存储值与文字、参数校验 | 直接传值 |
| L2 持久化 | `src/test`，Spring + H2 | 迁移后的表与列、写入契约的四条规则（手工放一个登录身份） | 直接写时间值 |
| L3 功能 | `src/functional-test`，RestAssured + 随机端口 | 测试事件的全部场景、没有写入入口 | 测试源集里的 `@Primary MutableClock` |
| MySQL | `mysqlTest` 任务，跑带 `mysql` 标签的用例 | 同事务在真库上成立；权限（不可变设计 D-3） | 同 L3 |

命名沿用登录卡的约定：`test_{预期行为}_when_{条件}`，一个测试一个行为。

**本 Change 交付的 MySQL 测试环境**（期间关账卡的设计按同样的名字引用，先合入的那份为准）

- Gradle 新任务 `mysqlTest`：复用 `src/functional-test` 源集，只运行带 `@Tag("mysql")` 的用例；现有的 `functionalTest` 排除 `mysql` 标签，`./gradlew clean build` 不依赖 MySQL。
- `application-mysql.yml` 取环境变量：`AI4SE_MYSQL_URL`（一个**用完可以删掉重建**的测试库）、`AI4SE_MYSQL_USER` / `AI4SE_MYSQL_PASSWORD`（系统运行账号）、`AI4SE_MYSQL_ADMIN_USER` / `AI4SE_MYSQL_ADMIN_PASSWORD`（跑 Liquibase 的特权账号）。**缺任何一个任务直接失败**，不静默跳过。后两个不设时退回 `AI4SE_MYSQL_USER`（兼容只给一个账号的用例），但审计的用例要求两个账号不同。
- 数据源用运行账号，Liquibase 用特权账号（`spring.liquibase.user/password`，Boot 2.3 支持）。这样应用在 MySQL 上就是以它真正运行的那个账号在跑。
- 用例**不删除审计记录**：每次断言都只看本用例写入的对象 id，行数看前后之差。审计表本来就只追加，用例自己也遵守；运行账号在 MySQL 上也删不了它。
- 同一份用例代码两处注册：抽象用例类在 H2 上随 `functionalTest` 跑，一个只多加了 `@Tag("mysql")` 的子类在 MySQL 上随 `mysqlTest` 跑。
- **为什么不把 H2 换成 Testcontainers**：本地没有容器环境，CI 也没有；Testcontainers 是新依赖，还会把每次测试都变成需要 Docker 的测试。服务容器加环境变量没有新依赖。
- **本机没有 MySQL 时**：推送后由 CI 的 `mysql-test` 任务运行（带 MySQL 服务容器），把运行记录作为证据；两处都拿不到结果时如实回报，不得写成已通过。

**本 Change 的 12 个场景**

| 场景 | 层 | 任务 |
| --- | --- | --- |
| 查看一条审计记录 | L3 | 3.1 |
| 请求里写了别的操作者 | L2、L3 | 2.2、3.3 |
| 未登录的操作不留下审计记录 | L3 | 3.3 |
| 先创建后过账（验收标准 1，由总账凭证卡联调并提供证据，本卡引用） | 凭证卡的 L3；本卡不跑 | follow-up（引用证据） |
| 动作没有成功 | L3、MySQL | 3.2、4.2 |
| 创建凭证（验收标准 1） | L1（契约里动作与对象类型的存储值）；真实凭证由凭证卡的 L3 验证 | 2.1；证据见 follow-up |
| 过账凭证（验收标准 1） | L1（同上）；真实凭证由凭证卡的 L3 验证 | 2.1；证据见 follow-up |
| 业务操作失败 | L3、MySQL | 3.2、4.2 |
| 审计写不进去 | L3（H2 加约束）、MySQL（撤销 `INSERT`） | 3.2、4.2 |
| 两者同时成立 | L3、MySQL | 3.1、4.2 |
| 用测试事件验证审计写入 | L3 | 3.1、3.2 |
| 提交一条自拟的审计记录 | L3 | 3.4 |

### D-8 时间在列表上的显示（列表 Change 的依据）

- 接口同时给两个值：`occurredAt` 是不带小数的 ISO-8601 时刻（UTC），`occurredAtText` 是服务端按河内时间（`Asia/Ho_Chi_Minh`）排好的 `dd/MM/yyyy HH:mm`，例如 `15/12/2026 09:05`。时区常量只在本卡的包里出现一处。
- **为什么在服务端排**：试算平衡卡已经定了「越南的单公司账套，日期按河内时间在服务器上判断」；会计期间卡为了避免浏览器时区挪动日期，不让前端经 `Date` 对象。审计的发生时间带时分，同样不该随浏览器的时区变；在服务端用 `DateTimeFormatter` 排好，不引入日期库，也不依赖浏览器的区域数据（jsdom 与真浏览器的 ICU 数据可能不同，结果会随环境变）。
- 前端把 `occurredAtText` 原样显示。关账页面显示 `closedAt` 时建议沿用同一口径（见 follow-up）。

### D-9 代码落位与路径隔离

新代码都在 `com.tw.auction.audit` 包下，不改进 `authentication` 包。三个 Change 串行，路径也互不重叠。

| Change | 自己的新路径 | 要改的既有文件 | 可补的上游对接文件（D-2） |
| --- | --- | --- | --- |
| `add-audit-trail` | `audit/record`、`audit/write`，`db/migration` 下新 changeset，`audit/AuditFunctionalTestBase` 与 `audit/testsupport`（测试事件夹具），对应测试目录，`application-mysql.yml` | `build.gradle`、CI 工作流 | 无 |
| `add-audit-trail-view` | `audit/view`，对应测试目录，`features/audit-trail`、`pages/audit-records`、`e2e/audit-records.spec.ts` | `AppRoutes.tsx`、首页外壳（加入口）、`SecurityConfig.java` | `/api/auth/me` 的响应类（带出角色），1 个 |
| `enforce-audit-immutability` | `audit/guard`，对应测试目录，`e2e/audit-immutability.spec.ts` | `application.yml`、`README.md` | 无 |

- `x-allowed-paths` 的条目是文件或目录，目录包含它下面的全部文件；每个 Change 自己的 `openspec/changes/<id>` 目录也在其中（S4 要勾 `tasks.md`）。
- 后两个 Change 如果需要给 `AuditFunctionalTestBase` 加夹具（例如带角色的账号），按「可补的上游对接文件」处理，最多 1 个。
- **与其他卡共用、合并时容易冲突的文件**：`SecurityConfig`、`AppRoutes.tsx`、首页外壳（权限卡、会计期间卡、试算平衡卡、期间关账卡都会改）；`build.gradle` 与 CI 工作流（期间关账卡的 MySQL 用例）。本卡的 Change 都排在它们之后或与之对齐任务 0.1 时合并。

## Risks / Trade-offs

- [权限卡还没合入，四种角色的标识和 `/api/auth/me` 是否带角色未定] → 名义名称 + 每个 Change 的前两条任务做基线核对和落位登记；上游缺能力时停下回报。
- [`MANDATORY` 让不在事务里的调用直接报错] → 这是想要的结果；错误只在开发和测试里出现，`IllegalTransactionStateException` 由现有兜底转成 500，不会留下半条记录。
- [`operatorId` 与登录身份必须相等，调用方传错会让业务动作失败] → 失败好过留下一条错的审计；契约只有一处（D-3），接入方的用例会立刻测出来。
- [审计表在单独的库里，备份、监控、建库权限都要把它算进去] → 库名固定为 `audit`，changeset 自动建库；在 README 的部署说明里写明。同一实例上放多套环境时各用各的运行账号，库名相同但不共享数据（见下一条）。
- [同一 MySQL 实例上有多套环境时共用一个 `audit` 库] → 库名是固定的，各环境的审计记录会混在一起，总会计师会看到别的环境的记录。**部署约定：一套环境一个 MySQL 实例**（或者每套环境各自建库时把这一点报给人，改成按环境命名审计库）；这一条写进 README 的部署说明，并在 S3 报告里单列。
- [运行账号和迁移账号都放在应用的配置里，应用进程持有较高权限的凭据] → 现状是运行账号就是 root，本设计是收紧而不是放宽；把迁移挪到应用进程之外（发布流水线里跑）作为 follow-up。
- [H2 的结果和 MySQL 不同：H2 上四舍五入、权限模型逐对象授权、非管理员不能带 `DB_CLOSE_DELAY`] → H2 上只声称 L2、L3 的行为；数据库一层只在 MySQL 上声称。两个探针的结论写在这里，S4 以真库为准。
- [MySQL 上的语句本次没有在真库上验证] → 任务 4.2 与不可变 1.1、1.2 把「先在 MySQL 上跑通这几条语句」放在最前面；CI 的 `mysql-test` 任务留下运行记录。
- [列表上的操作者显示的是账号**现在**的邮箱] → 本期账号资料没有修改入口；以后加修改入口时要同时决定审计里是否固化邮箱快照（follow-up）。

## Migration Plan

**上线顺序**（三个 Change 随同一个发布）

1. 部署前由数据库管理员创建两样东西：系统运行账号（对业务库有整库的增删改查）和迁移用的特权账号；把它们分别配到数据源和 Liquibase 的配置里（不可变设计 D-4）。
2. 部署制品，启动时执行迁移：建 `audit` 库和 `audit_record` 表，不改、不删任何已有的库、表和列。
3. 紧接着启动过程收回运行账号对 `audit` 库的修改、删除权限并自检（不可变设计 D-2）；自检不过，应用不启动。
4. 前端同时发布。前端先于后端发布时，审计列表页会得到 404，所以两边一起发。

**回滚**

- 重新部署上一个制品即可。`audit` 库和表留在库里，对旧制品没有影响；旧制品不认识审计表，也不会往里写。
- 回滚之后系统不再写审计记录，这段时间里的业务动作没有痕迹。库里已有的审计记录保持原样，重新上线后新记录接着追加。
- changeset 的 `--rollback` 只用于开发库手工回退。**库里已经有审计记录时禁止执行**：回退会丢掉全部审计记录。

## Open Questions

- 关账页面显示 `closedAt`、会计期间页面显示带时分的时间时，是否沿用 D-8 的「服务端按河内时间排好」口径。可安全延后：各卡现在各自显示，口径统一时只改显示，不影响审计的存储与契约。
