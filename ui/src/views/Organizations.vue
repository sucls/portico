<template>
  <div>
    <h2 class="page-title">组织架构</h2>
    <p class="page-desc">组织树用于给用户归属，并作为令牌中的 org 声明。编码全局唯一，修改上级会自动重算子树路径。</p>

    <div class="toolbar">
      <el-button type="primary" @click="openCreate(null)">新建根组织</el-button>
      <div class="spacer" />
      <el-button @click="load">刷新</el-button>
    </div>

    <el-table :data="tree" v-loading="loading" row-key="id" border default-expand-all
              :tree-props="{ children: 'children' }">
      <el-table-column prop="name" label="组织名称" min-width="200" />
      <el-table-column prop="code" label="组织编码" width="160">
        <template #default="{ row }"><span class="mono">{{ row.code }}</span></template>
      </el-table-column>
      <el-table-column prop="fullPath" label="物化路径" min-width="180">
        <template #default="{ row }"><span class="mono" style="color: #64748b">{{ row.fullPath }}</span></template>
      </el-table-column>
      <el-table-column prop="sortNo" label="排序" width="80" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" size="small">
            {{ row.status === 'ACTIVE' ? '启用' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openCreate(row)">添加下级</el-button>
          <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
          <el-button link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑组织' : '新建组织'" width="520px" destroy-on-close>
      <el-form :model="form" label-width="90px">
        <el-form-item label="上级组织">
          <el-select v-model="form.parentId" clearable placeholder="不选表示根组织" style="width: 100%">
            <el-option v-for="o in flatOptions" :key="o.id" :label="`${o.name} (${o.code})`" :value="o.id"
                       :disabled="form.id === o.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="组织编码" required>
          <el-input v-model="form.code" placeholder="如 HQ、RD、RD_BJ" />
        </el-form-item>
        <el-form-item label="组织名称" required><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sortNo" :min="0" :max="9999" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio value="ACTIVE">启用</el-radio>
            <el-radio value="DISABLED">停用</el-radio>
          </el-radio-group>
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
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const rows = ref([])
const loading = ref(false)
const saving = ref(false)
const dialogVisible = ref(false)

const form = reactive({ id: null, parentId: null, code: '', name: '', sortNo: 0, status: 'ACTIVE', remark: '' })

/** 把平铺列表还原为树；父节点缺失的记录按根节点处理，避免整棵子树丢失。 */
const tree = computed(() => {
  const map = new Map()
  rows.value.forEach((item) => map.set(item.id, { ...item, children: [] }))
  const roots = []
  map.forEach((node) => {
    const parent = node.parentId != null ? map.get(node.parentId) : null
    if (parent) {
      parent.children.push(node)
    } else {
      roots.push(node)
    }
  })
  const sort = (list) => {
    list.sort((a, b) => (a.sortNo ?? 0) - (b.sortNo ?? 0) || a.id - b.id)
    list.forEach((n) => sort(n.children))
  }
  sort(roots)
  return roots
})

const flatOptions = computed(() => rows.value)

async function load() {
  loading.value = true
  try {
    rows.value = await api.orgs()
  } finally {
    loading.value = false
  }
}

function openCreate(parent) {
  Object.assign(form, {
    id: null, parentId: parent?.id ?? null, code: '', name: '',
    sortNo: 0, status: 'ACTIVE', remark: ''
  })
  dialogVisible.value = true
}

function openEdit(row) {
  Object.assign(form, {
    id: row.id, parentId: row.parentId, code: row.code, name: row.name,
    sortNo: row.sortNo ?? 0, status: row.status || 'ACTIVE', remark: row.remark
  })
  dialogVisible.value = true
}

async function save() {
  saving.value = true
  try {
    const payload = {
      parentId: form.parentId ?? null, code: form.code.trim(), name: form.name.trim(),
      sortNo: form.sortNo, status: form.status, remark: form.remark
    }
    if (form.id) {
      await api.updateOrg(form.id, payload)
    } else {
      await api.createOrg(payload)
    }
    ElMessage.success('已保存')
    dialogVisible.value = false
    load()
  } finally {
    saving.value = false
  }
}

async function remove(row) {
  await ElMessageBox.confirm(`确认删除组织「${row.name}」？存在下级或关联用户时会被拒绝。`, '删除组织', { type: 'warning' })
  await api.deleteOrg(row.id)
  ElMessage.success('已删除')
  load()
}

onMounted(load)
</script>
