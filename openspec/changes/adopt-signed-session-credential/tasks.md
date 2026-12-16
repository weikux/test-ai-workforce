# FR01、FR08 · 安全会话 · 实施清单

[REQ-1 V1](https://sit.aiworkforce.run/workspaces/44/manage?tab=issues&issue_view=all&issue_id=1017898a-d5e0-4395-9f27-f693812ea30b) · [设计](design.md) · [signed-session-credential](specs/signed-session-credential/spec.md)

## 1. 实现

- [ ] 1.1 接通签发、校验、退出及到期清理，缺失签名配置时明确中止启动。
- [ ] 1.2 保留登录、记住我、失效重定向和匿名存活路由，登录成功只返回账号信息。

## 2. 验证

- [ ] 2.1 用可控时钟覆盖空闲、绝对期限、记住我、注销、多设备、声明无效和账号撤销。
- [ ] 2.2 功能测试核对 HTTP 拒绝、受信代理 HTTPS、浏览器关闭重开、Cookie 属性和匿名健康响应无副作用。
