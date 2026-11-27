<template>
  <el-container class="layout">
    <el-aside width="210px" class="aside">
      <div class="logo">CMS 内容管理</div>
      <el-menu
        :default-active="route.path"
        router
        background-color="#1f2d3d"
        text-color="#c0c4cc"
        active-text-color="#409eff"
      >
        <el-menu-item
          v-for="item in menus"
          :key="item.path"
          :index="item.path"
        >
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="title">{{ route.meta.title || '' }}</div>
        <div class="right">
          <el-tag v-if="roleName" size="small" type="info">{{ roleName }}</el-tag>
          <span class="user">{{ userName }}</span>
          <el-button link type="primary" :loading="loggingOut" @click="onLogout">退出</el-button>
        </div>
      </el-header>
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Odometer, Document, Files, Checked, User, Tickets, ChatDotRound
} from '@element-plus/icons-vue'
import { logout as logoutApi } from '@/api/auth'
import { clearLoginState, currentUserName, currentRole, hasPermission } from '@/api/session'

const route = useRoute()
const router = useRouter()

const iconMap = { Odometer, Document, Files, Checked, User, Tickets, ChatDotRound }
const loggingOut = ref(false)

const roleNameMap = { ADMIN: '管理员', EDITOR: '编辑', AUDITOR: '审核' }

/** 菜单由路由表生成，再按权限码过滤：没有 perm 的菜单任何人可见 */
const menus = computed(() =>
  router.getRoutes()
    .filter((r) => r.meta && r.meta.title && r.path.startsWith('/') && r.path !== '/login')
    .filter((r) => hasPermission(r.meta.perm))
    .map((r) => ({ path: r.path, title: r.meta.title, icon: iconMap[r.meta.icon] || Odometer }))
)

const userName = computed(() => currentUserName() || '未登录')
const roleName = computed(() => roleNameMap[currentRole()] || '')

async function onLogout() {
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
</script>

<style scoped>
.layout { height: 100vh; }
.aside { background: #1f2d3d; }
.logo {
  height: 56px; line-height: 56px; text-align: center;
  color: #fff; font-weight: 600; letter-spacing: 1px; background: #16222f;
}
.aside :deep(.el-menu) { border-right: none; }
.header {
  display: flex; align-items: center; justify-content: space-between;
  background: #fff; border-bottom: 1px solid #e4e7ed;
}
.title { font-size: 16px; font-weight: 600; }
.right { display: flex; align-items: center; gap: 12px; }
.user { color: #606266; font-size: 14px; }
.main { background: #f5f7fa; }
</style>
