<template>
  <div class="admin-shell">
    <aside class="admin-sidebar" :class="{ 'is-open': sidebarOpen }">
      <div class="admin-sidebar__brand">
        <BrandLogo light to="/admin/home" />
      </div>

      <nav class="admin-nav" aria-label="管理后台导航">
        <span class="admin-nav__label">工作台</span>
        <router-link to="/admin/home" class="admin-nav__item" :class="{ active: isActive('/admin/home') }">
          <el-icon><DocumentChecked /></el-icon>
          <span>审核首页</span>
        </router-link>
        <router-link to="/admin/dashboard" class="admin-nav__item" :class="{ active: isActive('/admin/dashboard') }">
          <el-icon><DataAnalysis /></el-icon>
          <span>数据看板</span>
        </router-link>

        <span class="admin-nav__label">平台管理</span>
        <router-link to="/admin/posts" class="admin-nav__item" :class="{ active: isActive('/admin/posts') }">
          <el-icon><Document /></el-icon>
          <span>信息管理</span>
        </router-link>
        <router-link to="/admin/claims" class="admin-nav__item" :class="{ active: isActive('/admin/claims') }">
          <el-icon><Tickets /></el-icon>
          <span>认领记录</span>
        </router-link>
        <router-link to="/admin/categories" class="admin-nav__item" :class="{ active: isActive('/admin/categories') }">
          <el-icon><Collection /></el-icon>
          <span>分类管理</span>
        </router-link>
        <router-link to="/admin/locations" class="admin-nav__item" :class="{ active: isActive('/admin/locations') }">
          <el-icon><Location /></el-icon>
          <span>地点管理</span>
        </router-link>
        <router-link to="/admin/users" class="admin-nav__item" :class="{ active: isActive('/admin/users') }">
          <el-icon><User /></el-icon>
          <span>用户管理</span>
        </router-link>
      </nav>

      <div class="admin-sidebar__foot">
        <router-link to="/" class="admin-sidebar__back">
          <el-icon><ArrowLeft /></el-icon>
          返回用户端
        </router-link>
        <div class="admin-sidebar__user">
          <span class="admin-sidebar__avatar">{{ initial }}</span>
          <div class="admin-sidebar__userinfo">
            <strong>{{ auth.displayName }}</strong>
            <small>系统管理员</small>
          </div>
          <button type="button" class="admin-sidebar__logout" title="退出登录" @click="logout">
            <el-icon><SwitchButton /></el-icon>
          </button>
        </div>
      </div>
    </aside>

    <div v-if="sidebarOpen" class="admin-backdrop" @click="sidebarOpen = false"></div>

    <div class="admin-main">
      <header class="admin-topbar">
        <div class="admin-topbar__left">
          <button type="button" class="admin-menu-btn" aria-label="打开导航" @click="sidebarOpen = true">
            <el-icon :size="20"><Expand /></el-icon>
          </button>
          <div>
            <h2>{{ route.meta.title || '管理后台' }}</h2>
            <span>管理后台 / {{ route.meta.title || '首页' }}</span>
          </div>
        </div>
        <div class="admin-topbar__right">
          <span class="admin-topbar__date"><el-icon><Calendar /></el-icon>{{ todayText }}</span>
          <router-link to="/" class="admin-topbar__site">
            用户端首页 <el-icon><ArrowRight /></el-icon>
          </router-link>
        </div>
      </header>

      <main class="admin-content">
        <router-view v-slot="{ Component }">
          <transition name="page" mode="out-in">
            <component :is="Component" />
          </transition>
        </router-view>
      </main>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowLeft,
  ArrowRight,
  Calendar,
  Collection,
  DataAnalysis,
  Document,
  DocumentChecked,
  Expand,
  Location,
  SwitchButton,
  Tickets,
  User
} from '@element-plus/icons-vue'
import BrandLogo from '@/components/BrandLogo.vue'
import { useAuthStore } from '@/stores/auth'
import { useNotificationStore } from '@/stores/notification'
import { formatDateCn, todayStr } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const notificationStore = useNotificationStore()

const sidebarOpen = ref(false)
const todayText = formatDateCn(todayStr())
const initial = computed(() => (auth.displayName || 'A').slice(0, 1).toUpperCase())

function isActive(path) {
  return route.path === path || route.path.startsWith(`${path}/`)
}

function logout() {
  auth.logout()
  notificationStore.clear()
  ElMessage.success('已退出登录')
  router.replace({ name: 'login' })
}

watch(
  () => route.fullPath,
  () => {
    sidebarOpen.value = false
  }
)
</script>

<style scoped>
.admin-shell {
  display: flex;
  min-height: 100vh;
  background: var(--bg);
}

.admin-sidebar {
  position: fixed;
  inset: 0 auto 0 0;
  z-index: 120;
  display: flex;
  flex-direction: column;
  width: 236px;
  color: #fff;
  background:
    radial-gradient(300px 220px at 10% 0%, rgba(38, 196, 160, 0.22), transparent 68%),
    linear-gradient(180deg, #0a2e36 0%, #08242c 55%, #061a22 100%);
  box-shadow: 6px 0 24px rgba(8, 24, 52, 0.08);
}

.admin-sidebar__brand {
  height: 72px;
  display: flex;
  align-items: center;
  padding: 0 20px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.07);
}

.admin-sidebar__brand :deep(.brand__text strong) {
  font-size: 16px;
}

.admin-nav {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 20px 14px;
  overflow-y: auto;
}

.admin-nav__label {
  margin: 14px 10px 6px;
  font-size: 10.5px;
  font-weight: 600;
  letter-spacing: 0.14em;
  color: rgba(196, 226, 222, 0.42);
}

.admin-nav__label:first-child {
  margin-top: 0;
}

.admin-nav__item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  height: 42px;
  padding: 0 12px;
  border-radius: 11px;
  color: rgba(215, 238, 234, 0.72);
  font-size: 13.5px;
  font-weight: 500;
  transition: all 0.18s ease;
}

.admin-nav__item .el-icon {
  font-size: 18px;
}

.admin-nav__item:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.07);
}

.admin-nav__item.active {
  color: #fff;
  font-weight: 600;
  background: linear-gradient(90deg, rgba(30, 170, 142, 0.96) 0%, rgba(15, 128, 120, 0.85) 100%);
  box-shadow: 0 10px 22px rgba(5, 54, 54, 0.45);
}

.admin-sidebar__foot {
  padding: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.07);
}

.admin-sidebar__back {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 38px;
  padding: 0 12px;
  border-radius: 10px;
  color: rgba(215, 238, 234, 0.66);
  font-size: 12.5px;
  transition: all 0.18s ease;
}

.admin-sidebar__back:hover {
  color: #fff;
  background: rgba(255, 255, 255, 0.07);
}

.admin-sidebar__user {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-top: 8px;
  padding: 10px 10px;
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.06);
}

.admin-sidebar__avatar {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: linear-gradient(145deg, #3ad2ac, #10957f);
  font-size: 13px;
  font-weight: 700;
}

.admin-sidebar__userinfo {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  line-height: 1.35;
}

.admin-sidebar__userinfo strong {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 12.5px;
  font-weight: 600;
}

.admin-sidebar__userinfo small {
  font-size: 10.5px;
  color: rgba(196, 226, 222, 0.5);
}

.admin-sidebar__logout {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border: none;
  border-radius: 8px;
  background: transparent;
  color: rgba(215, 238, 234, 0.6);
  font-size: 15px;
  cursor: pointer;
  transition: all 0.18s ease;
}

.admin-sidebar__logout:hover {
  color: #fff;
  background: rgba(223, 65, 76, 0.35);
}

.admin-main {
  flex: 1;
  min-width: 0;
  margin-left: 236px;
  display: flex;
  flex-direction: column;
}

.admin-topbar {
  position: sticky;
  top: 0;
  z-index: 80;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  height: 72px;
  padding: 0 30px;
  background: rgba(255, 255, 255, 0.9);
  border-bottom: 1px solid var(--line);
  backdrop-filter: saturate(180%) blur(14px);
}

.admin-topbar__left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}

.admin-topbar__left h2 {
  font-size: 18px;
  line-height: 1.25;
  font-weight: 700;
  color: var(--ink-900);
}

.admin-topbar__left span {
  display: block;
  margin-top: 1px;
  font-size: 11.5px;
  color: var(--ink-400);
}

.admin-menu-btn {
  display: none;
  place-items: center;
  width: 38px;
  height: 38px;
  border: 1px solid var(--line);
  border-radius: 10px;
  background: #fff;
  color: var(--ink-700);
  cursor: pointer;
}

.admin-topbar__right {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-shrink: 0;
}

.admin-topbar__date {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.admin-topbar__site {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 6px 12px;
  border-radius: 9px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-size: 12.5px;
  font-weight: 600;
  transition: background-color 0.18s ease;
}

.admin-topbar__site:hover {
  background: #dbe9ff;
}

.admin-content {
  flex: 1;
  padding: 26px 30px 44px;
  min-width: 0;
}

.admin-backdrop {
  display: none;
}

@media (max-width: 1024px) {
  .admin-sidebar {
    transform: translateX(-102%);
    transition: transform 0.24s ease;
  }

  .admin-sidebar.is-open {
    transform: translateX(0);
  }

  .admin-backdrop {
    display: block;
    position: fixed;
    inset: 0;
    z-index: 110;
    background: rgba(8, 20, 39, 0.45);
    backdrop-filter: blur(2px);
  }

  .admin-main {
    margin-left: 0;
  }

  .admin-menu-btn {
    display: inline-grid;
  }
}

@media (max-width: 640px) {
  .admin-topbar {
    padding: 0 16px;
    height: 64px;
  }

  .admin-topbar__date {
    display: none;
  }

  .admin-content {
    padding: 18px 14px 36px;
  }
}
</style>
