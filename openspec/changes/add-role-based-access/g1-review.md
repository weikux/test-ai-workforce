# G1 评审：01 基础与身份认证｜FR01–08

**这次要做成的事**：在已交付的登录和存活检查之上补齐 FR01–08——JWT 登录与安全会话、密码重置和账号管理、四种角色与权限表、公司资料、财年与月度会计期间、关账、凭证基础与已关闭期间的守护、审计记录落地，外加越南语界面和交付流水线。第一轮的 5 个问题已答复，规格按答复修订并重新通过 `scripts/verify-openspec.sh`；负责人已于 2026-12-16 确认 G1 通过（结论见文末）。没有写任何实现代码，代码、CI 和制品晋级要在本卡后续阶段实际验证。

> 需求基线：REQ-1 V1（规格 `1797429775525-z159odv39b`，已批准）· [事项 1017898a](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b) · 卡片 `04156bd2d7ad4b9580496c0f304426d0` · 仓库 `test-ai-workforce` · 分支 `feat/foundation-authentication`（基于 `release/v0.1.0` 的 `4b5c370`）
> 9 个新 Change（8 个 FEATURE、1 个 TECH，全部按常规交付）＋ 复用 4 份已有规格 · 第一轮 5 个问题：3 个按现行规格，2 个改变了验收 · G1 已于 2026-12-16 通过 · 校验日志见随卡上传的 `verify-openspec.log`

## 范围：FR01–08 的已有能力与差距

| 需求 | 基线已有 | 这次补齐 | 规格 |
|---|---|---|---|
| FR01 登录与会话 | 邮箱密码登录、服务端会话、「保持登录」（即「记住我」）30 天 | 登录凭证换成经签名的 JWT，会话凭据固定带 HttpOnly、Secure；非加密连接拒绝登录；账号管理，停用后已有的登录立即结束；重置密码后旧密码、旧会话立即失效 | [signed-session-credential](../adopt-signed-session-credential/specs/signed-session-credential/spec.md) · [account-management](../add-account-management/specs/account-management/spec.md) · [login-session](../add-account-management/specs/login-session/spec.md) · [password-reset](../add-account-management/specs/password-reset/spec.md) |
| FR02 角色与权限 | 只有「是否系统管理员」开关 | 四种角色、一张权限表，每次访问由服务器校验 | [role-based-access](../add-role-based-access/specs/role-based-access/spec.md) |
| FR03 公司资料 | 无 | 名称、越南税号、地址、标志、财年起始日；无效数据不能保存 | [company-profile](../add-company-profile/specs/company-profile/spec.md) |
| FR04 财年、期间与关账 | 无 | 总会计师建财年，一次产生 12 个月度期间（Open/Closed）；总会计师或财务总监确认关账 | [fiscal-year](../add-fiscal-year-and-periods/specs/fiscal-year/spec.md) · [accounting-period](../add-fiscal-year-and-periods/specs/accounting-period/spec.md) · [period-close](../add-period-close/specs/period-close/spec.md) |
| FR05 关账前提 | 无 | 有草稿或不平凭证时拒绝关账；取消不变更；成功才保存关闭人、关闭时间、期间摘要值 | [period-close-preconditions](../add-period-close/specs/period-close-preconditions/spec.md) |
| FR06 已关账期间 | 无 | 期间关闭后凭证的新建、编辑、过账都被拒绝并说明原因，原数据不变 | [closed-period-guard](../add-voucher-foundation/specs/closed-period-guard/spec.md) |
| FR05–07 的凭证 | 无 | 最小凭证：草稿 → 过账（借贷相等），创建和过账留痕；完整功能留给总账凭证卡 | [journal-voucher](../add-voucher-foundation/specs/journal-voucher/spec.md) |
| FR07 审计记录 | #7 的三份审计规格，未实现 | 按原规格实现，不重写；凭证创建、过账和关账接入 | 复用 [audit-trail](../add-audit-trail/specs/audit-trail/spec.md) · [audit-trail-view](../add-audit-trail-view/specs/audit-trail-view/spec.md) · [audit-trail-immutability](../enforce-audit-immutability/specs/audit-trail-immutability/spec.md) |
| FR08 存活检查 | 已实现 | 无差距；换凭证后回归 | 复用 [service-liveness](../add-login-session/specs/service-liveness/spec.md) |
| 正文·越南语界面 | 登录页、首页是中文 | 全部越南语；日/月/年、河内时间、金额按越南习惯 | [vietnamese-user-interface](../adopt-vietnamese-interface/specs/vietnamese-user-interface/spec.md) |
| 正文·交付配套 | 手动触发的打包与晋级 | 合并请求自动测试；合入后打包一次；同一制品按编号和摘要依次晋级 dev、sit、uat；三个环境都晋级成功才算本卡通过 | [delivery-pipeline](../add-delivery-pipeline/specs/delivery-pipeline/spec.md) |

## 非范围

- 报表、基础数据（科目表）、单据审批、系统配置：FR02 的角色描述提到，但没有对应的 FR 和功能（第一轮问题 2：只登记本卡的操作）。
- 完整的总账凭证功能（完整录入体验、删除草稿、冲销、审批、过账时复核科目）：由总账凭证卡 `5152939a7e534eeaa64c8421f3bb43f5` 及其子卡扩展（第一轮问题 1：最小可用）。
- 重开已关闭期间；修改财年和会计期间的起止日期。
- 应付单据等以后接入的单据：只规定它们共用同一套期间守护和审计，本卡不实现。
- 审计规格不重写（按 #7 已确认的三份规格实现）；流水线不向生产部署。
- 与其他卡重叠的部分：JWT 卡 `dce48ef6f0d142dbb11a3287f97c6696`、财年卡 `a5e9d29740cf4b06ab615b5d52133d73`、期间关账卡 `6f9a6faefd304ef4aa3aa7473201ea5f` 各自通过了 G1，都没有合入。本卡把 FR01–08 用得到的部分整理到本卡名下；这三张卡之后怎么处置不在本卡决定。

## 关键业务口径

| 事项 | 口径 | 来源 |
|---|---|---|
| 谁能关账 | 只有总会计师、财务总监，可以单独关、不需要对方复核，两种角色的校验相同；已关闭的期间不能再关、不能重开，不要求按月份顺序关 | FR04、业务规则；沿用期间关账卡 G1 |
| 关账怎样确认 | 点「关账」先检查一次，能关才请人确认，取消不提交；确认提交时服务器再查一次并以此为准。成功才同时写入 Closed、关闭人、关闭时间、期间摘要值和一条审计记录；不成功什么都不留 | 业务规则 |
| 谁能改公司资料、建财年 | 公司资料：系统管理员、总会计师能改，四种角色能看。财年：只有总会计师能建，由人逐个建、不自动生成 | FR03、FR02；业务背景、沿用财年卡 G1 |
| 财务总监 | 除关账外只读：公司资料、凭证只能看 | 业务规则「财务总监默认只读，FR04 明确允许关账」；凭证只能看是默认取值 |
| 凭证 | 只有草稿、已过账两种；草稿可以不平，过账要求借贷相等；金额是不带小数的越南盾正整数；不提供删除，不校验科目表 | 沿用期间关账卡 G1；删除、科目表是默认取值 |
| 页面入口 | 关账、修改公司资料：四种角色都看得到入口，没权限的点击后被拒绝；建财年、账号管理、凭证的新建/编辑/过账：没权限的看不到入口，直接调用也被拒绝 | 默认取值（关账入口沿用期间关账卡 G1） |
| 密码重置 | 系统管理员发起；旧密码和该账号的全部登录立即失效；使用者凭一次性设置凭证（24 小时内有效）自己设置新密码，凭证由系统管理员转交；不发邮件 | FR01；转交方式和时限是默认取值（第一轮问题 3 选 A） |
| 账号 | 停用后不能重新登录，已有的全部登录立即结束（含记住我和多处登录），重新启用后要重新登录；判断以账号当前的停用状态为准。引入角色时，原来的系统管理员仍是系统管理员，其余得到会计，密码和启用状态不变 | 第一轮问题 4 选 B，改已交付的行为；角色迁移是默认取值 |
| 交付通过条件 | 同一个制品在 dev、sit、uat 都晋级成功才算本卡通过；没触发、失败或制品不一致都是不通过。晋级仍由人依次触发 | 第一轮问题 5 选 C；卡片正文「交付配套」 |
| 界面 | 全部越南语，不保留中文；日/月/年；河内时间；金额用点作千分位；期间状态显示 Open 或 Closed | 卡片正文、业务背景 |

注：`docs/业务背景.md` 仍写「财务总监只看报表和经营数据，不改账」，与 FR04 不一致。规格按需求基线写；这份文档要不要同步更新，留给设计阶段处理。

## 第一轮 5 个问题的答复和处理（2026-12-16）

| 问题 | 你的选择 | 处理 | 理由与说明 |
|---|---|---|---|
| 1 凭证基础做到什么程度 | A 最小可用 | 规格不变 | 规格原本就这样写，不是这次缩小范围 |
| 2 FR02 其余权限怎么处理 | A 只登记本卡的操作 | 规格不变 | 同上 |
| 3 密码设置凭证怎么交到使用者手里 | A 系统管理员转交 | 规格不变，不发邮件 | 不需要邮件服务 |
| 4 停用账号后已有的登录 | **B 立即结束该账号的全部登录** | **验收改变**：已交付的「停用后已有登录保留到自然失效」被移除。停用后该账号的所有登录下一次操作就被要求重新登录，其他账号不受影响。登录卡按旧规定写的两条验收用例作废，「已停用的账号不能登录」不变 | 选项给出的理由：与密码重置一致、更安全 |
| 5 交付流水线怎样验收 | **C dev、sit、uat 都晋级成功才算通过** | **验收改变**：三个环境都有同一个制品的成功晋级记录才通过，否则不通过并写明停在哪个环境。验收时要有人依次触发三次晋级，没人触发时本卡不能通过 | 选项给出的理由：证据最完整 |

这 5 个答复里没有缩小范围的决定，也没有免测的决定。问题 4、5 改变的是验收口径，目前只是写进了规格，还没有任何实现或测试。

## G1 结论：通过（2026-12-16）

负责人在本卡第二轮确认（执行 `ccd5847e01ee4511be584830cda4b6f7`）中答复：「核对 REQ-1 V1、提交 1778824 和修订后的两项标准，确认 G1 规格通过。后续须在本卡实际验证代码、CI 和同一制品晋级。」

- 「修订后的两项标准」指问题 4 和问题 5：停用后立即结束该账号的全部登录；同一个制品在 dev、sit、uat 都晋级成功才算本卡通过。
- 通过的是提交 `1778824` 的规格和提案。此后的提交只在本文件追加这条结论，没有改动它们。
- 负责人附带的要求还没有做：规格阶段没有写实现代码，没有构建或测试；代码、CI 和同一制品晋级的验证在本卡后续阶段进行。
- `openspec` 命令行没有安装，它的严格校验没有运行；校验结论只来自 `scripts/verify-openspec.sh`。
