<template>
  <div class="admin-page">
    <div class="admin-page__head">
      <div>
        <h1>地点管理</h1>
        <p>维护校园地点、所属区域与展示顺序，用于信息发布和综合查询中的地点筛选。</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon style="margin-right: 5px"><Plus /></el-icon>新增地点
      </el-button>
    </div>

    <div class="filter-card">
      <div class="filter-item">
        <label>关键词</label>
        <el-input v-model="query.keyword" placeholder="地点名称 / 所属区域" clearable :prefix-icon="Search" @keyup.enter="search" />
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
      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无地点数据">
        <el-table-column prop="id" label="ID" width="64" />
        <el-table-column prop="name" label="地点名称" min-width="160">
          <template #default="{ row }"><span class="cell-title">{{ row.name }}</span></template>
        </el-table-column>
        <el-table-column prop="area" label="所属区域" min-width="130">
          <template #default="{ row }"><span class="badge badge--info">{{ row.area }}</span></template>
        </el-table-column>
        <el-table-column label="排序值" width="96">
          <template #default="{ row }"><span class="num">{{ row.sortOrder }}</span></template>
        </el-table-column>
        <el-table-column label="关联信息数" width="120">
          <template #default="{ row }"><span class="num">{{ row.postCount || 0 }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <span class="badge" :class="row.status === 1 ? 'badge--paid' : 'badge--cancelled'">{{ row.status === 1 ? '启用' : '停用' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="170">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <button type="button" class="action-link" @click="openEdit(row)">编辑</button>
              <button type="button" class="action-link action-link--danger" @click="removeLocation(row)">删除</button>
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

    <el-dialog v-model="dialogVisible" :title="dialogMode === 'create' ? '新增校园地点' : '编辑校园地点'" width="480px" :close-on-click-modal="false" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="dialog-form" @submit.prevent="submitForm">
        <el-form-item label="地点名称" prop="name">
          <el-input v-model="form.name" placeholder="如 图书馆 / 第一食堂" maxlength="50" />
        </el-form-item>
        <el-form-item label="所属区域" prop="area">
          <el-select v-model="form.area" filterable allow-create default-first-option placeholder="选择或输入所属区域" style="width: 100%">
            <el-option v-for="a in areas" :key="a" :label="a" :value="a" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序值（数值越小越靠前）" prop="sortOrder">
          <el-input-number v-model="form.sortOrder" :min="0" :max="9999" :precision="0" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio-button :value="1">启用</el-radio-button>
            <el-radio-button :value="0">停用</el-radio-button>
          </el-radio-group>
          <span class="form-inline-tip">停用后不会出现在用户端地点筛选中</span>
        </el-form-item>
        <div class="dialog-tip">
          <el-icon><InfoFilled /></el-icon>
          <span>地点名称需唯一；已有信息引用的地点无法删除，可改为停用。</span>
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

const areas = ['教学区', '生活区', '运动区', '公共服务区', '其他区域']

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ keyword: '', status: '', page: 1, size: 10 })

const dialogVisible = ref(false)
const dialogMode = ref('create')
const saving = ref(false)
const formRef = ref()
const form = reactive({ id: null, name: '', area: '教学区', sortOrder: 0, status: 1 })

const rules = {
  name: [
    { required: true, message: '请输入地点名称', trigger: 'blur' },
    { max: 50, message: '地点名称不能超过 50 个字符', trigger: 'blur' }
  ],
  area: [{ required: true, message: '请选择或输入所属区域', trigger: 'change' }],
  sortOrder: [{ required: true, message: '请输入排序值', trigger: 'change' }]
}

async function loadList() {
  loading.value = true
  try {
    const data = await adminApi.locations({
      keyword: query.keyword.trim() || undefined,
      status: query.status === '' ? undefined : query.status,
      page: query.page,
      size: query.size
    })
    list.value = data.records || []
    total.value = data.total || 0
    if (query.page > 1 && list.value.length === 0 && total.value > 0) {
      query.page = Math.max(1, Math.ceil(total.value / query.size))
      await loadList()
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
  loadList()
}

function resetQuery() {
  query.keyword = ''
  query.status = ''
  query.page = 1
  loadList()
}

function handlePageChange(page) {
  query.page = page
  loadList()
}

function handleSizeChange(size) {
  query.size = size
  query.page = 1
  loadList()
}

function openCreate() {
  dialogMode.value = 'create'
  Object.assign(form, { id: null, name: '', area: '教学区', sortOrder: 0, status: 1 })
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

function openEdit(row) {
  dialogMode.value = 'edit'
  Object.assign(form, { id: row.id, name: row.name, area: row.area, sortOrder: row.sortOrder, status: row.status })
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
      name: form.name.trim(),
      area: String(form.area || '').trim(),
      sortOrder: Number(form.sortOrder),
      status: form.status
    }
    if (!payload.area) {
      ElMessage.warning('请输入所属区域')
      saving.value = false
      return
    }
    if (dialogMode.value === 'create') {
      await adminApi.createLocation(payload)
      ElMessage.success('校园地点创建成功')
    } else {
      await adminApi.updateLocation(form.id, payload)
      ElMessage.success('校园地点已更新')
    }
    dialogVisible.value = false
    await loadList()
  } catch {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

async function removeLocation(row) {
  try {
    await ElMessageBox.confirm(`确定删除地点“${row.name}”吗？若该地点下存在失物/招领信息，系统将拒绝删除。`, '删除地点', {
      confirmButtonText: '确认删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await adminApi.deleteLocation(row.id)
    ElMessage.success('校园地点已删除')
    await loadList()
  } catch {
    // 拦截器已提示
  }
}

onMounted(loadList)
</script>

<style scoped>
.form-inline-tip {
  margin-left: 12px;
  font-size: 11.5px;
  color: var(--ink-400);
}
</style>
