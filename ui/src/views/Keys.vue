<template>
  <div>
    <h2 class="page-title">签名密钥</h2>
    <p class="page-desc">JWT 使用 RSA 私钥签名。轮换后旧密钥保留至保留期结束，确保在途令牌仍可验证。</p>

    <div class="toolbar">
      <el-button type="primary" @click="rotate">轮换密钥</el-button>
      <div class="spacer" />
      <span style="font-size: 12px; color: #64748b">公开端点：/oauth2/jwks</span>
    </div>

    <el-table :data="keys" v-loading="loading" border>
      <el-table-column prop="kid" label="Key ID" width="220" />
      <el-table-column prop="algorithm" label="算法" width="100" />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'" size="small">
            {{ row.status === 'ACTIVE' ? '签发中' : '已退役' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="200" />
      <el-table-column prop="expireAt" label="失效时间" />
    </el-table>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import api from '../api'

const keys = ref([])
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    keys.value = await api.keys()
  } finally {
    loading.value = false
  }
}

async function rotate() {
  await ElMessageBox.confirm('轮换后新签发的令牌使用新密钥，旧令牌在保留期内仍可验证。确认继续？', '轮换密钥', { type: 'warning' })
  await api.rotateKey()
  ElMessage.success('密钥轮换成功')
  load()
}

onMounted(load)
</script>
