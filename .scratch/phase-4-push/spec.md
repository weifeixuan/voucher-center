# Phase 4：推送任务

Status: done

## Problem Statement

Phase 2 已能生成凭证并创建 `PENDING` 推送任务，但系统没有调度器、领取机制、重试策略、超时回收和推送监控接口。凭证无法自动送到 Mock 下游，失败任务也没有可观察、可手动恢复的入口，多实例部署时还可能重复领取同一任务。

## Solution

实现异步推送闭环：定时扫描到期的 `PENDING` 任务，用 `FOR UPDATE SKIP LOCKED` 领取并标记为 `PUSHING`，在数据库事务外调用下游适配器，再记录成功、退避重试或最终失败。超时的 `PUSHING` 任务会被回收。提供租户隔离的推送任务查询和手动重试 API。

## User Stories

1. As a tenant finance user, I want generated vouchers to be pushed automatically, so that I do not need to submit each voucher manually.
2. As a tenant finance user, I want failed pushes to retry with a configured backoff, so that temporary downstream failures recover without intervention.
3. As a tenant finance user, I want exhausted pushes to stop retrying, so that the system does not hammer a broken downstream.
4. As a tenant finance user, I want to see push task status and downstream voucher numbers, so that I can confirm whether a voucher reached the downstream system.
5. As a tenant finance user, I want to see the latest attempt time and error message, so that I can diagnose failures.
6. As a tenant finance user, I want to manually retry a failed push task, so that I can recover after fixing the downstream.
7. As a tenant finance user, I want manual retry to reset the retry budget, so that a recovered task can be processed normally.
8. As a tenant finance user, I want push tasks isolated by tenant, so that I cannot see or retry another tenant's task.
9. As a platform operator, I want multiple application instances to claim disjoint tasks, so that the same voucher is not pushed twice concurrently.
10. As a platform operator, I want crashed `PUSHING` tasks to return to `PENDING`, so that a crashed instance does not strand a task forever.
11. As a platform operator, I want timeout recovery to respect retry limits, so that repeated crashes eventually become visible failures.
12. As a developer, I want retry policy resolved per book with an application default, so that different downstream systems can use different backoff.
13. As a developer, I want the downstream request number to stay unchanged across retries, so that downstream idempotency works.
14. As a developer, I want the latest request and response payload persisted, so that failed pushes are traceable.
15. As a developer, I want push status to remain the single source of truth in `push_task`, so that voucher status does not duplicate it.
16. As a developer, I want the Mock adapter to be used in development, so that the full flow can be verified without a real downstream.
17. As a developer, I want push execution to avoid holding a database transaction during the external call, so that slow downstreams do not exhaust connections.
18. As a developer, I want retry decisions in pure domain code, so that backoff and exhaustion rules are unit-testable.
19. As a developer, I want scheduled dispatch to be disableable in tests, so that integration tests are deterministic.
20. As a developer, I want the push monitoring API verified through HTTP, so that authentication, tenant isolation, persistence and serialization are tested together.
21. As a developer, I want malformed or unsupported task states rejected explicitly, so that manual retry does not corrupt state.
22. As a developer, I want unsupported downstream platforms to fail clearly, so that configuration mistakes are visible.

## Implementation Decisions

### Architecture

- Add a push use case for retry decisions and an application service for scan, claim and execution orchestration.
- Domain owns push status, retry policy and retry decision; it must not depend on Spring, MyBatis, Jackson or Jakarta Validation.
- The push module defines ports for task persistence, voucher payload loading, adapter selection and retry policy lookup; adapters live in infrastructure.
- Existing `VoucherPushAdapter`, `PushResult`, `VoucherPushRequest` and `PushAdapterRegistry` remain the downstream abstraction.
- A scheduled component calls the application service; scheduling can be disabled by property.
- Claiming and result recording use short transactions; downstream calls happen outside a transaction.

### Task state and claiming

- `PENDING` tasks are claimable when `next_retry_time` is null or due.
- Claim query locks rows with `FOR UPDATE SKIP LOCKED`, orders by due time and id, and limits the batch size.
- Claiming increments `attempt_count`, sets `last_attempt_time`, and changes status to `PUSHING`.
- The same `request_no` is kept for every attempt.
- Successful push sets `SUCCESS`, `push_time`, external voucher fields and clears retry time.
- Failed push with retry budget remaining returns to `PENDING` and sets `next_retry_time`.
- Failed push with exhausted budget becomes `FAILED` and clears `next_retry_time`.
- Timeout recovery returns stale `PUSHING` tasks to `PENDING`; tasks that have exhausted the configured retry budget become `FAILED`.
- Manual retry is allowed only for `FAILED` tasks; it resets `attempt_count`, clears the latest error, sets `next_retry_time` to now and returns the task to `PENDING`.

### Retry policy

- A book may define a retry policy; otherwise the application default policy is used.
- `max-retry` means the maximum number of retries after the initial attempt.
- Retry intervals are selected by failed attempt order; when intervals run out, the last interval is reused.
- Retry policy validation happens at startup for configured books and the default policy.
- The retry layer is database-task based; no application-level retry decorator is added.

### Downstream execution

- The application service loads the voucher header and entries, assembles a `VoucherPushRequest`, and resolves the book's `TargetSystem`.
- The request payload is serialized and stored on the push task before or with the result update.
- The response payload stores the adapter result in JSON form.
- Adapter selection is by `TargetSystem`; missing adapters fail the task with a clear platform error.
- The Mock adapter remains the only development downstream and must not be used in production.

### APIs and permissions

- `GET /api/v1/push-tasks` lists tenant-scoped tasks with optional status and book code filters.
- `POST /api/v1/push-tasks/{id}/retry` manually retries a failed task.
- List requires `push:view`; manual retry requires `push:retry`.
- Both permissions are added to the built-in tenant admin role and to tenant provisioning.
- List responses include task id, voucher id and number, book code, status, attempt count, next retry time, external voucher identifiers, latest error and attempt/push times.
- Cross-tenant or missing tasks return not found; invalid state transitions return a conflict.

### Configuration

- Push scheduling uses configurable enabled flag, initial delay, scan interval, batch size and timeout seconds.
- Application default retry policy is configurable under the existing downstream configuration.
- Integration tests disable scheduled dispatch and invoke the application service directly.

## Testing Decisions

- Highest seam for the external flow is the HTTP API plus the push application service invoked directly in integration tests.
- Pure domain tests cover retry interval selection, retry exhaustion, success/failure outcomes and status transition rules.
- Testcontainers MySQL integration tests cover claim locking SQL, event-to-voucher-to-push-task-to-Mock success, monitoring API output, manual retry and timeout recovery.
- Existing event, template and voucher tests remain responsible for their own behavior; push tests only verify push wiring and state changes.
- Prior art is `EventControllerIntegrationTest`, `TenantInterceptorTest` and existing domain unit tests.

## Out of Scope

- Real Kingdee K3 and Yonyou NC adapters.
- Push task history beyond the latest attempt.
- Multi-step downstream submit/audit workflows.
- Push cancellation UI.
- Pagination and operational dashboards.
- Reversal and red-character vouchers.

## Further Notes

- Use glossary terms `PushTask`, `TargetSystem`, `VoucherPushRequest` and `requestNo`.
- Respect ADR 0001, ADR 0002 and ADR 0003.
- Keep the existing `push_task` schema authoritative; no new migration is required unless implementation reveals a missing column.
