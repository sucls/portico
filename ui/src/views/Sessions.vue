<template>
  <div>
    <h2 class="page-title">在线会话</h2>
    <p class="page-desc">会话存放在 Redis，可跨实例共享。按用户名检索后可将某次登录强制下线，用户下次请求会被要求重新认证。</p>

    <div class="toolbar">
      <el-input v-model="username" placeholder="输入用户名，如 admin" clearable style="width: 260px"
                @keyup.enter="load" />
      <el-button type="primary" :loading="loading" @click="load">查询会话</el-button>
      <span style="font-size: 12px; color: #94a3b8">用户名需精确匹配</span>
    </div>

    <el-empty v-if="queried && rows.length === 0" description="该用户当前没有活跃会话" />

    <el-table v-else :data="rows" v-loading="loading" border>
      <el-table-column prop="state" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.state === '已认证' ? 'success' : 'info'" size="small">{{ row.state }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="会话 ID" min-width="300">
        <template #default="{ row }"><span class="mono">{{ row.sessionId }}</span></template>
      </el-table-column>
      <el-table-column label="创建时间" width="180">
        <template #default="{ row }">{{ fmt(row.creationTime) }}</template>
      </el-table-column>
      <el-table-column label="最近访问" width="180">
        <template #default="{ row }">{{ fmt(row.lastAccessedTime) }}</template>
      </el-table-column>
      <el-table-column label="空闲上限" width="110">
        <template #default="{ row }">{{ Math.round(row.maxInactiveSeconds / 60) }} 分钟</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button link type="danger" @click="kill(row)">强制下线</el-button>
        </template>
      </el-table-column>
    </el-table>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const username = ref('')
const rows = ref([])
const loading = ref(false)
const queried = ref(false)

/** 兼容 ISO 字符串与 Jackson 数组两种时间序列化形式。 */
function fmt(value) {
  if (!value) return '-'
  if (Array.isArray(value)) {
    const [y, m, d, h = 0, mi = 0, s = 0] = value
    const p = (n) => String(n).padStart(2, '0')
    return `${y}-${p(m)}-${p(d)} ${p(h)}:${p(mi)}:${p(s)}`
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  const p = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${p(date.getMonth() + 1)}-${p(date.getDate())} `
    + `${p(date.getHours())}:${p(date.getMinutes())}:${p(date.getSeconds())}`
}

async function load() {
  if (!username.value.trim()) {
    ElMessage.warning('请输入用户名')
    return
  }
  loading.value = true
  try {
    rows.value = await api.sessions(username.value.trim())
    queried.value = true
  } finally {
    loading.value = false
  }
}

async function kill(row) {
  await ElMessageBox.confirm('强制下线后该会话立即失效，确认继续？', '强制下线', { type: 'warning' })
  await api.killSession(row.sessionId)
  ElMessage.success('已强制下线')
  load()
}
</script>
