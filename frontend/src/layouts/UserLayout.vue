<template>
  <div class="site">
    <header class="site-header" :class="{ 'is-scrolled': scrolled }">
      <div class="container site-header__inner">
        <BrandLogo />

        <nav class="site-nav" aria-label="主导航">
          <router-link to="/" class="site-nav__link" :class="{ active: isActive('/') }">首页</router-link>
          <router-link to="/posts" class="site-nav__link" :class="{ active: isActive('/posts') }">信息大厅</router-link>
          <router-link to="/publish" class="site-nav__link" :class="{ active: isActive('/publish') }">发布信息</router-link>
          <router-link to="/my-posts" class="site-nav__link" :class="{ active: isActive('/my-posts') }">我的发布</router-link>
          <router-link to="/claims" class="site-nav__link" :class="{ active: isActive('/claims') }">认领中心</router-link>
        </nav>

        <div class="site-header__actions">
          <template v-if="auth.isLoggedIn">
            <el-badge :value="notificationStore.unreadCount" :hidden="notificationStore.unreadCount === 0" :max="99" class="notify-badge">
              <button class="notify-btn" type="button" title="消息通知" @click="goNotifications">
                <el-icon :size="19"><Bell /></el-icon>
              </button>
            </el-badge>
            <el-dropdown trigger="click" @command="handleCommand">
              <button class="user-chip" type="button">
                <span class="user-chip__avatar">{{ initial }}</span>
                <span class="user-chip__name">{{ auth.displayName }}</span>
                <el-icon class="user-chip__arrow"><ArrowDown /></el-icon>
              </button>
              <template #dropdown>
                <el-dropdown-menu class="user-menu">
                  <el-dropdown-item command="profile">
                    <el-icon><User /></el-icon>个人中心
                  </el-dropdown-item>
                  <el-dropdown-item command="myPosts">
                    <el-icon><Tickets /></el-icon>我的发布
                  </el-dropdown-item>
                  <el-dropdown-item command="claims">
                    <el-icon><Tickets /></el-icon>认领中心
                  </el-dropdown-item>
                  <el-dropdown-item command="notifications">
                    <el-icon><Bell /></el-icon>消息通知
                  </el-dropdown-item>
                  <el-dropdown-item v-if="auth.isAdmin" command="admin" divided>
                    <el-icon><Setting /></el-icon>管理后台
                  </el-dropdown-item>
                  <el-dropdown-item command="logout" divided>
                    <el-icon><SwitchButton /></el-icon>退出登录
                  </el-dropdown-item>
                </el-dropdown-menu>
              </template>
            </el-dropdown>
          </template>
          <template v-else>
            <router-link :to="{ name: 'login', query: { redirect: route.fullPath } }">
              <el-button text class="login-btn">登录</el-button>
            </router-link>
            <router-link :to="{ name: 'register' }">
              <el-button type="primary" round>免费注册</el-button>
            </router-link>
          </template>

          <button class="mobile-toggle" type="button" aria-label="打开菜单" @click="mobileOpen = !mobileOpen">
            <el-icon :size="22"><Close v-if="mobileOpen" /><Menu v-else /></el-icon>
          </button>
        </div>
      </div>

      <transition name="mobile-nav">
        <div v-if="mobileOpen" class="mobile-nav">
          <div class="container mobile-nav__inner">
            <router-link to="/" class="mobile-nav__link" @click="mobileOpen = false">首页</router-link>
            <router-link to="/posts" class="mobile-nav__link" @click="mobileOpen = false">信息大厅</router-link>
            <router-link to="/publish" class="mobile-nav__link" @click="mobileOpen = false">发布信息</router-link>
            <router-link to="/my-posts" class="mobile-nav__link" @click="mobileOpen = false">我的发布</router-link>
            <router-link to="/claims" class="mobile-nav__link" @click="mobileOpen = false">认领中心</router-link>
            <router-link to="/notifications" class="mobile-nav__link" @click="mobileOpen = false">
              消息通知<span v-if="notificationStore.unreadCount > 0" class="mobile-nav__dot">{{ notificationStore.unreadCount }}</span>
            </router-link>
            <router-link to="/profile" class="mobile-nav__link" @click="mobileOpen = false">个人中心</router-link>
            <router-link v-if="auth.isAdmin" to="/admin" class="mobile-nav__link" @click="mobileOpen = false">管理后台</router-link>
            <template v-if="auth.isLoggedIn">
              <button class="mobile-nav__logout" type="button" @click="handleCommand('logout')">退出登录（{{ auth.displayName }}）</button>
            </template>
            <template v-else>
              <div class="mobile-nav__auth">
                <router-link :to="{ name: 'login' }" @click="mobileOpen = false"><el-button style="width: 100%">登录</el-button></router-link>
                <router-link :to="{ name: 'register' }" @click="mobileOpen = false"><el-button type="primary" style="width: 100%">免费注册</el-button></router-link>
              </div>
            </template>
          </div>
        </div>
      </transition>
    </header>

    <main class="site-main">
      <router-view v-slot="{ Component }">
        <transition name="page" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>

    <footer class="site-footer">
      <div class="container footer__grid">
        <div class="footer__brand">
          <BrandLogo light />
          <p>让每一件失物都能找到回家的路。我们提供寻物启事与失物招领发布、综合查询、认领申请与审核、站内通知等校园服务。</p>
          <span class="footer__chip">软件工程课程设计 · 校园失物招领平台</span>
        </div>
        <div class="footer__col">
          <h4>快捷入口</h4>
          <router-link to="/">首页</router-link>
          <router-link to="/posts">信息大厅</router-link>
          <router-link to="/publish">发布信息</router-link>
          <router-link to="/claims">认领中心</router-link>
        </div>
        <div class="footer__col">
          <h4>使用流程</h4>
          <span>发布寻物启事 / 失物招领</span>
          <span>按类别、地点、时间查询</span>
          <span>提交认领申请与归属证明</span>
          <span>发布者审核并线下交接</span>
        </div>
        <div class="footer__col">
          <h4>联系我们</h4>
          <span>service@qinghe.local</span>
          <span>校园服务中心 · 失物招领窗口</span>
          <span>每日 08:00 – 22:00</span>
        </div>
      </div>
      <div class="container footer__bottom">
        <span>© 2026 青禾失物招领 QINGHE LOST &amp; FOUND</span>
        <span>本系统仅用于课程设计与教学演示，不接入真实校园业务系统</span>
      </div>
    </footer>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowDown, Bell, Close, Menu, Setting, SwitchButton, Tickets, User } from '@element-plus/icons-vue'
import BrandLogo from '@/components/BrandLogo.vue'
import { useAuthStore } from '@/stores/auth'
import { useNotificationStore } from '@/stores/notification'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const notificationStore = useNotificationStore()

const mobileOpen = ref(false)
const scrolled = ref(false)

const initial = computed(() => (auth.displayName || 'U').slice(0, 1).toUpperCase())

function isActive(prefix) {
  if (prefix === '/') return route.path === '/'
  return route.path === prefix || route.path.startsWith(`${prefix}/`)
}

function onScroll() {
  scrolled.value = window.scrollY > 8
}

function goNotifications() {
  router.push('/notifications')
}

function handleCommand(command) {
  mobileOpen.value = false
  if (command === 'profile') router.push('/profile')
  else if (command === 'myPosts') router.push('/my-posts')
  else if (command === 'claims') router.push('/claims')
  else if (command === 'notifications') router.push('/notifications')
  else if (command === 'admin') router.push('/admin')
  else if (command === 'logout') {
    auth.logout()
    notificationStore.clear()
    ElMessage.success('已退出登录')
    if (route.matched.some((record) => record.meta.requiresAuth)) {
      router.push('/')
    }
  }
}

watch(
  () => route.fullPath,
  () => {
    mobileOpen.value = false
    if (auth.isLoggedIn) notificationStore.refresh()
  }
)

watch(
  () => auth.isLoggedIn,
  (loggedIn) => {
    if (loggedIn) notificationStore.refresh()
    else notificationStore.clear()
  }
)

onMounted(() => {
  window.addEventListener('scroll', onScroll, { passive: true })
  onScroll()
  notificationStore.refresh()
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
})
</script>

<style scoped>
.site {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.site-main {
  flex: 1;
}

.site-header {
  position: sticky;
  top: 0;
  z-index: 100;
  background: rgba(255, 255, 255, 0.9);
  border-bottom: 1px solid transparent;
  backdrop-filter: saturate(180%) blur(16px);
  transition: box-shadow 0.25s ease, border-color 0.25s ease;
}

.site-header.is-scrolled {
  border-bottom-color: rgba(222, 231, 243, 0.8);
  box-shadow: 0 8px 28px rgba(14, 30, 56, 0.06);
}

.site-header__inner {
  display: flex;
  align-items: center;
  gap: 22px;
  height: 72px;
}

.site-nav {
  display: flex;
  align-items: center;
  gap: 2px;
  flex: 1;
}

.site-nav__link {
  position: relative;
  padding: 8px 13px;
  border-radius: 10px;
  font-size: 14px;
  font-weight: 500;
  color: var(--ink-600);
  white-space: nowrap;
  transition: color 0.18s ease, background-color 0.18s ease;
}

.site-nav__link:hover {
  color: var(--ink-900);
  background: rgba(21, 101, 224, 0.06);
}

.site-nav__link.active {
  color: var(--primary);
  font-weight: 700;
  background: var(--primary-soft);
}

.site-header__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-left: auto;
}

.login-btn {
  font-weight: 600;
  color: var(--ink-700);
}

.notify-badge {
  display: inline-flex;
  align-items: center;
}

.notify-btn {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  border: 1px solid var(--line);
  border-radius: 50%;
  background: #fff;
  color: var(--ink-600);
  cursor: pointer;
  transition: all 0.18s ease;
}

.notify-btn:hover {
  color: var(--primary);
  border-color: #b9cdf0;
  box-shadow: 0 6px 16px rgba(21, 101, 224, 0.1);
}

.user-chip {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  height: 42px;
  padding: 0 12px 0 5px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  cursor: pointer;
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}

.user-chip:hover {
  border-color: #b9cdf0;
  box-shadow: 0 6px 16px rgba(21, 101, 224, 0.1);
}

.user-chip__avatar {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border-radius: 50%;
  color: #fff;
  font-size: 13px;
  font-weight: 700;
  background: linear-gradient(145deg, #35c7a2, #108f7d);
}

.user-chip__name {
  max-width: 88px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink-800);
}

.user-chip__arrow {
  color: var(--ink-400);
  font-size: 12px;
}

.mobile-toggle {
  display: none;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border: 1px solid var(--line);
  border-radius: 11px;
  background: #fff;
  color: var(--ink-800);
  cursor: pointer;
}

.mobile-nav {
  display: none;
  border-top: 1px solid var(--line);
  background: #fff;
  box-shadow: 0 18px 36px rgba(14, 30, 56, 0.1);
}

.mobile-nav__inner {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 12px 0 18px;
}

.mobile-nav__link {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 11px 12px;
  border-radius: 10px;
  font-weight: 600;
  color: var(--ink-700);
}

.mobile-nav__link.router-link-exact-active {
  color: var(--primary);
  background: var(--primary-soft);
}

.mobile-nav__dot {
  display: inline-grid;
  place-items: center;
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  border-radius: 999px;
  background: var(--danger);
  color: #fff;
  font-size: 11px;
}

.mobile-nav__logout {
  margin-top: 8px;
  padding: 11px 12px;
  border: none;
  border-radius: 10px;
  background: var(--danger-soft);
  color: var(--danger);
  font-weight: 600;
  text-align: left;
  cursor: pointer;
}

.mobile-nav__auth {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin-top: 12px;
}

.mobile-nav-enter-active,
.mobile-nav-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}

.mobile-nav-enter-from,
.mobile-nav-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

/* ---------- 页脚 ---------- */
.site-footer {
  margin-top: 20px;
  padding: 56px 0 26px;
  color: rgba(255, 255, 255, 0.66);
  background:
    radial-gradient(700px 260px at 12% 0%, rgba(36, 195, 160, 0.2), transparent 70%),
    linear-gradient(180deg, #0a2c34 0%, #061a22 100%);
}

.footer__grid {
  display: grid;
  grid-template-columns: 1.6fr 0.8fr 1fr 1fr;
  gap: 40px;
  padding-bottom: 40px;
}

.footer__brand p {
  max-width: 350px;
  margin: 18px 0 16px;
  font-size: 13px;
  line-height: 1.85;
}

.footer__chip {
  display: inline-flex;
  padding: 5px 12px;
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 999px;
  font-size: 11.5px;
  color: rgba(255, 255, 255, 0.6);
}

.footer__col {
  display: flex;
  flex-direction: column;
  gap: 10px;
  font-size: 13px;
}

.footer__col h4 {
  margin-bottom: 4px;
  font-size: 14px;
  font-weight: 700;
  color: #fff;
}

.footer__col a {
  transition: color 0.18s ease;
}

.footer__col a:hover {
  color: #fff;
}

.footer__bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding-top: 22px;
  border-top: 1px solid rgba(255, 255, 255, 0.09);
  font-size: 12px;
  color: rgba(255, 255, 255, 0.45);
}

@media (max-width: 1080px) {
  .site-nav {
    display: none;
  }

  .mobile-toggle {
    display: inline-flex;
  }

  .mobile-nav {
    display: block;
  }

  .footer__grid {
    grid-template-columns: 1fr 1fr;
    gap: 30px;
  }
}

@media (max-width: 640px) {
  .site-header__inner {
    height: 64px;
    gap: 12px;
  }

  .site-header__actions > a,
  .site-header__actions > .el-dropdown {
    display: none;
  }

  .footer__grid {
    grid-template-columns: 1fr;
    gap: 26px;
  }
}
</style>
