import { createRouter, createWebHashHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import MainLayout from '@/layout/MainLayout.vue'
import { hasPermission, isLoggedIn } from '@/api/session'

/**
 * 登录守卫开关：认证模块已合并进 main，正式开启。
 * meta.perm 与后端 sys_permission.perm_code 对应，用于菜单过滤；
 * 真正的接口鉴权由后端 LoginInterceptor + @RequirePermission 完成，前端只做展示控制。
 */
const AUTH_ENABLED = true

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
        component: () => import('@/views/ArticleList.vue'),
        meta: { title: '文章管理', icon: 'Document', perm: 'article:add' }
      },
      {
        // 子页面：meta.title 供顶栏显示，meta.hidden 让 MainLayout 不把它当侧边栏菜单项。
        // 只写 title 不写 hidden 的话，「新建文章」「编辑文章」会跑进左侧菜单里。
        path: 'articles/new',
        name: 'articleCreate',
        component: () => import('@/views/ArticleEdit.vue'),
        meta: { title: '新建文章', perm: 'article:add', hidden: true }
      },
      {
        path: 'articles/:id/edit',
        name: 'articleEdit',
        component: () => import('@/views/ArticleEdit.vue'),
        meta: { title: '编辑文章', perm: 'article:edit', hidden: true }
      },
      {
        path: 'taxonomy',
        name: 'taxonomy',
        component: () => import('@/views/CategoryList.vue'),
        meta: { title: '分类与标签', icon: 'Files', perm: 'category:manage' }
      },
      {
        path: 'reviews',
        name: 'reviews',
        component: () => import('@/views/ReviewList.vue'),
        meta: { title: '审核管理', icon: 'Checked', perm: 'article:audit' }
      },
      {
        path: 'comments',
        name: 'comments',
        component: () => import('@/views/CommentList.vue'),
        meta: { title: '评论管理', icon: 'ChatDotRound', perm: 'article:audit' }
      },
      {
        path: 'users',
        name: 'users',
        component: () => import('@/views/PlaceholderView.vue'),
        meta: { title: '用户管理', icon: 'User', perm: 'user:manage' }
      },
      {
        path: 'logs',
        name: 'logs',
        component: () => import('@/views/PlaceholderView.vue'),
        meta: { title: '日志管理', icon: 'Tickets', perm: 'log:view' }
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
  const logged = isLoggedIn()
  if (!to.meta.public && !logged) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  if (to.path === '/login' && logged) {
    return { path: '/dashboard' }
  }
  // 手输 URL 访问无权限页面：拦回工作台（后端接口仍会二次校验）
  if (to.meta.perm && !hasPermission(to.meta.perm)) {
    ElMessage.warning('没有访问该页面的权限')
    return { path: '/dashboard' }
  }
  return true
})

export default router
