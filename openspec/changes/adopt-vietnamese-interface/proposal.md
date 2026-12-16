# 提案：越南语界面

> 卡片 `04156bd2d7ad4b9580496c0f304426d0`「01 基础与身份认证｜FR01–08」｜ 执行 `ccd5847e01ee4511be584830cda4b6f7` ｜ 日期 2026-12-16
> 需求基线：需求工作台 REQ-1 V1（规格 `1797429775525-z159odv39b`，已批准）｜ 事项 `1017898a-d5e0-4395-9f27-f693812ea30b`（[需求工作台](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b)）｜ 对应卡片正文「越南语界面」，以及 FR02、FR03、FR06 中「显示原因」的部分｜ 仓库 `test-ai-workforce` ｜ 分支 `feat/foundation-authentication`（基于 `release/v0.1.0` 的 `4b5c370`）
> Change：`adopt-vietnamese-interface` ｜ 分类 FEATURE ｜ 交付方式 NORMAL ｜ 本卡 9 个 Change 中的第 8 个，依赖 `adopt-signed-session-credential`、`add-account-management`、`add-company-profile`、`add-fiscal-year-and-periods`、`add-voucher-foundation`、`add-period-close`。业务摘要和 G1 评审记录见 [g1-review.md](../add-role-based-access/g1-review.md)。

## Why

系统在越南使用，卡片要求界面是越南语。基线交付的登录页和首页是中文；本卡新增的页面和服务器提示如果没有统一规定，各个 Change 会各写各的。本 Change 规定：所有页面文字和服务器返回的原因都是越南语；日期按日/月/年，时刻按河内时间；金额按越南习惯；会计期间的状态显示为 Open 或 Closed。它同时把已交付的中文页面换成越南语。

## What Changes

**新增**

- 所有页面的文字（标题、字段名、按钮、提示、确认对话）都是越南语；四种角色各有越南语的角色名称，页面上显示的当前登录人角色也是越南语。
- 服务器拒绝操作或校验失败时返回的原因是越南语，页面原样展示，包括需要登录、没有权限、邮箱或密码错误、期间已关闭、数据无效等。
- 日期显示和输入按「日/月/年」；带时间的时刻按「日/月/年 时:分」，时间是越南时间（河内）。
- 金额按越南习惯显示和输入：用点作千分位、逗号作小数；本期的金额都是不带小数的整数。
- 会计期间的状态显示为「Open」或「Closed」。

**修改**（改变已交付的行为；**BREAKING** 只影响依赖中文界面文字的地方）

- 登录页和登录后的首页从中文换成越南语。页面的操作方式不变。

**移除**：无。

**Non-Goals**

- 多语言切换、保留中文界面：本期只有越南语一种界面语言。
- 打印凭证等纸质单据的版式。
- 货币换算、其他国家的日历和格式。

## Capabilities

- `vietnamese-user-interface`: 越南语界面。所有页面文字是越南语；服务器返回的原因和提示是越南语并由页面原样展示；日期按日/月/年显示和输入；带时间的时刻按河内时间显示；金额用点作千分位、逗号作小数；会计期间的状态显示为 Open 或 Closed。

## Impact

**需求基线对照（REQ-1 V1）**

- 卡片正文「越南语界面」由本 Change 承接。它也是 FR02、FR03、FR06 各条「被拒绝并说明原因」在页面上呈现的前提。

**已有能力与差距（基线 `release/v0.1.0` 的 `4b5c370`）**

- 已有：中文的登录页和登录后的首页。
- 差距：越南语界面、日期和时刻格式、金额格式，由本 Change 补齐。

**对其他 Change 的影响**

- 依赖本卡的全部业务 Change：它们各自的服务器提示在本 Change 里统一成越南语。
- 审计记录列表的发生时间按日/月/年显示，与 #7 的 `audit-trail-view` 规定一致。

**验收对应**

- 卡片正文「越南语界面」；FR02、FR03、FR06 中「显示原因」的部分。
