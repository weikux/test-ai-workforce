# test-ai-workforce

前后端分离的练习 / 试验仓库。

- `backend/`：基于 `fake-h2-demo` 的 Java / Spring Boot 工程
- `frontend/`：Vite + React 19 + TypeScript + Tailwind 4 精简脚手架（FSD 目录约定）

## 前端

```bash
cd frontend
pnpm install
pnpm dev
```

开发服务器默认 `http://localhost:5173`，`/api` 与 `/ws` 代理到 `http://127.0.0.1:8080`。

```bash
pnpm build
```

## 后端

```bash
cd backend
./gradlew bootRun
```

具体端口与配置以 `backend/` 内 Gradle / Spring 配置为准。
