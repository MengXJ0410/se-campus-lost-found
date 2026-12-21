import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus, { ElMessage } from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import './styles/main.css'
import App from './App.vue'
import router from './router'
import { useAuthStore } from './stores/auth'
import { useNotificationStore } from './stores/notification'

const app = createApp(App)
const pinia = createPinia()
app.use(pinia)
app.use(router)
app.use(ElementPlus, { locale: zhCn })

const auth = useAuthStore(pinia)
const notificationStore = useNotificationStore(pinia)
window.addEventListener('auth-expired', () => {
  const hadSession = auth.isLoggedIn
  auth.clearSession()
  notificationStore.clear()
  if (hadSession) {
    ElMessage.warning({ message: '登录状态已失效，请重新登录', grouping: true })
  }
  const current = router.currentRoute.value
  const needsAuth = current.matched.some((record) => record.meta.requiresAuth)
  if (needsAuth) {
    router.replace({ name: 'login', query: { redirect: current.fullPath } })
  }
})

app.mount('#app')
