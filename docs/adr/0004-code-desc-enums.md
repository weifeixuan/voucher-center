# ADR 0004：业务模型与事件类型使用 code + desc

Status: accepted

## Context

业务模型和事件类型由上游按约定编码传入，数据库只适合保存稳定 code。但页面和排障信息如果只显示 `LOAN`、`DISBURSED`，财务人员和前端都需要额外维护一套中文映射；如果只返回中文，又会丢失稳定标识。

## Decision

- 数据库继续保存 `biz_model_code`、`event_type_code`。
- 后端用 `BizModel`、`EventType` 枚举约束 code，并为每个 code 定义中文 `desc`。
- 接口同时返回 code 与 desc，例如 `bizModel` / `bizModelDesc`、`eventType` / `eventTypeDesc`。
- 前端列表和详情显示 desc；筛选下拉显示中文、提交 code；原始报文保留 code。
- 未识别的 code 返回 `PARAM_INVALID`，不做静默兜底。

## Consequences

- 前端不再手写业务模型、事件类型中文映射。
- 新增 code 必须同步枚举、模板配置和测试，不能只改数据库或上游。
- 接口契约多一个 desc 字段，但保留 code，排障和下游对接不受影响。
