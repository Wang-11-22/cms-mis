<template>
  <div>
    <el-card shadow="never" class="welcome">
      <div class="welcome-row">
        <div>
          <div class="hello">你好，{{ userName }}</div>
          <div class="sub">
            <el-tag v-if="roleLabel" size="small" type="success">{{ roleLabel }}</el-tag>
            <span class="perms">当前账号拥有 {{ permCount }} 项操作权限</span>
          </div>
        </div>
        <div class="hint">菜单与按钮均按权限码渲染，接口另由后端 AOP 二次校验</div>
      </div>
    </el-card>

    <el-row :gutter="16" class="mt">
      <el-col v-for="card in cards" :key="card.label" :span="6">
        <el-card shadow="hover">
          <div class="card-label">{{ card.label }}</div>
          <div class="card-value">{{ card.value }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card class="mt" shadow="never">
      <template #header>开发提示</template>
      <p>前端基建已就绪：Vite + Vue 3 + Element Plus + Router + axios。</p>
      <p>已接入：登录、退出、路由守卫、菜单权限过滤、文章列表。</p>
      <p>待接入：分类与标签页、审核页、日志页、用户管理页、工作台统计。</p>
    </el-card>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { currentPermissions, currentRole, currentUserName } from '@/api/session'

const cards = [
  { label: '文章总数', value: '-' },
  { label: '待审核', value: '-' },
  { label: '用户数', value: '-' },
  { label: '今日发布', value: '-' }
]

const roleNameMap = { ADMIN: '管理员', EDITOR: '编辑', AUDITOR: '审核' }

const userName = computed(() => currentUserName() || '未登录')
const roleLabel = computed(() => roleNameMap[currentRole()] || '')
const permCount = computed(() => currentPermissions().length)
</script>

<style scoped>
.welcome-row { display: flex; align-items: center; justify-content: space-between; }
.hello { font-size: 18px; font-weight: 600; margin-bottom: 6px; }
.sub { display: flex; align-items: center; gap: 10px; }
.perms { color: #606266; font-size: 13px; }
.hint { color: #909399; font-size: 12px; }
.card-label { color: #909399; font-size: 13px; }
.card-value { font-size: 26px; font-weight: 600; margin-top: 8px; }
.mt { margin-top: 16px; }
</style>
