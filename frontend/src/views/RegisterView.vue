<template>
  <AuthShell
    headline="加入青禾，让善意在校园流动"
    description="注册成为青禾失物招领用户，发布寻物启事与失物招领信息，帮助失物回到主人身边。"
  >
    <div class="auth-form-head">
      <span class="auth-form-head__eyebrow">JOIN QINGHE</span>
      <h2>注册新账号</h2>
      <p>已有账号？<router-link :to="loginLink" class="auth-inline-link">直接登录</router-link></p>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="auth-form auth-form--register" @submit.prevent="submit">
      <div class="auth-form__grid">
        <el-form-item prop="username">
          <el-input v-model="form.username" size="large" placeholder="用户名（4-20位字母数字）" :prefix-icon="User" autocomplete="username" clearable />
        </el-form-item>
        <el-form-item prop="realName">
          <el-input v-model="form.realName" size="large" placeholder="真实姓名" :prefix-icon="Postcard" autocomplete="name" clearable />
        </el-form-item>
      </div>
      <div class="auth-form__grid">
        <el-form-item prop="phone">
          <el-input v-model="form.phone" size="large" placeholder="手机号（选填）" :prefix-icon="Iphone" autocomplete="tel" clearable />
        </el-form-item>
        <el-form-item prop="email">
          <el-input v-model="form.email" size="large" placeholder="邮箱（选填）" :prefix-icon="Message" autocomplete="email" clearable />
        </el-form-item>
      </div>
      <el-form-item prop="password">
        <el-input v-model="form.password" type="password" size="large" placeholder="密码（6-32位，含字母和数字）" :prefix-icon="Lock" autocomplete="new-password" show-password />
      </el-form-item>
      <el-form-item prop="confirmPassword">
        <el-input v-model="form.confirmPassword" type="password" size="large" placeholder="请再次输入密码" :prefix-icon="Lock" autocomplete="new-password" show-password />
      </el-form-item>

      <el-button type="primary" size="large" class="auth-submit" :loading="loading" native-type="submit">
        注册并登录
      </el-button>
    </el-form>

    <p class="auth-agreement">注册即表示你同意本系统仅用于课程设计演示，所有失物招领信息、认领与交接记录均为模拟数据。</p>
  </AuthShell>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Iphone, Lock, Message, Postcard, User } from '@element-plus/icons-vue'
import AuthShell from '@/components/AuthShell.vue'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const formRef = ref()
const loading = ref(false)
const form = reactive({
  username: '',
  realName: '',
  phone: '',
  email: '',
  password: '',
  confirmPassword: ''
})

const validateConfirm = (rule, value, callback) => {
  if (!value) callback(new Error('请再次输入密码'))
  else if (value !== form.password) callback(new Error('两次输入的密码不一致'))
  else callback()
}

const rules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{4,20}$/, message: '用户名须为 4-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' },
    { max: 50, message: '真实姓名不能超过 50 个字符', trigger: 'blur' }
  ],
  phone: [{ pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { pattern: /^(?=.*[A-Za-z])(?=.*\d)\S{6,32}$/, message: '密码须为 6-32 位且同时包含字母和数字', trigger: 'blur' }
  ],
  confirmPassword: [{ required: true, validator: validateConfirm, trigger: 'blur' }]
}

const loginLink = computed(() => {
  const query = typeof route.query.redirect === 'string' ? { redirect: route.query.redirect } : {}
  return { name: 'login', query }
})

async function submit() {
  if (loading.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  loading.value = true
  try {
    await auth.register({
      username: form.username.trim(),
      password: form.password,
      realName: form.realName.trim(),
      phone: form.phone.trim() || undefined,
      email: form.email.trim() || undefined
    })
    ElMessage.success(`注册成功，欢迎你，${auth.displayName}`)
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    router.replace(redirect && redirect.startsWith('/') ? redirect : '/')
  } catch {
    // 错误提示已由请求拦截器统一展示
  } finally {
    loading.value = false
  }
}
</script>
