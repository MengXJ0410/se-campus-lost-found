<template>
  <div class="admin-page">
    <div class="admin-page__head">
      <div>
        <h1>用户管理</h1>
        <p>维护系统用户账号、角色与启用状态，支持新增用户、重置登录密码与删除账号。</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon style="margin-right: 5px"><Plus /></el-icon>新增用户
      </el-button>
    </div>

    <div class="filter-card">
      <div class="filter-item">
        <label>关键词</label>
        <el-input v-model="query.keyword" placeholder="用户名 / 姓名 / 手机 / 学号 / 专业" clearable :prefix-icon="Search" @keyup.enter="search" />
      </div>
      <div class="filter-item">
        <label>角色</label>
        <el-select v-model="query.role" placeholder="全部角色" clearable>
          <el-option label="普通用户" value="USER" />
          <el-option label="管理员" value="ADMIN" />
        </el-select>
      </div>
      <div class="filter-item">
        <label>状态</label>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option label="正常" :value="1" />
          <el-option label="禁用" :value="0" />
        </el-select>
      </div>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无用户数据">
        <el-table-column prop="id" label="ID" width="64" />
        <el-table-column label="用户" min-width="170">
          <template #default="{ row }">
            <div class="user-cell">
              <span class="user-cell__avatar" :class="{ 'is-admin': row.role === 'ADMIN' }">{{ (row.realName || row.username).slice(0, 1) }}</span>
              <div class="cell-stack">
                <span class="cell-title">{{ row.username }}</span>
                <span class="cell-sub">UID {{ row.id }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="姓名 / 学籍信息" min-width="146">
          <template #default="{ row }">
            <div class="cell-stack">
              <span class="cell-title">{{ row.realName }}</span>
              <span class="cell-sub">{{ [row.gender, row.grade].filter(Boolean).join(' · ') || '未填写性别年级' }}</span>
              <span class="cell-sub">{{ row.major ? `${row.major}${row.className || ''}` : '未填写专业班级' }}</span>
              <span class="cell-sub">{{ row.studentNo ? `学号 ${row.studentNo}` : '未填写学号' }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="联系方式" min-width="120">
          <template #default="{ row }">
            <div class="cell-stack">
              <span>{{ row.phone || '—' }}</span>
              <span class="cell-sub">UID {{ row.id }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="100">
          <template #default="{ row }">
            <span class="badge" :class="row.role === 'ADMIN' ? 'badge--warning' : 'badge--info'">
              {{ row.role === 'ADMIN' ? '管理员' : '普通用户' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              :disabled="row.id === auth.user?.id"
              inline-prompt
              active-text="正常"
              inactive-text="禁用"
              @change="(val) => handleStatusChange(row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column label="注册时间" width="148">
          <template #default="{ row }">{{ formatDate(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="最后登录" width="148">
          <template #default="{ row }">{{ formatDateTime(row.lastLoginAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="196" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <button type="button" class="action-link" @click="openEdit(row)">编辑</button>
              <button type="button" class="action-link" @click="openReset(row)">重置密码</button>
              <button
                v-if="row.id !== auth.user?.id"
                type="button"
                class="action-link action-link--danger"
                @click="deleteUser(row)"
              >
                删除
              </button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next"
          :total="total"
          :page-sizes="[10, 20, 50]"
          :page-size="query.size"
          :current-page="query.page"
          @size-change="handleSizeChange"
          @current-change="handlePageChange"
        />
      </div>
    </div>

    <!-- 新增 / 编辑 -->
    <el-dialog v-model="dialogVisible" :title="dialogMode === 'create' ? '新增用户' : '编辑用户'" width="560px" :close-on-click-modal="false" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="formRules" label-position="top" class="dialog-form" @submit.prevent="submitForm">
        <div class="dialog-grid">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" :disabled="dialogMode === 'edit'" placeholder="4-20 位字母、数字或下划线" maxlength="20" />
          </el-form-item>
          <el-form-item v-if="dialogMode === 'create'" label="初始密码" prop="password">
            <el-input v-model="form.password" type="password" placeholder="6-32 位，含字母和数字" show-password autocomplete="new-password" />
          </el-form-item>
          <el-form-item label="真实姓名" prop="realName">
            <el-input v-model="form.realName" placeholder="请输入真实姓名" maxlength="50" />
          </el-form-item>
          <el-form-item label="手机号码" prop="phone">
            <el-input v-model="form.phone" placeholder="选填，11 位手机号" maxlength="11" />
          </el-form-item>
          <el-form-item label="性别" prop="gender">
            <el-select v-model="form.gender" placeholder="选填" clearable style="width: 100%">
              <el-option label="男" value="男" />
              <el-option label="女" value="女" />
              <el-option label="保密" value="保密" />
            </el-select>
          </el-form-item>
          <el-form-item label="年级" prop="grade">
            <el-input v-model="form.grade" placeholder="如 大三" maxlength="20" />
          </el-form-item>
          <el-form-item label="专业" prop="major">
            <el-input v-model="form.major" placeholder="如 计算机科学与技术" maxlength="50" />
          </el-form-item>
          <el-form-item label="班级" prop="className">
            <el-input v-model="form.className" placeholder="如 4班" maxlength="20" />
          </el-form-item>
          <el-form-item label="学号" prop="studentNo">
            <el-input v-model="form.studentNo" placeholder="选填，4-20 位字母或数字" maxlength="20" />
          </el-form-item>
          <el-form-item label="角色" prop="role">
            <el-select v-model="form.role" :disabled="isSelfEdit" style="width: 100%">
              <el-option label="普通用户" value="USER" />
              <el-option label="管理员" value="ADMIN" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="账号状态">
          <el-radio-group v-model="form.status" :disabled="isSelfEdit">
            <el-radio-button :value="1">正常</el-radio-button>
            <el-radio-button :value="0">禁用</el-radio-button>
          </el-radio-group>
          <span v-if="isSelfEdit" class="form-inline-tip">不能修改当前登录账号自己的角色或状态</span>
        </el-form-item>
        <div v-if="dialogMode === 'create'" class="dialog-tip">
          <el-icon><InfoFilled /></el-icon>
          <span>新用户创建后即可使用用户名与初始密码登录，请妥善告知对方并及时修改密码。</span>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>

    <!-- 重置密码 -->
    <el-dialog v-model="resetVisible" title="重置登录密码" width="440px" :close-on-click-modal="false" destroy-on-close>
      <div class="reset-target">
        <span class="user-cell__avatar">{{ (resetTarget?.realName || resetTarget?.username || 'U').slice(0, 1) }}</span>
        <div>
          <strong>{{ resetTarget?.realName }} <small>@{{ resetTarget?.username }}</small></strong>
          <p>重置后原密码立即失效，请将新密码告知用户。</p>
        </div>
      </div>
      <el-form ref="resetFormRef" :model="resetForm" :rules="resetRules" label-position="top" class="dialog-form" @submit.prevent="submitReset">
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="resetForm.newPassword" type="password" placeholder="6-32 位，含字母和数字" show-password autocomplete="new-password" />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input v-model="resetForm.confirmPassword" type="password" placeholder="请再次输入新密码" show-password autocomplete="new-password" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resetVisible = false">取消</el-button>
        <el-button type="primary" :loading="resetting" @click="submitReset">确认重置</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { InfoFilled, Plus, Search } from '@element-plus/icons-vue'
import { adminApi } from '@/api'
import { useAuthStore } from '@/stores/auth'
import { formatDate, formatDateTime } from '@/utils/format'

const auth = useAuthStore()

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ keyword: '', role: '', status: '', page: 1, size: 10 })

const dialogVisible = ref(false)
const dialogMode = ref('create')
const saving = ref(false)
const formRef = ref()
const form = reactive({
  id: null,
  username: '',
  password: '',
  realName: '',
  phone: '',
  gender: '',
  grade: '',
  major: '',
  className: '',
  studentNo: '',
  role: 'USER',
  status: 1
})

const resetVisible = ref(false)
const resetting = ref(false)
const resetTarget = ref(null)
const resetFormRef = ref()
const resetForm = reactive({ newPassword: '', confirmPassword: '' })

const isSelfEdit = computed(() => dialogMode.value === 'edit' && form.id === auth.user?.id)

const formRules = computed(() => ({
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[a-zA-Z0-9_]{4,20}$/, message: '用户名须为 4-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  password: dialogMode.value === 'create'
    ? [
        { required: true, message: '请输入初始密码', trigger: 'blur' },
        { pattern: /^(?=.*[A-Za-z])(?=.*\d)\S{6,32}$/, message: '密码须为 6-32 位且同时包含字母和数字', trigger: 'blur' }
      ]
    : [],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  phone: [{ pattern: /^$|^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }],
  studentNo: [{ pattern: /^$|^[A-Za-z0-9]{4,20}$/, message: '学号须为 4-20 位字母或数字', trigger: 'blur' }],
  role: [{ required: true, message: '请选择角色', trigger: 'change' }]
}))

const validateResetConfirm = (rule, value, callback) => {
  if (!value) callback(new Error('请再次输入新密码'))
  else if (value !== resetForm.newPassword) callback(new Error('两次输入的密码不一致'))
  else callback()
}

const resetRules = {
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { pattern: /^(?=.*[A-Za-z])(?=.*\d)\S{6,32}$/, message: '密码须为 6-32 位且同时包含字母和数字', trigger: 'blur' }
  ],
  confirmPassword: [{ required: true, validator: validateResetConfirm, trigger: 'blur' }]
}

async function loadUsers() {
  loading.value = true
  try {
    const data = await adminApi.users({
      keyword: query.keyword.trim() || undefined,
      role: query.role || undefined,
      status: query.status === '' ? undefined : query.status,
      page: query.page,
      size: query.size
    })
    list.value = data.records || []
    total.value = data.total || 0
    if (query.page > 1 && list.value.length === 0 && total.value > 0) {
      query.page = Math.max(1, Math.ceil(total.value / query.size))
      await loadUsers()
    }
  } catch {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  query.page = 1
  loadUsers()
}

function resetQuery() {
  query.keyword = ''
  query.role = ''
  query.status = ''
  query.page = 1
  loadUsers()
}

function handlePageChange(page) {
  query.page = page
  loadUsers()
}

function handleSizeChange(size) {
  query.size = size
  query.page = 1
  loadUsers()
}

function resetFormFields() {
  Object.assign(form, {
    id: null,
    username: '',
    password: '',
    realName: '',
    phone: '',
    gender: '',
    grade: '',
    major: '',
    className: '',
    studentNo: '',
    role: 'USER',
    status: 1
  })
}

function openCreate() {
  dialogMode.value = 'create'
  resetFormFields()
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

function openEdit(row) {
  dialogMode.value = 'edit'
  Object.assign(form, {
    id: row.id,
    username: row.username,
    password: '',
    realName: row.realName,
    phone: row.phone || '',
    gender: row.gender || '',
    grade: row.grade || '',
    major: row.major || '',
    className: row.className || '',
    studentNo: row.studentNo || '',
    role: row.role,
    status: row.status
  })
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

async function submitForm() {
  if (saving.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  saving.value = true
  try {
    const base = {
      realName: form.realName.trim(),
      phone: form.phone.trim() || undefined,
      gender: form.gender || undefined,
      grade: form.grade.trim() || undefined,
      major: form.major.trim() || undefined,
      className: form.className.trim() || undefined,
      studentNo: form.studentNo.trim() || undefined
    }
    if (dialogMode.value === 'create') {
      await adminApi.createUser({
        ...base,
        username: form.username.trim(),
        password: form.password,
        role: form.role,
        status: form.status
      })
      ElMessage.success('用户创建成功')
    } else {
      await adminApi.updateUser(form.id, { ...base, role: form.role, status: form.status })
      ElMessage.success('用户信息已更新')
    }
    dialogVisible.value = false
    await loadUsers()
  } catch {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

async function handleStatusChange(row, value) {
  try {
    await adminApi.updateUserStatus(row.id, value)
    ElMessage.success(value === 1 ? `已启用用户 ${row.username}` : `已禁用用户 ${row.username}`)
  } catch {
    row.status = value === 1 ? 0 : 1
  }
}

function openReset(row) {
  resetTarget.value = row
  resetForm.newPassword = ''
  resetForm.confirmPassword = ''
  resetVisible.value = true
  nextTick(() => resetFormRef.value?.clearValidate())
}

async function submitReset() {
  if (resetting.value) return
  try {
    await resetFormRef.value.validate()
  } catch {
    return
  }
  resetting.value = true
  try {
    await adminApi.resetUserPassword(resetTarget.value.id, { newPassword: resetForm.newPassword })
    ElMessage.success(`已重置 ${resetTarget.value.username} 的登录密码`)
    resetVisible.value = false
  } catch {
    // 拦截器已提示
  } finally {
    resetting.value = false
  }
}

async function handleDeleteUser(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除用户“${row.realName || row.username}（@${row.username}）”吗？删除后不可恢复；若该用户存在发布信息或认领记录，将无法删除。`,
      '删除用户',
      {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )
  } catch {
    return
  }
  try {
    await adminApi.deleteUser(row.id)
    ElMessage.success(`已删除用户 ${row.username}`)
    await loadUsers()
  } catch {
    await loadUsers()
  }
}

onMounted(loadUsers)
</script>

<style scoped>
.user-cell {
  display: flex;
  align-items: center;
  gap: 9px;
}

.user-cell__avatar {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 32px;
  height: 32px;
  border-radius: 10px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-size: 12.5px;
  font-weight: 700;
}

.user-cell__avatar.is-admin {
  background: var(--accent-soft);
  color: #a25c00;
}

.form-inline-tip {
  margin-left: 12px;
  font-size: 11.5px;
  color: var(--ink-400);
}

.reset-target {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 12px 14px;
  margin-bottom: 16px;
  border-radius: 12px;
  background: var(--surface-soft);
}

.reset-target .user-cell__avatar {
  width: 38px;
  height: 38px;
  font-size: 14px;
}

.reset-target strong {
  font-size: 14px;
  color: var(--ink-900);
}

.reset-target strong small {
  margin-left: 4px;
  font-size: 12px;
  font-weight: 500;
  color: var(--ink-500);
}

.reset-target p {
  margin-top: 2px;
  font-size: 12px;
  color: var(--ink-500);
}
</style>
