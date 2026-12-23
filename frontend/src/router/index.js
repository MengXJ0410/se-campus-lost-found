import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useAuthStore } from '@/stores/auth'

const routes = [
  {
    path: '/',
    component: () => import('@/layouts/UserLayout.vue'),
    children: [
      { path: '', name: 'home', component: () => import('@/views/HomeView.vue'), meta: { title: '首页' } },
      { path: 'posts', name: 'posts', component: () => import('@/views/PostListView.vue'), meta: { title: '信息大厅' } },
      {
        path: 'posts/:postId',
        name: 'postDetail',
        component: () => import('@/views/PostDetailView.vue'),
        meta: { title: '信息详情' }
      },
      {
        path: 'publish',
        name: 'publish',
        component: () => import('@/views/PublishView.vue'),
        meta: { title: '发布信息', requiresAuth: true }
      },
      {
        path: 'publish/:postId',
        name: 'postEdit',
        component: () => import('@/views/PublishView.vue'),
        meta: { title: '编辑信息', requiresAuth: true }
      },
      {
        path: 'my-posts',
        name: 'myPosts',
        component: () => import('@/views/MyPostsView.vue'),
        meta: { title: '我的发布', requiresAuth: true }
      },
      {
        path: 'claims',
        name: 'claims',
        component: () => import('@/views/ClaimsView.vue'),
        meta: { title: '认领中心', requiresAuth: true }
      },
      {
        path: 'notifications',
        name: 'notifications',
        component: () => import('@/views/NotificationsView.vue'),
        meta: { title: '消息通知', requiresAuth: true }
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/ProfileView.vue'),
        meta: { title: '个人中心', requiresAuth: true }
      }
    ]
  },
  { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue'), meta: { title: '登录' } },
  { path: '/register', name: 'register', component: () => import('@/views/RegisterView.vue'), meta: { title: '注册' } },
  {
    path: '/admin',
    component: () => import('@/layouts/AdminLayout.vue'),
    meta: { requiresAuth: true, requiresAdmin: true },
    children: [
      { path: '', redirect: { name: 'adminHome' } },
      {
        path: 'home',
        name: 'adminHome',
        component: () => import('@/views/admin/AdminHome.vue'),
        meta: { title: '审核首页' }
      },
      {
        path: 'dashboard',
        name: 'adminDashboard',
        component: () => import('@/views/admin/AdminDashboard.vue'),
        meta: { title: '数据看板' }
      },
      {
        path: 'users',
        name: 'adminUsers',
        component: () => import('@/views/admin/AdminUsers.vue'),
        meta: { title: '用户管理' }
      },
      {
        path: 'categories',
        name: 'adminCategories',
        component: () => import('@/views/admin/AdminCategories.vue'),
        meta: { title: '分类管理' }
      },
      {
        path: 'locations',
        name: 'adminLocations',
        component: () => import('@/views/admin/AdminLocations.vue'),
        meta: { title: '地点管理' }
      },
      {
        path: 'posts',
        name: 'adminPosts',
        component: () => import('@/views/admin/AdminPosts.vue'),
        meta: { title: '信息管理' }
      },
      {
        path: 'claims',
        name: 'adminClaims',
        component: () => import('@/views/admin/AdminClaims.vue'),
        meta: { title: '认领记录' }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'notFound',
    component: () => import('@/views/NotFoundView.vue'),
    meta: { title: '页面不存在' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior() {
    return { top: 0 }
  }
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  const needsAuth = to.matched.some((record) => record.meta.requiresAuth)
  const needsAdmin = to.matched.some((record) => record.meta.requiresAdmin)

  if (needsAuth && !auth.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (needsAdmin && !auth.isAdmin) {
    ElMessage.error('仅管理员可以访问管理后台')
    return { name: 'home' }
  }
  if ((to.name === 'login' || to.name === 'register') && auth.isLoggedIn) {
    const redirect = typeof to.query.redirect === 'string' ? to.query.redirect : ''
    if (auth.isAdmin) {
      return redirect.startsWith('/admin') ? redirect : { name: 'adminHome' }
    }
    if (redirect && redirect.startsWith('/')) return redirect
    return { name: 'home' }
  }
  return true
})

router.afterEach((to) => {
  document.title = to.meta.title ? `${to.meta.title} · 量寻失物招领` : '量寻失物招领 · 校园失物招领平台'
})

export default router
