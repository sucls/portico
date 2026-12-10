<template>
  <div>
    <h2 class="page-title">用户管理</h2>
    <p class="page-desc">统一账号的唯一来源。账号状态、角色与密码策略在此集中管理。</p>

    <div class="toolbar">
      <el-input v-model="query.keyword" placeholder="用户名 / 姓名" clearable style="width: 220px" @keyup.enter="load" />
      <el-select v-model="query.status" placeholder="状态" clearable style="width: 130px" @change="load">
        <el-option label="正常" value="ACTIVE" />
        <el-option label="禁用" value="DISABLED" />
        <el-option label="锁定" value="LOCKED" />
      </el-select>
      <el-button @click="load">查询</el-button>
      <div class="spacer" />
      <el-button type="primary" @click="openCreate">新建用户</el-button>
    </div>

    <el-table :data="rows" v-loading="loading" border>
      <el-table-column prop="username" label="用户名" width="160" />
      <el-table-column label="姓名" width="140">
        <template #default="{ row }">{{ row.realName || row.nickname || '-' }}</template>
      </el-table-column>
      <el-table-column prop="email" label="邮箱" min-width="180" />
      <el-table-column prop="phone" label="手机号" width="140" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="lastLoginAt" label="最近登录" width="180" />
      <el-table-column label="操作" width="320" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="primary" @click="openReset(row)">重置密码</el-button>
          <el-button link @click="toggleStatus(row)">{{ row.status === 'ACTIVE' ? '禁用' : '启用' }}</el-button>
          <el-button v-if="row.status === 'LOCKED'" link type="warning" @click="unlock(row)">解锁</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination style="margin-top: 14px" background layout="total, prev, pager, next"
                   :total="total" :page-size="query.size" :current-page="query.page"
                   @current-change="onPage" />

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑用户' : '新建用户'" width="560px" destroy-on-close>
      <el-form :model="form" label-width="90px">
        <el-form-item label="用户名" required>
          <el-input v-model="form.username" :disabled="!!form.id" />
        </el-form-item>
        <el-form-item :label="form.id ? '新密码' : '初始密码'" :required="!form.id">
          <el-input v-model="form.password" type="password" show-password
                    :placeholder="form.id ? '留空表示不修改' : '至少 8 位'" />
        </el-form-item>
        <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="form.email" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
        <el-form-item label="角色">
          <el-select v-model="form.roleIds" multiple style="width: 100%">
            <el-option v-for="r in roleOptions" :key="r.id" :label="`${r.name} (${r.code})`" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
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

const rows = ref([])
const total = ref(0)
const roleOptions = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)

const query = reactive({ keyword: '', status: '', page: 1, size: 20 })
const form = reactive({ id: null, username: '', password: '', realName: '', email: '', phone: '', remark: '', roleIds: [] })

const STATUS = { ACTIVE: ['正常', 'success'], DISABLED: ['禁用', 'info'], LOCKED: ['锁定', 'danger'], EXPIRED: ['过期', 'warning'] }
const statusLabel = (s) => STATUS[s]?.[0] || s
const statusType = (s) => STATUS[s]?.[1] || 'info'

async function load() {
  loading.value = true
  try {
    const data = await api.users({ ...query })
    rows.value = data.records
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function onPage(page) {
  query.page = page
  load()
}

function openCreate() {
  Object.assign(form, { id: null, username: '', password: '', realName: '', email: '', phone: '', remark: '', roleIds: [] })
  dialogVisible.value = true
}

async function openEdit(row) {
  const detail = await api.userDetail(row.id)
  Object.assign(form, {
    id: detail.user.id,
    username: detail.user.username,
    password: '',
    realName: detail.user.realName,
    email: detail.user.email,
    phone: detail.user.phone,
    remark: detail.user.remark,
    roleIds: detail.roles.map((r) => r.id)
  })
  dialogVisible.value = true
}

async function save() {
  saving.value = true
  try {
    if (form.id) {
      await api.updateUser(form.id, { ...form })
      ElMessage.success('已保存')
    } else {
      await api.createUser({ ...form })
      ElMessage.success('用户已创建')
    }
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function openReset(row) {
  const { value } = await ElMessageBox.prompt(`为「${row.username}」设置新密码（至少 8 位）`, '重置密码', {
    inputType: 'password',
    inputValidator: (v) => (v && v.length >= 8) || '密码长度不得少于 8 位'
  })
  await api.resetPassword(row.id, { password: value, mustChange: true })
  ElMessage.success('密码已重置，用户下次登录须修改')
}

async function toggleStatus(row) {
  await api.setUserStatus(row.id, row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE')
  ElMessage.success('状态已更新')
  load()
}

async function unlock(row) {
  await api.unlockUser(row.id)
  ElMessage.success('已解锁')
  load()
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除用户「${row.username}」？`, '删除用户', { type: 'warning' })
  await api.deleteUser(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  roleOptions.value = await api.roles({})
  load()
})
</script>
