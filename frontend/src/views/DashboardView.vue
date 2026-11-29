<template>
  <div class="dash">
    <section class="welcome">
      <div class="left">
        <h2>你好，{{ userName }}</h2>
        <div class="meta">
          <span v-if="roleLabel" class="badge">{{ roleLabel }}</span>
          <span class="perm">当前账号拥有 {{ permCount }} 项操作权限</span>
        </div>
        <p class="hint">菜单与按钮按权限码渲染，接口另由后端 AOP 二次校验</p>
      </div>
      <div class="right-deco">
        <span class="dot dot-1"></span>
        <span class="dot dot-2"></span>
        <span class="dot dot-3"></span>
      </div>
    </section>

    <el-row :gutter="16" class="stats" v-loading="loading">
      <el-col v-for="card in cards" :key="card.label" :xs="12" :sm="12" :md="6">
        <div class="stat">
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-value">{{ card.value }}</div>
          <div v-if="card.hint" class="stat-hint">{{ card.hint }}</div>
        </div>
      </el-col>
    </el-row>

    <section class="tips">
      <h3>开发提示</h3>
      <ul>
        <li>前端基建已就绪：Vite + Vue 3 + Element Plus + Router + axios</li>
        <li>已接入：登录、退出、路由守卫、菜单权限过滤、文章列表</li>
        <li>待接入：分类与标签页、审核页、日志页、用户管理页、工作台统计</li>
      </ul>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { currentPermissions, currentRole, currentUserName } from '@/api/session'
import { getStatsOverview } from '@/api/stats'

const loading = ref(false)
const stats = ref(null)

function fmt(value) {
  return value === null || value === undefined ? '-' : value
}

const cards = computed(() => [
  { label: '文章总数', value: fmt(stats.value?.articleTotal) },
  { label: '待审核', value: fmt(stats.value?.pendingCount) },
  {
    label: '用户数',
    value: fmt(stats.value?.userCount),
    hint: stats.value && stats.value.userCountVisible === false ? '无查看权限' : ''
  },
  { label: '今日发布', value: fmt(stats.value?.todayPublished) }
])

onMounted(loadStats)

async function loadStats() {
  loading.value = true
  try {
    stats.value = await getStatsOverview()
  } catch {
    // 拦截器已提示；保留占位符
  } finally {
    loading.value = false
  }
}

const roleNameMap = { ADMIN: '管理员', EDITOR: '编辑', AUDITOR: '审核' }

const userName = computed(() => currentUserName() || '未登录')
const roleLabel = computed(() => roleNameMap[currentRole()] || '')
const permCount = computed(() => currentPermissions().length)
</script>

<style scoped>
.dash {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.welcome {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 26px 28px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(255, 255, 255, 0.92);
  box-shadow: 0 14px 34px rgba(122, 128, 172, 0.1);
  overflow: hidden;
}
.welcome h2 {
  margin: 0 0 10px;
  font-size: 21px;
  font-weight: 700;
  color: #2f3350;
}
.meta {
  display: flex;
  align-items: center;
  gap: 10px;
}
.badge {
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 12px;
  color: #4250c9;
  background: rgba(124, 140, 248, 0.16);
  border: 1px solid rgba(124, 140, 248, 0.26);
}
.perm {
  font-size: 13px;
  color: #6b7095;
}
.hint {
  margin: 12px 0 0;
  font-size: 12px;
  color: rgba(107, 112, 149, 0.78);
}

.right-deco {
  display: flex;
  align-items: center;
  gap: 10px;
}
.dot {
  border-radius: 50%;
  filter: blur(0.4px);
}
.dot-1 {
  width: 46px;
  height: 46px;
  background: linear-gradient(150deg, #cbc4f6, #a9b8f8);
  opacity: 0.85;
}
.dot-2 {
  width: 26px;
  height: 26px;
  background: linear-gradient(150deg, #ffd9c6, #f3c2d8);
}
.dot-3 {
  width: 14px;
  height: 14px;
  background: linear-gradient(150deg, #bfe0ff, #9fc8f6);
}

.stats { margin: 0; }
.stat {
  padding: 20px 22px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.78);
  border: 1px solid rgba(255, 255, 255, 0.92);
  box-shadow: 0 12px 28px rgba(122, 128, 172, 0.09);
  margin-bottom: 16px;
}
.stat-label {
  font-size: 13px;
  color: #7c81a4;
}
.stat-value {
  margin-top: 10px;
  font-size: 26px;
  font-weight: 700;
  color: #32365a;
  letter-spacing: 1px;
}
.stat-hint {
  margin-top: 6px;
  font-size: 11px;
  color: #9aa0c0;
}

.tips {
  padding: 22px 26px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.7);
  border: 1px solid rgba(255, 255, 255, 0.92);
  box-shadow: 0 12px 28px rgba(122, 128, 172, 0.08);
}
.tips h3 {
  margin: 0 0 14px;
  font-size: 15px;
  font-weight: 600;
  color: #32365a;
}
.tips ul {
  margin: 0;
  padding-left: 18px;
  color: #5f6488;
  font-size: 13px;
  line-height: 2;
}
</style>
