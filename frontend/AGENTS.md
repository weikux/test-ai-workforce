# 前端架构 — Feature-Sliced Design (FSD)

在 `frontend/` 下编写或修改代码时遵守以下约定。

## 目录结构

```
frontend/src/
├── app/              # 应用壳层（入口、路由、全局样式）
├── pages/            # 路由级页面
├── features/         # 自包含业务功能切片（api / model / ui）
├── entities/         # 核心业务数据实体
└── shared/           # 跨层共享（api / lib / ui）
```

## 分层规则

1. 依赖方向单向向下：pages → features → entities → shared；同层禁止直接 import
2. 切片仅通过 index 文件暴露公开 API
3. features 之间禁止直接引用；跨 feature 经 entities 或 pages 组合
4. shared 可被任意上层引用，但 shared 不能引用上层
