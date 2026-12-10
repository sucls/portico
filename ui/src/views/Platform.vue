<template>
  <div>
    <h2 class="page-title">平台</h2>
    <p class="page-desc">
      已接入统一认证的应用。点击卡片进入对应业务系统；未配置访问地址的应用仅有登录能力，没有入口。
    </p>

    <el-row :gutter="16" style="margin-bottom: 18px">
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-label">接入应用</div>
          <div class="stat-value">{{ apps.length }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-label">运行中</div>
          <div class="stat-value">{{ counts.active }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-label">公开客户端</div>
          <div class="stat-value">{{ counts.publicClient }}</div>
        </div>
      </el-col>
      <el-col :span="6">
        <div class="stat-card">
          <div class="stat-label">服务间调用</div>
          <div class="stat-value">{{ counts.service }}</div>
        </div>
      </el-col>
    </el-row>

    <div class="toolbar">
      <el-input v-model="keyword" placeholder="搜索应用名称或标识" clearable style="width: 240px" />
      <el-radio-group v-model="filter" size="small">
        <el-radio-button value="ALL">全部</el-radio-button>
        <el-radio-button value="ACTIVE">运行中</el-radio-button>
        <el-radio-button value="HAS_URL">有入口</el-radio-button>
      </el-radio-group>
      <div class="spacer" />
      <el-button @click="load">刷新</el-button>
    </div>

    <div v-loading="loading">
      <div v-if="visibleApps.length" class="platform-grid">
        <article v-for="app in visibleApps" :key="app.id" class="app-card"
                 :class="{ clickable: !!app.appUrl }" @click="enter(app)">
          <div class="app-top">
            <div class="app-icon" :style="iconStyle(app)">
              <img v-if="app.logoUrl" :src="app.logoUrl" :alt="app.clientName"/>
              <span v-else>{{ initial(app) }}</span>
            </div>
            <span class="app-status">
              <i class="dot" :class="statusClass(app)"></i>
              {{ statusLabel(app) }}
            </span>
          </div>

          <div class="app-name">{{ app.clientName }}</div>
          <div class="app-id mono">{{ app.clientId }}</div>
          <p class="app-desc">{{ app.remark || '未填写说明' }}</p>

          <div class="app-foot">
            <span class="app-type">{{ typeLabel(app.clientType) }}</span>
            <span class="enter-btn" :class="{ disabled: !app.appUrl }">
              {{ app.appUrl ? '进入' : '未配置入口' }}
              <span v-if="app.appUrl" class="arrow">→</span>
            </span>
          </div>
        </article>
      </div>
      <el-empty v-else-if="!loading" description="没有符合条件的应用"/>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import api from '../api'

const apps = ref([])
const loading = ref(false)
const keyword = ref('')
const filter = ref('ALL')

const TYPE_LABELS = {
  WEB_SERVER: '服务端 Web',
  PUBLIC_SPA: '公开客户端',
  SERVICE: '服务间调用',
  DEVICE: '设备码'
}
const STATUS_LABELS = { ACTIVE: '运行中', DISABLED: '已停用' }

const typeLabel = (v) => TYPE_LABELS[v] || v || '未知'
const statusLabel = (v) => STATUS_LABELS[v.status] || v.status

const counts = computed(() => ({
  active: apps.value.filter((a) => a.status === 'ACTIVE').length,
  publicClient: apps.value.filter((a) => a.clientType === 'PUBLIC_SPA').length,
  service: apps.value.filter((a) => a.clientType === 'SERVICE').length
}))

const visibleApps = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  return apps.value.filter((app) => {
    if (filter.value === 'ACTIVE' && app.status !== 'ACTIVE') return false
    if (filter.value === 'HAS_URL' && !app.appUrl) return false
    if (!kw) return true
    return `${app.clientName || ''} ${app.clientId || ''}`.toLowerCase().includes(kw)
  })
})

function initial(app) {
  const source = app.clientName || app.clientId || '?'
  return source.trim().charAt(0).toUpperCase()
}

function iconStyle(app) {
  if (app.logoUrl) {
    return { background: '#fff', border: '1px solid #e6ecf5' }
  }
  if (app.themeColor) {
    return { background: app.themeColor, color: '#fff' }
  }
  return { background: '#e8f0fe', color: '#1d4ed8' }
}

function statusClass(app) {
  if (app.status === 'ACTIVE') return 'on'
  if (app.status === 'DISABLED') return 'off'
  return 'warn'
}

async function load() {
  loading.value = true
  try {
    apps.value = await api.clients()
  } finally {
    loading.value = false
  }
}

function enter(app) {
  if (!app.appUrl) {
    ElMessage.info('该应用尚未配置访问地址，暂无可用入口')
    return
  }
  window.open(app.appUrl, '_blank', 'noopener')
}

onMounted(load)
</script>

<style scoped>
.platform-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(258px, 1fr));
  gap: 16px;
}

.app-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 20px;
  background: #fff;
  border: 1px solid #e8edf5;
  border-radius: 12px;
  transition: border-color .2s, transform .2s, box-shadow .2s;
}

.app-card.clickable {
  cursor: pointer;
}

.app-card.clickable:hover {
  border-color: #bcd0f0;
  transform: translateY(-3px);
  box-shadow: 0 10px 24px rgba(15, 23, 42, .08);
}

.app-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 2px;
}

.app-icon {
  width: 46px;
  height: 46px;
  border-radius: 13px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 19px;
  font-weight: 600;
  overflow: hidden;
  flex-shrink: 0;
}

.app-icon img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.app-status {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  color: #94a3b8;
}

.dot {
  width: 7px;
  height: 7px;
  border-radius: 50%;
}

.dot.on { background: #16a34a; }
.dot.off { background: #cbd5e1; }
.dot.warn { background: #d97706; }

.app-name {
  font-size: 15px;
  font-weight: 600;
  color: #0f172a;
  line-height: 1.4;
}

.app-id {
  font-size: 11px;
  color: #94a3b8;
}

.app-desc {
  margin: 2px 0 0;
  font-size: 12.5px;
  line-height: 1.6;
  color: #64748b;
  min-height: 40px;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.app-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-top: 1px solid #eef2f8;
  padding-top: 12px;
  margin-top: auto;
}

.app-type {
  font-size: 11px;
  color: #94a3b8;
}

.enter-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12.5px;
  font-weight: 500;
  color: #1d4ed8;
  background: #eef4ff;
  border-radius: 8px;
  padding: 5px 11px;
}

.enter-btn.disabled {
  color: #94a3b8;
  background: #f4f6fb;
}

.arrow {
  font-size: 12px;
}
</style>
