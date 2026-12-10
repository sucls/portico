# Portico · 统一认证与授权平台

> Portico（门廊）—— 多栋建筑共用的那道入口。对应到系统架构，就是所有业务系统共用的唯一身份入口。

Portico 是一个独立部署的 OAuth 2.1 / OpenID Connect 认证中心，从 `data-manager` 的 SSO 能力中剥离业务代码重构而来，目标是让新系统"注册即可接入"，而不是"改配置、重启、发密钥"。

---

## 1. 能力概览

| 能力 | 说明 |
| --- | --- |
| 统一账号 | 用户、组织、角色、权限码集中管理 |
| 标准协议 | 授权码 + PKCE、客户端凭证、刷新令牌、设备码 |
| OIDC | discovery、JWKS、ID Token、UserInfo、RP-Initiated Logout |
| 联邦登录 | 身份代理（IdP Brokering）：Google / GitHub 等第三方身份源，见 `docs/05-第三方身份源接入设计.md` |
| 应用管理 | 控制台注册应用，密钥仅在创建/重置时展示一次 |
| 访问控制 | 应用级策略（全部用户 / 指定角色 / 指定用户）、IP 白名单 |
| 登录防护 | 验证码策略、失败锁定、登录审计 |
| 令牌治理 | JWT（RS256）、密钥轮换、吊销、内省 |
| 会话治理 | Redis 共享会话、按用户检索、强制下线 |
| 审计 | 登录日志、管理操作日志 |

---

## 2. 快速开始

### 2.1 本地运行

前置：JDK 17、Maven 3.9+、PostgreSQL 14+（推荐 16）、Redis 6+、Node 20+（仅构建控制台需要）。

```bash
# 1) 构建后端
mvn clean install -DskipTests

# 2) 构建管理控制台（产物自动写入 apps/uaa-server/src/main/resources/static/admin）
cd ui && npm install && npm run build && cd ..

# 3) 准备数据库
createdb uaa

# 4) 启动
export DATASOURCE_URL=jdbc:postgresql://localhost:5432/uaa
export DATASOURCE_USERNAME=postgres
export DATASOURCE_PASSWORD=postgres
export UAA_ISSUER=http://localhost:9000
export UAA_JWK_SECRET=dev-only-secret-please-change
java -jar apps/uaa-server/target/uaa-server.jar
```

访问 `http://localhost:9000/admin/`，使用 `admin` / `Admin@12345` 登录（首次登录会提示修改密码）。

控制台包含十个页面：概览、平台（应用门户）、应用管理、身份源、用户管理、角色与权限、组织架构、在线会话、审计日志、签名密钥。

接口文档：登录后访问 `/swagger-ui.html`（OpenAPI JSON 位于 `/v3/api-docs`），生产环境可用 `springdoc.api-docs.enabled=false` 关闭。

### 2.2 容器化运行

```bash
cd deploy
cp .env.example .env      # 修改 UAA_ISSUER、UAA_JWK_SECRET、DB_PASSWORD
docker compose up -d --build
```

### 2.3 验证第三方接入（可选）

`apps/demo-app` 是模拟的业务系统，用来验证“注册 → 登录 → 令牌 → 调用”整条链路。

```bash
# 1) 在控制台「应用管理」注册应用，类型选「服务端 Web」
#    回调地址填 http://localhost:9200/login/oauth2/code/uaa
#    保存创建后仅展示一次的 client_secret

# 2) 启动测试应用
SERVER_PORT=9200 \
UAA_ISSUER=http://localhost:9000 \
UAA_CLIENT_ID=demo-app \
UAA_CLIENT_SECRET=<上一步的密钥> \
java -jar apps/demo-app/target/demo-app.jar
```

打开 `http://localhost:9200/` 并登录，可看到：

- 首页展示认证后的用户与角色（数据全部来自令牌，本应用没有用户库）
- 「令牌与声明」展示全部 claims、ID Token 原文与访问令牌摘要
- `/api/orders` 为 Bearer 保护的接口，无令牌返回 401
- `/api/admin/stats` 要求 `ROLE_ADMIN`，非管理员令牌返回 403
- 「服务间调用」演示 `client_credentials`，需另行配置 `UAA_SERVICE_CLIENT_ID` 与 `UAA_SERVICE_CLIENT_SECRET`（SERVICE 类型客户端）

### 2.4 非 Spring 技术栈怎么接（可选）

`apps/demo-third-party-node` 是给「不用 Spring」的第三方看的参考实现：Node.js 内置模块，零依赖，
把 discovery、PKCE、换令牌、JWKS 验签、userinfo、单点登出全部手写，协议每一步都可见。

```bash
cd apps/demo-third-party-node
cp .env.example .env.local     # 填注册得到的 CLIENT_ID / CLIENT_SECRET
npm start                      # http://localhost:9500
```

注册参数：`redirect_uri` = `http://localhost:9500/callback`，
`post_logout_redirect_uris` = `http://localhost:9500/`，scope 含 `openid profile roles`。
该目录不参与 Maven 构建，换成 Java / Python / Go 时按 `oauth.js` 里的报文改写即可。

Java 团队看 `apps/demo-third-party-java`：Spring Boot（MVC + Thymeleaf），但**没有引 oauth2-client**，
协议照样手写；它参与 Maven 构建，`java -jar` 即可运行。

```bash
mvn -DskipTests -pl apps/demo-third-party-java -am package
apps/demo-third-party-java/start.cmd        # 或 start.sh
```

---

## 3. 工程结构

```
portico/
├── pom.xml                     父 POM（Spring Boot 4.1.0 / Java 17）
├── modules/
│   ├── uaa-common/             统一响应、异常、工具
│   ├── uaa-identity/           实体、仓储、领域服务（无 Web 依赖）
│   ├── uaa-auth/               SAS 配置、登录页、同意页、JWK、会话
│   ├── uaa-admin/              管理 REST API
│   └── uaa-client-starter/     接入 SDK（OAuth2 登录 + 资源服务器）
├── apps/uaa-server/            可执行服务（配置、Flyway、静态资源）
├── apps/demo-app/              第三方接入测试应用（Spring 体系，验证登录、令牌、服务间调用）
├── apps/demo-third-party-node/      非 Spring 技术栈接入示例（Node.js 零依赖，手写 OAuth/OIDC）
├── apps/demo-third-party-java/ 同上，Spring Boot 版（不用 oauth2-client）
├── ui/                         Vue 3 + Element Plus 控制台
├── deploy/                     Docker Compose 与配置样例
└── docs/                       分析、设计、计划、接入指南
```

命名说明：产品名 **Portico**，模块前缀 `uaa`（Unified Authentication & Authorization），包名 `com.cycads.uaa`。

---

## 4. 文档

| 文档 | 内容 |
| --- | --- |
| `docs/01-现状分析与需求.md` | 原系统测绘、代码级问题清单、需求边界 |
| `docs/02-系统设计.md` | 架构、数据模型、安全设计、接口契约、设计权衡 |
| `docs/03-实施计划.md` | 里程碑、任务分解、迁移方案 |
| `docs/04-接入指南.md` | 三种接入形态、配置样例、错误码 |
| `docs/e2e-smoke.sh` | 端到端冒烟脚本（登录 → 授权码 + PKCE → 换令牌 → userinfo） |

---

## 5. 已知约束

1. **公开客户端不签发刷新令牌**：Spring Authorization Server 7 的安全策略。SPA 使用较短访问令牌（默认 30 分钟）并通过 `prompt=none` 静默续期；若必须使用刷新令牌，请采用 BFF 模式（机密客户端）。
2. **PostgreSQL 12 可用但不推荐**：Hibernate 7 最低支持 14，12 仅保证基本功能，生产请使用 14+。
3. **SAS 协议表使用 `text` 列**：`oauth2_authorization*` 的字段类型需为 `text`，PostgreSQL 官方脚本注释已说明；勿改为 `bytea`。
4. **会话序列化使用 JDK 方式**：跨版本滚动升级时旧会话失效，属预期行为。
5. **管理控制台与认证服务同源**：当前为单体部署，管理面通过 `/admin/api/**` + `ROLE_ADMIN` 隔离；后续可拆分。
