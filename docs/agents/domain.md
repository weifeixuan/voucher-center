# 领域文档

工程技能在探索代码库时应如何消费本仓库的领域文档。

## 探索前先阅读

- 仓库根目录的 **`GLOSSARY.md`**,或
- 仓库根目录的 **`GLOSSARY-MAP.md`**(若存在):它指向每个上下文的 `GLOSSARY.md`。阅读与你所涉及主题相关的每个文件
- **`docs/adr/`**:阅读与你要工作的区域相关的 ADR。在多上下文仓库中,还要检查 `src/<context>/docs/adr/` 中上下文级别的决策

如果这些文件不存在,**静默继续**。不要提示缺失,也不要主动建议提前创建。`/domain-modeling` 技能(通过 `/grill-with-docs` 和 `/improve-codebase-architecture` 触达)会在术语或决策真正落地时才惰性创建它们。

## 文件结构

单上下文仓库(大多数仓库):

```
/
├── GLOSSARY.md
├── docs/adr/
│   ├── 0001-event-sourced-orders.md
│   └── 0002-postgres-for-write-model.md
└── src/
```

多上下文仓库(根目录存在 `GLOSSARY-MAP.md`):

```
/
├── GLOSSARY-MAP.md
├── docs/adr/                          ← 全局决策
└── src/
    ├── ordering/
    │   ├── GLOSSARY.md
    │   └── docs/adr/                  ← 上下文专属决策
    └── billing/
        ├── GLOSSARY.md
        └── docs/adr/
```

## 使用词汇表的术语

当输出中命名领域概念(issue 标题、重构提案、假设、测试名称)时,使用 `GLOSSARY.md` 中定义的术语。不要漂移到词汇表明确避免的同义词。

如果所需概念尚不在词汇表中,这是一个信号:要么你在发明项目未使用的语言(重新考虑),要么存在真实的空白(记录给 `/domain-modeling`)。

## 标记 ADR 冲突

如果输出与现有 ADR 矛盾,明确指出来,而不是默默覆盖:

> _与 ADR-0007(event-sourced orders)冲突,但值得重新审视,因为…_
