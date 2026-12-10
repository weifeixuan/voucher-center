# ADR 0005：前端按业务特性组织

Status: accepted

## Context

现有前端只有登录页和占位路由，目录按 `pages/components/api` 平铺。Phase 5 会同时增加事件、凭证、推送和配置页面，如果继续按技术层堆放，页面、请求、类型和组件会逐渐散落，5A/5B 的边界也不清楚。

## Decision

- 保留 React 18、TypeScript、Vite、antd 5、TanStack Query 和 Router 6，不更换框架。
- 目录重构为 `src/app`（路由与 Provider）、`src/shared`（通用 API、组件、hooks、工具）、`src/features/<feature>`（业务特性）。
- 每个 feature 内部放 `api.ts`、`types.ts`、`pages/`、`components/`。
- 登录态继续用 Context + `sessionStorage`；服务端数据交给 TanStack Query；不引入 Redux。
- Phase 5A 做登录、事件、凭证、推送；5B 做配置管理。

## Consequences

- 页面和接口按业务特性就近维护，新增功能不需要同时改多个技术层目录。
- 共享组件必须真的跨 feature 复用，避免 `shared` 变成新的杂物间。
- 现有空骨架允许一次性迁移，后续不再按 `pages/components` 平铺扩展。
