# demo-third-party-java · Spring Boot 接入示例（不用 oauth2-client）

给「用 Spring Boot，但不想（或不能）引入 `spring-boot-starter-oauth2-client`」的第三方参考。
框架只负责 Web：**Spring MVC + 内嵌 Tomcat + Thymeleaf**；授权码交换、PKCE、JWKS 验签、单点登出
全部由 `OAuthClient` 手写，用 JDK 自带的 `HttpClient` 与 `Signature`。

```xml
<!-- 依赖就这两个：没有 oauth2-client，也没有 uaa-client-starter -->
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-web</artifactId>
</dependency>
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-thymeleaf</artifactId>
</dependency>
```

> 什么时候该用 oauth2-client？团队已经在用 Spring Security、只需要标准授权码登录时，用它更省事。
> 需要看清协议、要对接非标准端点、或不想让框架接管过滤器链与会话时，看这个例子更直接。
> 同一份协议的 Node.js 版见 `apps/demo-third-party-node`。

## 1. 注册应用

控制台「应用管理 → 新建」，类型「服务端 Web」：

| 配置项 | 值 |
| --- | --- |
| client_id | `demo-third-party-java` |
| redirect_uri | `http://localhost:9600/callback` |
| post_logout_redirect_uris | `http://localhost:9600/` |
| scopes | `openid profile roles` |

密钥只在创建/重置时返回一次，库内是 BCrypt 摘要。

## 2. 构建与运行

```bash
mvn -DskipTests -pl apps/demo-third-party-java -am package
java -jar apps/demo-third-party-java/target/demo-third-party-java.jar
```

参数走 `application.yml`，全部可被环境变量覆盖（`start.cmd` / `start.sh` 里已填好本机示例值）：

| 配置 | 环境变量 | 默认 |
| --- | --- | --- |
| `server.port` | `PORT` | 9600 |
| `demo.oauth.issuer` | `ISSUER` | http://localhost:9000 |
| `demo.oauth.client-id` | `CLIENT_ID` | demo-third-party-java |
| `demo.oauth.client-secret` | `CLIENT_SECRET` | 空（空即公开客户端，强制 PKCE） |
| `demo.oauth.redirect-uri` | `REDIRECT_URI` | http://localhost:9600/callback |
| `demo.oauth.post-logout-redirect-uri` | `POST_LOGOUT_REDIRECT_URI` | http://localhost:9600/ |
| `demo.oauth.scopes` | — | openid / profile / roles |

打开 <http://localhost:9600>。

## 3. 代码地图

| 文件 | 职责 |
| --- | --- |
| `OAuthProperties.java` | `demo.oauth.*` 配置绑定（含「空密钥即公开客户端」判断） |
| `OAuthClient.java` | 协议全部交互：discovery、授权地址、PKCE、换令牌、JWKS 验签、userinfo、登出地址 |
| `WebController.java` | 五个路由；`HttpSession` 存 state/nonce/verifier 与令牌 |
| `templates/*.html` | Thymeleaf 页面（首页 / 身份 / claims / 错误） |
| `static/app.css` | 样式 |

协议与路由的对应：

| 步骤 | 入口 | 关键点 |
| --- | --- | --- |
| ① 发现 | `OAuthClient.discover()` | `GET {issuer}/.well-known/openid-configuration`，只配 issuer |
| ② 授权 | `GET /login` | 生成 `state`、`nonce`、`code_challenge(S256)` 存会话后 302 |
| ③ 回调 | `GET /callback` | 先比 `state`，再换令牌 |
| ④ 换令牌 | `OAuthClient.exchangeCode()` | 机密客户端 `Authorization: Basic base64(id:secret)`；公开客户端带 `client_id` + `code_verifier` |
| ⑤ 验签 | `OAuthClient.verifyIdToken()` | RS256 + JWKS，再校 `iss/aud/exp/nonce` |
| ⑥ 用户信息 | `GET /userinfo` | `Bearer access_token`，`org` 这类扩展属性只在这里 |
| ⑦ 登出 | `POST /logout` | 本地 `session.invalidate()` → `end_session_endpoint?id_token_hint…` |

## 4. 三处容易踩的地方

1. **JWK 转公钥**：`n` / `e` 是 base64url 大整数，转成 Java 公钥只要三行。

   ```java
   BigInteger modulus  = new BigInteger(1, Base64.getUrlDecoder().decode(n));
   BigInteger exponent = new BigInteger(1, Base64.getUrlDecoder().decode(e));
   PublicKey key = KeyFactory.getInstance("RSA")
           .generatePublic(new RSAPublicKeySpec(modulus, exponent));
   ```

   然后用 `Signature.getInstance("SHA256withRSA")` 验 `header.payload`。
   **只 Base64 解码看 payload 等于没验**，任何人都能伪造 ID Token。

2. **会话固定**：回调成功后调 `request.changeSessionId()`，再清掉临时的 state/nonce/verifier，
   然后把令牌放进会话。否则攻击者可以预置一个 session id 等你登录。

3. **登出要两端都退**：只 `session.invalidate()` 时认证中心会话仍在，下次点登录会静默单点登入。
   必须带上 `id_token_hint` 跳 `end_session_endpoint`，且 `post_logout_redirect_uri` 已登记
   （未登记会得到 `400 invalid_request`）。

## 5. 没有 oauth2-client 时，这些事得自己做

| 事项 | oauth2-client 帮你做的 | 本例怎么做 |
| --- | --- | --- |
| 端点发现 | `issuer-uri` 自动拉元数据 | `discover()` 缓存元数据 |
| 授权请求 | `OAuth2AuthorizationRequestRedirectFilter` | `GET /login` 拼参数后 302 |
| state / nonce / PKCE | 自动生成与校验 | 自己生成、存会话、回调比对 |
| 换令牌 | `OAuth2LoginAuthenticationFilter` | `POST /oauth2/token` |
| ID Token 验签 | `OidcIdTokenDecoderFactory` | JWKS + `Signature` |
| 会话与令牌存储 | `OAuth2AuthorizedClient` | `HttpSession` |
| 登出 | `OidcClientInitiatedLogoutSuccessHandler` | 自己拼 `end_session_endpoint` |

## 6. 常见错误

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 授权后 `400 invalid_request: redirect_uri` | 未登记或与授权时不一致 | 逐字符比对登记值 |
| 换令牌 `invalid_grant` | 授权码过期（5 分钟）、`code_verifier` 不匹配、`redirect_uri` 变了 | 检查会话里的 verifier 是否随 Cookie 丢失 |
| 换令牌 `invalid_client` | 密钥错误或客户端停用 | 控制台重置密钥 |
| 验签失败 / `JWKS 中没有 kid=…` | 认证中心轮换过密钥 | 重新拉 JWKS（`publicKey()` 已按 kid 回源） |
| `iss` 不一致 | `ISSUER` 与浏览器访问地址不同 | issuer 必须是浏览器可达地址 |
| 登出 `400 invalid_request` | `post_logout_redirect_uri` 未登记 | 在应用中登记该地址 |
| 回调 `state 校验失败` | 会话丢失、多实例未共享会话 | 用 Spring Session / Redis，或粘性会话 |

## 7. 多实例部署

`HttpSession` 默认在内存里，回调落到另一台机器会判定 `state` 不匹配。加 `spring-session-data-redis`
即可（与认证中心同一套思路），代码不用改。
