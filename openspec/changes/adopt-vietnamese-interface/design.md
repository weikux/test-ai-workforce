# FR01–08 · 越南语界面

## Context

[REQ-1 V1](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b) · specs 第 3 版 · G1 `1a34875`。登录页、首页和本次新增页面使用同一套越南语文案与格式，遵守前端 FSD 依赖方向。

## Goals / Non-Goals

越南语覆盖标签、四角色、弹窗和服务器错误。期间状态仍为 Open 或 Closed。

## Decisions

1. 共享格式器严格解析日/月/年，纯日期不做时区换算。时刻以 Asia/Ho_Chi_Minh 显示到分钟。越南盾按 vi-VN 用点分千位，无小数，输入解析到精确整数，拒绝无效分组与小数。
2. 服务端保留稳定错误码和面向用户的越南语提示。页面按原文展示，登录失效回登录页。pages 组合 features，经 entities 和 shared 公共导出复用角色与格式器。

## Risks / Trade-offs

跨时区不能改变会计日期。业务名称等用户输入按原文保留。金额不得经过不精确浮点转换。
