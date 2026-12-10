/* ================= 数据 ================= */
const APPS = [
  { id:'oa',     name:'协同办公平台', desc:'流程审批、公文流转、会议与日程管理', code:'OA',   status:'on',    color:'blue',
    icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="4" width="18" height="17" rx="2"/><path d="M8 2v4M16 2v4M3 9h18M8 14h3M8 17h6"/></svg>' },
  { id:'bi',     name:'数据中台报表', desc:'经营指标看板、自定义报表与数据订阅', code:'BI',   status:'on',    color:'teal',
    icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 21V8l6-4v17M9 21V11l6-3v13M15 21v-8l6 3v5M3 21h18"/></svg>' },
  { id:'crm',    name:'CRM 客户管理', desc:'客户线索、商机跟进与合同全生命周期', code:'CRM',  status:'on',    color:'amber',
    icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17 21v-2a4 4 0 00-4-4H7a4 4 0 00-4 4v2"/><circle cx="10" cy="7" r="4"/><path d="M21 21v-2a4 4 0 00-3-3.87M16 3.13a4 4 0 010 7.75"/></svg>' },
  { id:'ops',    name:'运维监控平台', desc:'主机 / 中间件 / 业务链路实时监控告警', code:'OPS',  status:'on',    color:'blue',
    icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M22 12h-4l-3 9L9 3l-3 9H2"/></svg>' },
  { id:'doc',    name:'文档协作平台', desc:'团队知识库、在线协作文档与版本管理', code:'DOC',  status:'on',    color:'teal',
    icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/><path d="M14 2v6h6M9 13h6M9 17h6"/></svg>' },
  { id:'hr',     name:'人力资源系统', desc:'组织架构、考勤假期与薪酬绩效管理', code:'HR',   status:'maint', color:'amber',
    icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M17 21v-2a4 4 0 00-4-4H5a4 4 0 00-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M19 8v6M22 11h-6"/></svg>' },
  { id:'fin',    name:'财务管理系统', desc:'预算管控、费用报销与凭证入账', code:'FIN',  status:'on',    color:'blue',
    icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M9 9.5h6M9 12.5h6M12 7v2.5M12 12.5V17M9.5 15.5L12 17l2.5-1.5"/></svg>' },
  { id:'gw',     name:'API 网关控制台', desc:'接口路由、限流策略与访问凭证签发', code:'GW',   status:'on',    color:'teal',
    icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="5" cy="12" r="2.2"/><circle cx="19" cy="6" r="2.2"/><circle cx="19" cy="18" r="2.2"/><path d="M7 11l10-4M7 13l10 4"/></svg>' },
];

const USERS = [
  { u:'zhang.wei',   n:'张伟',   org:'研发中心',   role:'系统管理员', mfa:true,  st:'启用' },
  { u:'li.na',       n:'李娜',   org:'研发中心',   role:'应用管理员', mfa:true,  st:'启用' },
  { u:'wang.fang',   n:'王芳',   org:'数据平台部', role:'安全审计员', mfa:true,  st:'启用' },
  { u:'liu.yang',    n:'刘洋',   org:'运维部',     role:'普通用户',   mfa:false, st:'启用' },
  { u:'chen.jie',    n:'陈杰',   org:'安全合规部', role:'安全审计员', mfa:true,  st:'启用' },
  { u:'zhao.min',    n:'赵敏',   org:'综合管理部', role:'普通用户',   mfa:false, st:'禁用' },
  { u:'sun.qiang',   n:'孙强',   org:'运维部',     role:'应用管理员', mfa:true,  st:'启用' },
  { u:'zhou.ting',   n:'周婷',   org:'研发中心',   role:'普通用户',   mfa:false, st:'启用' },
  { u:'wu.jun',      n:'吴军',   org:'数据平台部', role:'普通用户',   mfa:true,  st:'启用' },
  { u:'zheng.xue',   n:'郑雪',   org:'安全合规部', role:'普通用户',   mfa:false, st:'禁用' },
];

const LOGS = [
  { t:'2026-12-10 09:58:12', u:'zhang.wei',  ev:'登录成功',   app:'统一认证中心', ip:'10.12.3.41',   r:'成功' },
  { t:'2026-12-10 09:55:03', u:'li.na',      ev:'登录成功',   app:'数据中台报表', ip:'10.12.3.87',   r:'成功' },
  { t:'2026-12-10 09:51:47', u:'unknown',    ev:'密码错误',   app:'统一认证中心', ip:'203.0.113.66', r:'失败' },
  { t:'2026-12-10 09:48:30', u:'wang.fang',  ev:'SSO 授权',   app:'CRM 客户管理', ip:'10.12.4.12',   r:'成功' },
  { t:'2026-12-10 09:44:15', u:'sun.qiang',  ev:'登录成功',   app:'运维监控平台', ip:'10.12.5.23',   r:'成功' },
  { t:'2026-12-10 09:40:02', u:'zhou.ting',  ev:'MFA 验证',   app:'统一认证中心', ip:'10.12.3.102',  r:'成功' },
  { t:'2026-12-10 09:36:58', u:'chen.jie',   ev:'SSO 授权',   app:'文档协作平台', ip:'10.12.4.35',   r:'成功' },
  { t:'2026-12-10 09:33:21', u:'liu.yang',   ev:'异地登录拦截', app:'统一认证中心', ip:'198.51.100.9', r:'拒绝' },
  { t:'2026-12-10 09:29:44', u:'wu.jun',     ev:'登录成功',   app:'数据中台报表', ip:'10.12.6.77',   r:'成功' },
  { t:'2026-12-10 09:25:10', u:'zhao.min',   ev:'账号已禁用', app:'统一认证中心', ip:'10.12.7.19',   r:'拒绝' },
  { t:'2026-12-10 09:20:37', u:'zhang.wei',  ev:'重置用户密码', app:'统一认证中心', ip:'10.12.3.41',   r:'成功' },
  { t:'2026-12-10 09:15:52', u:'li.na',      ev:'登录成功',   app:'协同办公平台', ip:'10.12.3.87',   r:'成功' },
  { t:'2026-12-10 09:11:08', u:'unknown',    ev:'密码错误',   app:'统一认证中心', ip:'203.0.113.66', r:'失败' },
  { t:'2026-12-10 09:06:33', u:'sun.qiang',  ev:'SSO 授权',   app:'API 网关控制台', ip:'10.12.5.23',   r:'成功' },
  { t:'2026-12-10 09:01:19', u:'zheng.xue',  ev:'账号已禁用', app:'统一认证中心', ip:'10.12.7.55',   r:'拒绝' },
  { t:'2026-12-10 08:56:44', u:'wu.jun',     ev:'MFA 验证',   app:'统一认证中心', ip:'10.12.6.77',   r:'成功' },
];

const NOTIFS = [
  { t:'10 分钟前', text:'检测到 2 次失败登录尝试，来源 IP 203.0.113.66 已自动加入临时黑名单', unread:true,  c:'red' },
  { t:'32 分钟前', text:'人力资源系统（HR）计划于今晚 22:00-23:00 进行例行维护', unread:true,  c:'amber' },
  { t:'1 小时前',  text:'角色「安全审计员」权限策略已更新，新增审计日志导出权限', unread:true,  c:'blue' },
  { t:'3 小时前',  text:'本周认证服务可用性 99.98%，无 P1 级故障', unread:false, c:'green' },
  { t:'昨天',      text:'新增接入应用「API 网关控制台」，默认启用 SSO 授权码模式', unread:false, c:'teal' },
];

const ROLES = [
  { n:'系统管理员', d:'拥有平台全部管理权限，负责用户、应用与安全策略配置', cnt:2,  perms:['user:*','app:*','role:*','audit:read','config:*'] },
  { n:'安全审计员', d:'只读访问审计日志与登录记录，可导出合规报告',           cnt:2,  perms:['audit:read','audit:export','security:read'] },
  { n:'应用管理员', d:'管理接入应用配置、授权关系与客户端凭证',             cnt:2,  perms:['app:read','app:write','app:secret'] },
  { n:'普通用户',   d:'仅可访问被授权的应用，可维护个人资料与密码',          cnt:96, perms:['profile:read','profile:write'] },
];

const STATUS_TEXT = { on:'运行中', maint:'维护中', off:'已下线' };

/* ================= 工具 ================= */
const $  = s => document.querySelector(s);
const $$ = s => [...document.querySelectorAll(s)];
const iconColor = c => ({ blue:'i-blue', teal:'i-teal', amber:'i-amber', red:'i-red' }[c] || 'i-blue');

function toast(msg, type='ok'){
  const icons = {
    ok:'<svg viewBox="0 0 24 24" fill="none" stroke="#0d9488" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><path d="M8.5 12.5l2.5 2.5 4.5-5"/></svg>',
    warn:'<svg viewBox="0 0 24 24" fill="none" stroke="#d97706" stroke-width="2" stroke-linecap="round"><path d="M12 3l10 18H2z"/><path d="M12 10v4M12 17.5v.01"/></svg>',
    error:'<svg viewBox="0 0 24 24" fill="none" stroke="#dc2626" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="9"/><path d="M15 9l-6 6M9 9l6 6"/></svg>',
  };
  const el = document.createElement('div');
  el.className = 'toast';
  el.innerHTML = icons[type] + '<span>' + msg + '</span>';
  $('#toasts').appendChild(el);
  setTimeout(()=>{ el.classList.add('out'); setTimeout(()=>el.remove(), 260); }, 2800);
}

function openModal(id){ $(id).classList.add('open'); }
function closeModal(id){ $(id).classList.remove('open'); }
$$('.modal-mask').forEach(m => {
  m.addEventListener('click', e => { if (e.target === m) m.classList.remove('open'); });
  m.querySelectorAll('[data-close]').forEach(b => b.addEventListener('click', () => m.classList.remove('open')));
});
document.addEventListener('keydown', e => {
  if (e.key === 'Escape') $$('.modal-mask.open, .dropdown.open').forEach(el => el.classList.remove('open'));
});

let confirmCb = null;
function askConfirm(title, body, cb){
  $('#confirm-title').textContent = title;
  $('#confirm-body').textContent = body;
  confirmCb = cb;
  openModal('#modal-confirm');
}
$('#confirm-ok').addEventListener('click', () => { closeModal('#modal-confirm'); confirmCb && confirmCb(); });

/* ================= 视图：工作台 ================= */
function greeting(){
  const h = new Date().getHours();
  if (h < 6)  return '夜深了';
  if (h < 9)  return '早上好';
  if (h < 12) return '上午好';
  if (h < 14) return '中午好';
  if (h < 18) return '下午好';
  return '晚上好';
}

function appCard(a){
  return `<article class="app-card" data-app="${a.id}">
    <div class="app-card-top">
      <div class="app-icon ${iconColor(a.color)}">${a.icon}</div>
      <div class="app-status"><span class="sd ${a.status}"></span>${STATUS_TEXT[a.status]}</div>
    </div>
    <div>
      <div class="app-name">${a.name}</div>
      <div class="app-desc">${a.desc}</div>
    </div>
    <div class="app-foot">
      <span class="mono-tag">SSO · OAuth2</span>
      <button class="enter-btn" data-enter="${a.id}">进入<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round"><path d="M5 12h14M13 6l6 6-6 6"/></svg></button>
    </div>
  </article>`;
}

function viewDashboard(){
  const date = new Date();
  const dateStr = date.toLocaleDateString('zh-CN', { year:'numeric', month:'long', day:'numeric', weekday:'long' });
  return `<section class="hero">
      <div>
        <h1>${greeting()}，<em>SC</em>，欢迎回到统一认证中心</h1>
        <p>一处登录，畅行全部业务系统。今日平台运行正常，你可以从下方快捷入口直接进入任意已授权子系统。</p>
        <div class="hero-date">${dateStr} · 会话有效期剩余 7 小时 42 分</div>
      </div>
      <div style="display:flex;gap:10px">
        <button class="btn btn-ghost" id="btn-manage-apps"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="3" y="3" width="7" height="7" rx="1.5"/><rect x="14" y="3" width="7" height="7" rx="1.5"/><rect x="3" y="14" width="7" height="7" rx="1.5"/><rect x="14" y="14" width="7" height="7" rx="1.5"/></svg>管理应用</button>
        <button class="btn btn-primary" id="btn-add-app"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>接入新应用</button>
      </div>
    </section>
    <section class="stats">
      <div class="stat"><div class="stat-top"><span class="stat-label">今日登录次数</span><span class="stat-icon i-blue"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M15 3h4a2 2 0 012 2v14a2 2 0 01-2 2h-4M10 17l5-5-5-5M15 12H3"/></svg></span></div><div class="stat-num" id="st-login">1,284</div><div class="stat-trend trend-up">▲ 12.4% 较昨日</div></div>
      <div class="stat"><div class="stat-top"><span class="stat-label">当前在线用户</span><span class="stat-icon i-teal"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="9" cy="8" r="3.5"/><path d="M2.5 20c1-3.6 3.8-5.5 6.5-5.5s5.5 1.9 6.5 5.5M16 4.5a3.5 3.5 0 010 7M21.5 20c-.6-2.4-2-4-3.7-4.7"/></svg></span></div><div class="stat-num" id="st-online">326</div><div class="stat-trend trend-up">▲ 8.1% 较昨日</div></div>
      <div class="stat"><div class="stat-top"><span class="stat-label">接入子系统</span><span class="stat-icon i-amber"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="3" y="3" width="8" height="8" rx="2"/><rect x="13" y="13" width="8" height="8" rx="2"/><path d="M13 7h4a2 2 0 012 2v2M11 17H7a2 2 0 00-2-2v-2"/></svg></span></div><div class="stat-num">${APPS.length}</div><div class="stat-trend trend-flat">— 本月新增 1 个</div></div>
      <div class="stat"><div class="stat-top"><span class="stat-label">今日异常事件</span><span class="stat-icon i-red"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 3l10 18H2z"/><path d="M12 10v4M12 17.5v.01"/></svg></span></div><div class="stat-num" style="color:var(--red)">2</div><div class="stat-trend trend-down">2 次暴力破解已拦截</div></div>
    </section>
    <section>
      <div class="section-head">
        <h2>子系统快捷入口 <span class="mono-tag">SUBSYSTEMS</span></h2>
        <button class="link-btn" id="btn-all-apps">查看全部 →</button>
      </div>
      <div class="apps-grid" id="dash-apps" style="margin-top:14px">${APPS.map(appCard).join('')}</div>
    </section>
    <section class="dash-bottom">
      <div class="panel">
        <div class="panel-head"><h3>最近登录动态</h3><button class="link-btn" data-goto="audit">查看完整日志 →</button></div>
        <table>
          <thead><tr><th>时间</th><th>用户</th><th>应用</th><th>结果</th></tr></thead>
          <tbody>${LOGS.slice(0,6).map(l => `<tr>
            <td class="mono">${l.t.slice(5)}</td>
            <td><span class="strong">${l.u}</span></td>
            <td>${l.app}</td>
            <td>${l.r==='成功' ? '<span class="pill pill-green">成功</span>' : '<span class="pill pill-red">'+l.r+'</span>'}</td>
          </tr>`).join('')}</tbody>
        </table>
      </div>
      <div class="panel">
        <div class="panel-head"><h3>安全公告</h3></div>
        <div class="feed">
          <div class="feed-item"><span class="feed-dot" style="background:var(--red)"></span><div><p>检测到异常 IP 持续尝试登录，已触发自动封禁策略</p><span>10 分钟前 · 安全合规</span></div></div>
          <div class="feed-item"><span class="feed-dot" style="background:var(--amber)"></span><div><p>建议 90 天内未修改密码的账号尽快完成密码轮换</p><span>2 小时前 · 平台通知</span></div></div>
          <div class="feed-item"><span class="feed-dot" style="background:var(--accent)"></span><div><p>新版《统一认证接入规范 V2.3》已发布，支持 OIDC 协议</p><span>昨天 · 平台公告</span></div></div>
          <div class="feed-item"><span class="feed-dot" style="background:var(--green)"></span><div><p>本月 MFA 覆盖率已达 87%，较去年同期提升 23 个百分点</p><span>2 天前 · 安全月报</span></div></div>
        </div>
      </div>
    </section>`;
}

/* ================= 视图：应用中心 ================= */
function viewApps(){
  return `<section>
      <div class="section-head">
        <h2>应用中心 <span class="mono-tag">APPLICATIONS</span></h2>
        <button class="btn btn-primary" id="btn-add-app2"><svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>接入新应用</button>
      </div>
      <div class="toolbar" style="margin-top:14px">
        <button class="filter-chip active" data-st="all">全部</button>
        <button class="filter-chip" data-st="on">运行中</button>
        <button class="filter-chip" data-st="maint">维护中</button>
        <button class="filter-chip" data-st="off">已下线</button>
      </div>
      <div class="apps-grid" id="apps-grid" style="margin-top:14px">${APPS.map(appCard).join('')}</div>
    </section>`;
}

/* ================= 视图：用户管理 ================= */
function userRows(list){
  if (!list.length) return `<tr><td colspan="6"><div class="empty">未找到匹配的用户</div></td></tr>`;
  return list.map((u,i) => `<tr>
    <td><span class="strong">${u.n}</span> <span class="mono" style="color:var(--faint)">@${u.u}</span></td>
    <td>${u.org}</td>
    <td>${u.role}</td>
    <td>${u.mfa ? '<span class="pill pill-green">MFA</span>' : '<span class="pill pill-amber">未开启</span>'}</td>
    <td>${u.st==='启用' ? '<span class="pill pill-green">启用</span>' : '<span class="pill pill-red">禁用</span>'}</td>
    <td><div class="row-actions">
      <button class="row-btn" data-reset="${i}">重置密码</button>
      <button class="row-btn ${u.st==='启用'?'danger':''}" data-toggle-user="${i}">${u.st==='启用'?'禁用':'启用'}</button>
    </div></td>
  </tr>`).join('');
}
function viewUsers(){
  return `<section>
    <div class="section-head">
      <h2>用户管理 <span class="mono-tag">USERS</span></h2>
      <button class="btn btn-primary" id="btn-add-user"><svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>新增用户</button>
    </div>
    <div class="toolbar" style="margin-top:14px">
      <div class="mini-search"><svg viewBox="0 0 24 24" width="14" height="14" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="11" cy="11" r="7"/><path d="M21 21l-4.3-4.3"/></svg><input id="user-search" type="text" placeholder="搜索用户名 / 姓名 / 机构…"></div>
    </div>
    <div class="panel" style="margin-top:14px">
      <table>
        <thead><tr><th>用户</th><th>所属机构</th><th>角色</th><th>MFA</th><th>状态</th><th>操作</th></tr></thead>
        <tbody id="user-tbody">${userRows(USERS)}</tbody>
      </table>
    </div>
  </section>`;
}

/* ================= 视图：机构管理 ================= */
function viewOrgs(){
  return `<section>
    <div class="section-head"><h2>机构管理 <span class="mono-tag">ORGANIZATIONS</span></h2></div>
    <div class="org-wrap" style="margin-top:14px">
      <div class="panel tree">
        <div class="tree-node" data-org="全部机构"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M3 21V8l6-4v17M9 21V11l6-3v13M15 21v-6l6 2v4M3 21h18"/></svg>全部机构</div>
        <div class="tree-node" data-toggle-tree><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round"><path d="M9 6l6 6-6 6"/></svg>某某科技有限公司</div>
        <div class="tree-children open">
          <div class="tree-node sel" data-org="研发中心"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="8"/></svg>研发中心</div>
          <div class="tree-node" data-org="运维部"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="8"/></svg>运维部</div>
          <div class="tree-node" data-org="数据平台部"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="8"/></svg>数据平台部</div>
          <div class="tree-node" data-org="安全合规部"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="8"/></svg>安全合规部</div>
          <div class="tree-node" data-org="综合管理部"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="8"/></svg>综合管理部</div>
        </div>
      </div>
      <div class="panel">
        <div class="panel-head"><h3 id="org-title">研发中心</h3><span class="mono-tag" style="font-family:var(--font-mono);font-size:11px;color:var(--faint)">MEMBERS</span></div>
        <table>
          <thead><tr><th>用户</th><th>角色</th><th>MFA</th><th>状态</th></tr></thead>
          <tbody id="org-tbody"></tbody>
        </table>
      </div>
    </div>
  </section>`;
}
function orgRows(org){
  const list = USERS.filter(u => u.org === org);
  const body = list.length ? list.map(u => `<tr>
      <td><span class="strong">${u.n}</span> <span class="mono" style="color:var(--faint)">@${u.u}</span></td>
      <td>${u.role}</td><td>${u.mfa?'<span class="pill pill-green">MFA</span>':'<span class="pill pill-amber">未开启</span>'}</td>
      <td>${u.st==='启用'?'<span class="pill pill-green">启用</span>':'<span class="pill pill-red">禁用</span>'}</td>
    </tr>`).join('') : `<tr><td colspan="4"><div class="empty">该机构暂无成员</div></td></tr>`;
  $('#org-tbody').innerHTML = body;
}

/* ================= 视图：角色权限 ================= */
function viewRoles(){
  return `<section>
    <div class="section-head">
      <h2>角色权限 <span class="mono-tag">RBAC</span></h2>
      <button class="btn btn-primary" id="btn-add-role"><svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2.2" stroke-linecap="round"><path d="M12 5v14M5 12h14"/></svg>新建角色</button>
    </div>
    <div class="role-grid" style="margin-top:14px">${ROLES.map(r => `
      <div class="role-card">
        <h4>${r.n}</h4>
        <div class="rc-desc">${r.d}</div>
        <div class="perm-tags">${r.perms.map(p => `<span class="pill pill-blue">${p}</span>`).join('')}</div>
        <div class="rc-foot"><span>${r.cnt} 名用户</span><button class="row-btn" data-role="${r.n}">编辑权限</button></div>
      </div>`).join('')}
    </div>
  </section>`;
}

/* ================= 视图：审计日志 ================= */
const LOG_PAGE = 8;
let logPage = 0, logFilter = '全部';
const LOG_TYPES = ['全部','登录成功','SSO 授权','MFA 验证','失败','拒绝'];

function logRows(){
  let list = LOGS;
  if (logFilter === '失败')      list = list.filter(l => l.ev === '密码错误');
  else if (logFilter !== '全部')  list = list.filter(l => l.ev === logFilter);
  const pages = Math.max(1, Math.ceil(list.length / LOG_PAGE));
  logPage = Math.min(logPage, pages - 1);
  const slice = list.slice(logPage * LOG_PAGE, (logPage + 1) * LOG_PAGE);
  const body = slice.length ? slice.map(l => `<tr>
      <td class="mono">${l.t}</td>
      <td><span class="strong">${l.u}</span></td>
      <td>${l.ev}</td>
      <td>${l.app}</td>
      <td class="mono">${l.ip}</td>
      <td>${l.r==='成功' ? '<span class="pill pill-green">成功</span>' : '<span class="pill pill-red">'+l.r+'</span>'}</td>
    </tr>`).join('') : `<tr><td colspan="6"><div class="empty">该类型下暂无日志</div></td></tr>`;
  $('#log-tbody').innerHTML = body;
  $('#log-page').textContent = `第 ${logPage + 1} / ${pages} 页 · 共 ${list.length} 条`;
  $('#log-prev').disabled = logPage === 0;
  $('#log-next').disabled = logPage >= pages - 1;
}
function viewAudit(){
  return `<section>
    <div class="section-head">
      <h2>审计日志 <span class="mono-tag">AUDIT LOG</span></h2>
      <button class="btn btn-ghost" id="btn-export-log"><svg viewBox="0 0 24 24" width="15" height="15" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M21 15v4a2 2 0 01-2 2H5a2 2 0 01-2-2v-4M7 10l5 5 5-5M12 15V3"/></svg>导出 CSV</button>
    </div>
    <div class="toolbar" style="margin-top:14px">${LOG_TYPES.map(t =>
      `<button class="filter-chip ${t===logFilter?'active':''}" data-log-type="${t}">${t}</button>`).join('')}
    </div>
    <div class="panel" style="margin-top:14px">
      <table>
        <thead><tr><th>时间</th><th>用户</th><th>事件</th><th>目标应用</th><th>来源 IP</th><th>结果</th></tr></thead>
        <tbody id="log-tbody"></tbody>
      </table>
      <div class="pager">
        <button class="row-btn" id="log-prev">上一页</button>
        <span id="log-page"></span>
        <button class="row-btn" id="log-next">下一页</button>
      </div>
    </div>
  </section>`;
}

/* ================= 视图：安全设置 ================= */
const SECURITY = [
  { k:'mfa',    t:'强制 MFA 双因素认证',  d:'所有管理员角色登录时必须完成短信 / 动态口令二次验证', on:true },
  { k:'ip',     t:'登录 IP 白名单',       d:'仅允许白名单内的网段访问管理后台，可在下方维护网段列表', on:true },
  { k:'pwd',    t:'强密码策略',           d:'密码长度不少于 12 位，须包含大小写字母、数字与符号，90 天强制轮换', on:true },
  { k:'lock',   t:'异地登录拦截',         d:'检测非常用登录地时要求额外验证或直接拒绝', on:true },
  { k:'sso',    t:'单点登出（SLO）',      d:'在认证中心退出后，同步注销所有已接入子系统会话', on:false },
  { k:'export', t:'审计日志自动归档',     d:'每日凌晨将审计日志归档到冷存储，保留期 3 年', on:true },
];
function viewSecurity(){
  return `<section>
    <div class="section-head"><h2>安全设置 <span class="mono-tag">SECURITY</span></h2>
      <button class="btn btn-primary" id="btn-save-sec">保存设置</button></div>
    <div class="panel" style="margin-top:14px">
      ${SECURITY.map(s => `<div class="setting-row">
        <div><h5>${s.t}</h5><p>${s.d}</p></div>
        <button class="switch ${s.on?'on':''}" role="switch" aria-checked="${s.on}" aria-label="${s.t}" data-sec="${s.k}"></button>
      </div>`).join('')}
    </div>
    <div class="panel" style="margin-top:16px">
      <div class="panel-head"><h3>IP 白名单网段</h3><button class="row-btn" id="btn-add-ip">+ 添加网段</button></div>
      <table>
        <thead><tr><th>网段</th><th>备注</th><th>操作</th></tr></thead>
        <tbody id="ip-tbody">
          <tr><td class="mono">10.12.0.0/16</td><td>办公内网</td><td><button class="row-btn danger" data-del-ip>移除</button></td></tr>
          <tr><td class="mono">10.20.3.0/24</td><td>机房管理区</td><td><button class="row-btn danger" data-del-ip>移除</button></td></tr>
        </tbody>
      </table>
    </div>
  </section>`;
}

/* ================= 视图：系统配置 ================= */
function viewConfig(){
  return `<section>
    <div class="section-head"><h2>系统配置 <span class="mono-tag">CONFIG</span></h2>
      <button class="btn btn-primary" id="btn-save-cfg">保存配置</button></div>
    <div class="panel" style="margin-top:14px">
      <div class="form-grid">
        <div class="field"><label>平台名称</label><input value="统一认证中心"></div>
        <div class="field"><label>会话超时时间（分钟）</label><input type="number" value="480"></div>
        <div class="field"><label>登录页主题</label><select><option>深色 · 深邃蓝</option><option>深色 · 石墨灰</option><option>浅色 · 极简白</option></select></div>
        <div class="field"><label>默认登录协议</label><select><option>OAuth2 授权码模式</option><option>OIDC（推荐）</option><option>SAML 2.0</option></select></div>
        <div class="field"><label>管理通知邮箱</label><input value="secops@company.com"></div>
        <div class="field"><label>证书到期提醒（天）</label><input type="number" value="30"></div>
      </div>
    </div>
    <div class="panel" style="margin-top:16px">
      <div class="panel-head"><h3>协议端点</h3></div>
      <table>
        <thead><tr><th>用途</th><th>端点地址</th></tr></thead>
        <tbody>
          <tr><td>授权端点</td><td class="mono">https://ucenter.company.com/oauth2/authorize</td></tr>
          <tr><td>令牌端点</td><td class="mono">https://ucenter.company.com/oauth2/token</td></tr>
          <tr><td>用户信息</td><td class="mono">https://ucenter.company.com/oauth2/userinfo</td></tr>
          <tr><td>单点登出</td><td class="mono">https://ucenter.company.com/oauth2/logout</td></tr>
        </tbody>
      </table>
    </div>
  </section>`;
}

/* ================= 菜单与路由 ================= */
const NAV = [
  { group:'概览' },
  { id:'dashboard', label:'工作台', icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="3" width="7" height="9" rx="1.5"/><rect x="14" y="3" width="7" height="5" rx="1.5"/><rect x="14" y="12" width="7" height="9" rx="1.5"/><rect x="3" y="16" width="7" height="5" rx="1.5"/></svg>', view:viewDashboard },
  { group:'接入管理' },
  { id:'apps', label:'应用中心', icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><rect x="3" y="3" width="8" height="8" rx="2"/><rect x="13" y="13" width="8" height="8" rx="2"/><path d="M13 7h4a2 2 0 012 2v2M11 17H7a2 2 0 00-2-2v-2"/></svg>', view:viewApps },
  { id:'gw', label:'API 网关', icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="5" cy="12" r="2.2"/><circle cx="19" cy="6" r="2.2"/><circle cx="19" cy="18" r="2.2"/><path d="M7 11l10-4M7 13l10 4"/></svg>', badge:'NEW', view:null },
  { group:'组织与权限' },
  { id:'users', label:'用户管理', icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M17 21v-2a4 4 0 00-4-4H7a4 4 0 00-4 4v2"/><circle cx="10" cy="7" r="4"/><path d="M19 8v6M22 11h-6"/></svg>', view:viewUsers },
  { id:'orgs', label:'机构管理', icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linejoin="round"><path d="M3 21V8l6-4v17M9 21V11l6-3v13M15 21v-6l6 2v4M3 21h18"/></svg>', view:viewOrgs },
  { id:'roles', label:'角色权限', icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="9"/><circle cx="12" cy="12" r="4.5"/><circle cx="12" cy="12" r="1"/></svg>', view:viewRoles },
  { group:'安全与系统' },
  { id:'audit', label:'审计日志', icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M14 2H6a2 2 0 00-2 2v16a2 2 0 002 2h12a2 2 0 002-2V8z"/><path d="M14 2v6h6M9 15l2 2 4-4"/></svg>', view:viewAudit },
  { id:'security', label:'安全设置', icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><path d="M12 2l8 4v6c0 5-3.5 8.5-8 10-4.5-1.5-8-5-8-10V6l8-4z"/><path d="M9 12l2 2 4-4"/></svg>', view:viewSecurity },
  { id:'config', label:'系统配置', icon:'<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round"><circle cx="12" cy="12" r="3"/><path d="M19.4 15a1.65 1.65 0 00.33 1.82l.06.06a2 2 0 11-2.83 2.83l-.06-.06a1.65 1.65 0 00-1.82-.33 1.65 1.65 0 00-1 1.51V21a2 2 0 11-4 0v-.09a1.65 1.65 0 00-1-1.51 1.65 1.65 0 00-1.82.33l-.06.06a2 2 0 11-2.83-2.83l.06-.06A1.65 1.65 0 004.6 15a1.65 1.65 0 00-1.51-1H3a2 2 0 110-4h.09A1.65 1.65 0 004.6 9a1.65 1.65 0 00-.33-1.82l-.06-.06a2 2 0 112.83-2.83l.06.06A1.65 1.65 0 009 4.6a1.65 1.65 0 001-1.51V3a2 2 0 114 0v.09a1.65 1.65 0 001 1.51 1.65 1.65 0 001.82-.33l.06-.06a2 2 0 112.83 2.83l-.06.06A1.65 1.65 0 0019.4 9c.14.31.22.65.22 1"/></svg>', view:viewConfig },
];

function buildNav(){
  $('#nav').innerHTML = NAV.map(item => {
    if (item.group) return `<div class="nav-group">${item.group}</div>`;
    return `<button class="nav-item" data-nav="${item.id}">${item.icon}<span>${item.label}</span>${item.badge?`<span class="nav-badge">${item.badge}</span>`:''}</button>`;
  }).join('');
}

let currentView = 'dashboard';
function go(id){
  const item = NAV.find(n => n.id === id);
  if (!item || !item.view) { toast('该模块建设中，即将开放', 'warn'); return; }
  currentView = id;
  $$('.nav-item').forEach(b => b.classList.toggle('active', b.dataset.nav === id));
  $('#crumb-current').textContent = item.label;
  const main = $('#main');
  main.innerHTML = `<div class="view active">${item.view()}</div>`;
  bindView(id);
  window.scrollTo({ top: 0, behavior: 'smooth' });
}

/* ================= 事件绑定 ================= */
function bindEnterButtons(scope){
  $$('#' + scope + ' [data-enter]').forEach(btn => {
    btn.addEventListener('click', e => {
      e.stopPropagation();
      const app = APPS.find(a => a.id === btn.dataset.enter);
      if (app.status === 'maint') { toast(`「${app.name}」维护中，预计 23:00 恢复`, 'warn'); return; }
      openSso(app);
    });
  });
}

let ssoApp = null;
function openSso(app){
  ssoApp = app;
  $('#sso-title').textContent = '单点登录授权 · ' + app.name;
  $('#sso-body').innerHTML = `
    <p style="margin-bottom:8px">即将通过统一认证中心以 <b style="color:var(--accent)">OAuth2 授权码模式</b> 登录以下应用，本次授权将共享以下信息：</p>
    <div class="sso-line"><span class="mono" style="color:var(--faint)">USER&nbsp;&nbsp;&nbsp;</span><b>SC（admin@ucenter.local）</b></div>
    <div class="sso-line"><span class="mono" style="color:var(--faint)">APP&nbsp;&nbsp;&nbsp;&nbsp;</span><b>${app.name}</b> <span class="mono" style="color:var(--faint)">client_id: ${app.id}-portal-01</span></div>
    <div class="sso-line"><span class="mono" style="color:var(--faint)">SCOPE&nbsp;&nbsp;</span><b>profile · email · openid</b></div>
    <div class="sso-line"><span class="mono" style="color:var(--faint)">EXPIRE</span><b>访问令牌 2 小时 · 刷新令牌 14 天</b></div>`;
  openModal('#modal-sso');
}
$('#sso-confirm').addEventListener('click', () => {
  closeModal('#modal-sso');
  toast(`已签发令牌，正在跳转「${ssoApp.name}」…`);
});

function bindView(id){
  const scope = 'main';
  bindEnterButtons(scope);

  if (id === 'dashboard') {
    $('#btn-add-app').addEventListener('click', () => toast('应用接入向导即将打开：填写客户端信息并生成密钥', 'ok'));
    $('#btn-manage-apps').addEventListener('click', () => go('apps'));
    $('#btn-all-apps').addEventListener('click', () => go('apps'));
    $$('[data-goto]').forEach(b => b.addEventListener('click', () => go(b.dataset.goto)));
  }

  if (id === 'apps') {
    bindEnterButtons(scope);
    $('#btn-add-app2').addEventListener('click', () => toast('应用接入向导即将打开：填写客户端信息并生成密钥'));
    const render = st => {
      const list = APPS.filter(a => st === 'all' || a.status === st);
      $('#apps-grid').innerHTML = list.length ? list.map(appCard).join('')
        : '<div class="empty" style="grid-column:1/-1">该状态下暂无应用</div>';
      bindEnterButtons(scope);
    };
    $$('.filter-chip').forEach(c => c.addEventListener('click', () => {
      $$('.filter-chip').forEach(x => x.classList.remove('active'));
      c.classList.add('active');
      render(c.dataset.st);
    }));
  }

  if (id === 'users') {
    const render = list => { $('#user-tbody').innerHTML = userRows(list); bindUserRows(); };
    $('#user-search').addEventListener('input', e => {
      const q = e.target.value.trim().toLowerCase();
      render(q ? USERS.filter(u => (u.n + u.u + u.org + u.role).toLowerCase().includes(q)) : USERS);
    });
    const bindUserRows = () => {
      $$('#user-tbody [data-reset]').forEach(b => b.addEventListener('click', () => {
        const u = USERS.find(x => x.u === b.dataset.reset) || USERS[+b.dataset.reset];
        const idx = b.closest('tr').rowIndex - 1;
        const cur = $('#user-search').value.trim() ? filteredUsers()[idx] : USERS[idx];
        toast(`已向 ${cur.n} 的邮箱发送密码重置链接`);
      }));
      $$('#user-tbody [data-toggle-user]').forEach(b => b.addEventListener('click', () => {
        const idx = b.closest('tr').rowIndex - 1;
        const cur = $('#user-search').value.trim() ? filteredUsers()[idx] : USERS[idx];
        if (cur.st === '启用') {
          askConfirm('禁用账号', `确定要禁用「${cur.n}（@${cur.u}）」吗？禁用后该用户将立即失去所有系统访问权限。`, () => {
            cur.st = '禁用'; render(filteredUsers());
            toast(`已禁用 ${cur.n}`, 'warn');
          });
        } else {
          cur.st = '启用'; render(filteredUsers());
          toast(`已启用 ${cur.n}`);
        }
      }));
    };
    const filteredUsers = () => {
      const q = $('#user-search').value.trim().toLowerCase();
      return q ? USERS.filter(u => (u.n + u.u + u.org + u.role).toLowerCase().includes(q)) : USERS;
    };
    bindUserRows();
    $('#btn-add-user').addEventListener('click', () => openModal('#modal-user'));
  }

  if (id === 'orgs') {
    orgRows('研发中心');
    $$('.tree-node[data-org]').forEach(n => n.addEventListener('click', () => {
      $$('.tree-node').forEach(x => x.classList.remove('sel'));
      n.classList.add('sel');
      $('#org-title').textContent = n.dataset.org;
      orgRows(n.dataset.org);
    }));
    $$('[data-toggle-tree]').forEach(n => n.addEventListener('click', () => {
      const kids = n.nextElementSibling;
      if (kids && kids.classList.contains('tree-children')) kids.classList.toggle('open');
    }));
  }

  if (id === 'roles') {
    $$('[data-role]').forEach(b => b.addEventListener('click', () => toast(`「${b.dataset.role}」权限编辑器即将打开`)));
    $('#btn-add-role').addEventListener('click', () => toast('角色创建向导即将打开'));
  }

  if (id === 'audit') {
    logRows();
    $$('[data-log-type]').forEach(c => c.addEventListener('click', () => {
      logFilter = c.dataset.logType; logPage = 0;
      $$('[data-log-type]').forEach(x => x.classList.toggle('active', x === c));
      logRows();
    }));
    $('#log-prev').addEventListener('click', () => { logPage--; logRows(); });
    $('#log-next').addEventListener('click', () => { logPage++; logRows(); });
    $('#btn-export-log').addEventListener('click', () => toast('审计日志导出任务已创建，完成后将发送至邮箱'));
  }

  if (id === 'security') {
    $$('[data-sec]').forEach(sw => sw.addEventListener('click', () => {
      sw.classList.toggle('on');
      sw.setAttribute('aria-checked', sw.classList.contains('on'));
    }));
    $('#btn-save-sec').addEventListener('click', () => toast('安全设置已保存并即时生效'));
    $('#btn-add-ip').addEventListener('click', () => toast('网段添加表单即将打开'));
    $$('[data-del-ip]').forEach(b => b.addEventListener('click', () => {
      const tr = b.closest('tr');
      askConfirm('移除网段', `确定将 ${tr.children[0].textContent} 从白名单中移除吗？`, () => {
        tr.remove(); toast('网段已移除', 'warn');
      });
    }));
  }

  if (id === 'config') {
    $('#btn-save-cfg').addEventListener('click', () => toast('系统配置已保存，部分参数重启后生效'));
  }
}

/* ================= 通知 / 用户菜单 ================= */
function renderNotifs(){
  $('#notif-list').innerHTML = NOTIFS.map(n => `
    <div class="notif-item ${n.unread?'unread':''}"><p>${n.text}</p><span>${n.t}</span></div>`).join('');
  const unread = NOTIFS.filter(n => n.unread).length;
  $('#notif-count').textContent = unread ? unread + ' 条未读' : '全部已读';
  $('#notif-dot').style.display = unread ? 'block' : 'none';
}
function toggleDropdown(dd, force){
  const was = dd.classList.contains('open');
  $$('.dropdown').forEach(d => d.classList.remove('open'));
  if (!was || force) dd.classList.add('open');
}
$('#btn-notif').addEventListener('click', e => { e.stopPropagation(); toggleDropdown($('#dd-notif')); });
$('#btn-user').addEventListener('click', e => { e.stopPropagation(); toggleDropdown($('#dd-user')); });
document.addEventListener('click', e => {
  if (!e.target.closest('.dropdown') && !e.target.closest('#btn-notif') && !e.target.closest('#btn-user'))
    $$('.dropdown').forEach(d => d.classList.remove('open'));
});
$('#btn-read-all').addEventListener('click', () => {
  NOTIFS.forEach(n => n.unread = false);
  renderNotifs();
  toast('所有通知已标记为已读');
});
$$('#dd-user .dd-item').forEach(b => b.addEventListener('click', () => {
  $$('.dropdown').forEach(d => d.classList.remove('open'));
  const act = b.dataset.act;
  if (act === 'profile') toast('个人中心：资料修改、密码与绑定设备管理');
  if (act === 'security') go('security');
  if (act === 'logout') askConfirm('退出登录', '确定要退出统一认证中心吗？启用单点登出后，所有子系统会话将同步注销。', () => toast('已安全退出（演示环境不跳转）'));
}));

/* ================= 全局搜索 ================= */
$('#global-search').addEventListener('input', e => {
  const q = e.target.value.trim();
  if (!q) return;
  const hit = APPS.find(a => (a.name + a.code + a.desc).toLowerCase().includes(q.toLowerCase()));
  if (hit && currentView !== 'dashboard') go('dashboard');
});
document.addEventListener('keydown', e => {
  if (e.key === '/' && document.activeElement.tagName !== 'INPUT' && document.activeElement.tagName !== 'SELECT') {
    e.preventDefault();
    $('#global-search').focus();
  }
});

/* ================= 用户表单校验 ================= */
$('#form-user').addEventListener('submit', e => {
  e.preventDefault();
  const f = e.target;
  let ok = true;
  const check = (name, valid) => {
    const field = f.querySelector(`[name=${name}]`).closest('.field');
    field.classList.toggle('invalid', !valid);
    if (!valid) ok = false;
  };
  check('username', /^[\w.]{3,20}$/.test(f.username.value.trim()));
  check('display', f.display.value.trim().length > 0);
  check('email',    /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(f.email.value.trim()));
  check('phone',    !f.phone.value.trim() || /^1\d{10}$/.test(f.phone.value.trim()));
  if (!ok) return;
  USERS.unshift({ u:f.username.value.trim(), n:f.display.value.trim(), org:f.org.value, role:f.role.value, mfa:false, st:'启用' });
  closeModal('#modal-user');
  f.reset();
  toast('用户创建成功，激活邮件已发送');
  if (currentView === 'users') go('users');
});

/* ================= 动态数字 ================= */
function tickStats(){
  const online = $('#st-online');
  if (!online) return;
  const cur = parseInt(online.textContent.replace(',',''));
  const next = cur + Math.floor(Math.random() * 7) - 3;
  online.textContent = Math.max(280, next).toLocaleString();
}
setInterval(tickStats, 5000);

/* ================= 启动 ================= */
buildNav();
renderNotifs();
$('#sys-uptime').textContent = 'UPTIME 99.98% · v2.3.1';
$$('.nav-item').forEach(b => b.addEventListener('click', () => go(b.dataset.nav)));
go('dashboard');
