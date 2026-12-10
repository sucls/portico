import http from 'node:http';
import crypto from 'node:crypto';
import { OAuthClient } from './oauth.js';
import { homePage, profilePage, jsonPage, errorPage } from './views.js';

/**
 * 第三方应用接入 Portico 的完整示例（假设你们的技术栈不是 Spring）。
 *
 * 只用 Node 内置模块：http 提供服务、crypto 做 PKCE 与 ID Token 验签，
 * 没有 express、没有 openid-client、没有 passport —— 目的是让协议每一步都看得见。
 *
 * 换成 Java（Servlet）/ Python（Flask）/ Go / PHP 时，照着 oauth.js 里的
 * HTTP 报文重写一遍即可，协议部分完全一致。
 */

const config = {
  port: Number(process.env.PORT || 9500),
  issuer: process.env.ISSUER || 'http://localhost:9000',
  clientId: process.env.CLIENT_ID || 'demo-third-party-node',
  clientSecret: process.env.CLIENT_SECRET || '',
  redirectUri: process.env.REDIRECT_URI || `http://localhost:${process.env.PORT || 9500}/callback`,
  postLogoutRedirectUri: process.env.POST_LOGOUT_REDIRECT_URI || `http://localhost:${process.env.PORT || 9500}/`,
  scopes: (process.env.SCOPES || 'openid profile roles').split(/\s+/).filter(Boolean),
};

const oauth = new OAuthClient(config);

/**
 * 会话存储。示例用进程内 Map；生产请换成 Redis 等共享存储，
 * 否则多实例部署时会话会漂移（回调落到另一台机器就判定 state 不匹配）。
 * @type {Map<string, any>}
 */
const sessions = new Map();
const SESSION_COOKIE = 'TP_SESSION';
const SESSION_TTL_MS = 8 * 60 * 60 * 1000;

const now = () => Date.now();

function newSession() {
  const sid = crypto.randomBytes(24).toString('base64url');
  const session = { sid, createdAt: now(), state: null, nonce: null, verifier: null, tokens: null, claims: null, userInfo: null };
  sessions.set(sid, session);
  return session;
}

function parseCookies(req) {
  const raw = req.headers.cookie || '';
  return raw.split(';').reduce((acc, part) => {
    const idx = part.indexOf('=');
    if (idx > 0) acc[part.slice(0, idx).trim()] = decodeURIComponent(part.slice(idx + 1).trim());
    return acc;
  }, {});
}

function sessionOf(req) {
  const sid = parseCookies(req)[SESSION_COOKIE];
  if (!sid) return null;
  const session = sessions.get(sid);
  if (!session) return null;
  if (now() - session.createdAt > SESSION_TTL_MS) {
    sessions.delete(sid);
    return null;
  }
  return session;
}

function setCookie(res, sid) {
  const parts = [
    `${SESSION_COOKIE}=${sid}`,
    'Path=/',
    'HttpOnly',
    'SameSite=Lax',
    `Max-Age=${Math.floor(SESSION_TTL_MS / 1000)}`,
  ];
  // HTTPS 部署时加 Secure，否则 SameSite=Lax 也挡不住明文链路上的窃取
  if (config.redirectUri.startsWith('https://')) parts.push('Secure');
  res.setHeader('Set-Cookie', parts.join('; '));
}

function clearCookie(res) {
  res.setHeader('Set-Cookie', `${SESSION_COOKIE}=; Path=/; HttpOnly; SameSite=Lax; Max-Age=0`);
}

function redirect(res, location) {
  res.writeHead(302, { location });
  res.end();
}

function html(res, body, status = 200) {
  res.writeHead(status, { 'content-type': 'text/html; charset=utf-8', 'cache-control': 'no-store' });
  res.end(body);
}

function json(res, data, status = 200) {
  res.writeHead(status, { 'content-type': 'application/json; charset=utf-8', 'cache-control': 'no-store' });
  res.end(JSON.stringify(data, null, 2));
}

/** 定时清理过期会话，示例里够用。 */
setInterval(() => {
  for (const [sid, s] of sessions) {
    if (now() - s.createdAt > SESSION_TTL_MS) sessions.delete(sid);
  }
}, 60 * 1000).unref();

/* ---------------------------------------------------------------------- *
 * 路由
 * ---------------------------------------------------------------------- */

const server = http.createServer(async (req, res) => {
  const url = new URL(req.url, `http://${req.headers.host}`);
  try {
    if (req.method === 'GET' && url.pathname === '/health') {
      return json(res, { status: 'UP' });
    }

    if (req.method === 'GET' && url.pathname === '/') {
      const session = sessionOf(req);
      if (!session?.claims) return html(res, homePage(config));
      return html(res, profilePage({ claims: session.claims, userInfo: session.userInfo || {}, tokens: session.tokens || {}, config }));
    }

    // 1) 发起登录：生成 state / nonce / PKCE，把浏览器送到认证中心
    if (req.method === 'GET' && url.pathname === '/login') {
      const session = sessionOf(req) || newSession();
      const { verifier, challenge } = OAuthClient.createPkcePair();
      session.state = OAuthClient.randomToken(16);
      session.nonce = OAuthClient.randomToken(16);
      session.verifier = verifier;
      session.createdAt = now();
      sessions.set(session.sid, session);
      setCookie(res, session.sid);

      const target = await oauth.authorizeUrl({ state: session.state, nonce: session.nonce, codeChallenge: challenge });
      console.log('[1/4] 302 → 授权端点（携带 state / nonce / code_challenge）');
      return redirect(res, target);
    }

    // 2) 回调：校验 state → 换令牌 → 验签 → 取用户信息
    if (req.method === 'GET' && url.pathname === '/callback') {
      const session = sessionOf(req);
      const error = url.searchParams.get('error');
      if (error) {
        return html(res, errorPage(`认证中心返回错误：${error}`, url.searchParams.get('error_description'), config), 400);
      }
      const code = url.searchParams.get('code');
      const state = url.searchParams.get('state');
      if (!session || !session.state) {
        return html(res, errorPage('会话不存在或已过期', '回调时找不到发起登录时的会话，通常是 Cookie 丢失', config), 400);
      }
      if (!code || state !== session.state) {
        return html(res, errorPage('state 校验失败', `期望 ${session.state}，实际 ${state}`, config), 400);
      }

      const tokens = await oauth.exchangeCode({ code, codeVerifier: session.verifier });
      console.log('[2/4] 授权码换令牌成功：scope=%s 有效期=%s 秒', tokens.scope, tokens.expires_in);

      const claims = await oauth.verifyIdToken(tokens.id_token, session.nonce);
      console.log('[3/4] ID Token 验签通过：sub=%s iss=%s', claims.sub, claims.iss);

      let userInfo = {};
      try {
        userInfo = await oauth.userInfo(tokens.access_token);
        console.log('[4/4] /userinfo 返回：%o', userInfo);
      } catch (e) {
        // 没有 openid 之外的信息也能登录，这里不阻断
        console.warn('读取 userinfo 失败：', e.message);
      }

      // 换新会话，防会话固定；state/nonce/verifier 用完即弃
      sessions.delete(session.sid);
      const fresh = newSession();
      Object.assign(fresh, { tokens, claims, userInfo });
      setCookie(res, fresh.sid);
      return redirect(res, '/');
    }

    if (req.method === 'GET' && url.pathname === '/me') {
      const session = sessionOf(req);
      if (!session?.claims) return redirect(res, '/login');
      return html(res, jsonPage('ID Token claims', session.claims, config));
    }

    if (req.method === 'GET' && url.pathname === '/userinfo') {
      const session = sessionOf(req);
      if (!session?.tokens) return redirect(res, '/login');
      const info = await oauth.userInfo(session.tokens.access_token);
      session.userInfo = info;
      return html(res, jsonPage('UserInfo 响应', info, config));
    }

    // 3) 登出：清本地会话 + 跳认证中心登出（RP-Initiated Logout）
    if ((req.method === 'POST' || req.method === 'GET') && url.pathname === '/logout') {
      const session = sessionOf(req);
      const idToken = session?.tokens?.id_token;
      if (session) sessions.delete(session.sid);
      clearCookie(res);
      const target = await oauth.logoutUrl({ idToken, state: OAuthClient.randomToken(8) });
      console.log('[logout] 302 → end_session_endpoint（携带 id_token_hint）');
      return redirect(res, target);
    }

    if (req.method === 'GET' && url.pathname === '/favicon.ico') {
      res.writeHead(204);
      return res.end();
    }

    html(res, errorPage('页面不存在', url.pathname, config), 404);
  } catch (e) {
    console.error('接入流程异常：', e);
    html(res, errorPage(e.message || '未知错误', String(e.stack || '').split('\n')[1]?.trim(), config), 500);
  }
});

server.listen(config.port, () => {
  console.log(`第三方接入示例已启动：http://localhost:${config.port}`);
  console.log(`  issuer            = ${config.issuer}`);
  console.log(`  client_id         = ${config.clientId}`);
  console.log(`  客户端类型         = ${config.clientSecret ? '机密（client_secret_basic）' : '公开（PKCE）'}`);
  console.log(`  redirect_uri      = ${config.redirectUri}`);
  console.log(`  post_logout_uri   = ${config.postLogoutRedirectUri}`);
});
