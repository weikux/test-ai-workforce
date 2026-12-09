## Demo 仓库架构说明

## 目录职责

- `backend/`：Java / Spring Boot 后端，按 `controller`、`usecase`、`infrastructure` 和配置模块组织。
- `frontend/`：Vite、React 19、TypeScript 和 Tailwind 4 前端，按现有 FSD 目录约定组织。
- `openspec/specs/`：全局 Living Spec，记录已经归档并生效的规格。
- `openspec/changes/`：每个 Change 的增量材料，包含 `proposal.md`、Delta Spec、`design.md`、`tasks.md` 和验证报告。

## 运行和验证

```bash
cd backend
./gradlew test
./gradlew bootRun

cd ../frontend
pnpm install
pnpm build
```

## 分支基线

- `main` 始终保持与生产一致，是 Demo 仓的生产基线。
- 开发分支按 `feat/<描述>` 或 `fix/<描述>` 命名。
- 工作分支先合入 `release/vx.y.0` 进行集成和三环境验证。
- UAT 通过后将 `release/vx.y.0` 合入 `main` 并创建版本 tag。
- dev、sit、uat 使用 release 分支生成的同一制品，只切换环境变量。

<!-- 旧的公共规范将在后续规则拆分时移除。 -->

<!--
### 配置管理

- 敏感配置禁止明文硬编码，必须通过环境变量注入
- 禁止引入功能开关（Feature Flag），不得通过环境变量、配置项或其他开关保留新旧逻辑、控制功能启停
- 禁止新增项目环境变量（env 参数）；优先复用现有配置，非敏感且固定的行为直接在代码中明确，不得向 `.env*`、部署配置或 CI/CD 中追加项目环境变量

### 日志规范

- 禁止使用控制台输出调试，使用结构化日志
- 日志中禁止输出敏感信息（密码、Token、密钥等）

### 测试规范

- 命名：`test_{预期行为}_when_{条件}`
- 结构：AAA 模式（Arrange-Act-Assert）
- 每个测试只验证一个行为，禁止在一个测试中断言多个不相关行为

### 代码质量

- 识别并规避代码坏味道：重复代码、过长方法、过大类、过长参数列表、发散式变化、霰弹式修改
- 优先使用枚举而非字符串常量或魔法数字
- 最小化可变性，优先使用不可变数据结构
- 使用类型注解提高代码可读性

### 前端操作按钮

- 二次打开的页面、详情页、弹窗和抽屉中的操作按钮统一使用「只有图标的按钮，鼠标移动上去悬停展示内容」；包括返回、取消、保存、确认、删除及管理入口
- 使用共享 `IconButton`，提供准确的中文 `label`（无障碍名称），鼠标悬停和键盘聚焦均展示提示；禁用时仍可查看提示，不能仅依赖原生 `title`
- 破坏性操作保留确认流程、可见风险说明与危险色；加载中阻止重复提交。页签、选项、数据标题等有内容语义的控件保留可见文字，不伪装成操作图标

### 并行开发

- 开发默认使用独立 git worktree：从最新 `origin/master` 创建功能分支，worktree 必须放在当前项目目录的 `.worktree/` 下，路径形如 `.worktree/<分支名>`。改动、验证和提交都在该 worktree 内完成。主工作区不直接承载开发改动
- `.worktree/` 必须写在 `.gitignore` 里。不要把 worktree 目录提交进仓库；发现它还没被忽略时，先补上忽略规则再创建 worktree
- 代码验证通过后，任务还没结束。按顺序做完下面三步才能收尾，不能停在「已经改好」或只在回复里说明打算推送：
  1. 把功能分支推送到远端。禁止直接推送 `master`
  2. 创建指向 `master` 的 Pull Request，直到拿到 PR 链接。先用 `gh`
  3. 拿到 PR 链接后，立刻删除该 worktree。删除失败要处理完再结束，不能把 worktree 留到下次。PR 还没创建成功时，保留 worktree
- 不要合并 Pull Request，也不要代点 Squash and merge。把 PR 链接交给用户，等用户自己合并

### 指令文件

- Agent 指令只维护在各级 `AGENTS.md`。不要新增或恢复根目录 `CLAUDE.md` 与 `.claude/rules`
-->
