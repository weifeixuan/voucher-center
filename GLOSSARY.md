# 业务凭证中台：术语表

> 用途：统一设计文档、代码、测试和接口里的业务词汇。新增概念先在这里补一条，再写代码。
> 约定：文档和注释用中文术语，类名/字段/测试名用对应的英文或代码名；不要为同一个概念发明同义词。
> 依据：`docs/design/01-业务模型与数据模型设计.md`、`02-架构与方案设计.md`、`03-上游推送接口契约.md`。

## 业务概念

| 中文术语 | 代码名 | 定义 |
|---|---|---|
| 租户 | `Tenant` | 数据与配置的隔离边界；业务表都带 `tenant_id`。 |
| 账套 | `AcctBook` | 一套独立的账；`book_code` 就是下游系统里的账套编码，一个账套只推一个平台。 |
| 平台类型 | `TargetSystem` | `KINGDEE_K3`、`YONYOU_NC`、`MOCK`；以数据库 `acct_book.target_system` 为准。 |
| 业务事件 | `BizEvent` | 上游业务系统推送的一条事实记录，是凭证的唯一来源。 |
| 业务模型 | `BizModel` | 事件上的编码，如 `LOAN`（贷款）、`LEASE`（融资租赁），只用于匹配模板。 |
| 事件类型 | `EventType` | 事件上的动作编码，如 `DISBURSED`（放款）、`REPAY`（还款）。 |
| 金额项 | `AmountItem` | 事件携带的一个金额，如 `PRINCIPAL`（本金）、`INTEREST`（利息），由上游拆好传入。 |
| 维度 | `Dimension` | 事件的上下文，如 `CUSTOMER`（客户）、`PRODUCT`（产品）、`BRANCH`（机构）。 |
| 维度值 | `DimensionValue` | 维度的具体取值，含编码 `code` 和名称 `name`。 |
| 凭证模板 | `VchTemplate` / `TemplateDefinition` | “某个事件类型 + 满足某条件 → 生成哪些分录”的规则集合；版本化，发布后不可改。 |
| 模板版本 | `Template version` | 模板的版本号；已发布版本不可修改，改规则只能发新版本。 |
| 分录规则 | `VchTemplateRule` / `RuleDefinition` | 模板中的一行：借贷方向、科目来源、金额来源、辅助核算。 |
| 科目 | `AcctAccount` | 下游系统里的科目；本系统保存一份清单，用于配置模板和推送前校验。 |
| 科目路由 | `AcctAccountRoute` | “维度值 → 科目”的对照表，如产品 P01 → 个人消费贷本金。 |
| 平衡项 | `Balance` | 借贷差额，用于倒挤；比例计算产生的尾差也落在这里。 |
| 凭证 | `Vch` | 按模板对一次事件计算出的结果，由若干条分录组成，借贷必须平衡。 |
| 分录 | `VchEntry` / `CalculatedEntry` | 凭证的一行；红字金额为负数，方向由 `side` 决定。 |
| 辅助核算 | `Assist` | 分录上的辅助核算项，含类型、编码、名称。 |
| 推送任务 | `PushTask` | 把一张凭证送到下游的一次对接，可重试；推送状态的唯一事实源。 |
| 幂等键 | `IdempotencyKey` | 事件：`tenant + sourceSystem + sourceEventNo`；推送：`requestNo`。 |
| 红字 / 红冲 | `Reversal` | 用负数金额的新凭证红冲原凭证；原凭证状态改为“已冲销”（`REVERSED`），内容不变。 |
| 跨账套模板 | `CrossBookTemplate` | `acct_book_id` 为空、适用租户下所有账套的模板；仅当这些账套平台相同。 |
| 试算 | `Trial calculation` | 用样例事件跑一遍草稿模板，不保存数据，用于发布前检查金额项、维度、科目路由和平衡。 |
| 上游 | `Upstream` | 推送业务事件的业务系统，如 `loan-core`、`lease-core`。 |
| 下游 | `Downstream` | 接收凭证的财务系统：金蝶 K3、用友 NC。 |
| 平台管理员 | `Platform admin` | 不属于任何租户，负责开通/停用租户、创建租户的第一个管理员。 |
| 权限点 | `Permission code` | 由代码定义的页面/操作权限，如 `template:publish`、`push:retry`；完整清单见 `docs/design/07-管理端接口契约.md`。 |
| 查看权限 | `View permission` | 允许查看页面和查询数据，如 `event:view`、`voucher:view`；不包含写操作。 |
| 管理权限 | `Manage permission` | 允许新增、修改、发布、重试等写操作，如 `book:manage`、`template:manage`。 |

## 状态与枚举

| 概念 | 取值 | 说明 |
|---|---|---|
| 事件状态 | `RECEIVED`、`GENERATED`、`NOT_MATCHED`、`FAILED`、`REVERSED` | 已接收、已生成、未匹配、生成失败、已冲销。 |
| 凭证状态 | `GENERATED`、`VOIDED`、`REVERSED`；预留 `DRAFT`、`PENDING_AUDIT`、`AUDITED` | 推送状态不放在凭证上，见 `push_task`。 |
| 推送任务状态 | `PENDING`、`PUSHING`、`SUCCESS`、`FAILED`、`CANCELED` | 推送状态的唯一事实源。 |
| 凭证来源 | `AUTO`、`REVERSAL`、`MANUAL` | 自动生成、人工红冲（预留）、页面录入（预留）。 |
| 借贷方向 | `DEBIT`、`CREDIT` | 借、贷。 |
| 金额来源 | `ITEM`、`RATIO`、`BALANCE`、`FIXED` | 直取金额项、金额项 × 比例、平衡项、固定值。 |
| 科目来源 | `FIXED`、`ROUTE` | 固定科目、按维度路由。 |

## 系统边界

| 做 | 不做 |
|---|---|
| 接收业务事件 | 总账、科目余额表、期末结转、财务报表 |
| 按模板生成凭证和分录 | 出纳、报销、费控等财务自有业务 |
| 把凭证推送给用友 NC、金蝶 K3 | 替代下游财务系统记账 |

本系统**不维护会计期间**；需要时从记账日期推算。

## 用词约定（避免同义词漂移）

- 用「业务事件」指本系统接收的事实；「业务单据」只指上游单据号和类型（`docNo`/`docType`），不要把事件叫成单据。
- 用「凭证」，不用「传票」。
- 用「分录」，不用「明细」。
- 用「账套」，不用「账簿」。
- 用「科目路由」，不用「科目映射」。
- 用「金额项」，不用「金额字段」。
- 用「平台类型」或「下游平台」，不用「系统类型」。
- 动作统一叫「红冲」，结果叫「红字凭证」；设计文档里出现的「冲销」视为同义词，后续逐步统一为「红冲」。状态字段仍叫「已冲销」（`REVERSED`）。
- 业务模型和事件类型的接口同时返回 `code` 与中文 `desc`；前端显示中文，排障和原始报文保留 code。

## 使用方式

- 新增类、测试方法、接口字段时，优先使用上表的代码名。
- 测试方法名用英文 camelCase；`@ParameterizedTest` 的用例显示名可以用中文。
- 文档里引入新业务概念时，先补本表，再写设计。
- 如果发现同一个概念出现两种叫法，先改本表，再全仓库统一。
