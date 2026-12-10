<template>
  <div>
    <h2 class="page-title">平台概览</h2>
    <p class="page-desc">统一认证中心的运行态摘要，数据实时取自平台数据库。</p>

    <el-row :gutter="16">
      <el-col :span="6"><div class="stat-card"><div class="stat-label">用户总数</div><div class="stat-value">{{ data.users }}</div></div></el-col>
      <el-col :span="6"><div class="stat-card"><div class="stat-label">接入应用</div><div class="stat-value">{{ data.clients }}</div></div></el-col>
      <el-col :span="6"><div class="stat-card"><div class="stat-label">角色数量</div><div class="stat-value">{{ data.roles }}</div></div></el-col>
      <el-col :span="6"><div class="stat-card"><div class="stat-label">24 小时登录失败</div><div class="stat-value" :style="{ color: data.failures24h > 0 ? '#dc2626' : '#0f172a' }">{{ data.failures24h }}</div></div></el-col>
    </el-row>

    <el-card shadow="never" style="margin-top: 18px">
      <template #header><span style="font-weight: 600">平台能力</span></template>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="协议">OAuth 2.1 / OpenID Connect 1.0</el-descriptions-item>
        <el-descriptions-item label="令牌">JWT（RS256，支持密钥轮换）</el-descriptions-item>
        <el-descriptions-item label="登录方式">账号密码（支持验证码、失败锁定）</el-descriptions-item>
        <el-descriptions-item label="会话">Redis 共享会话，支持强制下线</el-descriptions-item>
        <el-descriptions-item label="授权记录">数据库持久化，可审计、可吊销</el-descriptions-item>
        <el-descriptions-item label="接入方式">授权码 + PKCE / 客户端凭证</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card shadow="never" style="margin-top: 18px">
      <template #header><span style="font-weight: 600">接入指引</span></template>
      <el-steps :active="3" align-center>
        <el-step title="注册应用" description="在「应用管理」创建客户端，获取 client_id / secret" />
        <el-step title="配置回调" description="登记精确回调地址，SPA 类型自动启用 PKCE" />
        <el-step title="对接协议" description="跳转授权端点，用授权码换取令牌" />
      </el-steps>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive } from 'vue'
import api from '../api'

const data = reactive({ users: 0, clients: 0, roles: 0, failures24h: 0 })

onMounted(async () => {
  Object.assign(data, await api.overview())
})
</script>
