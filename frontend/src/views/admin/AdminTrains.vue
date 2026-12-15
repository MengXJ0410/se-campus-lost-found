<template>
  <div class="admin-page">
    <div class="admin-page__head">
      <div>
        <h1>列车管理</h1>
        <p>维护车次、运行区间、时刻及席别票价/库存模板；新建发车计划时会复制该模板。</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon style="margin-right: 5px"><Plus /></el-icon>新增列车
      </el-button>
    </div>

    <div class="filter-card">
      <div class="filter-item">
        <label>关键词</label>
        <el-input v-model="query.keyword" placeholder="车次 / 始发站 / 终到站" clearable :prefix-icon="Search" @keyup.enter="search" />
      </div>
      <div class="filter-item">
        <label>列车类型</label>
        <el-select v-model="query.trainType" placeholder="全部类型" clearable>
          <el-option v-for="t in TRAIN_TYPES" :key="t.value" :label="t.label" :value="t.value" />
        </el-select>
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
      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无列车数据">
        <el-table-column label="车次" min-width="130">
          <template #default="{ row }">
            <div class="train-no-cell">
              <strong class="num">{{ row.trainNo }}</strong>
              <span class="type-badge" :class="{ 'type-badge--warm': row.trainType === 'DIRECT' || row.trainType === 'EXPRESS' || row.trainType === 'FAST', 'type-badge--violet': row.trainType === 'INTERCITY' || row.trainType === 'BULLET' }">
                {{ row.trainTypeLabel }}
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="运行区间" min-width="170">
          <template #default="{ row }">
            <div class="route-cell">
              <span>{{ row.startStationName }}</span>
              <el-icon><Right /></el-icon>
              <span>{{ row.endStationName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="时刻" min-width="150">
          <template #default="{ row }">
            <div class="time-cell">
              <span class="num">{{ formatTime(row.departTime) }}</span>
              <i></i>
              <span class="num">{{ formatTime(row.arriveTime) }}</span>
              <sup v-if="row.arriveDayOffset === 1">+1天</sup>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="历时" width="96">
          <template #default="{ row }">{{ formatDuration(row.durationMinutes) }}</template>
        </el-table-column>
        <el-table-column label="席别模板" min-width="220">
          <template #default="{ row }">
            <div class="seat-tags">
              <span v-for="seat in row.seats" :key="seat.id" class="seat-tag">
                {{ SEAT_TYPE_MAP[seat.seatType]?.label || seat.seatType }}
                <b class="num">¥{{ Number(seat.price).toFixed(1) }}</b>
                <small>/ {{ seat.defaultStock }}</small>
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="86">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              inline-prompt
              active-text="启用"
              inactive-text="停用"
              @change="(val) => handleStatusChange(row, val)"
            />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <button type="button" class="action-link" @click="openEdit(row)">编辑</button>
              <button type="button" class="action-link action-link--danger" @click="removeTrain(row)">删除</button>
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
    <el-dialog v-model="dialogVisible" :title="dialogMode === 'create' ? '新增列车' : '编辑列车'" width="760px" :close-on-click-modal="false" destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="dialog-form train-form" @submit.prevent="submitForm">
        <div class="dialog-grid dialog-grid--3">
          <el-form-item label="车次" prop="trainNo">
            <el-input v-model="form.trainNo" placeholder="如 G105" maxlength="10" />
          </el-form-item>
          <el-form-item label="列车类型" prop="trainType">
            <el-select v-model="form.trainType" style="width: 100%">
              <el-option v-for="t in TRAIN_TYPES" :key="t.value" :label="`${t.label}（${t.short}）`" :value="t.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="运营状态">
            <el-radio-group v-model="form.status">
              <el-radio-button :value="1">启用</el-radio-button>
              <el-radio-button :value="0">停用</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="始发站" prop="startStationId">
            <el-select v-model="form.startStationId" filterable placeholder="选择始发站" style="width: 100%">
              <el-option v-for="s in stations" :key="s.id" :label="s.status === 0 ? `${s.name}（已停用）` : s.name" :value="s.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="终到站" prop="endStationId">
            <el-select v-model="form.endStationId" filterable placeholder="选择终到站" style="width: 100%">
              <el-option v-for="s in stations" :key="s.id" :label="s.status === 0 ? `${s.name}（已停用）` : s.name" :value="s.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="到达日期">
            <el-radio-group v-model="form.arriveDayOffset">
              <el-radio-button :value="0">当日到达</el-radio-button>
              <el-radio-button :value="1">次日到达</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="始发时刻" prop="departTime">
            <el-time-picker v-model="form.departTime" value-format="HH:mm:ss" format="HH:mm" placeholder="选择时刻" style="width: 100%" />
          </el-form-item>
          <el-form-item label="终到时刻" prop="arriveTime">
            <el-time-picker v-model="form.arriveTime" value-format="HH:mm:ss" format="HH:mm" placeholder="选择时刻" style="width: 100%" />
          </el-form-item>
          <el-form-item label="预计历时">
            <div class="duration-preview" :class="{ 'is-error': durationError }">
              <el-icon><Clock /></el-icon>
              <span>{{ durationPreview }}</span>
            </div>
          </el-form-item>
        </div>

        <div class="seat-editor">
          <div class="seat-editor__head">
            <div>
              <h4>席别模板</h4>
              <p>设置各席别的基准票价与默认库存，创建发车计划时会自动带入。</p>
            </div>
            <el-button size="small" plain type="primary" :disabled="form.seats.length >= SEAT_TYPES.length" @click="addSeat">
              <el-icon style="margin-right: 3px"><Plus /></el-icon>添加席别
            </el-button>
          </div>
          <div class="seat-editor__labels">
            <span>席别</span>
            <span>基准票价（元）</span>
            <span>默认库存（张）</span>
            <span></span>
          </div>
          <div v-for="(seat, index) in form.seats" :key="seat.key" class="seat-editor__row">
            <el-select v-model="seat.seatType" placeholder="选择席别">
              <el-option
                v-for="s in SEAT_TYPES"
                :key="s.value"
                :label="s.label"
                :value="s.value"
                :disabled="isSeatTypeUsed(s.value, index)"
              />
            </el-select>
            <el-input-number v-model="seat.price" :min="0.01" :max="99999" :precision="2" :step="10" :controls="false" placeholder="票价" />
            <el-input-number v-model="seat.defaultStock" :min="0" :max="10000" :step="10" :precision="0" :controls="false" placeholder="库存" />
            <button type="button" class="seat-remove" :disabled="form.seats.length <= 1" title="移除席别" @click="removeSeat(index)">
              <el-icon><Delete /></el-icon>
            </button>
          </div>
        </div>

        <div class="dialog-tip">
          <el-icon><InfoFilled /></el-icon>
          <span>修改列车模板仅影响之后新建的发车计划，已生成的发车计划与订单保留创建时的车次、时刻、票价和库存快照。</span>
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
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Clock, Delete, InfoFilled, Plus, Right, Search } from '@element-plus/icons-vue'
import { adminApi } from '@/api'
import { SEAT_TYPES, SEAT_TYPE_MAP, TRAIN_TYPES } from '@/constants'
import { formatDuration, formatTime, todayStr } from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const stations = ref([])
const query = reactive({ keyword: '', trainType: '', status: '', page: 1, size: 10 })

const dialogVisible = ref(false)
const dialogMode = ref('create')
const saving = ref(false)
const formRef = ref()
let seatSeed = 0

function newSeat(seatType = '', price = 100, defaultStock = 100) {
  seatSeed += 1
  return { key: `seat-${seatSeed}`, seatType, price, defaultStock }
}

const form = reactive({
  id: null,
  trainNo: '',
  trainType: 'HIGH_SPEED',
  startStationId: null,
  endStationId: null,
  departTime: '08:00:00',
  arriveTime: '12:00:00',
  arriveDayOffset: 0,
  status: 1,
  seats: []
})

const rules = {
  trainNo: [
    { required: true, message: '请输入车次', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9]{1,10}$/, message: '车次须为 1-10 位字母或数字', trigger: 'blur' }
  ],
  trainType: [{ required: true, message: '请选择列车类型', trigger: 'change' }],
  startStationId: [{ required: true, message: '请选择始发站', trigger: 'change' }],
  endStationId: [{ required: true, message: '请选择终到站', trigger: 'change' }],
  departTime: [{ required: true, message: '请选择始发时刻', trigger: 'change' }],
  arriveTime: [{ required: true, message: '请选择终到时刻', trigger: 'change' }]
}

const durationMinutes = computed(() => {
  if (!form.departTime || !form.arriveTime) return null
  const [dh, dm] = String(form.departTime).split(':').map(Number)
  const [ah, am] = String(form.arriveTime).split(':').map(Number)
  return ah * 60 + am + Number(form.arriveDayOffset || 0) * 1440 - (dh * 60 + dm)
})

const durationError = computed(() => durationMinutes.value !== null && durationMinutes.value <= 0)

const durationPreview = computed(() => {
  if (durationMinutes.value === null) return '请选择时刻'
  if (durationMinutes.value <= 0) return '到达时间必须晚于出发时间'
  return formatDuration(durationMinutes.value)
})

function isSeatTypeUsed(value, currentIndex) {
  return form.seats.some((seat, index) => index !== currentIndex && seat.seatType === value)
}

async function loadStations() {
  try {
    const data = await adminApi.stations({ page: 1, size: 100 })
    stations.value = data.records || []
  } catch {
    stations.value = []
  }
}

async function loadTrains() {
  loading.value = true
  try {
    const data = await adminApi.trains({
      keyword: query.keyword.trim() || undefined,
      trainType: query.trainType || undefined,
      status: query.status === '' ? undefined : query.status,
      page: query.page,
      size: query.size
    })
    list.value = data.records || []
    total.value = data.total || 0
    if (query.page > 1 && list.value.length === 0 && total.value > 0) {
      query.page = Math.max(1, Math.ceil(total.value / query.size))
      await loadTrains()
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
  loadTrains()
}

function resetQuery() {
  query.keyword = ''
  query.trainType = ''
  query.status = ''
  query.page = 1
  loadTrains()
}

function handlePageChange(page) {
  query.page = page
  loadTrains()
}

function handleSizeChange(size) {
  query.size = size
  query.page = 1
  loadTrains()
}

function nextUnusedSeatType() {
  return SEAT_TYPES.find((item) => !form.seats.some((seat) => seat.seatType === item.value))?.value || ''
}

function addSeat() {
  if (form.seats.length >= SEAT_TYPES.length) return
  form.seats.push(newSeat(nextUnusedSeatType(), 100, 100))
}

function removeSeat(index) {
  if (form.seats.length <= 1) return
  form.seats.splice(index, 1)
}

function openCreate() {
  dialogMode.value = 'create'
  Object.assign(form, {
    id: null,
    trainNo: '',
    trainType: 'HIGH_SPEED',
    startStationId: null,
    endStationId: null,
    departTime: '08:00:00',
    arriveTime: '12:00:00',
    arriveDayOffset: 0,
    status: 1,
    seats: [newSeat('BUSINESS_CLASS', 219.5, 12), newSeat('FIRST_CLASS', 117.5, 32), newSeat('SECOND_CLASS', 73, 260)]
  })
  if (!stations.value.length) loadStations()
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

function openEdit(row) {
  dialogMode.value = 'edit'
  Object.assign(form, {
    id: row.id,
    trainNo: row.trainNo,
    trainType: row.trainType,
    startStationId: row.startStationId,
    endStationId: row.endStationId,
    departTime: row.departTime,
    arriveTime: row.arriveTime,
    arriveDayOffset: row.arriveDayOffset,
    status: row.status,
    seats: (row.seats || []).map((seat) => newSeat(seat.seatType, Number(seat.price), seat.defaultStock))
  })
  if (!stations.value.length) loadStations()
  dialogVisible.value = true
  nextTick(() => formRef.value?.clearValidate())
}

function validateSeats() {
  if (!form.seats.length) return '至少配置一个席别'
  const used = new Set()
  for (const seat of form.seats) {
    if (!seat.seatType) return '请为每个席别选择具体类型'
    if (used.has(seat.seatType)) return `席别不能重复：${SEAT_TYPE_MAP[seat.seatType]?.label || seat.seatType}`
    used.add(seat.seatType)
    if (seat.price == null || Number(seat.price) <= 0) return '席别票价必须大于 0'
    if (seat.defaultStock == null || Number(seat.defaultStock) < 0) return '默认库存不能小于 0'
  }
  return ''
}

async function submitForm() {
  if (saving.value) return
  try {
    await formRef.value.validate()
  } catch {
    return
  }
  if (form.startStationId === form.endStationId) {
    ElMessage.warning('始发站与终到站不能相同')
    return
  }
  if (durationError.value) {
    ElMessage.warning('到达时间必须晚于出发时间，跨日车次请将到达日期设为“次日到达”')
    return
  }
  const seatError = validateSeats()
  if (seatError) {
    ElMessage.warning(seatError)
    return
  }
  saving.value = true
  try {
    const payload = {
      trainNo: form.trainNo.trim().toUpperCase(),
      trainType: form.trainType,
      startStationId: form.startStationId,
      endStationId: form.endStationId,
      departTime: form.departTime,
      arriveTime: form.arriveTime,
      arriveDayOffset: form.arriveDayOffset,
      status: form.status,
      seats: form.seats.map((seat) => ({
        seatType: seat.seatType,
        price: Number(seat.price),
        defaultStock: Number(seat.defaultStock)
      }))
    }
    if (dialogMode.value === 'create') {
      await adminApi.createTrain(payload)
      ElMessage.success('列车创建成功')
    } else {
      await adminApi.updateTrain(form.id, payload)
      ElMessage.success('列车信息已更新')
    }
    dialogVisible.value = false
    await loadTrains()
  } catch {
    // 拦截器已提示
  } finally {
    saving.value = false
  }
}

async function handleStatusChange(row, value) {
  try {
    await adminApi.updateTrainStatus(row.id, value)
    ElMessage.success(value === 1 ? `已启用车次 ${row.trainNo}` : `已停用车次 ${row.trainNo}`)
  } catch {
    row.status = value === 1 ? 0 : 1
  }
}

async function removeTrain(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除车次“${row.trainNo}”吗？若该列车已生成发车计划，系统将拒绝删除，可改为停用。`,
      '删除列车',
      { confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await adminApi.deleteTrain(row.id)
    ElMessage.success('列车已删除')
    await loadTrains()
  } catch {
    // 拦截器已提示
  }
}

onMounted(() => {
  loadStations()
  loadTrains()
})
</script>

<style scoped>
.train-no-cell {
  display: flex;
  align-items: center;
  gap: 7px;
}

.train-no-cell strong {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-900);
}

.route-cell {
  display: flex;
  align-items: center;
  gap: 5px;
  font-weight: 600;
  color: var(--ink-800);
}

.route-cell .el-icon {
  color: var(--ink-400);
  font-size: 12px;
}

.time-cell {
  display: flex;
  align-items: center;
  gap: 5px;
  font-weight: 600;
  color: var(--ink-800);
}

.time-cell i {
  width: 12px;
  height: 1px;
  background: var(--line-strong);
}

.time-cell sup {
  font-size: 10px;
  font-weight: 600;
  color: var(--primary);
}

.seat-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}

.seat-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 7px;
  border-radius: 6px;
  background: #f3f6fb;
  color: var(--ink-600);
  font-size: 11.5px;
  white-space: nowrap;
}

.seat-tag b {
  color: var(--ink-800);
  font-weight: 600;
}

.seat-tag small {
  color: var(--ink-400);
}

.dialog-grid--3 {
  grid-template-columns: repeat(3, 1fr);
  gap: 0 16px;
}

.duration-preview {
  display: flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 11px;
  border-radius: 9px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-size: 12.5px;
  font-weight: 600;
  white-space: nowrap;
}

.duration-preview.is-error {
  background: var(--danger-soft);
  color: var(--danger);
}

.seat-editor {
  padding: 14px 16px 12px;
  margin-bottom: 16px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: #fbfcfe;
}

.seat-editor__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.seat-editor__head h4 {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink-800);
}

.seat-editor__head p {
  margin-top: 2px;
  font-size: 11.5px;
  color: var(--ink-500);
}

.seat-editor__labels,
.seat-editor__row {
  display: grid;
  grid-template-columns: 1.2fr 1fr 1fr 34px;
  gap: 10px;
  align-items: center;
}

.seat-editor__labels {
  margin-bottom: 6px;
  padding: 0 2px;
  font-size: 11.5px;
  font-weight: 600;
  color: var(--ink-500);
}

.seat-editor__row + .seat-editor__row {
  margin-top: 8px;
}

.seat-editor__row :deep(.el-input-number) {
  width: 100%;
}

.seat-editor__row :deep(.el-input-number .el-input__wrapper) {
  padding-left: 12px;
  padding-right: 12px;
  background: #fff;
}

.seat-remove {
  display: grid;
  place-items: center;
  width: 32px;
  height: 32px;
  border: 1px solid var(--line);
  border-radius: 9px;
  background: #fff;
  color: var(--ink-500);
  cursor: pointer;
  transition: all 0.16s ease;
}

.seat-remove:hover:not(:disabled) {
  border-color: #f2b7bd;
  background: var(--danger-soft);
  color: var(--danger);
}

.seat-remove:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

@media (max-width: 640px) {
  .dialog-grid--3 {
    grid-template-columns: 1fr;
  }

  .seat-editor__labels {
    display: none;
  }

  .seat-editor__row {
    grid-template-columns: 1fr 1fr;
    padding-bottom: 10px;
    border-bottom: 1px dashed var(--line);
  }

  .seat-editor__row:last-child {
    border-bottom: none;
    padding-bottom: 0;
  }

  .seat-remove {
    grid-column: 2;
    justify-self: end;
  }
}
</style>
