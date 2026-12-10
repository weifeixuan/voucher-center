# 业务凭证中台（voucher-center）

通用多租户的凭证生成系统：接收上游业务系统推送的业务事件，按凭证模板生成凭证和分录，再推送给金蝶、用友等财务系统。本系统不做总账。

设计与接口文档：

- 《业务凭证中台_业务模型与数据模型设计》
- 《业务凭证中台_架构与方案设计》
- 《业务凭证中台_上游推送接口契约》
- 《业务凭证中台_Phase 5 前端设计》
- 《业务凭证中台_DDL_V1__init》（已放入 `backend/src/main/resources/db/migration/V1__init.sql`）

## 目录结构

```
voucher-center
├─ backend/            后端：Java 21 + Spring Boot 3.5.16 + MyBatis + Flyway
├─ frontend/           前端：React + TypeScript + Vite + Ant Design + TanStack Query
├─ docs/design/        设计文档与 Phase 5 HTML 原型
├─ docker-compose.yml  本地基础设施（MySQL 等），用 Docker 运行
├─ .env.example        本地环境变量的模板
└─ README.md
```

应用在本地构建和运行，MySQL 等基础设施用 Docker 运行。

## 设计文档

| 文档 | 内容 |
|---|---|
| `docs/design/01-业务模型与数据模型设计.md` | 业务模型、14 张表的字段定义、已确认的设计决策 |
| `docs/design/02-架构与方案设计.md` | 技术选型、模块划分与分层规则、核心流程、多租户与安全 |
| `docs/design/03-上游推送接口契约.md` | 上游推送事件接口的请求/响应格式、结果码、上游规则 |
| `docs/design/04-实现路线图.md` | Phase 0–6 的实现顺序和验收标准 |
| `docs/design/05-前端设计.md` | Phase 5 页面、权限、API 契约、前端架构和验收标准 |
| `docs/design/prototype/phase5.html` | Phase 5 可点击 HTML 原型 |

表结构的权威版本是 `backend/src/main/resources/db/migration/V1__init.sql`（Flyway 脚本），设计文档里的表定义仅作说明。

## 环境要求

| 工具 | 版本 | 用途 |
|---|---|---|
| JDK | 21 | 运行后端 |
| Maven | 3.8.8 | 构建后端 |
| Node.js | 22（npm 10） | 构建前端 |
| Docker 与 Docker Compose | 近期版本 | 运行 MySQL |

## 第一次启动

1. 准备环境变量文件：把 `.env.example` 复制为 `.env`，填写各项密码和密钥。

   ```
   cp .env.example .env
   ```

   `JWT_SECRET` 是登录令牌的签名密钥，至少 32 个字符。`DB_PASSWORD` 是后端连接 MySQL 的密码，同时也是 MySQL 里 `voucher` 账号的密码。

2. 启动 MySQL：

   ```
   docker compose up -d
   ```

   数据保存在 Docker 数据卷 `mysql-data` 里，重复启动不会丢数据。

3. 启动后端（在 `backend` 目录）：

   ```
   mvn spring-boot:run
   ```

   环境变量的读取方式与 Docker Compose 不同，启动前需要先把 `.env` 里的值导出到当前终端，或者直接写在命令里，例如（PowerShell）：

   ```
   $env:DB_PASSWORD = "<.env 里的 DB_PASSWORD>"
   $env:JWT_SECRET = "<.env 里的 JWT_SECRET>"
   mvn spring-boot:run
   ```

   后端默认监听 8080 端口。第一次启动时，Flyway 会自动执行建表脚本，创建 14 张表。

4. 启动前端（在 `frontend` 目录）：

   ```
   npm install
   npm run dev
   ```

   前端监听 5173 端口，并把 `/api` 请求转发到本地 8080 端口的后端。

## 验证是否启动成功

打开 <http://localhost:8080/actuator/health>，返回 `"status":"UP"` 表示后端正常。

## 常用命令

后端（在 `backend` 目录）：

| 命令 | 作用 |
|---|---|
| `mvn test` | 编译并运行单元测试。默认不运行需要 Docker 的集成测试 |
| `mvn test -Pintegration-tests` | 连同需要 Docker 的集成测试一起运行 |
| `mvn package` | 打包，产物在 `target` 目录 |

前端（在 `frontend` 目录）：

| 命令 | 作用 |
|---|---|
| `npm run build` | 类型检查并构建，产物在 `dist` 目录 |
| `npm run test` | 运行测试 |
| `npm run lint` | 代码规范检查 |
| `npm run format` | 格式化代码 |

## 配置说明

后端的配置在 `backend/src/main/resources/application.yml`，密码等敏感信息都通过环境变量传入，不写进配置文件：

| 环境变量 | 含义 |
|---|---|
| `DB_URL` | 数据库地址，默认连接本机 3306 端口的 `voucher_center` 库 |
| `DB_USER` | 数据库账号，默认 `voucher` |
| `DB_PASSWORD` | 数据库密码 |
| `JWT_SECRET` | 登录令牌的签名密钥，至少 32 个字符 |

下游平台（金蝶、用友）的接口地址、登录账号和推送重试策略配置在 `application.yml` 的 `voucher.platform.books` 下，按账套编码区分，密码用环境变量引用。平台类型不写在配置里，以数据库 `acct_book.target_system` 为准。开发和测试环境可以使用模拟下游 `MOCK`（在数据库里把账套的 `target_system` 设为 `MOCK`），它不调用真实系统。**生产环境不允许使用 `MOCK`**：以 `prod` 环境启动时，如果数据库里有启用的 `MOCK` 账套，应用会拒绝启动。

## 生产环境部署注意

- 上游推送事件的接口（`/api/v1/events`）目前不做认证。**上线前必须加上网络访问限制**，只允许上游系统所在的网段访问。
- 生产环境使用 `prod` 这个 Spring 环境名称启动，这样才能启用对模拟下游的检查。
