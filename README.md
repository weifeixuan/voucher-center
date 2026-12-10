# 业务凭证中台（voucher-center）

多租户的凭证生成系统：接收上游业务系统推送的业务事件，按凭证模板生成凭证和分录，再异步推送给金蝶、用友等财务系统。本系统不代替下游总账，也不做科目余额、期末结转和财务报表。

## 当前状态

| 阶段 | 内容 | 状态 |
|---|---|---|
| Phase 0–2 | 地基、模板/分录领域、事件接入与凭证生成 | 已完成 |
| Phase 3 | 配置管理与认证 | 已完成 |
| Phase 4 | 推送调度、重试与监控 | 已完成 |
| Phase 5A | 登录、事件/凭证查询、推送监控 | 已完成 |
| Phase 5B1/5B2 | 系统与基础配置、模板管理、试算 | 已完成 |
| Phase 6 | 金蝶 K3、用友 NC 真实适配器 | 等下游接口 |

## 文档入口

**设计、接口、原型、ADR、运维和测试文档全部从 [`docs/design/README.md`](docs/design/README.md) 进入。**

## 目录结构

```text
voucher-center
├─ backend/             Java 21 + Spring Boot 3.5 + MyBatis + Flyway
│  └─ src/main/resources/db/
│     ├─ migration/     Flyway 表结构版本（V1–V4）
│     └─ dev/           dev profile 的开发种子数据
├─ frontend/            React 18 + TypeScript + Vite + Ant Design + TanStack Query
├─ docs/
│  ├─ design/           业务、架构、接口、前端、配置设计及原型
│  ├─ adr/              架构决策记录
│  └─ agents/           Agent 约定与编码规范
├─ docker-compose.yml   本地 MySQL
├─ .env.example         本地环境变量模板
└─ GLOSSARY.md          业务术语表
```

## 技术栈

| 层 | 技术 |
|---|---|
| 后端 | Java 21、Spring Boot 3.5.16、Spring Security + JWT、MyBatis 3、Flyway、MySQL 8 |
| 前端 | React 18、TypeScript、Vite 5、Ant Design 5、TanStack Query 5、React Router 6 |
| 测试 | JUnit 5、Mockito、Testcontainers MySQL；Vitest + Testing Library |

## 快速开始

### 1. 准备环境

需要 JDK 21、Maven 3.8+、Node.js 22（npm 10）、Docker 与 Docker Compose。

```powershell
Copy-Item .env.example .env
```

填写 `.env`：

- `MYSQL_ROOT_PASSWORD`：MySQL root 密码。
- `DB_PASSWORD`：应用账号 `voucher` 的密码。
- `JWT_SECRET`：登录令牌签名密钥，至少 32 个字符。
- `MYSQL_PORT`：宿主机端口，默认 3306；本机占用时改成 33060 等。

### 2. 启动 MySQL

```powershell
docker compose up -d
```

数据保存在 Docker 卷 `mysql-data`。需要彻底重建时执行 `docker compose down -v` 后再启动，会删除本地数据。

### 3. 启动后端

在 `backend` 目录，把 `.env` 里的值导入当前终端，并以 `dev` profile 启动：

```powershell
$env:DB_PASSWORD = "<DB_PASSWORD>"
$env:JWT_SECRET = "<JWT_SECRET>"
$env:SPRING_PROFILES_ACTIVE = "dev"
mvn spring-boot:run
```

- 后端监听 `8080`。
- Flyway 自动执行 `db/migration` 下的 `V1`–`V4`。
- `dev` profile 额外执行 `db/dev/R__dev_seed.sql`，创建示例租户、账套、科目、路由、模板，以及两个开发账号：

| 账号 | 密码 | 类型 |
|---|---|---|
| `tenant-admin` | `admin123` | 租户管理员 |
| `platform-admin` | `admin123` | 平台管理员 |

这两个账号只存在于 dev seed，生产环境不会创建。

### 4. 启动前端

在 `frontend` 目录：

```powershell
npm install
npm run dev
```

前端监听 `5173`，`/api` 代理到 `http://localhost:8080`。

### 5. 验证

- 后端健康检查：<http://localhost:8080/actuator/health> 返回 `{"status":"UP"}`。
- 前端：<http://localhost:5173>，用上面的开发账号登录。

## 常用命令

后端（在 `backend` 目录）：

| 命令 | 作用 |
|---|---|
| `mvn test` | 单元测试，默认跳过需要 Docker 的集成测试 |
| `mvn test -Pintegration-tests` | 连同 Testcontainers 集成测试一起运行 |
| `mvn package` | 打包到 `target/` |

前端（在 `frontend` 目录）：

| 命令 | 作用 |
|---|---|
| `npm run typecheck` | TypeScript 类型检查 |
| `npm run lint` | ESLint |
| `npm run test` | Vitest |
| `npm run build` | 类型检查并构建到 `dist/` |
| `npm run format` | Prettier 格式化 |

## 配置说明

后端配置在 `backend/src/main/resources/application.yml`，环境相关配置在 `application-dev.yml`；目前只有 `dev` 显式加载种子数据，生产使用 `prod` profile。

| 环境变量 | 含义 |
|---|---|
| `SPRING_PROFILES_ACTIVE` | `dev` 或 `prod` |
| `DB_URL` | JDBC 地址，默认 `jdbc:mysql://localhost:3306/voucher_center` |
| `DB_USER` | 数据库账号，默认 `voucher` |
| `DB_PASSWORD` | 数据库密码 |
| `JWT_SECRET` | JWT 签名密钥，至少 32 个字符 |

推送相关参数在 `voucher.push` 下：`enabled`、`batch-size`（默认 20）、`timeout-seconds`（默认 300）、`scan-interval-ms`（默认 5000）、`initial-delay-ms`（默认 5000）。

真实下游的连接信息放在 `voucher.platform.books`，按账套编码配置；平台类型以数据库 `acct_book.target_system` 为准。开发和测试可以使用 `MOCK` 账套，它不调用真实系统。

## 生产环境注意事项

- 上游事件接口 `POST /api/v1/events` 和按事件编号查询接口不做认证，**必须通过网络策略限制为上游系统网段**。
- 管理端接口使用 JWT，权限点由后端统一校验，前端只负责隐藏菜单和按钮。
- 生产使用 `prod` profile；启动时会拒绝启用的 `MOCK` 账套。
- 当前 Actuator 只暴露 `health`。
- 表结构变更只通过 Flyway 脚本发布，不手工改表。
