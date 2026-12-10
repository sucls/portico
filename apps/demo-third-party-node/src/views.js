const esc = (v) =>
  String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

const layout = (title, body) => `<!doctype html>
<html lang="zh-CN">
<head>
  <meta charset="utf-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1" />
  <title>${esc(title)}</title>
  <style>
    :root { --ink:#0f172a; --muted:#64748b; --line:#e6ecf5; --brand:#1d4ed8; --bg:#f5f7fb; }
    * { box-sizing: border-box; }
    body { margin:0; background:var(--bg); color:var(--ink);
      font: 14px/1.65 -apple-system, "Segoe UI", "Microsoft YaHei", sans-serif; }
    .wrap { max-width: 880px; margin: 40px auto; padding: 0 20px; }
    .topbar { display:flex; align-items:center; justify-content:space-between; margin-bottom:24px; }
    .brand { display:flex; gap:12px; align-items:center; }
    .mark { width:38px; height:38px; border-radius:10px; background:var(--brand); color:#fff;
      display:grid; place-items:center; font-weight:700; }
    .brand-title { font-size:16px; font-weight:600; }
    .brand-sub { font-size:12px; color:var(--muted); }
    .card { background:#fff; border:1px solid var(--line); border-radius:14px; padding:24px;
      box-shadow: 0 1px 2px rgba(15,23,42,.04); }
    .card + .card { margin-top:16px; }
    h1 { font-size:22px; margin:0 0 6px; }
    h2 { font-size:15px; margin:0 0 12px; }
    p { margin:0 0 10px; }
    .muted { color:var(--muted); }
    .btn { display:inline-block; border:0; border-radius:9px; padding:10px 18px; cursor:pointer;
      background:var(--brand); color:#fff; font-size:14px; text-decoration:none; }
    .btn.ghost { background:#fff; color:var(--ink); border:1px solid var(--line); }
    table { width:100%; border-collapse:collapse; }
    th, td { text-align:left; padding:8px 10px; border-bottom:1px solid var(--line); vertical-align:top; }
    th { width:190px; color:var(--muted); font-weight:500; }
    code, .mono { font-family: ui-monospace, "Cascadia Code", Consolas, monospace; font-size:12.5px; }
    .chip { display:inline-block; padding:2px 9px; border-radius:999px; background:#e8f0fe;
      color:var(--brand); font-size:12px; margin:0 6px 6px 0; }
    .kv { word-break: break-all; }
    pre { background:#0b1220; color:#dbe5f5; padding:14px; border-radius:10px; overflow:auto;
      font-size:12.5px; line-height:1.6; }
    .step { color:var(--muted); font-size:12.5px; }
    .alert { border-radius:10px; padding:12px 14px; margin-bottom:16px; font-size:13px; }
    .alert.err { background:#fef2f2; color:#991b1b; border:1px solid #fecaca; }
    .alert.ok { background:#f0fdf4; color:#166534; border:1px solid #bbf7d0; }
    .row { display:flex; gap:10px; flex-wrap:wrap; align-items:center; }
  </style>
</head>
<body><div class="wrap">
  <div class="topbar">
    <div class="brand">
      <div class="mark">T</div>
      <div>
        <div class="brand-title">第三方接入示例</div>
        <div class="brand-sub">Node.js 零依赖 · 手写 OAuth 2.1 / OIDC</div>
      </div>
    </div>
    ${body.logoutForm || ''}
  </div>
  ${body.html}
</div></body></html>`;

/** 未登录首页：一句话说明 + 登录按钮。 */
export function homePage(config) {
  return layout('第三方接入示例', {
    html: `
    <div class="card">
      <h1>尚未登录</h1>
      <p class="muted">本应用没有自己的账号体系，点击下方按钮跳到 Portico 统一认证中心完成登录，
      回调后用授权码换取令牌，再建立本地会话。</p>
      <p class="step">authorization_endpoint → 授权码 → token_endpoint → id_token / access_token</p>
      <div class="row" style="margin-top:16px">
        <a class="btn" href="/login">使用统一认证中心登录</a>
      </div>
    </div>
    <div class="card">
      <h2>当前接入参数</h2>
      <table>
        <tr><th>issuer</th><td class="mono kv">${esc(config.issuer)}</td></tr>
        <tr><th>client_id</th><td class="mono">${esc(config.clientId)}</td></tr>
        <tr><th>客户端类型</th><td>${config.clientSecret ? '机密客户端（client_secret_basic）' : '公开客户端（PKCE）'}</td></tr>
        <tr><th>redirect_uri</th><td class="mono kv">${esc(config.redirectUri)}</td></tr>
        <tr><th>post_logout_redirect_uri</th><td class="mono kv">${esc(config.postLogoutRedirectUri)}</td></tr>
        <tr><th>scope</th><td class="mono">${esc(config.scopes.join(' '))}</td></tr>
      </table>
    </div>`,
  });
}

/** 已登录首页：身份 + 令牌粗览 + 下一步操作。 */
export function profilePage({ claims, userInfo, tokens, config }) {
  const roles = Array.isArray(claims.roles) ? claims.roles : [];
  const expiresIn = Math.max(0, Math.round((claims.exp * 1000 - Date.now()) / 1000));
  const logoutForm = `
    <form method="post" action="/logout">
      <button class="btn ghost" type="submit">退出登录</button>
    </form>`;
  return layout('第三方接入示例', {
    logoutForm,
    html: `
    <div class="alert ok">登录成功：身份来自认证中心签发的 ID Token，本应用只保存令牌与会话，不保存密码。</div>
    <div class="card">
      <h1>${esc(claims.name || claims.username || claims.sub)}</h1>
      <p class="muted">${esc(claims.username || claims.sub)} ·
        ${roles.map((r) => `<span class="chip">${esc(r)}</span>`).join('') || '<span class="muted">无角色</span>'}
      </p>
      <div class="row" style="margin-top:14px">
        <a class="btn ghost" href="/me">查看原始 claims</a>
        <a class="btn ghost" href="/userinfo">调用 /userinfo</a>
      </div>
    </div>
    <div class="card">
      <h2>本次登录结果</h2>
      <table>
        <tr><th>sub</th><td class="mono">${esc(claims.sub)}</td></tr>
        <tr><th>uid</th><td class="mono">${esc(claims.uid ?? '-')}</td></tr>
        <tr><th>org</th><td class="mono">${esc(userInfo.org ?? '-')}</td></tr>
        <tr><th>authorities</th><td class="mono kv">${esc((claims.authorities || []).join(', ') || '-')}</td></tr>
        <tr><th>令牌有效期</th><td>ID Token 剩余 ${expiresIn} 秒；access_token 类型 ${esc(tokens.token_type || 'Bearer')}</td></tr>
        <tr><th>scope</th><td class="mono">${esc(tokens.scope || config.scopes.join(' '))}</td></tr>
        <tr><th>refresh_token</th><td>${tokens.refresh_token ? '已签发（本例未演示刷新，见 README）' : '未签发'}</td></tr>
      </table>
    </div>`,
  });
}

/** 展示任意 JSON（claims / userinfo）。 */
export function jsonPage(title, data, config) {
  return layout(title, {
    html: `
    <div class="card">
      <h1>${esc(title)}</h1>
      <p class="muted">以下是认证中心返回的原始内容，接入方按需取用其中的字段。</p>
      <pre>${esc(JSON.stringify(data, null, 2))}</pre>
      <div class="row" style="margin-top:8px"><a class="btn ghost" href="/">返回</a></div>
    </div>`,
  });
}

/** 错误页：把协议层的失败原因原样展示，便于对接排查。 */
export function errorPage(message, detail, config) {
  return layout('接入出错', {
    html: `
    <div class="alert err">${esc(message)}</div>
    <div class="card">
      <h1>排查建议</h1>
      <table>
        <tr><th>redirect_uri</th><td class="mono kv">${esc(config.redirectUri)}</td></tr>
        <tr><th>issuer</th><td class="mono kv">${esc(config.issuer)}</td></tr>
        <tr><th>原始响应</th><td class="mono kv">${esc(detail || '-')}</td></tr>
      </table>
      <p class="muted" style="margin-top:12px">回调地址必须与登记值逐字符一致；授权码 5 分钟内有效；
        state 不匹配通常是会话 Cookie 丢失。</p>
      <div class="row" style="margin-top:8px"><a class="btn ghost" href="/">返回首页</a></div>
    </div>`,
  });
}
