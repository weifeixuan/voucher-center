## Agent skills

> Agent 技能配置。以下是本仓库各技能所依赖的约定;技能执行时请遵循下面各小节(特殊关键词如标签名、文件路径、代码标识符保留原文)。

### Issue tracker

本仓库的 issue 与 spec 以 Markdown 文件存放于 `.scratch/<feature>/` 下,每个功能一个目录。详见 `docs/agents/issue-tracker.md`。

### Triage labels

五个标准的 triage 角色(`needs-triage`、`needs-info`、`ready-for-agent`、`ready-for-human`、`wontfix`),记录在每个 issue 文件顶部的 `Status:` 行。详见 `docs/agents/triage-labels.md`。

### Domain docs

单上下文布局:仓库根部一个 `GLOSSARY.md`,加上 `docs/adr/` 存放决策记录。详见 `docs/agents/domain.md`。

### Backend coding standards

编写或修改 `backend/` 代码前,必须阅读并遵循 `docs/agents/coding-standards.md`。
