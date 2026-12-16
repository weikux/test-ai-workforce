# design：add-audit-trail-view

> 只写本 Change 特有的取舍。上游落位、写入契约、表结构、测试环境、时间的显示口径（D-8）见[主设计](../add-audit-trail/design.md)（`add-audit-trail`），下面按「主设计 D-x」引用。需求见同目录 `proposal.md`、`specs/audit-trail-view/spec.md`，这里不复述。

## Context

- **读的是只追加的表**：记录只会增加，不会改。列表每一次打开看到的都是当时的全量（主设计 D-4）。
- **索引已经就位**：`(occurred_at, id)` 是为「发生时间倒序加游标」建的（主设计 D-4）。
- **登录身份里现在没有角色**：`main` 上的登录身份只有账号 id；「总会计师」的标识由权限卡给，名义名称 `CHIEF_ACCOUNTANT`（主设计落位表）。
- **没有 403 的 JSON 处理**：`SecurityConfig` 只有「已登录」判断，权限不够时 Spring 默认返回空体的 403。`ErrorCode` 里已有 `access_denied`、`invalid_parameter`，不用新增。
- **前端只有一个页面外壳**：`HomePage` 是登录后的唯一页面，没有菜单；路由表在 `AppRoutes.tsx`，守卫在 `RequireAuth`。`http.ts` 只处理 401。`CurrentUser` 只有 `id`、`email`、`displayName`，前端现在不知道自己是不是总会计师。
- **测试基类**：写入 Change 交付的 `AuditFunctionalTestBase`（主设计 D-9），本 Change 只往里补夹具，不另写一份。

## Goals / Non-Goals

**Goals**

- 给 8 个场景各指定一个验证层和任务。
- 定下接口形状、分页方式、错误码，前后端可以并行开发。
- 「只有总会计师能看」在服务器一端执行，页面上不放入口只是附带。

**Non-Goals**

- 不做检索、筛选、导出、明细页、总数统计。
- 不做修改、删除的任何入口；接口层面做不到由 `enforce-audit-immutability` 证明。
- 不改登录卡的会话实现，不做权限卡的角色与权限矩阵。

## Decisions

### D-1 接口：只有一个读接口

| 接口 | 登录 | 请求 | 成功 | 失败 |
| --- | --- | --- | --- | --- |
| `GET /api/audit-records?limit={每页条数}&after={上一页最后一条的 id}` | 是 | 无请求体 | 200，一页记录加下一页的游标 | 见 D-3 |

一页的响应：

```json
{
  "items": [
    {
      "id": "…",
      "operator": { "accountId": "…", "email": "acc@x.com", "displayName": "…" },
      "occurredAt": "2026-12-15T02:05:00Z",
      "occurredAtText": "15/12/2026 09:05",
      "action": "voucher_create",
      "actionText": "创建",
      "objectType": "voucher",
      "objectId": "…",
      "objectText": "凭证 3f2a…"
    }
  ],
  "nextAfter": "本页最后一条的 id；已经是最后一页时为 null"
}
```

- `limit` 默认 50，范围 1 到 200。`after` 可空，表示第一页。
- `occurredAtText` 由服务端按河内时间排好，前端原样显示（主设计 D-8）。
- `objectText`：有 `object_label` 就显示它，没有就显示对象类型的文字加对象 id。操作者的邮箱与姓名由 `operator_account_id` 关联 `user_account` 得到；账号查不到时 `email`、`displayName` 为 `null`，前端退回显示账号 id。
- **为什么响应里没有总数和总页数**：规格只要求依次翻到最后一页。审计表只增不减，算总数是一次全表的计数，对浏览没有用处；游标为 `null` 就是最后一页。

### D-2 分页：按游标，不按页码

- 排序固定为 `occurred_at DESC, id DESC`。第一页取最新的 `limit` 条；之后每次带上一页最后一条的 `id`，服务端按主键查出它的 `(occurred_at, id)`，再取排在这之前的 `limit` 条。
- **为什么用游标**：规格要「翻遍各页，每条恰好出现一次」。按页码偏移翻页时，如果会计在总会计师翻页的中途又记了一笔账，新记录插在最前面，后面每一页都往后挪一行：上一页的最后一条会在下一页再出现一次，最后一条被挤出末页漏掉。按游标翻页以「上一页最后一条」为基准，前面新插多少条都不影响后面各页。
- **为什么游标是 id，不是把时间编进去**：记录不会被删除，按主键查一定查得到；时间带小数秒，编进游标再解出来，在 H2（四舍五入到微秒）和 MySQL 上容易差一微秒。id 不存在时返回 400，不猜。
- **为什么要 `id` 做第二排序键**：同一时刻可以有多条记录（同一秒里连续过账、时钟不动）。只按时间排序时这些记录的先后由数据库决定，两次查询可能不一样，翻页就会重复或遗漏（S3 探针 E）。
- **为什么不用偏移分页加「总页数」**：见上。代价是不能直接跳到第 N 页，规格没有要求。

### D-3 错误码与状态码

规格不写状态码，这里定下来。响应形状沿用 `ErrorResult{error_code, message}`。

| 情形 | HTTP | `error_code` | `message` |
| --- | --- | --- | --- |
| 未登录或登录已失效 | 401 | `unauthenticated` | 请先登录（登录卡已有） |
| 已登录但不是总会计师 | 403 | `access_denied` | 没有查看审计记录的权限 |
| `limit` 不是整数或超出 1 到 200；`after` 不是已存在的记录 | 400 | `invalid_parameter` | 每页条数必须是 1 到 200 的整数；审计记录游标无效 |

- **403**：加一个 `AccessDeniedHandler`，输出上表的 JSON。期间关账卡的设计也打算加一个等价的处理器，先合入的那个为准，后合入的复用，不重复加。
- **401**：规则对未登录返回 false，Spring Security 把它转给登录卡的 `UnauthenticatedEntryPoint`，仍是 401。
- **为什么参数问题不悄悄改正**：`limit=abc` 或 `after` 乱填时返回 400，调用方知道是自己错了；悄悄换成默认值会把用例写错的地方掩盖过去。`limit` 省略时才用默认值。

### D-4 权限：只有总会计师

- 过滤链加一条规则，排在 `anyRequest().authenticated()` 之前：`antMatchers(GET, "/api/audit-records").access("@auditTrailAccess.canView(authentication)")`。
- `AuditTrailAccess` 是唯一知道「谁能看审计记录」的类。角色标识与权限卡给登录身份加的 authorities 之间的映射，只写在这一个类里（任务 0.2 对齐）。
- **为什么放在过滤链而不是 `@PreAuthorize`**：现有 `SecurityConfig` 把规则集中在一处，权限卡和期间关账卡也要改同一处，集中之后只需要对齐一次；在进入控制器之前就拒绝，查询服务不需要知道角色。
- 页面上的入口只在当前登录人是总会计师时渲染。入口的显隐只是体验，权限由服务端执行：知道地址的人直接打开，页面调接口得到 403，显示「没有查看审计记录的权限」。
- 前端判断「是不是总会计师」依赖 `/api/auth/me` 带出角色（主设计落位表，可补的上游对接文件 1 个）。上游没有带出时停下回报，不在前端猜。

### D-5 读取一侧不打开写的大门

- 查询用的仓储接口只声明两个方法：取一页、按 id 取游标记录。查询方法所在的事务标成只读。
- **为什么标只读**：实体以只读事务加载，Hibernate 不做脏检查，读列表永远不会产生 `UPDATE`。这是应用层的一层保险；数据库一层的拒绝由不可变 Change 交付。

### D-6 前端

- 按 FSD 放在 `features/audit-trail/`（`api`、`model`、`ui`），页面在 `pages/audit-records`，路由 `/audit-records`，排在 `RequireAuth` 之后。
- 页面是一张四列的表：操作者（显示姓名，鼠标悬停或姓名旁边显示邮箱）、发生时间（`occurredAtText` 原样）、动作（`actionText`）、对象（`objectText`）。底部两个按钮：「下一页」在 `nextAfter` 不为 `null` 时可用，「上一页」回到上一页。
- 没有搜索框、筛选器、导出按钮；每一行没有「修改」「删除」，行内也没有可点击进入详情的链接。
- 响应处理：401 由 `http.ts` 的现有逻辑处理；403 显示上表的文案；400 显示后端文案。这些提示写在本 feature 里，不改 `shared/api/http.ts`。
- 「上一页」的实现：本页记住来时用的游标。规格只要求从第一页依次翻到最后一页；「上一页」是浏览的便利，不做跳页。

### D-7 测试分层与场景落点

分层表见主设计 D-7。本 Change 没有必须在 MySQL 上证明的行为（读取与排序在 H2 上即可验证），不往 `mysqlTest` 里加用例。

| 场景 | 层 | 任务 |
| --- | --- | --- |
| 总会计师打开列表 | L3 | 2.2 |
| 有新记录之后再看 | L3 | 2.2 |
| 其他角色尝试查看 | L1（权限判定）、L3（直接调用）、L4（外壳无入口）、L5（页面） | 1.3、2.1、3.2、4.1 |
| 未登录尝试查看 | L3 | 2.1 |
| 在列表里寻找修改和删除 | L4、L5 | 3.3、4.1 |
| 在列表里寻找检索和导出 | L4 | 3.1 |
| 从第一页翻到最后一页 | L2（120 条、每页 50）、L3、L5 | 1.1、2.2、4.1 |
| 查看发生时间一列 | L1（格式）、L3（河内时间换算）、L4 | 1.2、2.2、3.1 |

### D-8 代码落位

见主设计 D-9 的表。本 Change 的新路径是 `audit/view`、`features/audit-trail`、`pages/audit-records`、`e2e/audit-records.spec.ts`；要改的既有文件是 `AppRoutes.tsx`、`HomePage`（加入口）、`SecurityConfig.java`。

## Risks / Trade-offs

- [权限卡的标识未定，前端也不知道当前登录人的角色] → 名义名称 + 任务 0.1、0.2 的基线核对和落位登记；`/api/auth/me` 不带角色时停下回报。
- [不能跳到第 N 页] → 规格只要求依次翻页；以后需要时可以再加按页码的入口，游标方式不变。
- [`SecurityConfig`、`AppRoutes.tsx`、`HomePage` 多张卡都要改] → 本 Change 的任务 0.1 先合入最新 `main` 再动这三个文件；冲突在本 Change 内解决，不留给后面的 Change。
- [总会计师翻到一半时新记录进来] → 新记录排在最前面，翻页中的后续各页不受影响（D-2）；重新打开列表就能看到（场景「有新记录之后再看」）。
- [`after` 指向的记录以后被删掉] → 审计记录不会删除（不可变 Change 在数据库一层保证）；真出现时返回 400，列表回到第一页。

## Migration Plan

- 本 Change 没有数据库变更、没有配置变更。
- 前后端随同一个发布上线。前端先于后端发布时，审计列表页会得到 404；后端先于前端发布时，没有入口，但接口已经可用，没有危害。
- 回滚：重新部署上一个制品即可，没有数据需要处理。
