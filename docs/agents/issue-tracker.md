# Issue tracker:本地 Markdown

本仓库的 issue 与 spec 以 Markdown 文件形式存放于 `.scratch/` 下。

## 约定

- 每个功能一个目录:`.scratch/<feature-slug>/`
- spec 文件为 `.scratch/<feature-slug>/spec.md`
- 实现 issue 每个 ticket 一个文件,位于 `.scratch/<feature-slug>/issues/<NN>-<slug>.md`,从 `01` 开始编号,绝不合并成单个 tickets 文件
- triage 状态记录在每个 issue 文件顶部附近的 `Status:` 行(角色字符串见 `triage-labels.md`)
- 评论与对话历史追加到文件底部 `## Comments` 标题之下

## 当某个技能说"发布到 issue tracker"时

在 `.scratch/<feature-slug>/` 下新建一个文件(必要时先创建目录)。

## 当某个技能说"获取相关 ticket"时

读取所引用路径对应的文件。用户通常会直接给出路径或 issue 编号。

## Wayfinding operations

供 `/wayfinder` 使用。**map** 是一个文件,每个 **child** ticket 一个文件。

- **Map**:`.scratch/<effort>/map.md`(存放 Notes / Decisions-so-far / Fog 正文)
- **Child ticket**:`.scratch/<effort>/issues/NN-<slug>.md`,从 `01` 开始编号,问题写入正文。`Type:` 行记录 ticket 类型(`research`/`prototype`/`grilling`/`task`);`Status:` 行记录 `claimed`/`resolved`
- **Blocking**:顶部附近的 `Blocked by: NN, NN` 行。当所列文件全部为 `resolved` 时,该 ticket 解除阻塞
- **Frontier**:扫描 `.scratch/<effort>/issues/`,寻找打开、未阻塞且未被认领的文件,编号最小者优先
- **Claim**:开始任何工作前先设置 `Status: claimed` 并保存
- **Resolve**:在 `## Answer` 标题下追加答案,设置 `Status: resolved`,然后将 context pointer(gist + 链接)追加到 `map.md` 的 Decisions-so-far 中
