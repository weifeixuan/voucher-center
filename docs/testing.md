# 测试指南

## 1. 后端

### 分层

| 类型 | 位置 | 说明 |
|---|---|---|
| 单元测试 | 与被测类同包 | 领域规则、应用服务、Controller 契约；Mapper/Port 用 Mock |
| 集成测试 | 与被测类同包，`@Tag("docker")` | Testcontainers MySQL，跑 Flyway 和真实 SQL |
| 公共基建 | `src/test/java/.../testutil/` | MySQL 容器基类等 |
| Schema 契约 | 根包 | 校验 Flyway 建出的表结构 |

测试类包名必须与被测类一致，不建平行的 `integration/` 包。

### 运行

```powershell
cd backend
mvn test                          # 单元测试；默认排除 docker 标签
mvn test -Pintegration-tests      # 含 Testcontainers 集成测试
```

集成测试需要 Docker 正常运行。首次拉取 MySQL 镜像会较慢；容器在测试结束后自动回收。

### 数据

- 表结构由 `db/migration` 的 Flyway 脚本创建。
- 集成测试使用 `dev` seed 作为公共事实源，不在测试类里重复插入账号等基础数据。
- 测试数据使用独立租户/编码，避免依赖执行顺序。

### 约定

- 新增或修改方法必须补测试。
- 一个测试只验证一个行为，采用 given / when / then。
- 期望值手算，不复制实现逻辑。
- 领域规则优先于编排，编排优先于 Controller。
- bug 修复先写失败用例，再修实现。

后端规范详见 [`docs/agents/coding-standards.md`](agents/coding-standards.md)。

## 2. 前端

```powershell
cd frontend
npm run typecheck
npm run lint
npm run test
npm run build
```

- 页面测试使用 Vitest + Testing Library，API 用 `vi.mock` 替换。
- 测试按 feature 放在页面同目录，如 `features/event/pages/EventListPage.test.tsx`。
- 断言用户可见文案和交互，不断言实现细节。
- 新增列表页至少覆盖：正常数据、空态、权限按钮显隐。

## 3. 提交前检查

后端改动：

```powershell
mvn test -f backend/pom.xml
# 涉及接口、DB、Flyway 时追加
mvn test -Pintegration-tests -f backend/pom.xml
```

前端改动：

```powershell
cd frontend
npm run typecheck
npm run lint
npm run test
npm run build
```

全部通过后再提交；一次提交只做一件事，不夹带无关文件。
