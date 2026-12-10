# Phase 5A：前端可联调 MVP

Status: ready-for-agent

## Problem Statement

Phase 0–4 已完成后端事件、凭证和推送能力，但前端仍是空骨架：登录页没有调用认证接口，所有业务页面都是占位页，菜单权限码与后端不一致；事件和凭证也没有可供页面使用的列表、详情 API。财务人员无法通过页面查看业务结果，失败推送也无法在页面上恢复。

## Solution

实现 Phase 5A 可联调 MVP：先补齐后端查看权限、业务模型/事件类型 code+desc、事件与凭证读接口、推送任务分页；再把前端重构成按业务特性组织的结构，打通登录、布局、事件查询、凭证查询和推送监控。Phase 5B 的配置页面保留可点击入口和明确占位。

## User Stories

1. As a tenant admin, I want to log in with username and password, so that I can enter the management console.
2. As a user with a temporary password, I want to be forced to change it, so that the temporary password cannot be reused.
3. As an authenticated user, I want unauthenticated access to redirect to login, so that protected pages are not exposed.
4. As a tenant user, I want the menu to show only pages I have permission to view, so that I do not waste time on inaccessible pages.
5. As a tenant user, I want to see a clear forbidden message when I lack an action permission, so that I understand why a button is unavailable.
6. As a tenant finance user, I want to query business events by source, status, book and date, so that I can find a specific upstream event.
7. As a tenant finance user, I want to see event status and voucher number in the list, so that I can quickly confirm whether generation succeeded.
8. As a tenant finance user, I want to open an event detail and see amounts, dimensions, matched template, error reason and raw payload, so that I can diagnose failures.
9. As a tenant finance user, I want business model and event type displayed in Chinese, so that I do not need to remember upstream codes.
10. As a tenant finance user, I want to filter by business model and event type using Chinese options, so that configuration and queries stay understandable.
11. As a tenant finance user, I want to query vouchers by book, voucher number, status and posting date, so that I can find the generated voucher.
12. As a tenant finance user, I want to see debit total, credit total, entry count and push status in the voucher list, so that I can spot abnormal vouchers.
13. As a tenant finance user, I want to open a voucher detail and see all entries and assists, so that I can verify the accounting result.
14. As a tenant finance user, I want to jump from a voucher to its push task, so that I can trace downstream delivery.
15. As a tenant finance user, I want to monitor pending, pushing, successful and failed push tasks, so that I know the delivery state.
16. As a tenant finance user, I want to retry a failed push task, so that a recovered downstream can receive the voucher.
17. As a tenant finance user, I want to see attempt count, next retry time, downstream voucher number and latest error, so that I can decide whether to retry or investigate.
18. As a tenant finance user, I want empty, loading and error states on every list, so that I know whether there is no data or a failed request.
19. As a tenant finance user, I want 401 responses to return me to login, so that expired sessions do not leave broken pages.
20. As a platform admin, I want to see only tenant administration, so that I do not enter tenant business pages.
21. As a developer, I want the frontend organized by feature, so that each page owns its API, types and components.
22. As a developer, I want the backend to return code and desc for business model and event type, so that the frontend never hardcodes Chinese mappings.
23. As a developer, I want separate view and manage permissions, so that read-only roles are possible later.
24. As a developer, I want paginated list APIs with a consistent response shape, so that list pages and tests share one contract.
25. As a developer, I want event detail addressed by database id, so that the existing upstream query by event number remains unchanged.
26. As a developer, I want backend read APIs verified through HTTP with real MySQL, so that tenant isolation and SQL are covered.
27. As a developer, I want frontend pages tested with mocked API responses, so that login, permissions and error states are deterministic.
28. As a developer, I want 5B configuration routes to exist as placeholders, so that navigation and permissions are ready before CRUD implementation.
29. As a developer, I want the frontend build, typecheck, lint and tests to pass, so that the MVP can be merged safely.
30. As a developer, I want the HTML prototype to remain a design artifact, so that it is not mistaken for production UI.

## Implementation Decisions

### Architecture

- Keep React 18, TypeScript, Vite, antd 5, TanStack Query and Router 6.
- Reorganize the frontend into `app`, `shared` and `features`; each feature owns `api`, `types`, `pages` and `components`.
- Keep authentication state in Context plus `sessionStorage`; use TanStack Query for server state; do not add Redux.
- Backend read APIs live in their owning modules; controllers remain thin and delegate to application services.
- Event and voucher read models may use dedicated query DTOs; do not expose database rows directly.

### Authentication and permissions

- Login calls the existing authentication API and stores token, permissions, user type and real name.
- `mustChangePassword=true` routes to a change-password screen before the default home page.
- Default home is events for tenant users and tenants for platform admins.
- Add view permission codes for event, voucher, push, book, account, route and template.
- Grant view permissions alongside the existing tenant-admin manage permissions.
- Write endpoints continue to require manage permissions.
- Frontend menu and buttons use the same permission codes as backend.

### Business model and event type

- Database stores codes only.
- Backend defines `BizModel` and `EventType` enums with code and Chinese desc.
- Event list/detail responses return both code and desc.
- Unknown codes are rejected with `PARAM_INVALID`; no silent fallback.
- Frontend displays desc, uses Chinese labels in selects, and submits codes.

### Event read APIs

- Add a paginated event list with filters: source event number, source system, status, book code and business date range.
- Add an authenticated event detail endpoint addressed by database id, under `/api/v1/events/by-id/{id}`.
- Keep the existing upstream event query by source event number unchanged.
- List response includes id, source system, source event number, business model code/desc, event type code/desc, book code, business date, status, voucher number and create time.
- Detail response includes amounts, dimensions, matched template, error message and raw payload.

### Voucher read APIs

- Add a paginated voucher list with filters: book code, voucher number, status and posting date range.
- Add voucher detail with header, entries and assists.
- Voucher list includes push status, downstream voucher number and latest push error by joining the push task.
- Voucher detail includes entry line number, summary, account, side, amount, assists and rule code.

### Push APIs

- Convert the existing push task list to the standard paginated response.
- Keep filters by status and book code.
- Keep manual retry for failed tasks.
- Push list exposes attempt count, next retry time, external voucher fields, latest error and timestamps.

### Pagination contract

- Query parameters are `page` (1-based) and `size`.
- Response is `{items,total,page,size}`.
- Default page size is 20; maximum page size is 100.
- Invalid page or size returns `PARAM_INVALID`.

### Frontend pages

- Login page calls the real API and handles 401 and temporary-password flows.
- App layout keeps the existing visual direction, but menu permissions are aligned with backend codes.
- Event list and detail implement filters, pagination, status tags, Chinese enum labels and raw payload inspection.
- Voucher list and detail implement filters, pagination, entries and push status.
- Push monitor implements filters, pagination, failure retry and refresh after retry.
- 5B configuration pages use a shared placeholder component and remain clickable from the menu.

### API behavior

- All protected endpoints use the unified response envelope.
- Missing authentication returns 401; missing permission returns 403.
- Cross-tenant resources return not found.
- Frontend clears authentication state on 401 and shows a forbidden state on 403.

## Testing Decisions

- Highest backend seam is the HTTP API. Use Testcontainers MySQL integration tests for event list/detail, voucher list/detail, push pagination and permission checks.
- Highest practical frontend seam is page-level tests with React Testing Library and mocked API responses. Test external behavior: rendering, filters, pagination, permission gating, empty/error states and retry flow.
- Existing backend integration tests are prior art for authenticated HTTP tests and tenant isolation.
- Existing frontend login test is prior art for Vitest + React Testing Library.
- Do not test implementation details such as component internals or exact DOM structure beyond accessible labels.
- Run backend `mvn test` and `mvn test -Pintegration-tests`.
- Run frontend `npm run typecheck`, `npm run lint`, `npm run test` and `npm run build`.
- Manual smoke test: start backend and frontend, log in as tenant admin, query events, open a voucher, retry a failed push task.

## Out of Scope

- Full Phase 5B configuration CRUD pages.
- Event rerun.
- Mobile layout and dark theme.
- Charts, dashboards and operational analytics.
- Real Kingdee and Yonyou downstream screens.
- Replacing the HTML prototype with a component library or design system.

## Further Notes

- Follow ADR 0004 for code+desc enums and ADR 0005 for feature-based frontend organization.
- Use `BizModel`, `EventType`, `PushTask`, `Voucher`, `VchEntry` and permission terminology from `GLOSSARY.md`.
- Phase 5 design and prototype are in `docs/design/`; the prototype is a design artifact, not production code.
- Do not change the existing upstream event push contract except where this spec explicitly adds authenticated read APIs.
