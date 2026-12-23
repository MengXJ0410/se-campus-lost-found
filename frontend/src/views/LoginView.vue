<template>
  <AuthShell
    headline="让每一件失物，都能找到回家的路"
    description="登录量寻失物招领，发布寻物启事与失物招领信息，提交认领申请并跟踪物品交接进度。"
  >
    <div class="auth-form-head">
      <span class="auth-form-head__eyebrow">WELCOME BACK</span>
      <h2>登录你的账号</h2>
      <p>还没有账号？<router-link :to="registerLink" class="auth-inline-link">立即注册</router-link></p>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="auth-form" @submit.prevent="submit">
      <el-form-item prop="username">
        <el-input
          v-model="form.username"
          size="large"
          placeholder="请输入用户名"
          :prefix-icon="User"
          autocomplete="username"
          clearable
        />
      </el-form-item>
      <el-form-item prop="password">
        <el-input
          v-model="form.password"
          type="password"
          size="large"
          placeholder="请输入密码"
          :prefix-icon="Lock"
          autocomplete="current-password"
          show-password
        />
      </el-form-item>

      <el-button type="primary" size="large" class="auth-submit" :loading="loading" native-type="submit">
        登录
      </el-button>
    </el-form>

    <div class="demo-accounts">
      <div class="demo-accounts__title">
        <span>演示账号</span>
        <small>点击即可自动填充</small>
      </div>
      <div class="demo-accounts__list">
        <button type="button" class="demo-account" @click="fillDemo('admin')">
          <span class="demo-account__icon demo-account__icon--admin">管</span>
          <span class="demo-account__info"><strong>管理员演示</strong><small>admin / Admin@123</small></span>
        </button>
        <button type="button" class="demo-account" @click="fillDemo('user')">
          <span class="demo-account__icon">孟</span>
          <span class="demo-account__info"><strong>示例账号 · 孟鑫杰</strong><small>1145141919810 / 123456</small></span>
        </button>
      </div>
    </div>
  </AuthShell>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import AuthShell from '@/components/AuthShell.vue'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const formRef = ref()
const loading = ref(false)
const form = reactive({ username: '', password: '' })

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const registerLink = computed(() => {
  const query = typeof route.query.redirect === 'string' ? { redirect: route.query.redirect } : {}
  return { name: 'register', query }
})

function fillDemo(type) {
  if (type === 'admin') {
    form.username = 'admin'
    form.password = 'Admin@123'
  } else {
    form.username = '1145141919810'
    form.password = '123456'
  }
  formRef.value?.clearValidate()
}

async function submit() {
  if (loading.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  loading.value = true
  try {
    await auth.login({ username: form.username.trim(), password: form.password })
    ElMessage.success(`欢迎回来，${auth.displayName}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    if (auth.isAdmin) {
      router.replace(redirect.startsWith('/admin') ? redirect : '/admin/home')
    } else if (redirect && redirect.startsWith('/')) {
      router.replace(redirect)
    } else {
      router.replace('/')
    }
  } catch {
    // 错误提示已由请求拦截器统一展示
  } finally {
    loading.value = false
  }
}
</script>
