# Phase 0：地基与领域接口（event-first）

Status: ready-for-agent

## Problem Statement

项目已经有设计文档、14 张表的 DDL 和代码骨架，但还没有可运行的业务链路。开发者不知道第一行代码从哪里开始，担心实现偏离设计、业务逻辑散落在 controller/service 里。需要先建立一个最小但正确的地基，让 `event` 竖切可以开始，并且后续模块能照着同一套结构写。

## Solution

Phase 0 先交付地基：dev seed 数据、MyBatis 持久化约定、纯 Java 的领域接口（模板匹配、分录计算、平衡校验）、400 异常处理，以及第一个集成测试 seam。Phase 0 不实现完整业务，只保证 `event` 竖切可以按设计开始，并且 domain 逻辑可以脱离 Spring 和数据库单测。

## User Stories

1. As a developer, I want a dev seed with tenant, book, accounts, route, template and rules, so that I can run the event endpoint locally without building config CRUD first.
2. As a developer, I want the dev seed to be isolated from production, so that test data never reaches production.
3. As a developer, I want the dev seed to be repeatable, so that resetting the local database is one command.
4. As a developer, I want a MOCK book in the dev seed, so that the downstream startup validator passes in development.
5. As a developer, I want a consistent MyBatis mapper pattern, so that every module's SQL looks the same.
6. As a developer, I want JSON columns mapped as strings and parsed at the boundary, so that domain objects stay framework-free.
7. As a developer, I want a pure domain interface for template matching, so that I can unit-test matching rules without Spring or MySQL.
8. As a developer, I want a pure domain interface for entry calculation, so that amount, subject and assist rules are testable in isolation.
9. As a developer, I want a balance checker, so that debit/credit and entry-count rules are enforced in one place.
10. As a developer, I want domain exceptions separate from web exceptions, so that domain code does not depend on Spring.
11. As a developer, I want the application service to map domain failures to contract statuses, so that `NOT_MATCHED` and `FAILED` are clear.
12. As a developer, I want 400 handling for malformed JSON, binding errors, constraint violations and type mismatches, so that the API contract is honored.
13. As a developer, I want a documented tenant-context bootstrap for the unauthenticated event endpoint, so that the tenant interceptor does not block event intake.
14. As a developer, I want a single transaction boundary decision, so that event, voucher and push-task writes are atomic.
15. As a developer, I want an idempotency lock strategy, so that duplicate event pushes do not create duplicate vouchers.
16. As a developer, I want a voucher-number strategy, so that concurrent generation does not collide.
17. As a developer, I want a domain unit-test seam, so that matching, calculation and balance rules are covered by fast tests.
18. As a developer, I want an HTTP integration-test seam, so that the contract and database effects are verified end-to-end.
19. As a developer, I want Testcontainers tests tagged separately, so that the default `mvn test` stays fast.
20. As a developer, I want ADRs for the first-slice, idempotency/numbering and domain-purity decisions, so that later changes do not silently contradict them.
21. As a developer, I want the implementation roadmap recorded, so that I do not forget the order.
22. As a developer, I want the domain vocabulary to stay consistent, so that class names and documents use the same terms.

## Implementation Decisions

### Modules and scope

- Phase 0 touches `common`, `config`, `template/domain`, `voucher/domain`, plus dev/test resources.
- `event`, `account` and the rest of `template`/`voucher` are only scaffolded enough to compile; their business implementation belongs to Phase 1 and Phase 2.
- Domain code depends only on the Java standard library. It must not import Spring, MyBatis or Jackson.

### Dev seed

- The seed is a repeatable migration under a dev-only Flyway location; the production profile must not load it.
- The seed contains one tenant, one MOCK book, a chart of accounts, one account route, one published template and its rules.
- Seed rows use fixed identifiers and idempotent upserts so repeated local starts do not duplicate data.
- Test fixtures are separate from the dev seed; integration tests must not depend on the dev seed file.

### Persistence

- Mapper interfaces are annotated with MyBatis' mapper annotation; SQL lives in XML under the configured mapper location.
- Persistence entities are plain POJOs in the infrastructure layer, not domain records.
- JSON columns are read and written as strings; Jackson parsing and serialization happen at the application/domain boundary.
- There is no MyBatis type handler for domain objects in Phase 0.

### Domain interfaces and value objects

- `TemplateMatcher` takes an event snapshot and a list of candidate templates, and returns matched, conflict or none. It does not query the database.
- `EntryCalculator` takes an event snapshot, a template definition and a subject resolver; it returns calculated entries and totals, or a domain error.
- `BalanceChecker` validates debit/credit equality and the minimum entry count.
- `SubjectResolver` is a domain port for fixed and routed subject lookup; infrastructure implements it.
- Value objects are records: amount item, dimension, match condition, template candidate, template definition, rule definition, calculated entry, calculation result and account reference.
- Cross-module access is limited to public domain types of `template` and `voucher`; no module reads another module's tables directly.

### Tenant context

- The event endpoint is unauthenticated and receives `tenantCode` in the request body.
- The application service resolves the tenant without a tenant context, then sets the tenant context for the rest of the transaction.
- The tenant context is cleared in a `finally` block.
- The `tenant` table is excluded from automatic tenant filtering, so the initial tenant lookup works without context.

### Exceptions and contract

- Domain failures use pure-Java domain exceptions or reason enums defined in the domain package.
- The application service maps domain failures to business exceptions and event statuses.
- The global exception handler additionally maps malformed JSON, binding errors, constraint violations and argument type mismatches to HTTP 400 with `PARAM_INVALID`.

### Idempotency, numbering and transaction

- Event idempotency uses the key `tenant_id + source_system + source_event_no`. Inside the same transaction, the service locks the tenant row with `FOR UPDATE`, then checks and inserts the event.
- Voucher numbers are generated per book and month. The service locks the book row, computes the next sequence with `MAX + 1`, and accepts gaps.
- One event request runs in one transaction. Business outcomes such as `NOT_MATCHED` and `FAILED` commit the event status; unexpected exceptions roll back and the upstream retries with the same event number.

### Schema and documentation

- Phase 0 makes no table changes. `V1__init.sql` remains the authoritative schema.
- The local database must be reset after any V1 change: stop the compose project, remove its volume, and start it again.
- ADRs `0001-event-first`, `0002-idempotency-and-numbering` and `0003-domain-purity` are created after this spec is accepted.
- `GLOSSARY.md` is not created up front. It is created lazily when a term is actually resolved, per the project's domain-doc convention.

## Testing Decisions

- A good test asserts external behavior: domain results, API response shape and database effects. It does not assert private methods or generated SQL.
- Seam 1 is the domain interfaces. `TemplateMatcher`, `EntryCalculator` and `BalanceChecker` are tested with table-driven unit tests derived from the design document's loan and lease examples, including zero amounts, ratio rounding, missing amount items, missing routes and unbalanced entries.
- Seam 2 is the HTTP API. `POST /api/v1/events` and `GET /api/v1/events/{sourceEventNo}` are tested with a Spring Boot application and a Testcontainers MySQL instance. These tests assert HTTP status, `code`, `data.status` and the resulting event, voucher, entry and push-task rows.
- The HTTP seam is the highest seam and is preferred over mapper-level tests. Mapper tests are only added if a query becomes too complex to verify through the API.
- Testcontainers tests are tagged for the `docker` group. The default `mvn test` excludes them; the full run uses `mvn test -Pintegration-tests`.
- Prior art is the existing unit tests for the tenant interceptor, downstream config validator and push adapter registry. Phase 0 establishes the first Spring/Testcontainers integration test in this codebase.

## Out of Scope

- Full implementation of template matching, entry calculation and balance checking (Phase 1).
- Event endpoints and the complete event transaction (Phase 2).
- Config CRUD, login, JWT and permissions (Phase 3).
- Push scheduler, retries, timeout recovery and push monitoring (Phase 4).
- Frontend pages (Phase 5).
- Kingdee and Yonyou adapters (Phase 6).
- Reversal support (Phase 2.5).
- Creating `GLOSSARY.md` before terms are actually resolved.
- Production deployment and production data migration.

## Further Notes

- The temporary roadmap is `docs/业务凭证中台_实现路线图_v0.1.md`; delete it after execution.
- The issue tracker is local Markdown under `.scratch/`, per `AGENTS.md`.
- Reset the local database after V1 changes with `docker compose down -v` followed by `docker compose up -d`.
- This spec covers Phase 0 only. Phase 1 and later get their own specs.
