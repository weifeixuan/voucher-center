# Phase 3：配置与认证

Status: done

## Problem Statement

Phase 2 已能接收业务事件并生成凭证，但配置只能依赖种子数据，用户无法登录，也无法维护租户、账套、科目、科目路由和凭证模板。租户管理员缺少配置入口，平台管理员缺少租户开通能力，模板无法试算和发布。

## Solution

实现登录认证、权限控制、用户与角色管理，以及租户、账套、科目、科目路由、凭证模板的配置 API。模板支持草稿维护、版本创建、试算、发布和停用；试算复用现有模板匹配、分录计算和平衡校验能力，不保存数据。

## User Stories

1. As a platform admin, I want to log in, so that I can manage tenants and tenant admins.
2. As a tenant user, I want to log in, so that I can manage configuration within my tenant.
3. As a platform admin, I want to create a tenant and its first tenant admin, so that a new tenant can start configuration.
4. As a platform admin, I want to enable or disable a tenant, so that access can be controlled.
5. As a platform admin, I want to view tenants, so that I can check their status.
6. As a tenant admin, I want to create users and assign roles, so that team members can access the system.
7. As a tenant admin, I want to reset a user password, so that lost credentials can be recovered.
8. As a tenant admin, I want to enable or disable a user, so that departed users lose access.
9. As a tenant admin, I want to create roles and assign permission codes, so that access follows job responsibilities.
10. As a tenant admin, I want built-in admin protection, so that built-in roles cannot be deleted or edited arbitrarily.
11. As a user, I want to change my password, so that temporary passwords are replaced.
12. As a user, I want my permissions returned after login, so that clients can show allowed operations.
13. As a user, I want repeated login failures to lock the account temporarily, so that password guessing is limited.
14. As a tenant admin, I want to maintain books, so that events can be routed to the correct downstream book.
15. As a tenant admin, I want to choose a target system for each book, so that platform-specific pushing is possible later.
16. As a tenant admin, I want to maintain accounts, so that templates reference valid accounts.
17. As a tenant admin, I want to import accounts in batch, so that initial setup is fast.
18. As a tenant admin, I want to maintain account routes, so that dimension values resolve to accounts.
19. As a finance user, I want to create voucher template drafts, so that generation rules can be prepared before publishing.
20. As a finance user, I want to maintain template rules, so that debit, credit, amount, subject and assists are configurable.
21. As a finance user, I want to trial a template with a sample event, so that configuration mistakes are found before publishing.
22. As a finance user, I want trial results to include calculated entries and balance status, so that I can inspect the result without saving data.
23. As a finance user, I want to publish a template version, so that event intake can use it.
24. As a finance user, I want a published template to be immutable, so that historical generation remains explainable.
25. As a finance user, I want to create a new draft version from an existing template, so that rules can be changed safely.
26. As a finance user, I want only one published version per template code, so that routing is deterministic.
27. As a finance user, I want to disable a published version, so that it stops participating in matching.
28. As a developer, I want JWT authentication, so that configuration APIs are stateless and secure.
29. As a developer, I want permission codes enforced by the backend, so that hiding UI buttons is not the only control.
30. As a developer, I want tenant context derived from the token, so that users cannot access another tenant's data.
31. As a developer, I want platform admins isolated from tenant business data, so that their capabilities remain administrative.
32. As a developer, I want trial calculations to reuse the existing calculator, so that trial and real generation behave consistently.
33. As a developer, I want account imports validated as a batch, so that partial bad imports are visible and controlled.
34. As a developer, I want configuration APIs verified through the HTTP seam, so that authentication, permissions, transactions and persistence are tested together.

## Implementation Decisions

### Architecture

- Follow the project's modular single-context and domain architecture rules.
- Auth and system expose use cases in their modules; configuration CRUD remains thin application-layer orchestration.
- Template trial reuses `TemplateMatcher`, `EntryCalculator`, `BalanceChecker` and the subject resolver; it does not duplicate calculation logic.
- Configuration APIs use the existing tenant interceptor and context.
- Existing schema remains authoritative; no DDL migration is required.

### Authentication

- `POST /api/v1/auth/login` accepts username and password, returns access token, user type, tenant code, real name, permissions and `mustChangePassword`.
- Tokens are stateless JWTs signed with the configured secret and contain user id, tenant id, user type and permission codes.
- The upstream event API remains public in this phase; health checks remain public.
- Protected configuration APIs require a valid token and matching permission authority.
- `GET /api/v1/auth/me` returns current profile and permissions.
- `POST /api/v1/auth/password` changes the current user's password with old-password verification.
- Login failure count and temporary lock follow the user table fields; success clears failure state and updates last login time.
- `mustChangePassword` is set after account creation or reset and is returned at login; password change clears it.
- Platform admins have no tenant id. Tenant admins and tenant users have a tenant id.

### Users, roles and permissions

- Permission codes are code-owned constants.
- Platform API requires `platform:tenant:manage`.
- User management requires `system:user:manage`; role management requires `system:role:manage`.
- Configuration APIs use `book:manage`, `account:manage`, `template:manage` and `template:publish`; template trial uses `template:manage`.
- Tenant creation creates the built-in tenant admin role and assigns the first admin to it.
- Built-in roles cannot be deleted and their permission set cannot be changed.
- User creation can assign existing roles; reset password keeps roles.
- Usernames are globally unique.

### Tenant and book APIs

- `POST /api/v1/platform/tenants` creates a tenant, built-in admin role and first tenant admin in one transaction.
- `GET /api/v1/platform/tenants` lists tenants.
- `PUT /api/v1/platform/tenants/{id}/status` enables or disables a tenant.
- Book APIs are tenant-scoped and support create, list, update and status changes.
- Book code is unique within a tenant; target system must be one of the supported enum values.
- The upstream event API continues to resolve tenant and book independently and remains unauthenticated.

### Account and route APIs

- Account APIs support create, list, update, delete and batch import within a book.
- Import accepts a batch body; all items are validated before persistence.
- Account code is unique within a book.
- Route APIs support create, list, update and delete within a book.
- A route maps dimension code and dimension value code to an account code in the same book.

### Template APIs

- Template APIs support list, detail, create draft, update draft rules, publish, disable and create a new draft version.
- A draft is identified by template code and version; published versions cannot be edited.
- Publishing validates rule structure and ensures no other version of the same template code is published.
- Publish records publisher and publish time.
- Disabling makes a version inactive but keeps its content.
- New-version copying preserves template configuration and increments the version while creating a draft.
- Trial accepts a sample book, business date, amounts and dimensions, calculates entries using the selected template, and returns calculated entries, totals and balance result without persistence.
- Trial must work for draft templates and must not change event, voucher or push task tables.

### API behavior

- All protected endpoints return the unified response envelope.
- Authentication failures return 401; permission failures return 403.
- Missing, disabled or cross-tenant resources return 404 or 400 according to the existing error semantics.
- Validation errors return `PARAM_INVALID` with HTTP 400.
- Business conflicts return explicit business error codes.

## Testing Decisions

- The highest seam is the HTTP API. Integration tests use Testcontainers MySQL, the dev profile seed and authenticated requests.
- Authentication, permission denial, tenant isolation, tenant bootstrap and template trial are tested at this seam.
- Existing calculator and balance unit tests remain the source of truth for calculation behavior; trial integration tests only verify API wiring and no persistence.
- Prior art is `EventApiIntegrationTest` and existing domain unit tests.

## Out of Scope

- Push scheduling, retry and monitoring.
- Reversal and red-character vouchers.
- Frontend pages.
- Kingdee and Yonyou adapters.
- Automatic account import from downstream systems.
- Pagination, audit logs and operational dashboards.

## Further Notes

- Use glossary terms for Tenant, AcctBook, AcctAccount, AcctAccountRoute, VchTemplate and trial calculation.
- Respect ADR 0001, ADR 0002 and ADR 0003.
- Keep new domain code free of Spring, MyBatis and Jackson dependencies.
