<template>
  <div>
    <h2 class="page-title">应用管理</h2>
    <p class="page-desc">注册接入系统并管理其凭据、回调地址与授权范围。密钥仅在创建或重置时展示一次。</p>

    <div class="toolbar">
      <el-input v-model="keyword" placeholder="按应用标识或名称搜索" clearable style="width: 260px" @keyup.enter="load" />
      <el-button @click="load">查询</el-button>
      <div class="spacer" />
      <el-button type="primary" @click="openCreate">注册应用</el-button>
    </div>

    <el-table :data="rows" v-loading="loading" border>
      <el-table-column label="图标" width="70" align="center">
        <template #default="{ row }">
          <el-avatar :size="32" shape="square" :src="row.logoUrl || undefined"
                     :style="row.logoUrl ? {} : { background: row.themeColor || '#e8f0fe', color: row.themeColor ? '#fff' : '#1d4ed8', fontSize: '13px' }">
            {{ initial(row) }}
          </el-avatar>
        </template>
      </el-table-column>
      <el-table-column prop="clientId" label="应用标识" width="180">
        <template #default="{ row }"><span class="mono">{{ row.clientId }}</span></template>
      </el-table-column>
      <el-table-column prop="clientName" label="应用名称" min-width="160" />
      <el-table-column label="类型" width="130">
        <template #default="{ row }">
          <el-tag size="small" effect="plain">{{ typeLabel(row.clientType) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="scopes" label="授权范围" min-width="180" />
      <el-table-column label="访问策略" width="110">
        <template #default="{ row }">{{ policyLabel(row.accessPolicy) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" size="small">
            {{ row.status === 'ACTIVE' ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="280" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button v-if="row.clientType !== 'PUBLIC_SPA'" link type="primary" @click="rotateSecret(row)">重置密钥</el-button>
          <el-button link @click="toggleStatus(row)">{{ row.status === 'ACTIVE' ? '停用' : '启用' }}</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑应用' : '注册应用'" width="720px" destroy-on-close>
      <el-form :model="form" label-width="120px">
        <el-form-item label="应用标识" required>
          <el-input v-model="form.clientId" :disabled="!!form.id" placeholder="仅字母、数字、点、下划线、短横线" />
        </el-form-item>
        <el-form-item label="应用名称" required>
          <el-input v-model="form.clientName" placeholder="展示在登录页与同意页" />
        </el-form-item>
        <el-form-item label="应用图标">
          <div style="display: flex; gap: 12px; align-items: center; width: 100%">
            <el-avatar :size="40" shape="square" :src="form.logoUrl || undefined"
                       :style="form.logoUrl ? {} : { background: form.themeColor || '#e8f0fe', color: form.themeColor ? '#fff' : '#1d4ed8', fontSize: '16px' }">
              {{ initial(form) }}
            </el-avatar>
            <el-input v-model="form.logoUrl" placeholder="图标地址，如 https://app.example.com/logo.svg" clearable />
          </div>
          <div style="color: #64748b; font-size: 12px; line-height: 1.6">
            显示在「平台」页卡片的左上角。留空则用名称首字母 + 主题色生成；建议方形、64×64 以上，支持 PNG/SVG。
          </div>
        </el-form-item>
        <el-form-item label="访问地址">
          <el-input v-model="form.appUrl" placeholder="https://app.example.com" />
          <div style="color: #64748b; font-size: 12px; line-height: 1.6">
            「平台」页点击卡片跳转的地址。留空则卡片显示「未配置入口」且不可点击。
          </div>
        </el-form-item>
        <el-form-item label="主题色">
          <el-color-picker v-model="form.themeColor" />
          <span style="margin-left: 8px; color: #64748b; font-size: 12px">未配置图标时作底色，也用于卡片强调色</span>
        </el-form-item>
        <el-form-item label="应用类型">
          <el-select v-model="form.clientType" style="width: 100%">
            <el-option label="服务端 Web（授权码）" value="WEB_SERVER" />
            <el-option label="单页应用 / 移动端（PKCE）" value="PUBLIC_SPA" />
            <el-option label="服务间调用（客户端凭证）" value="SERVICE" />
          </el-select>
        </el-form-item>
        <el-form-item label="回调地址">
          <el-input v-model="form.redirectUrisText" type="textarea" :rows="2"
                    placeholder="每行一个，需精确匹配，例如 https://app.example.com/login/oauth2/code/uaa" />
        </el-form-item>
        <el-form-item label="登出回调">
          <el-input v-model="form.postLogoutUrisText" type="textarea" :rows="2" placeholder="每行一个" />
        </el-form-item>
        <el-form-item label="授权范围">
          <el-select v-model="form.scopes" multiple style="width: 100%">
            <el-option v-for="s in scopeOptions" :key="s.code" :label="`${s.name} (${s.code})`" :value="s.code" />
          </el-select>
        </el-form-item>
        <el-form-item label="访问令牌有效期">
          <el-input-number v-model="form.accessTokenTtlMinutes" :min="1" :max="10080" />
          <span style="margin-left: 8px; color: #64748b; font-size: 12px">分钟</span>
        </el-form-item>
        <el-form-item label="刷新令牌有效期">
          <el-input-number v-model="form.refreshTokenTtlMinutes" :min="1" :max="10080" />
          <span style="margin-left: 8px; color: #64748b; font-size: 12px">分钟（公开客户端不签发刷新令牌）</span>
        </el-form-item>
        <el-form-item label="访问策略">
          <el-select v-model="form.accessPolicy" style="width: 100%">
            <el-option label="全部有效用户" value="ALL" />
            <el-option label="指定角色" value="ROLE" />
            <el-option label="指定用户" value="USER" />
          </el-select>
        </el-form-item>
        <el-form-item label="同意页">
          <el-switch v-model="form.requireConsent" />
          <span style="margin-left: 8px; color: #64748b; font-size: 12px">开启后首次授权需用户确认范围</span>
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="secretVisible" title="客户端密钥" width="520px">
      <el-alert type="warning" :closable="false" show-icon
                title="密钥仅展示一次，请立即保存到接入系统的配置中。" />
      <el-input v-model="plainSecret" readonly style="margin-top: 14px">
        <template #append><el-button @click="copySecret">复制</el-button></template>
      </el-input>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const rows = ref([])
const scopeOptions = ref([])
const keyword = ref('')
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const secretVisible = ref(false)
const plainSecret = ref('')

const form = reactive({
  id: null, clientId: '', clientName: '', clientType: 'WEB_SERVER',
  logoUrl: '', appUrl: '', themeColor: '',
  redirectUrisText: '', postLogoutUrisText: '', scopes: ['openid', 'profile', 'roles'],
  accessTokenTtlMinutes: 30, refreshTokenTtlMinutes: 1440,
  accessPolicy: 'ALL', requireConsent: false, remark: ''
})

const TYPE_LABELS = { WEB_SERVER: '服务端 Web', PUBLIC_SPA: '单页应用', SERVICE: '服务间调用', DEVICE: '设备码' }
const POLICY_LABELS = { ALL: '全部用户', ROLE: '指定角色', USER: '指定用户' }
const typeLabel = (v) => TYPE_LABELS[v] || v
/** 无图标时的占位：取名称首字母 */
const initial = (row) => (row.clientName || row.clientId || '?').trim().charAt(0).toUpperCase()
const policyLabel = (v) => POLICY_LABELS[v] || v

async function load() {
  loading.value = true
  try {
    rows.value = await api.clients(keyword.value)
  } finally {
    loading.value = false
  }
}

function resetForm() {
  Object.assign(form, {
    id: null, clientId: '', clientName: '', clientType: 'WEB_SERVER',
    logoUrl: '', appUrl: '', themeColor: '',
    redirectUrisText: '', postLogoutUrisText: '', scopes: ['openid', 'profile', 'roles'],
    accessTokenTtlMinutes: 30, refreshTokenTtlMinutes: 1440,
    accessPolicy: 'ALL', requireConsent: false, remark: ''
  })
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

async function openEdit(row) {
  resetForm()
  const detail = await api.clientDetail(row.id)
  const client = detail.client
  Object.assign(form, {
    id: client.id,
    clientId: client.clientId,
    clientName: client.clientName,
    clientType: client.clientType,
    logoUrl: client.logoUrl || '',
    appUrl: client.appUrl || '',
    themeColor: client.themeColor || '',
    redirectUrisText: (client.redirectUris || '').split(',').filter(Boolean).join('\n'),
    postLogoutUrisText: (client.postLogoutRedirectUris || '').split(',').filter(Boolean).join('\n'),
    scopes: (client.scopes || '').split(',').filter(Boolean),
    accessTokenTtlMinutes: client.accessTokenTtlMinutes,
    refreshTokenTtlMinutes: client.refreshTokenTtlMinutes,
    accessPolicy: client.accessPolicy,
    requireConsent: client.requireConsent,
    remark: client.remark
  })
  dialogVisible.value = true
}

function payload() {
  return {
    clientId: form.clientId,
    clientName: form.clientName,
    clientType: form.clientType,
    logoUrl: form.logoUrl.trim() || null,
    appUrl: form.appUrl.trim() || null,
    themeColor: form.themeColor || null,
    redirectUris: form.redirectUrisText.split('\n').map((s) => s.trim()).filter(Boolean),
    postLogoutRedirectUris: form.postLogoutUrisText.split('\n').map((s) => s.trim()).filter(Boolean),
    scopes: form.scopes,
    accessTokenTtlMinutes: form.accessTokenTtlMinutes,
    refreshTokenTtlMinutes: form.refreshTokenTtlMinutes,
    accessPolicy: form.accessPolicy,
    requireConsent: form.requireConsent,
    remark: form.remark
  }
}

async function save() {
  saving.value = true
  try {
    if (form.id) {
      await api.updateClient(form.id, payload())
      ElMessage.success('已保存')
    } else {
      const result = await api.createClient(payload())
      ElMessage.success('应用已注册')
      if (result.clientSecret) {
        plainSecret.value = result.clientSecret
        secretVisible.value = true
      }
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function rotateSecret(row) {
  await ElMessageBox.confirm(`确认重置「${row.clientName}」的密钥？旧密钥立即失效。`, '重置密钥', { type: 'warning' })
  const result = await api.rotateSecret(row.id)
  plainSecret.value = result.clientSecret
  secretVisible.value = true
}

async function toggleStatus(row) {
  const next = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  await api.setClientStatus(row.id, next)
  ElMessage.success('状态已更新')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除应用「${row.clientName}」？该操作不可恢复。`, '删除应用', { type: 'warning' })
  await api.deleteClient(row.id)
  ElMessage.success('已删除')
  load()
}

async function copySecret() {
  await navigator.clipboard.writeText(plainSecret.value)
  ElMessage.success('已复制')
}

onMounted(async () => {
  scopeOptions.value = await api.scopes()
  load()
})
</script>
