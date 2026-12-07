# Phase 1：核心 domain

Status: ready-for-agent

## Problem Statement

模板匹配、分录计算和平衡校验是凭证生成的基础。它们必须能脱离 Spring 和数据库单测，行为与设计文档一致。Phase 0 只搭了接口和地基；Phase 1 需要把核心 domain 的行为实现完整，并给出可执行的测试矩阵，避免后续 event 模块把业务规则写进 service。

## Solution

在 `template/domain` 和 `voucher/domain` 实现纯 Java 的模板匹配、金额解析、科目解析、辅助核算和平衡校验。用领域单测覆盖设计文档的 loan/lease 示例、零金额、比例舍入、缺失金额项、缺失路由和不平衡分录。domain 不依赖 Spring、MyBatis 或 Jackson。

## User Stories

1. As a developer, I want to match templates by tenant, book, business model, event type and conditions, so that an event selects the right voucher template.
2. As a developer, I want cross-book templates to match any book in the tenant, so that a tenant can share one template when its books use the same platform.
3. As a developer, I want a priority tie to be reported as a conflict, so that ambiguous template configuration is not silently resolved.
4. As a developer, I want ITEM, RATIO, FIXED and BALANCE amount sources, so that every rule type in the design can be calculated.
5. As a developer, I want non-balance entries calculated first and the balance entry last, so that the residual lands on the balance line.
6. As a developer, I want zero-amount entries to be skippable per rule, so that empty entries are not emitted.
7. As a developer, I want fixed subjects and routed subjects, so that templates can use both constant and dimension-driven accounts.
8. As a developer, I want routed subjects to fail with a domain error when the dimension or route is missing, so that configuration gaps are visible.
9. As a developer, I want assist entries generated from dimension values, so that auxiliary accounting is carried into the voucher.
10. As a developer, I want debit/credit balance validation with a minimum entry count, so that invalid vouchers are rejected before persistence.
11. As a developer, I want red-character negative amounts to balance correctly, so that reversal vouchers pass the same checks.
12. As a developer, I want domain errors separate from web exceptions, so that domain code stays framework-free.
13. As a developer, I want table-driven tests derived from the design document's loan and lease examples, so that the calculation is verified against independent numbers.
14. As a developer, I want an AmountItem value object, so that amount items are modeled explicitly instead of as a raw map.
15. As a developer, I want a ratio residual case that lands on the balance line, so that rounding behavior is proven.
16. As a developer, I want an unbalanced case at the calculator seam, so that the calculator/checker separation is explicit.

## Implementation Decisions

### Modules and packages

- Template matching types live in `template/domain`: `TemplateMatcher`, `TemplateMatchInput`, `TemplateCandidate`, `MatchCondition`, `MatchResult`, `DimensionValue`, `TemplateDefinition`, `RuleDefinition`, `AmountSourceType`, `SubjectSourceType`.
- Entry calculation types live in `voucher/domain`: `EntryCalculator`, `EntryCalculationInput`, `CalculatedEntry`, `CalculationResult`, `CalculationError`, `SubjectResolver`, `AccountReference`, `Assist`, `AmountResolver` and its four implementations.
- `EntrySide` lives in `common/enums` because both template rules and voucher entries use it. This avoids a `template → voucher` cycle.
- Domain code depends only on the Java standard library.

### Template matching

- Matching key is tenant, book, business model, event type and conditions.
- `TemplateCandidate.bookId == null` means all books in the tenant; the tenant's books must share a platform, enforced at publish time.
- Multiple matches choose the highest priority; a tie at the highest priority returns `CONFLICT`.

### Entry calculation

- `AmountResolver` is a strategy per amount source: `ItemAmountResolver`, `RatioAmountResolver`, `FixedAmountResolver`, `BalanceAmountResolver`.
- ITEM takes the amount item unchanged; RATIO multiplies and rounds to two decimals; FIXED takes the fixed amount; BALANCE computes the difference after all other entries and rounds to two decimals.
- `SubjectResolver` is a domain port for fixed and routed account lookup.
- Assist mapping is `辅助核算类型 → 维度编码`; the calculator reads the dimension's code and name from `TemplateMatchInput`.
- `skipIfZero` applies to both normal entries and the balance entry.
- Entries are returned sorted by rule line number.

### Balance checking

- `BalanceChecker` validates debit total equals credit total and entry count is at least two.
- Negative (red-character) amounts participate in the same sums.

### Errors

- Calculation failures use `CalculationError`: missing amount item, invalid amount, account not found, route not found, multiple balance rules.
- Balance failures use `BalanceError`: too few entries, unbalanced, invalid amount.
- The application service maps these to business exceptions and event statuses; domain does not import web or Spring classes.

### Current state and remaining work

- Implemented: template matching, four amount resolvers, fixed/routed subjects, assists, balance checking, line ordering, skip-if-zero, and the `AmountItem` value object.
- Tests cover: balance (7 cases), template matching (10 cases), entry calculation (21 cases), and a table-driven examples test (5 cases: loan disbursement, lease commencement, lease rent, ratio residual on the balance line, and unbalanced totals).
- Remaining for Phase 1: none. The template-trial engine location is revisited in Phase 3.

## Testing Decisions

- Good tests assert external behavior at the domain interfaces: `TemplateMatcher.match`, `EntryCalculator.calculate`, `BalanceChecker.check`. They do not assert private methods or persistence.
- Domain unit tests use JUnit 5 and AssertJ only; no Spring context, no database, no mocks of internal collaborators.
- The existing tests are fast and run under the default `mvn test`.
- Success cases are table-driven from the design document's loan and lease examples; the ratio residual and unbalanced cases are covered.

## Out of Scope

- Event API, DTOs, transaction and idempotency (Phase 2).
- Config CRUD, login, JWT and permissions (Phase 3).
- Push scheduler, retries and monitoring (Phase 4).
- Frontend (Phase 5).
- Kingdee and Yonyou adapters (Phase 6).
- Template trial integration and its UI (Phase 3), which may require revisiting where the calculation engine lives.

## Further Notes

- Phase 1 was implemented by direct user instruction before this spec was written; this spec is retrospective and marks the remaining gaps.
- ADRs `0001-event-first`, `0002-idempotency-and-numbering` and `0003-domain-purity` are in `docs/adr/`.
- `GLOSSARY.md` is not created yet; terms follow the design documents until a term is explicitly resolved.
- Phase 0 spec is `.scratch/phase-0-foundation/spec.md`.
