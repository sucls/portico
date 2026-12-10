import crypto from 'node:crypto';

/**
 * 与 Portico 认证中心的全部协议交互。
 *
 * 这里**故意不使用任何 OAuth / OIDC 库**：只用 Node 内置的 fetch 与 crypto，
 * 把「拼授权地址 → 换令牌 → 验签 → 取用户信息 → 登出」这几步摊开写，
 * 换成 Java / Python / Go / PHP 时按同样的 HTTP 报文实现即可。
 */

const text = (v) => (v === undefined || v === null ? '' : String(v));

export class OAuthClient {
  /**
   * @param {object} cfg
   * @param {string} cfg.issuer      认证中心地址，唯一必填的端点信息
   * @param {string} cfg.clientId    控制台注册的应用标识
   * @param {string} cfg.clientSecret 机密客户端密钥；公开客户端留空
   * @param {string} cfg.redirectUri 回调地址，必须与登记值逐字符一致
   * @param {string} cfg.postLogoutRedirectUri 登出后回跳地址，须登记在 post_logout_redirect_uris
   * @param {string[]} cfg.scopes    申请范围，OIDC 必须包含 openid
   */
  constructor(cfg) {
    this.issuer = cfg.issuer.replace(/\/+$/, '');
    this.clientId = cfg.clientId;
    this.clientSecret = cfg.clientSecret || '';
    this.redirectUri = cfg.redirectUri;
    this.postLogoutRedirectUri = cfg.postLogoutRedirectUri;
    this.scopes = cfg.scopes?.length ? cfg.scopes : ['openid', 'profile', 'roles'];
    /** @type {any} 缓存 discovery 结果，避免每次请求都去拉元数据 */
    this.metadata = null;
    /** @type {Map<string, any>} 缓存 JWKS，按 kid 索引 */
    this.jwks = new Map();
  }

  /** 是否为公开客户端（无密钥，必须用 PKCE）。 */
  get isPublicClient() {
    return !this.clientSecret;
  }

  /**
   * 读取 OIDC 发现文档。认证中心只要换地址，这里会自动跟着换，
   * 因此除 issuer 外不需要硬编码任何端点。
   */
  async discover() {
    if (this.metadata) return this.metadata;
    const url = `${this.issuer}/.well-known/openid-configuration`;
    const res = await fetch(url, { headers: { accept: 'application/json' } });
    if (!res.ok) {
      throw new Error(`读取 discovery 失败：${res.status} ${url}`);
    }
    const meta = await res.json();
    if (meta.issuer !== this.issuer) {
      // issuer 不一致意味着配置指错了环境，继续下去只会在验签阶段报更晦涩的错
      throw new Error(`discovery 的 issuer（${meta.issuer}）与配置（${this.issuer}）不一致`);
    }
    this.metadata = meta;
    return meta;
  }

  /* ------------------------------------------------------------------ *
   * 1. 授权请求：把浏览器送到认证中心
   * ------------------------------------------------------------------ */

  /** PKCE：code_verifier 是 43~128 位随机串，challenge 为其 SHA-256 的 base64url。 */
  static createPkcePair() {
    const verifier = crypto.randomBytes(32).toString('base64url');
    const challenge = crypto.createHash('sha256').update(verifier).digest('base64url');
    return { verifier, challenge };
  }

  static randomToken(bytes = 24) {
    return crypto.randomBytes(bytes).toString('base64url');
  }

  /**
   * 构造授权地址。
   *
   * state 防 CSRF（回调用它比对会话里存的值），nonce 防令牌重放（会写入 id_token，
   * 验签后必须与本地存的值一致）；PKCE 则保证授权码即使被截获也换不到令牌。
   */
  async authorizeUrl({ state, nonce, codeChallenge }) {
    const meta = await this.discover();
    const url = new URL(meta.authorization_endpoint);
    url.searchParams.set('response_type', 'code');
    url.searchParams.set('client_id', this.clientId);
    url.searchParams.set('redirect_uri', this.redirectUri);
    url.searchParams.set('scope', this.scopes.join(' '));
    url.searchParams.set('state', state);
    url.searchParams.set('nonce', nonce);
    if (codeChallenge) {
      url.searchParams.set('code_challenge', codeChallenge);
      url.searchParams.set('code_challenge_method', 'S256');
    }
    return url.toString();
  }

  /* ------------------------------------------------------------------ *
   * 2. 令牌请求：用授权码换令牌
   * ------------------------------------------------------------------ */

  /**
   * 授权码换令牌。
   *
   * 机密客户端用 HTTP Basic 传递 client_id / client_secret（比放请求体更安全，
   * 不会出现在 URL 与日志里）；公开客户端只传 client_id + code_verifier。
   */
  async exchangeCode({ code, codeVerifier }) {
    const meta = await this.discover();
    const body = new URLSearchParams({
      grant_type: 'authorization_code',
      code,
      redirect_uri: this.redirectUri,
    });
    if (codeVerifier) body.set('code_verifier', codeVerifier);

    const headers = {
      'content-type': 'application/x-www-form-urlencoded',
      accept: 'application/json',
    };
    if (this.isPublicClient) {
      body.set('client_id', this.clientId);
    } else {
      const basic = Buffer.from(`${this.clientId}:${this.clientSecret}`).toString('base64');
      headers.authorization = `Basic ${basic}`;
    }

    const res = await fetch(meta.token_endpoint, { method: 'POST', headers, body });
    const payload = await res.json().catch(() => ({}));
    if (!res.ok) {
      // invalid_grant 多为授权码过期（默认 5 分钟）或 redirect_uri 与授权时不一致
      throw new Error(`换取令牌失败：${res.status} ${payload.error || ''} ${payload.error_description || ''}`);
    }
    return payload;
  }

  /* ------------------------------------------------------------------ *
   * 3. 校验 id_token 与读取用户信息
   * ------------------------------------------------------------------ */

  /**
   * 校验 id_token：签名（RS256 + JWKS）、iss、aud、exp、nonce。
   *
   * 生产环境必须做这几步；只 base64 解码看 payload 等于没验，任何人都能伪造。
   * 返回 payload，便于页面展示 claims。
   */
  async verifyIdToken(idToken, expectedNonce) {
    const [headerB64, payloadB64, signatureB64] = text(idToken).split('.');
    if (!signatureB64) throw new Error('id_token 格式不正确');

    const header = JSON.parse(Buffer.from(headerB64, 'base64url').toString('utf8'));
    const payload = JSON.parse(Buffer.from(payloadB64, 'base64url').toString('utf8'));

    if (header.alg !== 'RS256') throw new Error(`不支持的签名算法：${header.alg}`);

    const key = await this.publicKey(header.kid);
    const ok = crypto.verify(
      'RSA-SHA256',
      Buffer.from(`${headerB64}.${payloadB64}`),
      key,
      Buffer.from(signatureB64, 'base64url'),
    );
    if (!ok) throw new Error('id_token 签名校验失败');

    const meta = await this.discover();
    if (payload.iss !== meta.issuer) throw new Error(`id_token 的 iss 不正确：${payload.iss}`);
    const audiences = Array.isArray(payload.aud) ? payload.aud : [payload.aud];
    if (!audiences.includes(this.clientId)) throw new Error('id_token 的 aud 不包含本应用');
    if (payload.exp * 1000 <= Date.now()) throw new Error('id_token 已过期');
    if (expectedNonce && payload.nonce !== expectedNonce) throw new Error('id_token 的 nonce 不匹配');

    return payload;
  }

  /** 从 JWKS 取对应 kid 的公钥；认证中心轮换密钥后 kid 会变，这里按需回源。 */
  async publicKey(kid) {
    if (!this.jwks.has(kid)) {
      const meta = await this.discover();
      const res = await fetch(meta.jwks_uri, { headers: { accept: 'application/json' } });
      if (!res.ok) throw new Error(`读取 JWKS 失败：${res.status}`);
      const { keys } = await res.json();
      for (const jwk of keys || []) {
        this.jwks.set(jwk.kid, crypto.createPublicKey({ key: jwk, format: 'jwk' }));
      }
      if (!this.jwks.has(kid)) throw new Error(`JWKS 中没有 kid=${kid} 的公钥`);
    }
    return this.jwks.get(kid);
  }

  /** 调 /userinfo 取用户信息（扩展属性如 org 只在这里，不写进令牌）。 */
  async userInfo(accessToken) {
    const meta = await this.discover();
    const res = await fetch(meta.userinfo_endpoint, {
      headers: { authorization: `Bearer ${accessToken}`, accept: 'application/json' },
    });
    if (!res.ok) throw new Error(`读取用户信息失败：${res.status}`);
    return res.json();
  }

  /* ------------------------------------------------------------------ *
   * 4. 登出：先清本地会话，再让认证中心也退出
   * ------------------------------------------------------------------ */

  /**
   * 构造认证中心登出地址（RP-Initiated Logout）。
   *
   * id_token_hint 让认证中心知道是哪个会话要退；post_logout_redirect_uri
   * 必须已登记在该应用的 post_logout_redirect_uris 中，否则返回 400。
   */
  async logoutUrl({ idToken, state }) {
    const meta = await this.discover();
    const endpoint = meta.end_session_endpoint;
    if (!endpoint) throw new Error('认证中心元数据缺少 end_session_endpoint');
    const url = new URL(endpoint);
    if (idToken) url.searchParams.set('id_token_hint', idToken);
    url.searchParams.set('post_logout_redirect_uri', this.postLogoutRedirectUri);
    if (state) url.searchParams.set('state', state);
    return url.toString();
  }
}
