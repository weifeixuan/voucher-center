# ADR 0003：domain 纯度与共享类型

Status: accepted

## Context

模板匹配、金额解析、平衡校验是业务核心，必须能脱离 Spring 和数据库单测。模板规则与凭证分录都会用到借贷方向。

## Decision

- `domain` 只依赖 Java 标准库，不 import Spring、MyBatis、Jackson。
- domain 失败用纯 Java 异常或原因枚举；application service 转成 `BizException` 和契约状态。
- `EntrySide` 放在 `common.enums`，作为模板和凭证共享的内核类型。
- 模板定义（`TemplateDefinition`、`RuleDefinition`、来源枚举）放在 `template/domain`；`voucher` 可以依赖 `template`，反向不允许。

## Consequences

- domain 单测快，不启动容器或数据库。
- 新增共享概念时先判断放 `common` 还是某个模块的公开 domain 类型，避免依赖成环。
