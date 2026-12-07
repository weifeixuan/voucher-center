# Phase 2：event 端到端

Status: ready-for-agent

## Problem Statement

Phase 1 的 domain 已经能匹配模板和计算分录，但系统还没有对外入口。上游无法推送业务事件，也无法在超时后查询处理结果。需要一个完整的 event 模块：接收事件、幂等处理、生成凭证和分录、创建推送任务，并按契约返回结果。

## Solution

实现 `POST /api/v1/events` 和 `GET /api/v1/events/{sourceEventNo}`。在同一个事务里完成事件接收、模板匹配、分录计算、平衡校验、凭证落库和推送任务创建。未匹配或生成失败落库并返回 HTTP 200；参数、租户、账套错误返回 400；系统异常返回 500。红冲留到 Phase 2.5。

## User Stories

1. As an upstream system, I want to push a business event with tenant code, source system and source event number, so that the system generates a voucher.
2. As an upstream system, I want duplicate pushes with the same event number to be idempotent, so that retries do not create duplicate vouchers.
3. As an upstream system, I want `GENERATED`, `NOT_MATCHED` or `FAILED` in the response, so that I know whether manual action is needed.
4. As an upstream system, I want to query an event by source event number and source system after a timeout, so that I can confirm the result.
5. As a finance user, I want the event and its raw payload to be persisted, so that failures can be diagnosed and the event can be rerun.
6. As a finance user, I want the voucher and its entries to be persisted with account code, name, side, amount and assists, so that they can be reviewed and pushed.
7. As a finance user, I want a push task created for every generated voucher, so that the asynchronous push can pick it up.
8. As a developer, I want tenant isolation enforced with the tenant context, so that one tenant cannot read another tenant's data.
9. As a developer, I want the tenant resolved from the request body without authentication, so that the unauthenticated upstream endpoint works.
10. As a developer, I want the tenant row locked during event intake, so that concurrent duplicate pushes are serialized.
11. As a developer, I want the book row locked during voucher number generation, so that concurrent generation does not collide.
12. As a developer, I want business failures to commit the event status, so that `NOT_MATCHED` and `FAILED` are visible after the request.
13. As a developer, I want system exceptions to roll back, so that upstream can retry cleanly.
14. As a developer, I want invalid parameters, missing tenants and missing books to return 400, so that the contract is honored.
15. As a developer, I want the query endpoint to return 404 `EVENT_NOT_FOUND`, so that upstream knows the event never arrived.
16. As a developer, I want the whole flow verified at the HTTP seam with Testcontainers, so that controller, transaction, mappers and domain work together.
17. As a developer, I want duplicate `NOT_MATCHED` or `FAILED` events to be reprocessed, so that upstream can retry after configuration is fixed.
18. As a developer, I want reversal events to be rejected with a clear error in Phase 2, so that unsupported behavior is not silently mishandled.
19. As a developer, I want the response to include `voucherNo` and `errorMsg`, so that upstream and operations can act on the result.
20. As a developer, I want the event's original payload stored, so that replay and debugging are possible.

## Implementation Decisions

### Modules and boundaries

- `event` module owns the controller, DTOs, application service and event persistence.
- Domain calculation is reused from `template/domain` and `voucher/domain`; event does not reimplement matching, calculation or balance rules.
- Tenant, book, account and route reads use infrastructure mappers. No module reads another module's tables directly.
- The existing `TenantContext` and `TenantInterceptor` are used for isolation. The tenant table is resolved without a tenant context, then the context is set for the rest of the request.

### API contract

- `POST /api/v1/events` accepts the contract request body and returns the unified `ApiResponse` with `data.status`, `data.voucherNo` and `data.errorMsg`.
- `GET /api/v1/events/{sourceEventNo}?sourceSystem=` returns the same result shape; missing event returns `EVENT_NOT_FOUND` with HTTP 404.
- Request fields are camelCase; amounts are non-negative JSON numbers with at most two decimals; dates are `yyyy-MM-dd`.
- Amount item codes and dimension codes cannot repeat; duplicate codes return `PARAM_INVALID`.
- A request with `refEventNo` is rejected with `PARAM_INVALID` in Phase 2; reversal is out of scope.

### Tenant bootstrap

- The application service resolves the tenant by `tenantCode` without a tenant context, then sets `TenantContext` with the tenant id and no user.
- The context is cleared in a `finally` block.
- A missing or disabled tenant returns `TENANT_NOT_FOUND`.

### Idempotency

- The service locks the tenant row with `SELECT ... FOR UPDATE` before checking the event key.
- The event key is `tenant_id + source_system + source_event_no`.
- If the event exists and is `GENERATED` or `REVERSED`, the existing result is returned without reprocessing.
- If the event exists and is `NOT_MATCHED` or `FAILED`, the same event is reprocessed with the new request content.
- A new event is inserted with the raw payload and the amount/dimension JSON.

### Template matching and calculation

- Load published templates for the tenant and book, including cross-book templates (`acct_book_id IS NULL`), and map them to `TemplateCandidate`.
- Call `TemplateMatcher`. No match becomes `NOT_MATCHED`; a priority conflict becomes `FAILED`.
- Load the matched template's rules, map them to `TemplateDefinition`, and call `EntryCalculator` with a `SubjectResolver` backed by the account and route mappers.
- Calculation errors become `FAILED` with a readable `errorMsg`.
- Convert calculated entries to `BalanceLine` and call `BalanceChecker`; a balance failure becomes `FAILED`.

### Voucher and push task

- Voucher number is generated per book and month with the book row locked and `MAX + 1`; gaps are accepted.
- The voucher stores the matched template, totals, entry count and `GENERATED` status.
- Entries store line number, summary, account code/name, side, amount, assists and rule code.
- One push task is created with `PENDING` status and a stable `requestNo`.

### Transaction and errors

- One event request runs in one transaction.
- Business outcomes (`NOT_MATCHED`, `FAILED`) update the event and commit.
- Unexpected exceptions roll back; the upstream retries with the same event number.
- The existing global exception handler maps parameter, tenant, book and system errors.

### Schema

- No schema changes in Phase 2. `V1__init.sql` remains authoritative.

## Testing Decisions

- The highest seam is the HTTP API. Integration tests use `@SpringBootTest`, Testcontainers MySQL, the `dev` profile seed, `MockMvc` or `TestRestTemplate`, and the `docker` tag. They assert HTTP status, `code`, `data.status`, `voucherNo`, `errorMsg`, and the persisted event/voucher/entry/push-task rows.
- Domain unit tests in Phase 1 already cover matching, calculation and balance; Phase 2 does not duplicate them at the domain seam.
- No mapper-level tests. Persistence is verified through the HTTP seam.
- Required integration cases: happy path (`LOAN/DISBURSED` → `GENERATED`), duplicate `GENERATED`, `NOT_MATCHED`, balance failure, tenant isolation, query not found, missing book, and a `refEventNo` rejection.
- Prior art is `FoundationIntegrationTest` and the Phase 1 domain tests.

## Out of Scope

- Reversal and red-character vouchers (Phase 2.5).
- Config CRUD, login, JWT and permissions (Phase 3).
- Push scheduler, retries and monitoring (Phase 4).
- Frontend (Phase 5).
- Kingdee and Yonyou adapters (Phase 6).
- Asynchronous event intake and performance tuning.

## Further Notes

- Use the vocabulary in `GLOSSARY.md`, especially 业务事件, 账套, 凭证, 分录, 红冲, 推送任务 and 幂等键.
- Respect ADR 0001 (event-first), ADR 0002 (idempotency and numbering) and ADR 0003 (domain purity).
- Phase 1 spec is `.scratch/phase-1-core-domain/spec.md`.
- Reset the local database after V1 changes before running the app locally.
