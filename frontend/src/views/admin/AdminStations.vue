<template>
  <div class="admin-page">
    <div class="admin-page__head">
      <div>
        <h1>车站管理</h1>
        <p>维护列车始发与终到所需的车站基础信息，已被引用的车站可停用但不可删除。</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon style="margin-right: 5px"><Plus /></el-icon>新增车站
      </el-button>
    </div>

    <div class="filter-card">
      <div class="filter-item">
        <label>关键词</label>
        <el-input v-model="query.keyword" placeholder="代码 / 名称 / 城市 / 省份" clearable :prefix-icon="Search" @keyup.enter="search" />
      </div>
      <div class="filter-item">
        <label>状态</label>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option label="启用" :value="1" />
          <el-option label="停用" :value="0" />
        </el-select>
      </div>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无车站数据">
        <el-table-column prop="id" label="ID" width="64" />
        <el-table-column label="车站代码" width="110">
          <template #default="{ row }">
            <span class="code-chip mono">{{ row.code }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="name" label="车站名称" min-width="120">
          <template #default="{ row }"><span class="cell-title">{{ row.name }}</span></template>
        </el-table-column>
        <el-table-column prop="city" label="所在城市" min-width="100" />
        <el-table-column prop="province" label="所在省份" min-width="120" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <span class="badge" :class="row.status === 1 ? 'badge--paid' : 'badge--cancelled'">
              {{ row.status === 1 ? '启用' : '停用' }}
            </span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <button type="button" class="action-link" @click="openEdit(row)">编辑</button>
              <button type="button" class="action-link action-link--danger" @click="removeStation(row)">删除</button>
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

    <el-dialog v-model="dialogVisible" :title="dialogMode === 'create' ? '新增车站' : '编辑车站'" width="520px" :close-on-click-modal="false" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="dialog-form" @submit.prevent="submitForm">
        <div class="dialog-grid">
          <el-form-item label="车站代码" prop="code">
            <el-input v-model="form.code" placeholder="2-5 位字母，如 HZH" maxlength="5" />
          </el-form-item>
          <el-form-item label="车站名称" prop="name">
            <el-input v-model="form.name" placeholder="如 杭州东" maxlength="50" />
          </el-form-item>
          <el-form-item label="所在城市" prop="city">
            <el-input v-model="form.city" placeholder="如 杭州" maxlength="50" />
          </el-form-item>
          <el-form-item label="所在省份" prop="province">
            <el-input v-model="form.province" placeholder="如 浙江省" maxlength="50" />
          </el-form-item>
        </div>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio-button :value="1">启用</el-radio-button>
            <el-radio-button :value="0">停用</el-radio-button>
          </el-radio-group>
          <span class="form-inline-tip">停用后不会出现在用户端车站下拉列表中</span>
        </el-form-item>
        <div class="dialog-tip">
          <el-icon><InfoFilled /></el-icon>
          <span>车站代码与名称均需唯一；已被列车或发车计划引用的车站无法删除，可改为停用。</span>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { InfoFilled, Plus, Search } from '@element-plus/icons-vue'
import { adminApi } from '@/api'
import { formatDateTime } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ keyword: '', status: '', page: 1, size: 10 })

const dialogVisible = ref(false)
const dialogMode = ref('create')
const saving = ref(false)
const formRef = ref()
const form = reactive({ id: null, code: '', name: '', city: '', province: '', status: 1 })

const rules = {
  code: [
    { required: true, message: '请输入车站代码', trigger: 'blur' },
    { pattern: /^[A-Za-z]{2,5}$/, message: '车站代码须为 2-5 位字母', trigger: 'blur' }
  ],
  name: [
    { required: true, message: '请输入车站名称', trigger: 'blur' },
    { min: 2, max: 50, message: '车站名称长度须为 2-50 个字符', trigger: 'blur' }
  ],
  city: [{ required: true, message: '请输入所在城市', trigger: 'blur' }],
  province: [{ required: true, message: '请输入所在省份', trigger: 'blur' }]
}

async function loadStations() {
  loading.value = true
  try {
    const data = await adminApi.stations({
      keyword: query.keyword.trim() || undefined,
      status: query.status === '' ? undefined : query.status,
      page: query.page,
      size: query.size
    })
    list.value = data.records || []
    total.value = data.total || 0
    if (query.page > 1 && list.value.length === 0 && total.value > 0) {
      query.page = Math.max(1, Math.ceil(total.value / query.size))
      await loadStations()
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
  loadStations()
}

function resetQuery() {
  query.keyword = ''
  query.status = ''
  query.page = 1
  loadStations()
}

function handlePageChange(page) {
  query.page = page
  loadStations()
}

function handleSizeChange(size) {
  query.size = size
  query.page = 1
  loadStations()
}

function openCreate() {
  dialogMode.value = 'create'
  Object.assign(form, { id: null, code: '', name: '', city: '', province: '', status: 1 })
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

function openEdit(row) {
  dialogMode.value = 'edit'
  Object.assign(form, {
    id: row.id,
    code: row.code,
    name: row.name,
    city: row.city,
    province: row.province,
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
    const payload = {
      code: form.code.trim(),
      name: form.name.trim(),
      city: form.city.trim(),
      province: form.province.trim(),
      status: form.status
    }
    if (dialogMode.value === 'create') {
      await adminApi.createStation(payload)
      ElMessage.success('车站创建成功')
    } else {
      await adminApi.updateStation(form.id, payload)
      ElMessage.success('车站信息已更新')
    }
    dialogVisible.value = false
    await loadStations()
  } catch {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

async function removeStation(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除车站“${row.name}”吗？若该车站已被列车或发车计划引用，系统将拒绝删除。`,
      '删除车站',
      { confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await adminApi.deleteStation(row.id)
    ElMessage.success('车站已删除')
    await loadStations()
  } catch {
    // 拦截器已提示
  }
}

onMounted(loadStations)
</script>

<style scoped>
.code-chip {
  display: inline-flex;
  align-items: center;
  height: 24px;
  padding: 0 9px;
  border-radius: 7px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-size: 11.5px;
  font-weight: 700;
  letter-spacing: 0.06em;
}

.form-inline-tip {
  margin-left: 12px;
  font-size: 11.5px;
  color: var(--ink-400);
}
</style>
