# TECH · 合并测试和制品晋级

## Context

[REQ-1 V1](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b) · specs 第 3 版 · G1 `1a34875`。基线工作流按触发重新打包，仅记录目标。G1 第 5 项要求同一制品依次完成 dev、sit、uat。

## Goals / Non-Goals

面向 release/* 的 PR 每次新增或更新提交均测试。每个合并后的 SHA 只产出一个可晋级制品。生产无入口。

## Decisions

1. PR 检出确定提交，记录 PR head、实际测试 SHA、run ID 和结论。运行后端单元与功能测试、真实 MySQL 专项、前端测试与构建和浏览器测试。核对报告与预期用例，失败、缺失、跳过、中断都不通过。合入发布分支后按提交串行构建，固定首次成功的 artifact ID、来源 run ID、发布 SHA 与压缩包 SHA-256。重跑只复用，原件不可用时阻断。
2. 每次人工晋级选择已打包的运行和目标环境，按 dev、sit、uat 检查前序成功凭据。下载同一 ID，校验来源和摘要，使用环境已授权的部署方式并核验部署后版本。记录环境、制品 ID、摘要、提交、运行号、时间、结果与链接，核对平台收到的运行及结论。

## Risks / Trade-offs

既有环境若无实际部署入口或缺权限，保留未通过结论。不能以打印目标、校验文件、重新构建或模拟记录替代晋级。
