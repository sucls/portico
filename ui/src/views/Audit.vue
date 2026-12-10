<template>
  <div>
    <h2 class="page-title">审计日志</h2>
    <p class="page-desc">登录行为与管理操作均留痕，用于安全追溯与合规检查。</p>

    <el-tabs v-model="tab">
      <el-tab-pane label="登录日志" name="login">
        <div class="toolbar">
          <el-input v-model="loginQuery.username" placeholder="用户名" clearable style="width: 200px" @keyup.enter="loadLogin" />
          <el-select v-model="loginQuery.success" placeholder="结果" clearable style="width: 130px" @change="loadLogin">
            <el-option label="成功" :value="true" />
            <el-option label="失败" :value="false" />
          </el-select>
          <el-button @click="loadLogin">查询</el-button>
        </div>
        <el-table :data="loginRows" v-loading="loginLoading" border>
          <el-table-column prop="createdAt" label="时间" width="190" />
          <el-table-column prop="username" label="用户名" width="150" />
          <el-table-column label="结果" width="90">
            <template #default="{ row }">
              <el-tag :type="row.success ? 'success' : 'danger'" size="small">{{ row.success ? '成功' : '失败' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="failureReason" label="失败原因" min-width="180" />
          <el-table-column prop="ip" label="IP" width="140" />
          <el-table-column prop="userAgent" label="客户端" min-width="200" show-overflow-tooltip />
        </el-table>
        <el-pagination style="margin-top: 14px" background layout="total, prev, pager, next"
                       :total="loginTotal" :page-size="loginQuery.size" :current-page="loginQuery.page"
                       @current-change="(p) => { loginQuery.page = p; loadLogin() }" />
      </el-tab-pane>

      <el-tab-pane label="管理操作" name="audit">
        <div class="toolbar">
          <el-input v-model="auditQuery.actor" placeholder="操作人" clearable style="width: 200px" @keyup.enter="loadAudit" />
          <el-button @click="loadAudit">查询</el-button>
        </div>
        <el-table :data="auditRows" v-loading="auditLoading" border>
          <el-table-column prop="createdAt" label="时间" width="190" />
          <el-table-column prop="actor" label="操作人" width="140" />
          <el-table-column prop="action" label="动作" width="200" />
          <el-table-column prop="targetType" label="对象类型" width="120" />
          <el-table-column prop="targetId" label="对象 ID" width="100" />
          <el-table-column prop="detail" label="详情" min-width="200" show-overflow-tooltip />
        </el-table>
        <el-pagination style="margin-top: 14px" background layout="total, prev, pager, next"
                       :total="auditTotal" :page-size="auditQuery.size" :current-page="auditQuery.page"
                       @current-change="(p) => { auditQuery.page = p; loadAudit() }" />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import api from '../api'

const tab = ref('login')
const loginRows = ref([])
const auditRows = ref([])
const loginTotal = ref(0)
const auditTotal = ref(0)
const loginLoading = ref(false)
const auditLoading = ref(false)

const loginQuery = reactive({ username: '', success: '', page: 1, size: 20 })
const auditQuery = reactive({ actor: '', page: 1, size: 20 })

async function loadLogin() {
  loginLoading.value = true
  try {
    const data = await api.loginLogs({ ...loginQuery, success: loginQuery.success === '' ? undefined : loginQuery.success })
    loginRows.value = data.records
    loginTotal.value = data.total
  } finally {
    loginLoading.value = false
  }
}

async function loadAudit() {
  auditLoading.value = true
  try {
    const data = await api.auditLogs({ ...auditQuery })
    auditRows.value = data.records
    auditTotal.value = data.total
  } finally {
    auditLoading.value = false
  }
}

watch(tab, (value) => {
  if (value === 'audit' && auditRows.value.length === 0) loadAudit()
})

onMounted(loadLogin)
</script>
