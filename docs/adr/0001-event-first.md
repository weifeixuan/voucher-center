# ADR 0001：先做 event 竖切

Status: accepted

## Context

项目已经有设计文档、表结构和代码骨架，但还没有可运行的业务链路。配置模块（租户、账套、科目、模板）是铺路工作，核心价值在「事件 → 模板 → 分录 → 凭证 → 推送」。

## Decision

先做 `event` 一条竖切：用 dev seed 准备最小配置数据，依次实现 core domain、event 接口、凭证落库和推送任务。配置模块和前端横向后补。

## Consequences

- 最早验证核心业务和设计，而不是先写大量 CRUD。
- 需要一个只进 dev profile 的种子数据。
- 配置模块的完整 CRUD 会晚于核心链路。
