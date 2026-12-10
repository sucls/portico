<template>
  <el-container class="layout">
    <el-aside width="228px" class="aside">
      <div class="brand">
        <div class="brand-mark">P</div>
        <div>
          <div class="brand-name">Portico</div>
          <div class="brand-sub">统一认证中心</div>
        </div>
      </div>
      <el-menu :default-active="$route.path" router class="menu">
        <el-menu-item index="/"><el-icon><Odometer /></el-icon><span>概览</span></el-menu-item>
        <el-menu-item index="/platform"><el-icon><Compass /></el-icon><span>平台</span></el-menu-item>
        <el-menu-item index="/clients"><el-icon><Grid /></el-icon><span>应用管理</span></el-menu-item>
        <el-menu-item index="/idps"><el-icon><Share /></el-icon><span>身份源</span></el-menu-item>
        <el-menu-item index="/users"><el-icon><User /></el-icon><span>用户管理</span></el-menu-item>
        <el-menu-item index="/roles"><el-icon><Key /></el-icon><span>角色与权限</span></el-menu-item>
        <el-menu-item index="/organizations"><el-icon><OfficeBuilding /></el-icon><span>组织架构</span></el-menu-item>
        <el-menu-item index="/sessions"><el-icon><Connection /></el-icon><span>在线会话</span></el-menu-item>
        <el-menu-item index="/audit"><el-icon><Document /></el-icon><span>审计日志</span></el-menu-item>
        <el-menu-item index="/keys"><el-icon><Lock /></el-icon><span>签名密钥</span></el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="crumb">{{ $route.meta.title }}</div>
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
import { Odometer, Grid, User, Key, Document, Lock, ArrowDown, OfficeBuilding, Connection, Compass, Share } from '@element-plus/icons-vue'
import api from '../api'

const me = ref(null)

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
}
.brand {
  display: flex;
  gap: 12px;
  align-items: center;
  padding: 22px 20px;
  color: #fff;
}
.brand-mark {
  width: 38px; height: 38px; border-radius: 10px;
  background: linear-gradient(140deg, #3b82f6, #1d4ed8);
  display: flex; align-items: center; justify-content: center;
  font-weight: 700; font-size: 18px;
}
.brand-name { font-size: 16px; font-weight: 600; letter-spacing: .5px; }
.brand-sub { font-size: 11px; color: #94a3b8; margin-top: 2px; }
.menu { border-right: none; background: transparent; }
.menu :deep(.el-menu-item) { color: #cbd5e1; }
.menu :deep(.el-menu-item:hover) { background: rgba(255,255,255,.06); color: #fff; }
.menu :deep(.el-menu-item.is-active) { background: rgba(59,130,246,.18); color: #fff; }
.header {
  background: #fff;
  display: flex;
  align-items: center;
  border-bottom: 1px solid #e8edf5;
  height: 60px;
}
.crumb { font-size: 15px; font-weight: 600; }
.spacer { flex: 1; }
.user { display: flex; align-items: center; gap: 8px; cursor: pointer; }
.user-name { font-size: 13px; color: #334155; }
.main { padding: 22px; overflow-y: auto; }
</style>
