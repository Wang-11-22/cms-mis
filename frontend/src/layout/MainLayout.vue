<template>
  <div class="shell">
    <div class="bg-orb orb-1"></div>
    <div class="bg-orb orb-2"></div>

    <aside class="sidebar">
      <div class="brand">
        <span class="mark">CMS</span>
        <span class="name">内容管理</span>
      </div>

      <el-menu
        :default-active="route.path"
        router
        class="menu"
        background-color="transparent"
        text-color="#c3c8ec"
        active-text-color="#ffffff"
      >
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>

      <div class="side-foot">企业级内容管理平台</div>
    </aside>

    <div class="body">
      <header class="topbar">
        <div class="page-title">{{ route.meta.title || '' }}</div>
        <div class="right">
          <el-tag v-if="roleName" size="small" class="role-tag">{{ roleName }}</el-tag>
          <span class="avatar">{{ avatarText }}</span>
          <span class="user">{{ userName }}</span>
          <el-button link class="logout" :loading="loggingOut" @click="onLogout">退出</el-button>
        </div>
      </header>

      <main class="content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  Odometer, Document, Files, Checked, User, Tickets, ChatDotRound
} from '@element-plus/icons-vue'
import { logout as logoutApi } from '@/api/auth'
import { clearLoginState, currentUserName, currentRole, hasPermission } from '@/api/session'
import { onSessionWarning, renewSession } from '@/api/sessionTracker'
import request from '@/api/request'

const route = useRoute()
const router = useRouter()

const iconMap = { Odometer, Document, Files, Checked, User, Tickets, ChatDotRound }
const loggingOut = ref(false)

const roleNameMap = { ADMIN: '管理员', EDITOR: '编辑', AUDITOR: '审核' }

const menus = computed(() =>
  router.getRoutes()
    .filter((r) => r.meta && r.meta.title && r.path.startsWith('/') && r.path !== '/login')
    // hidden 用于「有 title 但不进菜单」的详情/编辑类子页面
    .filter((r) => !r.meta.hidden)
    .filter((r) => hasPermission(r.meta.perm))
    .map((r) => ({ path: r.path, title: r.meta.title, icon: iconMap[r.meta.icon] || Odometer }))
)

const userName = computed(() => currentUserName() || '未登录')
const roleName = computed(() => roleNameMap[currentRole()] || '')
const avatarText = computed(() => (currentUserName() || 'U').slice(0, 1))

async function onLogout() {
  try {
    await ElMessageBox.confirm('退出后需要重新登录，确定退出吗？', '退出登录', {
      confirmButtonText: '确定退出',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    // 用户取消
    return
  }
  loggingOut.value = true
  try {
    await logoutApi()
  } catch {
    // 会话已失效也允许退出
  } finally {
    clearLoginState()
    loggingOut.value = false
    ElMessage.success('已退出登录')
    router.replace('/login')
  }
}

/**
 * 会话临近超时的续期提示。
 *
 * 后端在响应头 X-Session-Remaining 里给出剩余秒数，sessionTracker 在不足 5 分钟时回调这里。
 * 用户点「继续」即发起一次 /api/auth/me，服务端会把会话活跃时间后延；
 * 点「退出」则主动登出，避免留下一个随时会失效的半登录状态。
 */
let confirming = false

async function promptRenew(remainingSeconds) {
  // 多个请求可能同时触发，弹窗只允许存在一个
  if (confirming) return
  confirming = true
  const minutes = Math.max(1, Math.ceil(remainingSeconds / 60))
  try {
    await ElMessageBox.confirm(
      `您的登录状态将在约 ${minutes} 分钟后失效，是否继续留在当前页面？`,
      '会话即将过期',
      {
        confirmButtonText: '继续',
        cancelButtonText: '退出登录',
        type: 'warning',
        closeOnClickModal: false,
        showClose: false
      }
    )
    await renewSession(request)
    ElMessage.success('已续期，可继续操作')
  } catch {
    // 点「退出」或关闭弹窗：主动登出，避免停留在失效边缘
    await onLogout()
  } finally {
    confirming = false
  }
}

onMounted(() => {
  onSessionWarning(promptRenew)
})

onUnmounted(() => {
  // 卸载时解绑，防止重复注册后一次提示弹两次
  onSessionWarning(null)
})
</script>

<style scoped>
.shell {
  position: relative;
  display: flex;
  min-height: 100vh;
  background: linear-gradient(135deg, #e6e2f7 0%, #dfeaf9 55%, #eae3f6 100%);
  overflow: hidden;
}

/* 背景柔光斑，和登录页同一套色 */
.bg-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(90px);
  pointer-events: none;
}
.orb-1 {
  width: 520px;
  height: 520px;
  left: -140px;
  top: -180px;
  background: rgba(190, 186, 246, 0.55);
}
.orb-2 {
  width: 460px;
  height: 460px;
  right: -120px;
  bottom: -160px;
  background: rgba(176, 210, 246, 0.5);
}

/* 侧边栏：浅色毛玻璃 */
.sidebar {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  width: 218px;
  padding: 22px 14px 18px;
  box-sizing: border-box;
  background: linear-gradient(180deg, rgba(43, 47, 88, 0.96) 0%, rgba(56, 62, 112, 0.94) 100%);
  border-right: 1px solid rgba(255, 255, 255, 0.14);
  backdrop-filter: blur(20px) saturate(140%);
  -webkit-backdrop-filter: blur(20px) saturate(140%);
  box-shadow: 10px 0 34px rgba(44, 48, 92, 0.22);
}

.brand {
  display: flex;
  align-items: baseline;
  gap: 8px;
  padding: 0 8px 22px;
}
.brand .mark {
  font-size: 20px;
  font-weight: 800;
  letter-spacing: 2px;
  color: #ffffff;
}
.brand .name {
  font-size: 13px;
  letter-spacing: 1px;
  color: rgba(226, 230, 255, 0.72);
}

.menu {
  flex: 1;
  border-right: none;
}
.menu :deep(.el-menu-item) {
  height: 46px;
  margin-bottom: 6px;
  border-radius: 12px;
  font-size: 14px;
  color: #c3c8ec;
  transition: background 0.2s ease, color 0.2s ease;
}
.menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.12);
  color: #ffffff;
}
.menu :deep(.el-menu-item.is-active) {
  background: linear-gradient(90deg, rgba(140, 150, 255, 0.34), rgba(170, 190, 255, 0.18));
  color: #ffffff;
  font-weight: 600;
  box-shadow: inset 0 0 0 1px rgba(170, 185, 255, 0.32);
}

.side-foot {
  padding: 14px 8px 0;
  font-size: 11px;
  color: rgba(214, 220, 255, 0.45);
  letter-spacing: 0.5px;
}

/* 主区域 */
.body {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  flex: 1;
  min-width: 0;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 64px;
  padding: 0 28px;
  background: rgba(255, 255, 255, 0.42);
  border-bottom: 1px solid rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
}
.page-title {
  font-size: 17px;
  font-weight: 600;
  color: #2f3350;
  letter-spacing: 0.5px;
}
.right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.role-tag {
  background: rgba(124, 140, 248, 0.16);
  border-color: rgba(124, 140, 248, 0.28);
  color: #4a56d6;
}
.avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, #8b98f8, #a9c2ff);
  box-shadow: 0 6px 14px rgba(124, 140, 248, 0.32);
}
.user {
  font-size: 14px;
  color: #4b4f6d;
}
.logout {
  font-size: 13px;
  color: #6a6f95;
}
.logout:hover {
  color: #4a56d6;
}

.content {
  flex: 1;
  padding: 22px 28px 28px;
  overflow: auto;
}

/* 内容卡片统一浅玻璃质感 */
.content :deep(.el-card) {
  border-radius: 16px;
  border: 1px solid rgba(255, 255, 255, 0.9);
  background: rgba(255, 255, 255, 0.9);
  box-shadow: 0 12px 30px rgba(122, 128, 172, 0.1);
}

@media (max-width: 960px) {
  .sidebar { width: 76px; padding: 18px 8px; }
  .brand .name, .side-foot { display: none; }
  .menu :deep(.el-menu-item) { justify-content: center; padding: 0 !important; }
  .menu :deep(.el-menu-item span) { display: none; }
  .topbar { padding: 0 16px; }
  .content { padding: 16px; }
}
</style>
