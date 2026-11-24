import { createRouter, createWebHashHistory } from 'vue-router'
import MainLayout from '@/layout/MainLayout.vue'

/**
 * 说明：认证模块（马孜彧）尚未合并到 main，后端 /api/auth/* 暂不可用，
 * 因此路由守卫先关闭；待 C1 合并认证后把 AUTH_ENABLED 改为 true。
 */
const AUTH_ENABLED = false

const routes = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/',
    component: MainLayout,
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/DashboardView.vue'),
        meta: { title: '工作台', icon: 'Odometer' }
      },
      {
        path: 'articles',
        name: 'articles',
        component: () => import('@/views/PlaceholderView.vue'),
        meta: { title: '文章管理', icon: 'Document' }
      },
      {
        path: 'taxonomy',
        name: 'taxonomy',
        component: () => import('@/views/PlaceholderView.vue'),
        meta: { title: '分类与标签', icon: 'Files' }
      },
      {
        path: 'reviews',
        name: 'reviews',
        component: () => import('@/views/PlaceholderView.vue'),
        meta: { title: '审核管理', icon: 'Checked' }
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('@/views/PlaceholderView.vue'),
        meta: { title: '用户管理', icon: 'User' }
      },
      {
        path: 'logs',
        name: 'logs',
        component: () => import('@/views/PlaceholderView.vue'),
        meta: { title: '日志管理', icon: 'Tickets' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHashHistory(),
  routes
})

router.beforeEach((to) => {
  if (!AUTH_ENABLED) {
    return true
  }
  const token = localStorage.getItem('cms_token')
  if (!to.meta.public && !token) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  return true
})

export default router