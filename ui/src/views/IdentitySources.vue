<template>
  <div>
    <h2 class="page-title">身份源</h2>
    <p class="page-desc">
      第三方登录入口（Google / GitHub / 微信 …）。启用后会出现在登录页，下游应用无感。
      回调地址必须填 <code>{{ origin }}/federated/callback/{标识}</code>，并在上游登记一致。
    </p>

    <div class="toolbar">
      <div class="spacer" />
      <el-button type="primary" @click="openCreate">新增身份源</el-button>
    </div>

    <el-table :data="rows" v-loading="loading" border>
      <el-table-column label="名称" min-width="180">
        <template #default="{ row }">
          <div style="display: flex; gap: 8px; align-items: center">
            <el-avatar v-if="row.icon" :size="26" shape="square" :src="row.icon" />
            <div>
              <div>{{ row.name }}</div>
              <div class="mono" style="color: #64748b; font-size: 12px">{{ row.code }}</div>
            </div>
          </div>
        </template>
      </el-table-column>
      <el-table-column label="类型" width="110">
        <template #default="{ row }">
          <el-tag size="small" effect="plain">{{ typeLabel(row.type) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="Issuer / 端点" min-width="200">
        <template #default="{ row }">
          <span class="mono">{{ row.issuer || '内置端点' }}</span>
        </template>
      </el-table-column>
      <el-table-column label="绑定策略" width="130">
        <template #default="{ row }">{{ bindingLabel(row.bindingMode) }}</template>
      </el-table-column>
      <el-table-column label="密钥" width="90">
        <template #default="{ row }">
          <el-tag size="small" :type="row.secretConfigured ? 'success' : 'info'" effect="plain">
            {{ row.secretConfigured ? '已配置' : '未配置' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" size="small">
            {{ row.status === 'ACTIVE' ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link @click="toggleStatus(row)">{{ row.status === 'ACTIVE' ? '停用' : '启用' }}</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑身份源' : '新增身份源'" width="720px" destroy-on-close>
      <el-form :model="form" label-width="120px">
        <el-form-item label="标识" required>
          <el-input v-model="form.code" placeholder="小写字母、数字、短横线，如 google / github" @input="syncRedirect" />
        </el-form-item>
        <el-form-item label="名称" required>
          <el-input v-model="form.name" placeholder="登录页按钮上的文字" />
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.type" style="width: 100%">
            <el-option label="OIDC（Google / Azure AD / 通用）" value="OIDC" />
            <el-option label="OAuth2（GitHub）" value="OAUTH2" />
            <el-option label="微信（预留）" value="WECHAT" disabled />
          </el-select>
        </el-form-item>
        <el-form-item label="Issuer">
          <el-input v-model="form.issuer" placeholder="https://accounts.google.com（OIDC 必填）" :disabled="form.type !== 'OIDC'" />
          <div style="color: #64748b; font-size: 12px">OIDC 会读取 {issuer}/.well-known/openid-configuration 自动发现端点</div>
        </el-form-item>
        <el-form-item label="client_id" required>
          <el-input v-model="form.clientId" />
        </el-form-item>
        <el-form-item label="client_secret">
          <el-input v-model="form.clientSecret" type="password" show-password
                    :placeholder="form.id && form.secretConfigured ? '已配置，留空表示不修改' : '上游应用的密钥'" />
        </el-form-item>
        <el-form-item label="scope">
          <el-input v-model="form.scopes" placeholder="openid profile email" />
        </el-form-item>
        <el-form-item label="回调地址">
          <el-input v-model="form.redirectUri" :placeholder="`${origin}/federated/callback/${form.code || '{标识}'}`" />
          <div style="color: #64748b; font-size: 12px">必须与上游登记的 redirect_uri 完全一致</div>
        </el-form-item>
        <el-form-item label="绑定策略">
          <el-select v-model="form.bindingMode" style="width: 100%">
            <el-option label="首次登录自动建号（JIT）" value="AUTO_CREATE" />
            <el-option label="必须先在个人中心绑定" value="BIND_ONLY" />
          </el-select>
        </el-form-item>
        <el-form-item label="默认角色">
          <el-select v-model="form.defaultRoleId" clearable placeholder="自动建号时授予" style="width: 100%">
            <el-option v-for="r in roles" :key="r.id" :label="`${r.name} (${r.code})`" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="图标">
          <el-input v-model="form.icon" placeholder="图标 URL，可留空" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortNo" :min="0" :max="999" />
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
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const origin = window.location.origin
const rows = ref([])
const roles = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)

const TYPE_LABELS = { OIDC: 'OIDC', OAUTH2: 'OAuth2', WECHAT: '微信' }
const BINDING_LABELS = { AUTO_CREATE: '自动建号', BIND_ONLY: '先绑定' }
const typeLabel = (v) => TYPE_LABELS[v] || v
const bindingLabel = (v) => BINDING_LABELS[v] || v

const form = reactive({
  id: null, code: '', name: '', type: 'OIDC', issuer: '', clientId: '', clientSecret: '',
  scopes: 'openid profile email', redirectUri: '', bindingMode: 'BIND_ONLY', defaultRoleId: null,
  icon: '', sortNo: 0, remark: ''
})

function resetForm() {
  Object.assign(form, {
    id: null, code: '', name: '', type: 'OIDC', issuer: '', clientId: '', clientSecret: '',
    scopes: 'openid profile email', redirectUri: '', bindingMode: 'BIND_ONLY', defaultRoleId: null,
    icon: '', sortNo: 0, remark: ''
  })
}

function syncRedirect() {
  const code = (form.code || '').trim()
  if (code) form.redirectUri = `${origin}/federated/callback/${code}`
}

async function load() {
  loading.value = true
  try {
    rows.value = await api.idps()
  } finally {
    loading.value = false
  }
}

function openCreate() {
  resetForm()
  dialogVisible.value = true
}

async function openEdit(row) {
  resetForm()
  Object.assign(form, {
    id: row.id,
    code: row.code,
    name: row.name,
    type: row.type,
    issuer: row.issuer || '',
    clientId: row.clientId,
    clientSecret: '',
    scopes: row.scopes || '',
    redirectUri: row.redirectUri || '',
    bindingMode: row.bindingMode,
    defaultRoleId: row.defaultRoleId,
    icon: row.icon || '',
    sortNo: row.sortNo || 0,
    remark: row.remark || ''
  })
  form.secretConfigured = row.secretConfigured
  dialogVisible.value = true
}

async function save() {
  saving.value = true
  try {
    const body = {
      code: form.code, name: form.name, type: form.type, issuer: form.issuer || null,
      clientId: form.clientId, clientSecret: form.clientSecret || null, scopes: form.scopes || null,
      redirectUri: form.redirectUri, bindingMode: form.bindingMode, defaultRoleId: form.defaultRoleId,
      defaultOrgId: null, icon: form.icon || null, sortNo: form.sortNo, status: 'ACTIVE',
      remark: form.remark || null
    }
    if (form.id) {
      await api.updateIdp(form.id, body)
      ElMessage.success('已保存')
    } else {
      await api.createIdp(body)
      ElMessage.success('身份源已创建，登录页已出现对应按钮')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row) {
  const next = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  await api.setIdpStatus(row.id, next)
  ElMessage.success('状态已更新')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除身份源「${row.name}」？已有绑定关系时会拒绝删除。`, '删除身份源', { type: 'warning' })
  await api.deleteIdp(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  try {
    roles.value = await api.roles()
  } catch {
    roles.value = []
  }
  load()
})
</script>
