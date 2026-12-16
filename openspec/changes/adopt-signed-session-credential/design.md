# FR01、FR08 · 安全会话

## Context

[REQ-1 V1](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b) · specs 第 3 版 · G1 `1a34875`。沿用现有邮箱密码、LoginService、SessionService、SessionCookieFilter、SessionCookies 及 Clock。现有登录会话继续负责撤销和空闲时间。

## Goals / Non-Goals

签名 JWT 只走浏览器安全 Cookie。存活检查保持匿名 200，不承载业务状态。

## Decisions

1. 使用兼容现有 Java 版本的 JWT 实现，固定签名算法，密钥由部署端已有安全配置提供。每次登录生成唯一 jti，签发 sub、iss、aud、exp，服务端保留会话摘要及失效记录。过滤器先验签与严格校验声明，再用会话及当前账号状态校验主体。任何一项失败统一返回 401。
2. 普通登录为会话 Cookie，空闲 30 分钟或累计 12 小时失效。记住我为自登录起 30 天。两类均设 HttpOnly、Secure 和适用的 SameSite，退出时撤销会话并清除同路径 Cookie。明文登录先拒绝，受信代理终止 TLS 时按真实协议判断。

## Risks / Trade-offs

旧格式凭据升级后重新登录。避免在响应正文、URL、本地存储或日志中泄露敏感信息。保持匿名存活检查在无效 Cookie 下可用。
