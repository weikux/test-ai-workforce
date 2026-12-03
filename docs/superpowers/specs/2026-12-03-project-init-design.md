# test-ai-workforce 项目初始化设计

日期：2026-12-03  
状态：待用户确认后进入实现计划

## 目标

将本地目录 `testaiworkforce` 初始化为可推送到 GitHub 的 monorepo：

- 远端：`https://github.com/weikux/test-ai-workforce`
- 前端：按 `aiworkforce/frontend` 的技术栈与 FSD 约定搭建**精简脚手架**（不含业务与 viewer）
- 后端：沿用现有 `backend/` 中的 `fake-h2-demo` Java/Spring Boot 架子
- `AGENTS.md` 可参考 `aiworkforce`，其余根目录/后端不镜像参考仓

## 非目标

- 不复制参考仓 Python backend、`deploy/`、viewer packages/apps、业务 features
- 不改造 / 重命名 `fake-h2-demo` 工程本身
- 不实现真实登录或业务 API 对接
- 不把前端做成 pnpm workspace monorepo

## 仓库布局

```
testaiworkforce/
├── .gitignore
├── AGENTS.md
├── README.md
├── docs/superpowers/specs/   # 本设计文档所在路径
├── backend/                  # 现有 fake-h2-demo（移除嵌套 .git）
└── frontend/                 # 新建精简 Vite/React/FSD 脚手架
```

### Git

- 根目录已 / 将 `git init -b master`
- 删除 `backend/.git`，backend 作为普通子目录纳入版本控制
- `remote`：`https://github.com/weikux/test-ai-workforce.git`
- 推送策略：首次初始化提交后对 `master` **force push**
  - 依据：远端仅有 `Initial commit` + 占位 `README.md`（`# test-ai-workforce`），可安全覆盖
- 本次初始化直接推主分支；后续功能开发再遵循 `AGENTS.md` 的 worktree + PR 流程

## 前端脚手架

### 技术栈

| 项 | 选择 |
|---|---|
| 包管理 | pnpm |
| 构建 | Vite 6 |
| UI | React 19 + TypeScript |
| 样式 | Tailwind CSS 4（`@tailwindcss/vite`） |
| 路由 | React Router 7 |
| 别名 | `@` → `src/` |

### 目录

```
frontend/
├── package.json
├── index.html
├── vite.config.ts          # React + Tailwind；/api、/ws 代理到 8080
├── tsconfig.json
├── components.json         # 预留；不强制安装全量 shadcn 组件
├── public/
└── src/
    ├── main.tsx
    ├── vite-env.d.ts
    ├── app/                # App 壳、路由、globals.css
    ├── pages/home/         # 示例首页（可跑通）
    ├── features/           # .gitkeep
    ├── entities/           # .gitkeep
    └── shared/
        ├── api/            # 最小 http 客户端占位
        ├── lib/            # cn() 等工具
        └── ui/             # 极少基础占位
```

### 架构约定

- 遵循 Feature-Sliced Design：`app` → `pages` → `features` → `entities` → `shared`
- 依赖单向向下；同层禁止直接 import
- 切片通过 index 暴露公开 API
- 前端放置 `frontend/AGENTS.md`：精简 FSD 分层与依赖方向说明（对齐参考仓前端规范，去掉业务特有条款）

### 验收

- `pnpm install && pnpm dev` 可打开本地页面
- `pnpm build` 可通过

## 根配置

### `.gitignore`

覆盖：

- Node：`node_modules/`、`dist/`、`*.tsbuildinfo`、`.pnpm-store`
- Java/Gradle：`backend/.gradle/`、`backend/build/`、`*.class` 等
- IDE/OS：`.idea/`、`.vscode/`、`.DS_Store`
- 环境与本地：`.env`、`.env.local`、`.worktree/`
- 不忽略 `docs/`（本仓需要保留设计文档）

### `AGENTS.md`

从参考仓摘取并适配本仓（Java/Spring + React）：

- 异常处理、配置管理、日志、测试命名、代码质量
- 前端 IconButton 操作按钮约定
- 并行开发：worktree 在 `.worktree/`、推功能分支、建 PR、删 worktree；默认分支按本仓 `master` 表述
- 指令只维护在各级 `AGENTS.md`

### `README.md`

项目简介 + 前后端本地启动说明（backend Gradle、frontend pnpm）。

## Backend

- 保留现有 `fake-h2-demo` 源码与 Gradle 配置不变
- 仅移除嵌套 `backend/.git`
- `backend/.idea/`、`backend/build/` 由根 `.gitignore` 忽略，不提交

## 实现顺序（概要）

1. 根 `.gitignore` / `AGENTS.md` / `README.md`
2. 移除 `backend/.git`
3. 搭建 `frontend/` 精简脚手架并安装依赖
4. 验证 `pnpm build`（及必要时 backend 仍可识别为现有工程）
5. 首次 commit，force push 到 `origin/master`

## 风险与约束

- force push 仅用于本次覆盖占位 README；之后功能开发禁止直接推 `master`
- 现有 backend 工程名仍为 `fake-h2-demo`，后续若要品牌化再单独改
- 前端代理默认后端端口 `8080`，与参考仓一致；若本机 Java 应用端口不同，仅改本地运行参数，不在本次引入新的项目环境变量约定冲突项
