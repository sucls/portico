<template>
  <div>
    <h2 class="page-title">角色与权限</h2>
    <p class="page-desc">角色承载权限码；权限码可全局或归属某个应用，通过 scope=roles/perms 进入令牌。</p>

    <div class="toolbar">
      <el-input v-model="keyword" placeholder="角色编码 / 名称" clearable style="width: 220px" @keyup.enter="load" />
      <el-button @click="load">查询</el-button>
      <div class="spacer" />
      <el-button type="primary" @click="openCreate">新建角色</el-button>
    </div>

    <el-row :gutter="16">
      <el-col :span="13">
        <el-table :data="rows" v-loading="loading" border>
          <el-table-column prop="code" label="角色编码" width="150" />
          <el-table-column prop="name" label="角色名称" min-width="140" />
          <el-table-column label="类型" width="100">
            <template #default="{ row }">
              <el-tag size="small" :type="row.builtin ? 'warning' : 'info'" effect="plain">
                {{ row.builtin ? '内置' : '自定义' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="240">
            <template #default="{ row }">
              <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
              <el-button link type="primary" @click="openPermissions(row)">分配权限</el-button>
              <el-button link type="danger" :disabled="row.builtin" @click="remove(row)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-col>
      <el-col :span="11">
        <el-card shadow="never">
          <template #header><span style="font-weight: 600">权限目录</span></template>
          <el-table :data="permissionOptions" size="small" border max-height="420">
            <el-table-column prop="code" label="权限码" min-width="180" />
            <el-table-column prop="name" label="名称" min-width="120" />
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑角色' : '新建角色'" width="480px" destroy-on-close>
      <el-form :model="form" label-width="90px">
        <el-form-item label="角色编码" required>
          <el-input v-model="form.code" :disabled="!!form.id" placeholder="如 REPORT_ADMIN" />
        </el-form-item>
        <el-form-item label="角色名称" required><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="permissionVisible" title="分配权限" width="560px">
      <el-checkbox-group v-model="selectedPermissions">
        <el-checkbox v-for="p in permissionOptions" :key="p.id" :value="p.id" style="display: block; margin: 6px 0">
          {{ p.name }} <span class="mono" style="color: #94a3b8">({{ p.code }})</span>
        </el-checkbox>
      </el-checkbox-group>
      <template #footer>
        <el-button @click="permissionVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="savePermissions">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const rows = ref([])
const permissionOptions = ref([])
const selectedPermissions = ref([])
const keyword = ref('')
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)
const permissionVisible = ref(false)
const currentRoleId = ref(null)

const form = reactive({ id: null, code: '', name: '', remark: '' })

async function load() {
  loading.value = true
  try {
    rows.value = await api.roles({ keyword: keyword.value })
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, { id: null, code: '', name: '', remark: '' })
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, { id: row.id, code: row.code, name: row.name, remark: row.remark })
  dialogVisible.value = true
}

async function save() {
  saving.value = true
  try {
    if (form.id) {
      await api.updateRole(form.id, { ...form })
    } else {
      await api.createRole({ ...form })
    }
    ElMessage.success('已保存')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function openPermissions(row) {
  currentRoleId.value = row.id
  selectedPermissions.value = await api.rolePermissionIds(row.id)
  permissionVisible.value = true
}

async function savePermissions() {
  saving.value = true
  try {
    await api.assignPermissions(currentRoleId.value, selectedPermissions.value)
    ElMessage.success('权限已更新')
    permissionVisible.value = false
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除角色「${row.name}」？关联用户将失去该角色。`, '删除角色', { type: 'warning' })
  await api.deleteRole(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(async () => {
  permissionOptions.value = await api.permissions({})
  load()
})
</script>
