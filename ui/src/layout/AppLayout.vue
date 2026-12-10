<template>
  <el-container class="layout">
    <el-aside width="232px" class="aside">
      <div class="brand">
        <div class="brand-mark">P</div>
        <div>
          <div class="brand-name">Portico</div>
          <div class="brand-sub">统一认证中心</div>
        </div>
      </div>

      <el-menu :default-active="$route.path" router class="menu">
        <template v-for="(group, gi) in NAV" :key="group.title">
          <el-menu-item-group :class="{ 'group-first': gi === 0 }">
            <template #title><span class="nav-group">{{ group.title }}</span></template>
            <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
              <el-icon><component :is="item.icon" /></el-icon>
              <span>{{ item.label }}</span>
            </el-menu-item>
          </el-menu-item-group>
        </template>
      </el-menu>

      <div class="aside-foot">
        <div class="sys-line"><span class="pulse" />认证服务运行中</div>
        <div class="sys-line muted">OIDC · OAuth 2.1</div>
      </div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="crumb">
          统一认证中心<span class="sep">/</span><b>{{ $route.meta.title }}</b>
        </div>
        <div class="spacer" />
        <el-dropdown @command="onCommand">
          <span class="user">
            <el-avatar :size="28">{{ initials }}</el-avatar>
            <span class="user-name">{{ me?.displayName || me?.username || '管理员' }}</span>
            <el-icon><ArrowDown /></el-icon>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item disabled>{{ me?.username }}</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <el-main class="main">
        <el-alert v-if="me?.mustChangePassword" type="warning" show-icon :closable="false"
                  title="当前账号仍在使用初始密码，请尽快修改。" style="margin-bottom: 16px" />
        <router-view :me="me" />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import {
  Odometer, Compass, Grid, Share, User, Key, OfficeBuilding, Connection, Document, Lock, ArrowDown
} from '@element-plus/icons-vue'
import api from '../api'

const me = ref(null)

/**
 * 左侧导航分组。
 *
 * <p>按「概览 / 接入管理 / 组织与权限 / 安全与系统」四段组织，中间用分组标题与
 * 细分割线隔开——条目多了之后，分组比纯平铺更容易定位。</p>
 */
const NAV = [
  {
    title: '概览',
    items: [
      { path: '/', label: '概览', icon: Odometer },
      { path: '/platform', label: '平台', icon: Compass }
    ]
  },
  {
    title: '接入管理',
    items: [
      { path: '/clients', label: '应用管理', icon: Grid },
      { path: '/idps', label: '身份源', icon: Share }
    ]
  },
  {
    title: '组织与权限',
    items: [
      { path: '/users', label: '用户管理', icon: User },
      { path: '/roles', label: '角色与权限', icon: Key },
      { path: '/organizations', label: '组织架构', icon: OfficeBuilding }
    ]
  },
  {
    title: '安全与系统',
    items: [
      { path: '/sessions', label: '在线会话', icon: Connection },
      { path: '/audit', label: '审计日志', icon: Document },
      { path: '/keys', label: '签名密钥', icon: Lock }
    ]
  }
]

const initials = computed(() => (me.value?.displayName || me.value?.username || 'A').slice(0, 1).toUpperCase())

onMounted(async () => {
  try {
    me.value = await api.me()
  } catch (e) {
    /* 401 已由拦截器跳转登录页 */
  }
})

function onCommand(command) {
  if (command === 'logout') {
    api.logout()
  }
}
</script>

<style scoped>
.layout { height: 100vh; }

.aside {
  background: #0f172a;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.brand {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 22px 20px 18px;
  color: #fff;
  border-bottom: 1px solid rgba(255, 255, 255, .06);
}

.brand-mark {
  width: 38px; height: 38px; border-radius: 10px;
  background: linear-gradient(140deg, #3b82f6, #1d4ed8);
  display: flex; align-items: center; justify-content: center;
  font-weight: 700; font-size: 18px;
  box-shadow: 0 6px 16px rgba(59, 130, 246, .3);
}

.brand-name { font-size: 16px; font-weight: 600; letter-spacing: .5px; }
.brand-sub { font-size: 11px; color: #94a3b8; margin-top: 2px; }

.menu {
  border-right: none;
  background: transparent;
  flex: 1;
  overflow-y: auto;
  padding: 6px 0 10px;
}

/* 分组标题：小字号 + 字距，组与组之间用一条细线分隔 */
.menu :deep(.el-menu-item-group__title) {
  padding: 0 !important;
  line-height: 1;
}

.nav-group {
  display: block;
  margin: 18px 20px 8px;
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, .07);
  font-size: 11px;
  letter-spacing: .16em;
  color: #64748b;
}

/* 第一组不需要顶部分割线 */
.menu :deep(.group-first) .nav-group {
  margin-top: 6px;
  padding-top: 0;
  border-top: none;
}

.menu :deep(.el-menu-item) {
  height: 42px;
  color: #cbd5e1;
  margin: 2px 10px;
  border-radius: 9px;
  position: relative;
}

.menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, .06);
  color: #fff;
}

.menu :deep(.el-menu-item.is-active) {
  background: rgba(59, 130, 246, .18);
  color: #fff;
  font-weight: 500;
}

/* 选中项左侧指示条：贴着药丸左缘，而不是飘在侧栏边线上 */
.menu :deep(.el-menu-item.is-active)::before {
  content: "";
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 18px;
  border-radius: 0 3px 3px 0;
  background: #3b82f6;
}

.aside-foot {
  padding: 14px 20px 18px;
  border-top: 1px solid rgba(255, 255, 255, .06);
}

.sys-line {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: 11.5px;
  color: #cbd5e1;
}

.sys-line.muted { color: #64748b; margin-top: 5px; letter-spacing: .08em; }

.pulse {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #22c55e;
  box-shadow: 0 0 0 0 rgba(34, 197, 94, .6);
  animation: pulse 2.4s ease-out infinite;
}

@keyframes pulse {
  0% { box-shadow: 0 0 0 0 rgba(34, 197, 94, .55); }
  70% { box-shadow: 0 0 0 7px rgba(34, 197, 94, 0); }
  100% { box-shadow: 0 0 0 0 rgba(34, 197, 94, 0); }
}

.header {
  background: #fff;
  display: flex;
  align-items: center;
  border-bottom: 1px solid #e8edf5;
  height: 60px;
}

.crumb { font-size: 14px; color: #64748b; }
.crumb .sep { margin: 0 8px; color: #cbd5e1; }
.crumb b { color: #0f172a; font-weight: 600; }

.spacer { flex: 1; }
.user { display: flex; align-items: center; gap: 8px; cursor: pointer; }
.user-name { font-size: 13px; color: #334155; }
.main { padding: 22px; overflow-y: auto; }
</style>
