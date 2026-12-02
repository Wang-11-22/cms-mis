<template>
  <div class="dash" v-loading="loading">
    <!-- 欢迎区 -->
    <section class="welcome">
      <div class="left">
        <h2>你好，{{ userName }}</h2>
        <div class="meta">
          <span v-if="roleLabel" class="badge">{{ roleLabel }}</span>
          <span class="perm">拥有 {{ permCount }} 项操作权限</span>
          <span class="date">{{ today }}</span>
        </div>
        <p class="hint">菜单与按钮按权限码渲染，接口另由后端 AOP 二次校验</p>
      </div>
      <div class="right-deco">
        <span class="dot dot-1"></span>
        <span class="dot dot-2"></span>
        <span class="dot dot-3"></span>
      </div>
    </section>

    <!-- 统计卡片 -->
    <el-row :gutter="16" class="stats">
      <el-col v-for="card in cards" :key="card.label" :xs="12" :sm="12" :md="6">
        <div class="stat" :class="card.tone">
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-value">{{ card.value }}</div>
          <div v-if="card.hint" class="stat-hint">{{ card.hint }}</div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="panels">
      <!-- 文章状态分布 -->
      <el-col :xs="24" :md="12">
        <section class="panel">
          <header class="panel-head">
            <h3>文章状态分布</h3>
            <span class="panel-sub">共 {{ statusTotal }} 篇</span>
          </header>

          <div v-if="statusTotal > 0" class="bars">
            <div v-for="item in statusList" :key="item.key" class="bar-row">
              <span class="bar-name">{{ item.label }}</span>
              <div class="bar-track">
                <div class="bar-fill" :class="item.tone" :style="{ width: item.percent + '%' }"></div>
              </div>
              <span class="bar-num">{{ item.count }}</span>
            </div>
          </div>
          <el-empty v-else description="暂无文章数据" :image-size="70" />
        </section>
      </el-col>

      <!-- 最近操作 -->
      <el-col :xs="24" :md="12">
        <section class="panel">
          <header class="panel-head">
            <h3>最近操作</h3>
            <el-button v-if="canViewLog" link type="primary" @click="go('/logs')">查看全部</el-button>
          </header>

          <ul v-if="recentLogs.length" class="log-list">
            <li v-for="log in recentLogs" :key="log.id">
              <span class="log-dot" :class="log.success === 1 ? 'ok' : 'bad'"></span>
              <div class="log-main">
                <div class="log-title">
                  <strong>{{ log.module }}</strong> · {{ log.operation }}
                </div>
                <div class="log-meta">{{ log.username }} · {{ log.createTime }}</div>
              </div>
            </li>
          </ul>
          <el-empty v-else :description="canViewLog ? '暂无操作记录' : '无日志查看权限'" :image-size="70" />
        </section>
      </el-col>
    </el-row>

    <!-- 快捷入口 -->
    <section class="panel quick">
      <header class="panel-head">
        <h3>快捷入口</h3>
      </header>
      <div class="quick-grid">
        <button
          v-for="entry in quickEntries"
          :key="entry.path"
          class="quick-item"
          @click="go(entry.path)"
        >
          <span class="quick-icon" :style="{ background: entry.bg }">{{ entry.mark }}</span>
          <span class="quick-text">
            <strong>{{ entry.title }}</strong>
            <small>{{ entry.desc }}</small>
          </span>
        </button>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { currentPermissions, currentRole, currentUserName, hasPermission } from '@/api/session'
import { getStatsOverview } from '@/api/stats'
import request from '@/api/request'

const router = useRouter()

const loading = ref(false)
const stats = ref(null)
const recentLogs = ref([])

const roleNameMap = { ADMIN: '管理员', EDITOR: '编辑', AUDITOR: '审核' }

const userName = computed(() => currentUserName() || '未登录')
const roleLabel = computed(() => roleNameMap[currentRole()] || '')
const permCount = computed(() => currentPermissions().length)
const canViewLog = computed(() => hasPermission('log:view'))
const today = computed(() => {
  const d = new Date()
  const week = ['日', '一', '二', '三', '四', '五', '六'][d.getDay()]
  return `${d.getMonth() + 1} 月 ${d.getDate()} 日 · 周${week}`
})

function fmt(value) {
  return value === null || value === undefined ? '-' : value
}

const cards = computed(() => [
  { label: '文章总数', value: fmt(stats.value?.articleTotal), tone: 'tone-blue' },
  { label: '待审核', value: fmt(stats.value?.pendingCount), tone: 'tone-orange' },
  {
    label: '用户数',
    value: fmt(stats.value?.userCount),
    tone: 'tone-purple',
    hint: stats.value && stats.value.userCountVisible === false ? '无查看权限' : ''
  },
  { label: '今日发布', value: fmt(stats.value?.todayPublished), tone: 'tone-green' }
])

const STATUS_META = [
  { key: 'draft', label: '草稿', tone: 'fill-gray' },
  { key: 'pending', label: '待审核', tone: 'fill-orange' },
  { key: 'published', label: '已发布', tone: 'fill-green' },
  { key: 'offline', label: '已下架', tone: 'fill-red' }
]

const statusTotal = computed(() => {
  const dist = stats.value?.statusDistribution || {}
  return STATUS_META.reduce((sum, item) => sum + (dist[item.key] || 0), 0)
})

const statusList = computed(() => {
  const dist = stats.value?.statusDistribution || {}
  const total = statusTotal.value || 1
  return STATUS_META.map((item) => {
    const count = dist[item.key] || 0
    return { ...item, count, percent: Math.round((count / total) * 100) }
  })
})

const quickEntries = computed(() => {
  const all = [
    { path: '/articles/new', title: '新建文章', desc: '富文本编辑与送审', mark: '写', bg: 'linear-gradient(135deg,#7c8cf8,#a78bfa)', perm: 'article:add' },
    { path: '/articles', title: '文章管理', desc: '检索、编辑与发布', mark: '文', bg: 'linear-gradient(135deg,#60a5fa,#38bdf8)', perm: null },
    { path: '/reviews', title: '审核管理', desc: '通过、驳回与下架', mark: '审', bg: 'linear-gradient(135deg,#fbbf24,#f59e0b)', perm: 'article:audit' },
    { path: '/users', title: '用户管理', desc: '账号、状态与密码', mark: '人', bg: 'linear-gradient(135deg,#34d399,#10b981)', perm: 'user:manage' },
    { path: '/logs', title: '日志管理', desc: '操作留痕与筛选', mark: '志', bg: 'linear-gradient(135deg,#f472b6,#ec4899)', perm: 'log:view' }
  ]
  return all.filter((item) => !item.perm || hasPermission(item.perm))
})

function go(path) {
  router.push(path)
}

onMounted(load)

async function load() {
  loading.value = true
  try {
    stats.value = await getStatsOverview()
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
  if (canViewLog.value) {
    loadLogs()
  }
}

async function loadLogs() {
  try {
    const data = await request.get('/api/logs', { params: { page: 1, size: 5 } })
    // 后端分页参数兼容处理：这里固定展示最近 5 条
    recentLogs.value = (data?.records || []).slice(0, 5)
  } catch {
    recentLogs.value = []
  }
}
</script>

<style scoped>
.dash {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* 欢迎区 */
.welcome {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 22px 26px;
  border-radius: 18px;
  background: linear-gradient(135deg, rgba(255, 255, 255, 0.92), rgba(238, 241, 255, 0.86));
  box-shadow: 0 8px 30px rgba(48, 56, 110, 0.08);
}
.welcome h2 { margin: 0 0 10px; font-size: 22px; color: #2b2f45; }
.meta { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.badge {
  padding: 2px 10px;
  border-radius: 999px;
  font-size: 12px;
  color: #4a55c9;
  background: rgba(124, 140, 248, 0.16);
}
.perm, .date { font-size: 12px; color: #7b819c; }
.hint { margin: 10px 0 0; font-size: 12px; color: #9aa0c0; }
.right-deco { display: flex; align-items: center; gap: 12px; }
.dot { border-radius: 50%; display: inline-block; }
.dot-1 { width: 40px; height: 40px; background: rgba(124, 140, 248, 0.45); }
.dot-2 { width: 22px; height: 22px; background: rgba(248, 166, 156, 0.55); }
.dot-3 { width: 12px; height: 12px; background: rgba(122, 196, 245, 0.65); }

/* 统计卡片 */
.stat {
  position: relative;
  padding: 18px 20px;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 6px 22px rgba(48, 56, 110, 0.07);
  overflow: hidden;
}
.stat::after {
  content: '';
  position: absolute;
  right: -30px;
  top: -30px;
  width: 90px;
  height: 90px;
  border-radius: 50%;
  opacity: 0.14;
}
.stat.tone-blue::after { background: #7c8cf8; }
.stat.tone-orange::after { background: #f59e0b; }
.stat.tone-purple::after { background: #a78bfa; }
.stat.tone-green::after { background: #10b981; }
.stat-label { font-size: 13px; color: #7b819c; }
.stat-value { margin-top: 8px; font-size: 28px; font-weight: 700; color: #2b2f45; letter-spacing: 1px; }
.stat-hint { margin-top: 4px; font-size: 11px; color: #9aa0c0; }

/* 面板 */
.panels { margin-top: 0; margin-bottom: 6px; }
.panel {
  height: 100%;
  padding: 18px 22px;
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 6px 22px rgba(48, 56, 110, 0.07);
}
.panel-head { display: flex; align-items: center; justify-content: space-between; margin-bottom: 14px; }
.panel-head h3 { margin: 0; font-size: 15px; color: #2b2f45; }
.panel-sub { font-size: 12px; color: #9aa0c0; }

/* 状态分布条 */
.bars { display: flex; flex-direction: column; gap: 14px; }
.bar-row { display: flex; align-items: center; gap: 12px; }
.bar-name { width: 56px; font-size: 13px; color: #5b6180; }
.bar-track {
  flex: 1;
  height: 12px;
  border-radius: 999px;
  background: #f1f2f8;
  overflow: hidden;
}
.bar-fill { height: 100%; border-radius: 999px; transition: width 0.6s ease; }
.fill-gray { background: linear-gradient(90deg, #c7cbdd, #aeb3ca); }
.fill-orange { background: linear-gradient(90deg, #fbbf24, #f59e0b); }
.fill-green { background: linear-gradient(90deg, #34d399, #10b981); }
.fill-red { background: linear-gradient(90deg, #f87171, #ef4444); }
.bar-num { width: 32px; text-align: right; font-size: 13px; color: #2b2f45; font-weight: 600; }

/* 最近操作 */
.log-list { list-style: none; margin: 0; padding: 0; display: flex; flex-direction: column; gap: 12px; }
.log-list li { display: flex; gap: 10px; align-items: flex-start; }
.log-dot { width: 8px; height: 8px; border-radius: 50%; margin-top: 6px; flex: none; }
.log-dot.ok { background: #10b981; }
.log-dot.bad { background: #ef4444; }
.log-title { font-size: 13px; color: #3a3f5c; }
.log-meta { margin-top: 2px; font-size: 11px; color: #9aa0c0; }

/* 快捷入口 */
.quick { margin-top: 2px; }
.quick-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(190px, 1fr));
  gap: 12px;
}
.quick-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border: none;
  border-radius: 14px;
  background: #f8f9ff;
  cursor: pointer;
  text-align: left;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}
.quick-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 8px 20px rgba(74, 85, 201, 0.14);
}
.quick-icon {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 15px;
  font-weight: 600;
  flex: none;
}
.quick-text { display: flex; flex-direction: column; gap: 2px; }
.quick-text strong { font-size: 13px; color: #2b2f45; }
.quick-text small { font-size: 11px; color: #9aa0c0; }
</style>
