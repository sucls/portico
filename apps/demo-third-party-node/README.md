# demo-third-party-node · Node.js 接入示例

假设你们的技术栈不是 Spring：没有 `spring-boot-starter-oauth2-client`，也没有任何 OAuth 库。
本示例用 **Node.js 内置模块**（`http` + `crypto`）把协议每一步手写一遍，**零依赖**，`node server.js` 即可跑。
把 `oauth.js` 里的 HTTP 报文照着搬到 Java Servlet / Python Flask / Go / PHP 就行，协议完全一致。

```
oauth.js     协议交互：discovery → 授权地址 → 换令牌 → ID Token 验签 → userinfo → 登出
server.js    会话与路由：/login /callback /me /userinfo /logout
views.js     页面渲染（纯字符串，无模板引擎）

同一份协议的 Java 版见 `apps/demo-third-party-java`（Servlet + 内嵌 Tomcat），可对照阅读。
```

## 1. 注册应用（在认证中心侧）

控制台「应用管理 → 新建」，或直接调管理 API：

```bash
curl -X POST http://localhost:9000/admin/api/clients \
  -H 'Content-Type: application/json' -b <管理员会话> \
  -d '{
    "clientId": "demo-third-party-node",
    "clientName": "第三方接入示例（Node.js）",
    "clientType": "WEB_SERVER",
    "grantTypes": ["authorization_code", "refresh_token"],
    "authMethods": ["client_secret_basic", "client_secret_post"],
    "redirectUris": ["http://localhost:9500/callback"],
    "postLogoutRedirectUris": ["http://localhost:9500/"],
    "scopes": ["openid", "profile", "roles"],
    "accessPolicy": "ALL"
  }'
```

三处**必须逐字符一致**，否则授权或登出会被拒：

| 配置项 | 本示例值 | 校验方 |
| --- | --- | --- |
| `redirect_uri` | `http://localhost:9500/callback` | 授权端点（`invalid_grant`/`invalid_request`） |
| `post_logout_redirect_uri` | `http://localhost:9500/` | 登出端点（`invalid_request`） |
| `issuer` | `http://localhost:9000` | ID Token 的 `iss`、discovery 的 `issuer` |

`clientSecret` 只在创建（或重置密钥）时返回一次，落库为 BCrypt 摘要，控制台不再显示明文。

## 2. 运行

```bash
cd apps/demo-third-party-node
cp .env.example .env.local      # 填 CLIENT_ID / CLIENT_SECRET
npm start                        # 等价于 node --env-file-if-exists=.env.local server.js
```

打开 <http://localhost:9500>，点「使用统一认证中心登录」。
首页会把 issuer、client_id、redirect_uri、scope 全列出来，方便和登记值比对。

> 前提：认证中心在跑（默认 `http://localhost:9000`），且 `demo-third-party-node` 已注册、状态为「运行中」。

## 3. 协议流程（本例实现的部分）

| 步骤 | 请求 | 关键参数 |
| --- | --- | --- |
| ① 拉元数据 | `GET {issuer}/.well-known/openid-configuration` | 拿到 5 个端点，除 issuer 外不硬编码 |
| ② 授权 | `GET /oauth2/authorize`（302 跳转） | `response_type=code`、`state`、`nonce`、`code_challenge`+`S256` |
| ③ 回调 | `GET /callback?code=…&state=…` | 先比对 `state`，再换令牌 |
| ④ 换令牌 | `POST /oauth2/token` | `grant_type=authorization_code`、`code`、`redirect_uri`、`code_verifier`；机密客户端用 `Authorization: Basic base64(client_id:client_secret)` |
| ⑤ 验签 | 本地 | RS256 + JWKS `kid`，再校 `iss` / `aud` / `exp` / `nonce` |
| ⑥ 用户信息 | `GET /userinfo` | `Authorization: Bearer <access_token>`，扩展属性（如 `org`）只在这里 |
| ⑦ 登出 | `GET /connect/logout` | `id_token_hint`、`post_logout_redirect_uri` |

一段可复制的令牌请求（等价于代码里的 `exchangeCode`）：

```bash
curl -X POST http://localhost:9000/oauth2/token \
  -u 'demo-third-party-node:你的密钥' \
  -d grant_type=authorization_code \
  -d code=授权码 \
  -d redirect_uri=http://localhost:9500/callback \
  -d code_verifier=PKCE原文
```

## 4. 这些细节不要省

- **state**：回调必须与会话里存的值比对，否则就是登录 CSRF。本例存服务端会话，比对失败直接 400。
- **nonce**：发授权请求时带上，验 `id_token` 时比对。缺了它，别人拿到旧 ID Token 就能重放。
- **PKCE**：公开客户端（无密钥，如 SPA、移动端）必须用；机密客户端也建议带上，成本几乎为零。
- **ID Token 验签**：只 `base64` 解码看 payload 等于没验。必须用 JWKS 里的公钥验 RS256 签名，
  再校 `iss`/`aud`/`exp`/`nonce`（`oauth.js#verifyIdToken` 已实现，约 20 行）。
- **令牌只在服务端**：`access_token`/`refresh_token` 不进浏览器 Cookie 或 localStorage，
  浏览器只持有一个不透明会话 Cookie（本例 `TP_SESSION`，HttpOnly + SameSite=Lax）。
- **会话存储**：示例用进程内 Map，多实例部署要换 Redis，否则回调落到别的机器会判定 `state` 不匹配。
- **登出要两端都退**：只清本地会话的话，认证中心会话还在，下次点登录会静默单点登入。
  先清本地，再带 `id_token_hint` 跳 `end_session_endpoint`（本例 `/logout`）。

## 5. 换成你们的技术栈

只依赖三件事：**能发 HTTP 请求**、**能做 SHA-256 与 RSA 验签**、**能存服务端会话**。
对应关系：

| 步骤 | Java（Servlet） | Python | Go |
| --- | --- | --- | --- |
| 拼 URL / 发请求 | `HttpClient` | `urllib` / `requests` | `net/http` |
| PKCE | `MessageDigest.getInstance("SHA-256")` + Base64 URL | `hashlib` + `base64.urlsafe_b64encode` | `crypto/sha256` + `base64.RawURLEncoding` |
| 验签 | `Signature.getInstance("SHA256withRSA")` + JWK 转 `PublicKey` | `cryptography` 的 `load_pem_public_key` | `crypto/rsa` + `crypto/x509` |
| 会话 | `HttpSession` | Flask `session` / Redis | `gorilla/sessions` |

JWK → 公钥的转换是唯一有点门槛的地方：把 `{"kty":"RSA","n":"…","e":"…"}` 里的 `n`/`e`
按 base64url 解码成大整数，再拼成 RSA 公钥即可；Java 可用 `KeyFactory.generatePublic(new RSAPublicKeySpec(n, e))`。

## 6. 常见错误对照

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 回调页 400，`state 校验失败` | 会话 Cookie 丢失 / 回调落到另一实例 | 检查 Cookie 域、多实例会话共享 |
| `invalid_grant` | 授权码过期（默认 5 分钟）、`redirect_uri` 与授权时不一致、`code_verifier` 不对 | 逐项比对登记值 |
| `invalid_client` | client_id 不存在/停用，或密钥错误 | 控制台重置密钥并更新 `.env.local` |
| 回调 401 `invalid_token` | 用错令牌（拿 id_token 当 access_token） | `/userinfo` 只认 access_token |
| 登出 400 `invalid_request` | `post_logout_redirect_uri` 未登记或与展开值不一致 | 在应用里登记该地址 |
| `iss` 不一致 | `ISSUER` 与浏览器访问地址不同（内外网混用） | issuer 必须是浏览器可达地址 |
