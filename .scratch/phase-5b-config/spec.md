# Phase 5B：配置管理

Status: ready-for-agent

## Problem Statement

Phase 5A 已完成登录、事件查询、凭证查询和推送监控，但租户、用户、角色、账套、科目、科目路由和凭证模板仍是占位页。配置人员无法通过页面维护模板和基础数据，模板规则也不能可靠地选择科目清单中的科目；配置接口还大量返回无类型 Map，查询权限仍混用管理权限。

同时，科目上的“余额方向”字段没有参与模板匹配、分录计算或推送，只增加维护成本，并容易让人误以为它会决定分录借贷方向。

## Solution

交付 Phase 5B 配置管理闭环，拆成两个可独立验收的切片：

- 5B1：租户、用户、角色、账套、科目、科目路由。
- 5B2：凭证模板、分录规则、试算、发布、停用和新版本。

后端统一配置接口的分页、DTO、查看/管理权限和服务分层；前端沿用 5A 的 feature 结构实现配置页面。模板规则使用结构化编辑器，固定科目从科目清单选择，路由科目通过科目路由解析；同时从数据库、后端接口、前端页面和设计原型中彻底移除科目余额方向。

## User Stories

1. As a platform admin, I want to page and filter tenants, so that I can find a tenant before operating on it.
2. As a platform admin, I want to provision a tenant with its first admin, so that the tenant can start using the system.
3. As a platform admin, I want to enable or disable a tenant, so that suspended tenants cannot continue business operations.
4. As a tenant admin, I want to page and filter users, so that I can find a user by username, name or status.
5. As a tenant admin, I want to create a user with initial roles, so that the user can log in with the correct permissions.
6. As a tenant admin, I want to enable or disable a user, so that departed or suspended users cannot log in.
7. As a tenant admin, I want to reset a user's password, so that the user receives a temporary password and must change it.
8. As a tenant admin, I want to change a user's roles, so that permissions stay aligned with responsibilities.
9. As a tenant admin, I want to page and filter roles, so that I can find and review roles.
10. As a tenant admin, I want to create a role, so that I can compose a reusable permission set.
11. As a tenant admin, I want to edit a role's permissions, so that access follows least privilege.
12. As a tenant admin, I want built-in roles to be read-only, so that system roles cannot be accidentally broken.
13. As a tenant admin, I want to page and filter books, so that I can find the target account book.
14. As a tenant admin, I want to create and edit books, so that downstream accounting books are represented correctly.
15. As a tenant admin, I want to choose the target platform from an enum, so that platform codes and Chinese labels stay consistent.
16. As a tenant admin, I want to page and filter accounts for a book, so that I can find the account used by templates and routes.
17. As a tenant admin, I want to create, edit and delete accounts, so that the book's account list stays current.
18. As a tenant admin, I want to batch import accounts as structured data, so that initial setup does not require one-by-one entry.
19. As a tenant admin, I want account deletion to fail clearly when the account is referenced, so that templates and routes are not silently broken.
20. As a tenant admin, I want to page and filter account routes for a book, so that I can inspect dynamic subject resolution.
21. As a tenant admin, I want to create, edit and delete account routes, so that dimension values map to the correct accounts.
22. As a tenant admin, I want account routes to use accounts from the selected book, so that cross-book account references are impossible.
23. As a tenant admin, I want to page and filter templates, so that I can find a template by code, model, event type, book or status.
24. As a tenant admin, I want to open a template detail with its rules, so that I can review the complete accounting definition.
25. As a tenant admin, I want to create and edit a template draft, so that I can prepare new accounting rules without affecting published templates.
26. As a tenant admin, I want to choose fixed-account rule subjects from the account list, so that I do not type invalid account codes.
27. As a tenant admin, I want to configure route-dimension rule subjects, so that the actual account is resolved from event dimensions and account routes.
28. As a tenant admin, I want to configure debit or credit direction explicitly per rule, so that the same account can be used correctly on either side in different events.
29. As a tenant admin, I want to choose the amount source per rule, so that an entry can use an event amount item, a ratio, a balance plug, or a fixed amount.
30. As a tenant admin, I want amount-item fields to be required only for ITEM and RATIO rules, so that BALANCE and FIXED rules are not cluttered with irrelevant input.
31. As a tenant admin, I want a missing required amount item to fail explicitly, so that the system never silently substitutes zero.
32. As a tenant admin, I want at most one balance rule per template, so that the plug amount is unambiguous.
33. As a tenant admin, I want rule codes and line numbers to be unique within a template, so that generated entries remain traceable.
34. As a tenant admin, I want to trial a template with sample amounts and dimensions, so that I can verify the resulting entries before publishing.
35. As a tenant admin, I want trial results to show debit total, credit total and failure reason, so that I can fix configuration errors.
36. As a tenant admin, I want trial calculations not to create events, vouchers or push tasks, so that testing has no business side effects.
37. As a tenant admin, I want to publish a draft template, so that new events can match it.
38. As a tenant admin, I want only one published version per template code, so that matching is deterministic.
39. As a tenant admin, I want to disable a published template, so that it stops matching new events.
40. As a tenant admin, I want to create a new version from an existing template, so that changes do not mutate published history.
41. As a tenant admin, I want published templates to be immutable, so that historical vouchers remain explainable.
42. As a read-only user, I want configuration pages to be visible but write actions hidden or disabled, so that I can inspect settings without changing them.
43. As a user without a required view permission, I want a clear forbidden state, so that I understand why a page or action is unavailable.
44. As a user with an expired session, I want to be returned to login, so that broken authenticated pages do not persist.
45. As a developer, I want configuration list endpoints to use the same page/size contract as 5A, so that list pages and tests share one pattern.
46. As a developer, I want configuration responses to use typed DTOs, so that frontend contracts do not depend on untyped maps.
47. As a developer, I want configuration controllers to stay thin and delegate to application services, so that transaction and use-case rules remain in one layer.
48. As a developer, I want view and manage permissions separated for configuration, so that read-only roles are possible.
49. As a developer, I want the obsolete account balance direction removed from database, API, UI and docs, so that the model does not imply a relationship that does not exist.
50. As a developer, I want backend configuration behavior verified through HTTP with real MySQL, so that pagination, tenant isolation and migrations are covered.
51. As a developer, I want frontend configuration pages tested with mocked feature APIs, so that permissions, forms, pagination and error states are deterministic.
52. As a developer, I want the 5B prototype to remain a design artifact, so that it is not mistaken for production code.

## Implementation Decisions

### Delivery Slices

- 5B1 delivers tenant, user, role, book, account and account-route management.
- 5B2 delivers template list/detail, structured rule editing, trial, publish, disable and new version.
- Both slices use the same backend contract style and frontend feature structure as 5A.

### Backend Contracts and Layering

- Configuration list endpoints use server-side pagination with `page` (1-based), `size` (default 20, max 100) and response `{items,total,page,size}`.
- Configuration responses use typed DTO records; no new configuration endpoint returns `Map<String,Object>`.
- Configuration controllers only accept requests, call application services and return the unified response envelope.
- Transaction boundaries, DTO mapping and use-case validation live in application services.
- Existing configuration controllers that directly access mappers or build maps are normalized during 5B1.
- Tenant, user, role, book, account, route, template and trial modules keep the existing four-layer package structure.

### Permissions

- Tenant management continues to use `platform:tenant:manage`; platform tenant management is platform-admin-only in this phase.
- Add `system:user:view` and `system:role:view`.
- User reads use `system:user:view`; user writes use `system:user:manage`.
- Role reads use `system:role:view`; role writes use `system:role:manage`.
- Book reads use `book:view`; book writes use `book:manage`.
- Account reads use `account:view`; account writes use `account:manage`.
- Route reads use `route:view`; route writes use `account:manage`.
- Template reads use `template:view`; template writes use `template:manage`; publish and disable use `template:publish`.
- Tenant admins receive the new view permissions together with the existing manage permissions.

### Configuration APIs

- Tenant: paginated list, provision, enable/disable.
- User: paginated list, create, enable/disable, reset password, replace roles.
- Role: paginated list, create, replace permissions.
- Book: paginated list, create, edit.
- Account: paginated list by book, create, batch import, edit, delete.
- Account route: paginated list by book, create, edit, delete.
- Template: paginated list, detail, create draft, edit draft, publish, disable, new version.
- Trial: run a template against sample amounts and dimensions without persistence.
- Filters and sort orders follow the page design; invalid pagination returns `PARAM_INVALID`.

### Account Balance Direction Removal

- Remove `balance_direction` from the account table, seed data, mapper, entity, request/response DTOs and frontend account pages.
- Use a new Flyway migration to drop the column; do not edit the already-applied initialization migration.
- Remove “余额方向” from account list columns, filters, create/edit forms and batch import examples.
- Do not derive template rule direction from account properties. The rule's explicit `side` remains the only source of debit/credit direction.
- Impact analysis: the field is only stored and displayed by account CRUD; it is not used by template matching, entry calculation, balance checking, voucher generation or push. Business behavior is unchanged.
- Do not create a separate ADR; this spec records the localized schema/API/UI change.

### Frontend Structure and Interaction

- Keep the 5A feature-based structure: shared app shell, shared API/components/hooks, and feature-owned API/types/pages/components.
- System configuration belongs to the system feature; book/account/route/template configuration belongs to the config feature.
- Pages call feature API modules; they do not construct endpoint URLs directly.
- Server state uses TanStack Query; successful writes invalidate the relevant query keys.
- Reuse shared page header, status tag, empty state, error state, pagination and permission hooks.
- Simple forms use a modal; book, account and template forms use a drawer.
- Publish, disable, delete and password reset use confirmation dialogs.
- Write actions are hidden or disabled according to the manage/publish permission; route-level pages use view permissions.
- All list pages provide loading, empty, error and forbidden states.

### Template Editor

- Template header fields: code, name, business model, event type, applicable book, voucher word, priority and summary template.
- Match conditions use controlled JSON in the shape `[{code, values}]`.
- Rules are edited as a structured table, not raw JSON.
- Fixed-account rules select an account from the current book's account list.
- Route rules select a route dimension; the actual account is resolved at calculation time from event dimensions and account routes.
- Rule fields: rule code, line number, side, subject source, account or route dimension, amount source, amount item, ratio, fixed amount, assist mapping, summary and skip-if-zero.
- `ITEM` and `RATIO` require an amount item; a missing item fails calculation and never falls back to zero.
- `BALANCE` uses the debit/credit difference, is calculated after non-balance rules, and is limited to one rule per template.
- `FIXED` uses a fixed amount.
- The rule side is explicit and is not inferred from the account.
- Trial requests contain book, business date, amounts and dimensions; trial results contain status, total debit, total credit, entries or failure reason.
- Published templates cannot be edited; new versions start as drafts.

### Prototype

- The Phase 5B prototype is a single-file design artifact covering tenant, user, role, book, account, route, template editor and trial result.
- The prototype demonstrates permission-appropriate actions and the account selector in template rules.
- It is not production code and does not call the backend.

## Testing Decisions

- Highest backend seam is the HTTP API with Testcontainers MySQL, using the existing controller integration-test pattern.
- Backend tests cover pagination, filters, `PARAM_INVALID`, view/manage denial, tenant isolation, configuration CRUD, account reference failures, template draft/edit/publish/disable/new-version, trial without persistence, and the account balance-direction migration.
- Highest practical frontend seam is page-level React Testing Library with mocked feature APIs, using the existing 5A page-test pattern.
- Frontend tests cover permission-gated menus/actions, list filters and pagination, form validation, duplicate errors, empty/error/403 states, template rule add/remove, fixed-account selection, route-dimension selection, trial results, publish confirmation and 401 behavior.
- Tests assert external behavior, not component internals or exact DOM structure beyond accessible labels.
- Existing HTTP and page seams are sufficient; do not introduce lower-level seams unless a rule cannot be tested through them.

## Out of Scope

- Tenant deletion, user deletion and role deletion.
- Audit logs, approval workflows and bulk permission import.
- File-upload account import; 5B uses structured JSON batch import.
- Template expression language or free-form scripts.
- Event rerun.
- Real Kingdee/Yonyou configuration pages.
- General ledger, account balances and financial reports.
- Mobile layout and dark theme.

## Further Notes

- Follow ADR 0004 for code+desc enums and ADR 0005 for feature-based frontend organization.
- Use the project glossary consistently: 租户、账套、科目、科目路由、凭证模板、分录规则、试算、业务事件、凭证、推送任务.
- The Phase 5B design document and prototype are design artifacts; implementation must follow the same code style as Phase 5A.
