import { createRouter, createWebHistory } from 'vue-router'
import Layout from './layout/AppLayout.vue'
import Dashboard from './views/Dashboard.vue'
import Platform from './views/Platform.vue'
import Clients from './views/Clients.vue'
import IdentitySources from './views/IdentitySources.vue'
import Users from './views/Users.vue'
import Roles from './views/Roles.vue'
import Organizations from './views/Organizations.vue'
import Sessions from './views/Sessions.vue'
import Audit from './views/Audit.vue'
import Keys from './views/Keys.vue'

const routes = [
  {
    path: '/',
    component: Layout,
    children: [
      { path: '', name: 'dashboard', component: Dashboard, meta: { title: '概览' } },
      { path: 'platform', name: 'platform', component: Platform, meta: { title: '平台' } },
      { path: 'clients', name: 'clients', component: Clients, meta: { title: '应用管理' } },
      { path: 'idps', name: 'idps', component: IdentitySources, meta: { title: '身份源' } },
      { path: 'users', name: 'users', component: Users, meta: { title: '用户管理' } },
      { path: 'roles', name: 'roles', component: Roles, meta: { title: '角色与权限' } },
      { path: 'organizations', name: 'organizations', component: Organizations, meta: { title: '组织架构' } },
      { path: 'sessions', name: 'sessions', component: Sessions, meta: { title: '在线会话' } },
      { path: 'audit', name: 'audit', component: Audit, meta: { title: '审计日志' } },
      { path: 'keys', name: 'keys', component: Keys, meta: { title: '签名密钥' } }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/' }
]

const router = createRouter({
  history: createWebHistory('/admin/'),
  routes
})

router.afterEach((to) => {
  document.title = `${to.meta.title || '控制台'} · Portico`
})

export default router
