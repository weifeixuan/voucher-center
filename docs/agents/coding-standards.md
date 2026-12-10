# 后端代码规范

## 架构

- `service` 只做 DTO 映射、事务边界、用例级校验和上下文清理；事务注解只加在 `service` 方法。
- `domain` 只做流程编排和领域规则；不依赖其他模块、Spring、MyBatis、Jackson、Jakarta Validation；需要外部类型时定义等价模型。
- 端口定义在消费方 `domain`，适配器放消费方 `infrastructure`；适配器只做委托和模型转换，不写业务规则。
- Controller 校验请求契约；用例级校验在 `service`；领域不变量在 `domain`，用结果对象和错误枚举表达。
- 命名：配置模块 `XxxApplicationService`，跨模块流程 `XxxUseCase`，端口 `XxxPort`，适配器 `XxxAdapter` / `DbXxxRepository`，错误枚举 `XxxError`；新增接口保留 Controller 内嵌请求记录，DTO 仅迁移为独立类；业务命名以 `GLOSSARY.md` 为准。

## 单元测试

- 新增或修改方法必须有单测；改签名或契约同步测试，`mvn test` 全绿。
- 单测 AIR；mock `Mapper` / Port，协作对象用真实实例。
- 一个测试一个行为，`given / when / then`，期望值手算；领域核心 > 编排 > controller；bug 修复先 RED。
- 真库用 Testcontainers MySQL，`@Tag("docker")` 默认排除，`-Pintegration-tests` 才跑。
- 测试类同包镜像，禁平行包；公共基建 `testutil/`，schema 契约测试放根包；集成种子走 Flyway dev seed。

## 验证与提交

- 改完后端：先跑 `mvn test -f backend/pom.xml`；涉接口/DB/Flyway 加 `-Pintegration-tests`。
- 改完前端：先跑 `npm run typecheck`、`lint`、`test`、`build`。
- 全部验证通过后再按 `type(scope): 主题` 提交；一次一件事，不带无关文件；默认不 push。
