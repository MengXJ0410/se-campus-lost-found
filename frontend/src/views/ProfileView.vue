<template>
  <div class="profile-page">
    <div class="container profile-container page-shell">
      <div class="profile-head">
        <span class="section-heading__eyebrow">MY ACCOUNT</span>
        <h1>个人中心</h1>
        <p>管理你的个人资料与登录密码，保持联系方式准确，方便发布者或认领人及时联系你完成物品交接。</p>
      </div>

      <div v-if="loading" class="card profile-skeleton"><el-skeleton :rows="8" animated /></div>

      <div v-else class="profile-grid">
        <!-- 账户概览 -->
        <aside class="account-card">
          <div class="account-card__glow"></div>
          <div class="account-card__avatar">{{ initial }}</div>
          <h2>{{ profile.realName || profile.username }}</h2>
          <span class="account-card__username">@{{ profile.username }}</span>
          <span class="account-card__role" :class="{ 'is-admin': profile.role === 'ADMIN' }">
            <el-icon><CircleCheck /></el-icon>{{ profile.role === 'ADMIN' ? '系统管理员' : '普通用户' }}
          </span>

          <div class="account-card__divider"></div>

          <dl class="account-meta">
            <div>
              <dt><el-icon><Postcard /></el-icon>用户编号</dt>
              <dd class="num">#{{ profile.id }}</dd>
            </div>
            <div>
              <dt><el-icon><Calendar /></el-icon>注册时间</dt>
              <dd>{{ formatDate(profile.createdAt) }}</dd>
            </div>
            <div>
              <dt><el-icon><Clock /></el-icon>最近登录</dt>
              <dd>{{ formatDateTime(profile.lastLoginAt) }}</dd>
            </div>
            <div>
              <dt><el-icon><User /></el-icon>性别 / 年级</dt>
              <dd>{{ profile.gender || '未填写' }} · {{ profile.grade || '未填写' }}</dd>
            </div>
            <div>
              <dt><el-icon><Postcard /></el-icon>专业班级</dt>
              <dd>{{ profile.major ? `${profile.major}${profile.className || ''}` : '未填写' }}</dd>
            </div>
            <div>
              <dt><el-icon><Postcard /></el-icon>学号</dt>
              <dd>{{ profile.studentNo || '未填写' }}</dd>
            </div>
            <div>
              <dt><el-icon><Iphone /></el-icon>绑定手机</dt>
              <dd>{{ profile.phone || '未填写' }}</dd>
            </div>
          </dl>

          <div class="account-card__links">
            <router-link to="/my-posts">我的发布 <el-icon><ArrowRight /></el-icon></router-link>
            <router-link to="/claims">认领中心 <el-icon><ArrowRight /></el-icon></router-link>
            <router-link to="/notifications">消息通知 <el-icon><ArrowRight /></el-icon></router-link>
            <router-link to="/publish">发布信息 <el-icon><ArrowRight /></el-icon></router-link>
          </div>
        </aside>

        <!-- 表单区域 -->
        <div class="profile-main">
          <section class="card form-card">
            <div class="form-card__head">
              <div>
                <h2>基本信息</h2>
                <p>用户名用于登录，创建后不可修改；其余资料可随时更新。</p>
              </div>
              <span class="form-card__icon"><el-icon><User /></el-icon></span>
            </div>

            <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-position="top" @submit.prevent="saveProfile">
              <div class="form-grid">
                <el-form-item label="用户名">
                  <el-input v-model="profileForm.username" size="large" disabled :prefix-icon="User" />
                </el-form-item>
                <el-form-item label="真实姓名" prop="realName">
                  <el-input v-model="profileForm.realName" size="large" maxlength="50" placeholder="请输入真实姓名" :prefix-icon="Postcard" />
                </el-form-item>
                <el-form-item label="手机号码" prop="phone">
                  <el-input v-model="profileForm.phone" size="large" maxlength="11" placeholder="请输入 11 位手机号码" :prefix-icon="Iphone" clearable />
                </el-form-item>
                <el-form-item label="性别" prop="gender">
                  <el-select v-model="profileForm.gender" size="large" placeholder="请选择性别" clearable style="width: 100%">
                    <el-option label="男" value="男" />
                    <el-option label="女" value="女" />
                    <el-option label="保密" value="保密" />
                  </el-select>
                </el-form-item>
                <el-form-item label="年级" prop="grade">
                  <el-input v-model="profileForm.grade" size="large" maxlength="20" placeholder="如 大一 / 大三 / 研一" clearable />
                </el-form-item>
                <el-form-item label="专业" prop="major">
                  <el-input v-model="profileForm.major" size="large" maxlength="50" placeholder="如 计算机科学与技术" clearable />
                </el-form-item>
                <el-form-item label="班级" prop="className">
                  <el-input v-model="profileForm.className" size="large" maxlength="20" placeholder="如 4班" clearable />
                </el-form-item>
                <el-form-item label="学号" prop="studentNo">
                  <el-input v-model="profileForm.studentNo" size="large" maxlength="20" placeholder="请输入学号" clearable />
                </el-form-item>
              </div>
              <div class="form-actions">
                <el-button type="primary" size="large" :loading="savingProfile" native-type="submit">保存修改</el-button>
                <el-button size="large" @click="resetProfile">重置</el-button>
              </div>
            </el-form>
          </section>

          <section class="card form-card">
            <div class="form-card__head">
              <div>
                <h2>修改密码</h2>
                <p>为了账号安全，建议定期更换密码。新密码须为 6-32 位且同时包含字母和数字。</p>
              </div>
              <span class="form-card__icon form-card__icon--amber"><el-icon><Lock /></el-icon></span>
            </div>

            <el-form ref="passwordFormRef" :model="passwordForm" :rules="passwordRules" label-position="top" @submit.prevent="savePassword">
              <div class="form-grid form-grid--password">
                <el-form-item label="当前密码" prop="oldPassword">
                  <el-input v-model="passwordForm.oldPassword" type="password" size="large" placeholder="请输入当前密码" :prefix-icon="Lock" autocomplete="current-password" show-password />
                </el-form-item>
                <el-form-item label="新密码" prop="newPassword">
                  <el-input v-model="passwordForm.newPassword" type="password" size="large" placeholder="6-32 位，含字母和数字" :prefix-icon="Lock" autocomplete="new-password" show-password />
                </el-form-item>
                <el-form-item label="确认新密码" prop="confirmPassword">
                  <el-input v-model="passwordForm.confirmPassword" type="password" size="large" placeholder="请再次输入新密码" :prefix-icon="Lock" autocomplete="new-password" show-password />
                </el-form-item>
              </div>
              <div class="form-actions">
                <el-button type="primary" size="large" :loading="savingPassword" native-type="submit">更新密码</el-button>
              </div>
            </el-form>
          </section>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  ArrowRight,
  Calendar,
  CircleCheck,
  Clock,
  Iphone,
  Lock,
  Postcard,
  User
} from '@element-plus/icons-vue'
import { userApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { formatDate, formatDateTime } from '@/utils/format'

const auth = useAuthStore()

const loading = ref(true)
const savingProfile = ref(false)
const savingPassword = ref(false)
const profileFormRef = ref()
const passwordFormRef = ref()

const profile = reactive({
  id: null,
  username: '',
  realName: '',
  phone: '',
  gender: '',
  grade: '',
  major: '',
  className: '',
  studentNo: '',
  role: 'USER',
  lastLoginAt: null,
  createdAt: null
})

const profileForm = reactive({
  username: '',
  realName: '',
  phone: '',
  gender: '',
  grade: '',
  major: '',
  className: '',
  studentNo: ''
})

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const initial = computed(() => (profile.realName || profile.username || 'U').slice(0, 1).toUpperCase())

const profileRules = {
  realName: [
    { required: true, message: '请输入真实姓名', trigger: 'blur' },
    { max: 50, message: '真实姓名不能超过 50 个字符', trigger: 'blur' }
  ],
  phone: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
  studentNo: [{ pattern: /^$|^[A-Za-z0-9]{4,20}$/, message: '学号须为 4-20 位字母或数字', trigger: 'blur' }]
}

const validateConfirmPassword = (rule, value, callback) => {
  if (!value) callback(new Error('请再次输入新密码'))
  else if (value !== passwordForm.newPassword) callback(new Error('两次输入的新密码不一致'))
  else callback()
}

const validateNewPassword = (rule, value, callback) => {
  if (!value) callback(new Error('请输入新密码'))
  else if (!/^(?=.*[A-Za-z])(?=.*\d)\S{6,32}$/.test(value)) {
    callback(new Error('新密码须为 6-32 位且同时包含字母和数字'))
  } else if (value === passwordForm.oldPassword) {
    callback(new Error('新密码不能与原密码相同'))
  } else callback()
}

const passwordRules = {
  oldPassword: [{ required: true, message: '请输入当前密码', trigger: 'blur' }],
  newPassword: [{ required: true, validator: validateNewPassword, trigger: 'blur' }],
  confirmPassword: [{ required: true, validator: validateConfirmPassword, trigger: 'blur' }]
}

function fillProfile(user) {
  Object.assign(profile, {
    id: user.id,
    username: user.username,
    realName: user.realName,
    phone: user.phone || '',
    gender: user.gender || '',
    grade: user.grade || '',
    major: user.major || '',
    className: user.className || '',
    studentNo: user.studentNo || '',
    role: user.role,
    lastLoginAt: user.lastLoginAt,
    createdAt: user.createdAt
  })
  profileForm.username = user.username
  profileForm.realName = user.realName
  profileForm.phone = user.phone || ''
  profileForm.gender = user.gender || ''
  profileForm.grade = user.grade || ''
  profileForm.major = user.major || ''
  profileForm.className = user.className || ''
  profileForm.studentNo = user.studentNo || ''
}

function resetProfile() {
  profileForm.realName = profile.realName
  profileForm.phone = profile.phone || ''
  profileForm.gender = profile.gender || ''
  profileForm.grade = profile.grade || ''
  profileForm.major = profile.major || ''
  profileForm.className = profile.className || ''
  profileForm.studentNo = profile.studentNo || ''
  profileFormRef.value?.clearValidate()
}

async function loadProfile() {
  loading.value = true
  try {
    const user = await userApi.getProfile()
    auth.updateUser(user)
    fillProfile(user)
  } catch {
    if (auth.user) fillProfile(auth.user)
  } finally {
    loading.value = false
  }
}

async function saveProfile() {
  if (savingProfile.value) return
  try {
    await profileFormRef.value.validate()
  } catch {
    return
  }
  savingProfile.value = true
  try {
    const user = await userApi.updateProfile({
      realName: profileForm.realName.trim(),
      phone: profileForm.phone.trim() || undefined,
      gender: profileForm.gender || undefined,
      grade: profileForm.grade.trim() || undefined,
      major: profileForm.major.trim() || undefined,
      className: profileForm.className.trim() || undefined,
      studentNo: profileForm.studentNo.trim() || undefined
    })
    auth.updateUser(user)
    fillProfile(user)
    ElMessage.success('个人信息已更新')
  } catch {
    // 拦截器已提示
  } finally {
    savingProfile.value = false
  }
}

async function savePassword() {
  if (savingPassword.value) return
  try {
    await passwordFormRef.value.validate()
  } catch {
    return
  }
  savingPassword.value = true
  try {
    await userApi.changePassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('密码修改成功，下次登录请使用新密码')
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    passwordForm.confirmPassword = ''
    passwordFormRef.value?.clearValidate()
  } catch {
    // 拦截器已提示
  } finally {
    savingPassword.value = false
  }
}

onMounted(loadProfile)
</script>

<style scoped>
.profile-page {
  min-height: 70vh;
  background:
    radial-gradient(600px 280px at 90% 0%, rgba(21, 101, 224, 0.06), transparent 65%),
    var(--bg);
}

.profile-container {
  max-width: 1100px;
}

.profile-head {
  margin-bottom: 22px;
}

.profile-head h1 {
  font-size: 30px;
  line-height: 1.25;
  letter-spacing: -0.02em;
  color: var(--ink-900);
}

.profile-head p {
  margin-top: 5px;
  font-size: 13.5px;
  color: var(--ink-500);
}

.profile-skeleton {
  padding: 28px;
}

.profile-grid {
  display: grid;
  grid-template-columns: 310px minmax(0, 1fr);
  gap: 20px;
  align-items: start;
}

/* 账户卡片 */
.account-card {
  position: relative;
  padding: 30px 24px 24px;
  overflow: hidden;
  border-radius: 22px;
  color: #fff;
  background:
    radial-gradient(280px 200px at 100% 0%, rgba(67, 148, 255, 0.4), transparent 68%),
    linear-gradient(155deg, #0c2853 0%, #0a1f43 52%, #07162e 100%);
  box-shadow: 0 24px 50px rgba(8, 28, 66, 0.22);
  text-align: center;
}

.account-card__glow {
  position: absolute;
  left: -70px;
  bottom: -90px;
  width: 220px;
  height: 220px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(245, 158, 11, 0.2), transparent 68%);
  pointer-events: none;
}

.account-card > :not(.account-card__glow) {
  position: relative;
  z-index: 1;
}

.account-card__avatar {
  display: grid;
  place-items: center;
  width: 78px;
  height: 78px;
  margin: 0 auto 14px;
  border: 3px solid rgba(255, 255, 255, 0.22);
  border-radius: 26px;
  background: linear-gradient(145deg, #4b95ff, #1a6df0);
  font-size: 30px;
  font-weight: 700;
  box-shadow: 0 14px 28px rgba(0, 0, 0, 0.25);
}

.account-card h2 {
  font-size: 21px;
  font-weight: 700;
  letter-spacing: 0.02em;
}

.account-card__username {
  display: block;
  margin-top: 2px;
  font-size: 12.5px;
  color: rgba(207, 226, 255, 0.62);
}

.account-card__role {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  margin-top: 12px;
  padding: 4px 12px;
  border-radius: 999px;
  background: rgba(60, 196, 152, 0.18);
  color: #7ee2c1;
  font-size: 12px;
  font-weight: 600;
}

.account-card__role.is-admin {
  background: rgba(245, 158, 11, 0.2);
  color: #fbd38d;
}

.account-card__divider {
  height: 1px;
  margin: 22px 0 16px;
  background: rgba(255, 255, 255, 0.1);
}

.account-meta {
  display: flex;
  flex-direction: column;
  gap: 11px;
  margin: 0;
  text-align: left;
}

.account-meta > div {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 12.5px;
}

.account-meta dt {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: rgba(207, 226, 255, 0.6);
  white-space: nowrap;
}

.account-meta dd {
  margin: 0;
  color: rgba(255, 255, 255, 0.9);
  font-weight: 500;
  text-align: right;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.account-card__links {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 22px;
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.1);
}

.account-card__links a {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 12px;
  border-radius: 10px;
  background: rgba(255, 255, 255, 0.07);
  color: rgba(235, 244, 255, 0.9);
  font-size: 13px;
  font-weight: 500;
  transition: background-color 0.18s ease;
}

.account-card__links a:hover {
  background: rgba(255, 255, 255, 0.14);
}

/* 表单 */
.profile-main {
  display: flex;
  flex-direction: column;
  gap: 18px;
  min-width: 0;
}

.form-card {
  padding: 24px 26px 22px;
}

.form-card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line);
}

.form-card__head h2 {
  font-size: 17px;
  font-weight: 700;
  color: var(--ink-900);
}

.form-card__head p {
  margin-top: 4px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.form-card__icon {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 40px;
  height: 40px;
  border-radius: 12px;
  background: var(--primary-soft);
  color: var(--primary);
  font-size: 19px;
}

.form-card__icon--amber {
  background: var(--accent-soft);
  color: #c47a08;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 18px;
}

.form-grid--password {
  grid-template-columns: repeat(3, 1fr);
}

.form-card :deep(.el-form-item) {
  margin-bottom: 18px;
}

.form-card :deep(.el-form-item__label) {
  padding-bottom: 5px;
  font-size: 12.5px;
  line-height: 1.4;
}

.form-card :deep(.el-input__wrapper) {
  min-height: 42px;
}

.form-actions {
  display: flex;
  gap: 10px;
  margin-top: 4px;
}

@media (max-width: 920px) {
  .profile-grid {
    grid-template-columns: 1fr;
  }

  .account-card {
    text-align: left;
  }

  .account-card__avatar {
    margin: 0 0 14px;
  }

  .account-card__divider {
    margin: 18px 0 14px;
  }
}

@media (max-width: 640px) {
  .profile-head h1 {
    font-size: 25px;
  }

  .form-card {
    padding: 20px 16px;
  }

  .form-grid,
  .form-grid--password {
    grid-template-columns: 1fr;
  }
}
</style>
