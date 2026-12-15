<template>
  <div class="admin-page">
    <div class="admin-page__head">
      <div>
        <h1>发车计划</h1>
        <p>按日期管理列车开行计划，复制列车席别模板生成库存，并支持票价、定员调整与停售/停运控制。</p>
      </div>
      <el-button type="primary" @click="openCreate">
        <el-icon style="margin-right: 5px"><Plus /></el-icon>新建计划
      </el-button>
    </div>

    <div class="filter-card">
      <div class="filter-item">
        <label>关键词</label>
        <el-input v-model="query.trainNo" placeholder="车次 / 始发站 / 终到站" clearable :prefix-icon="Search" @keyup.enter="search" />
      </div>
      <div class="filter-item">
        <label>发车日期</label>
        <el-date-picker v-model="query.date" type="date" placeholder="选择日期" value-format="YYYY-MM-DD" :clearable="true" />
      </div>
      <div class="filter-item">
        <label>状态</label>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option label="售票中" value="OPEN" />
          <el-option label="停售" value="SUSPENDED" />
          <el-option label="停运" value="CANCELLED" />
        </el-select>
      </div>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无发车计划数据">
        <el-table-column label="车次 / 类型" min-width="116">
          <template #default="{ row }">
            <div class="schedule-train">
              <strong class="num">{{ row.trainNo }}</strong>
              <span class="type-badge" :class="{ 'type-badge--warm': ['DIRECT', 'EXPRESS', 'FAST'].includes(row.trainType) }">{{ row.trainTypeLabel }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="运行区间" min-width="150">
          <template #default="{ row }">
            <div class="cell-stack">
              <span class="cell-title">{{ row.startStationName }} → {{ row.endStationName }}</span>
              <span class="cell-sub">{{ row.startStationCity }} 至 {{ row.endStationCity }} · {{ formatDuration(row.durationMinutes) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="发车时间" width="126">
          <template #default="{ row }">
            <div class="cell-stack">
              <span class="schedule-time num">{{ formatTime(row.departDatetime) }}</span>
              <span class="cell-sub">{{ formatDate(row.departDatetime) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="到达时间" width="104">
          <template #default="{ row }">
            <div class="cell-stack">
              <span class="schedule-time num">
                {{ formatTime(row.arriveDatetime) }}
                <sup v-if="arrivalOffset(row.departDatetime, row.arriveDatetime) > 0">+{{ arrivalOffset(row.departDatetime, row.arriveDatetime) }}天</sup>
              </span>
              <span class="cell-sub">{{ formatDate(row.arriveDatetime) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="88">
          <template #default="{ row }">
            <StatusBadge :status="row.status" kind="schedule" />
          </template>
        </el-table-column>
        <el-table-column label="余票 / 定员" min-width="210">
          <template #default="{ row }">
            <div class="stock-tags">
              <span v-for="inv in row.inventories" :key="inv.id" class="stock-tag" :class="{ 'is-empty': inv.availableStock === 0 }">
                {{ inv.seatTypeLabel || SEAT_TYPE_MAP[inv.seatType]?.label }}
                <b class="num">{{ inv.availableStock }}/{{ inv.totalStock }}</b>
              </span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="222" fixed="right">
          <template #default="{ row }">
            <div class="schedule-actions">
              <button type="button" class="action-link" @click="openInventory(row)">票价库存</button>
              <button v-if="row.status !== 'OPEN'" type="button" class="action-link" @click="changeStatus(row, 'OPEN')">恢复售票</button>
              <button v-else type="button" class="action-link" @click="changeStatus(row, 'SUSPENDED')">停售</button>
              <button v-if="row.status !== 'CANCELLED'" type="button" class="action-link action-link--danger" @click="changeStatus(row, 'CANCELLED')">停运</button>
              <button type="button" class="action-link action-link--muted" @click="removeSchedule(row)">删除</button>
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

    <!-- 新建发车计划 -->
    <el-dialog v-model="createVisible" title="新建发车计划" width="580px" :close-on-click-modal="false" destroy-on-close>
      <el-form ref="createFormRef" :model="createForm" :rules="createRules" label-position="top" class="dialog-form" @submit.prevent="submitCreate">
        <el-form-item label="选择列车" prop="trainId">
          <el-select v-model="createForm.trainId" filterable placeholder="请选择启用的列车模板" style="width: 100%" :loading="trainOptionsLoading">
            <el-option
              v-for="t in trainOptions"
              :key="t.id"
              :label="`${t.trainNo} · ${t.startStationName} → ${t.endStationName} · ${formatTime(t.departTime)}-${formatTime(t.arriveTime)}${t.arriveDayOffset ? ' +1天' : ''}`"
              :value="t.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="开行日期" prop="scheduleDate">
          <el-date-picker
            v-model="createForm.scheduleDate"
            type="date"
            placeholder="选择开行日期"
            value-format="YYYY-MM-DD"
            :clearable="false"
            :disabled-date="disabledDate"
            style="width: 100%"
          />
        </el-form-item>

        <div v-if="selectedTrain" class="train-preview">
          <div class="train-preview__head">
            <div>
              <strong class="num">{{ selectedTrain.trainNo }}</strong>
              <span class="type-badge">{{ selectedTrain.trainTypeLabel }}</span>
            </div>
            <span>{{ selectedTrain.startStationName }} → {{ selectedTrain.endStationName }} · {{ formatDuration(selectedTrain.durationMinutes) }}</span>
          </div>
          <div class="train-preview__seats">
            <div v-for="seat in selectedTrain.seats" :key="seat.id" class="train-preview__seat">
              <span>{{ SEAT_TYPE_MAP[seat.seatType]?.label || seat.seatType }}</span>
              <b class="num">{{ formatMoney(seat.price) }}</b>
              <small>默认库存 {{ seat.defaultStock }} 张</small>
            </div>
          </div>
        </div>

        <div class="dialog-tip">
          <el-icon><InfoFilled /></el-icon>
          <span>创建后将自动复制该列车的车次、时刻、席别票价与默认库存；若当日已存在同一列车的计划，系统会拒绝重复创建。</span>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitCreate">创建计划</el-button>
      </template>
    </el-dialog>

    <!-- 票价与库存抽屉 -->
    <el-drawer v-model="inventoryDrawer" :title="drawerTitle" size="700px">
      <div v-loading="drawerLoading" class="inv-drawer">
        <template v-if="activeSchedule">
          <div class="inv-trip">
            <div class="inv-trip__left">
              <strong class="num">{{ activeSchedule.trainNo }}</strong>
              <span class="type-badge">{{ activeSchedule.trainTypeLabel }}</span>
              <StatusBadge :status="activeSchedule.status" kind="schedule" />
            </div>
            <div class="inv-trip__route">
              {{ activeSchedule.startStationName }} → {{ activeSchedule.endStationName }}
            </div>
            <div class="inv-trip__time">
              {{ formatDateCn(activeSchedule.departDatetime) }} {{ formatTime(activeSchedule.departDatetime) }} 发车 ·
              {{ formatTime(activeSchedule.arriveDatetime) }} 到达 · 历时 {{ formatDuration(activeSchedule.durationMinutes) }}
            </div>
          </div>

          <div class="inv-note">
            <el-icon><InfoFilled /></el-icon>
            <span>库存以“定员”为基准管理：可用库存 = 定员 − 有效订单占用（待支付与已支付订单）。为保证不超售，定员不能小于当前占用数量。</span>
          </div>

          <div class="inv-list">
            <div v-for="inv in activeSchedule.inventories" :key="inv.id" class="inv-card">
              <div class="inv-card__head">
                <div>
                  <strong>{{ inv.seatTypeLabel || SEAT_TYPE_MAP[inv.seatType]?.label }}</strong>
                  <span class="inv-card__price num">{{ formatMoney(inv.price) }}</span>
                </div>
                <el-button type="primary" plain size="small" @click="openInventoryEdit(inv)">调整票价与定员</el-button>
              </div>
              <div class="inv-stats">
                <div><small>定员（总库存）</small><b class="num">{{ inv.totalStock }}</b></div>
                <div><small>有效订单占用</small><b class="num">{{ inv.occupiedStock }}</b></div>
                <div><small>可售余票</small><b class="num is-primary">{{ inv.availableStock }}</b></div>
              </div>
            </div>
          </div>
        </template>
      </div>
    </el-drawer>

    <!-- 调整票价与定员 -->
    <el-dialog v-model="editInventoryVisible" title="调整票价与定员" width="460px" :close-on-click-modal="false" append-to-body>
      <el-form label-position="top" class="dialog-form" @submit.prevent="saveInventory">
        <div class="edit-seat-head">
          <span class="badge badge--info">{{ SEAT_TYPE_MAP[editForm.seatType]?.label || editForm.seatType }}</span>
          <span>当前有效订单占用 <b class="num">{{ editForm.occupied }}</b> 张</span>
        </div>
        <el-form-item label="票价（元）">
          <el-input-number v-model="editForm.price" :min="0.01" :max="99999" :precision="2" :step="5" :controls="false" style="width: 100%" />
        </el-form-item>
        <el-form-item label="定员 / 总库存（张）">
          <el-input-number v-model="editForm.totalStock" :min="0" :max="10000" :step="10" :precision="0" :controls="false" style="width: 100%" />
        </el-form-item>
        <div class="edit-preview" :class="{ 'is-error': Number(editForm.totalStock) < editForm.occupied }">
          <span>调整后可用库存</span>
          <strong class="num">{{ previewAvailable }} 张</strong>
          <small v-if="Number(editForm.totalStock) < editForm.occupied">定员不能小于当前有效订单占用量 {{ editForm.occupied }} 张</small>
          <small v-else>可用库存 = 定员 {{ Number(editForm.totalStock) || 0 }} − 占用 {{ editForm.occupied }}</small>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="editInventoryVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingInventory" :disabled="Number(editForm.totalStock) < editForm.occupied" @click="saveInventory">保存调整</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { InfoFilled, Plus, Search } from '@element-plus/icons-vue'
import { adminApi } from '@/api'
import StatusBadge from '@/components/StatusBadge.vue'
import { SEAT_TYPE_MAP } from '@/constants'
import {
  addDays,
  arrivalOffset,
  formatDate,
  formatDateCn,
  formatDuration,
  formatMoney,
  formatTime,
  todayStr
} from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ trainNo: '', date: '', status: '', page: 1, size: 10 })

// 新建
const createVisible = ref(false)
const creating = ref(false)
const createFormRef = ref()
const trainOptions = ref([])
const trainOptionsLoading = ref(false)
const createForm = reactive({ trainId: null, scheduleDate: addDays(todayStr(), 1) })

const createRules = {
  trainId: [{ required: true, message: '请选择列车', trigger: 'change' }],
  scheduleDate: [{ required: true, message: '请选择开行日期', trigger: 'change' }]
}

const selectedTrain = computed(() => trainOptions.value.find((t) => t.id === createForm.trainId) || null)

// 库存抽屉
const inventoryDrawer = ref(false)
const drawerLoading = ref(false)
const activeSchedule = ref(null)
const drawerTitle = computed(() =>
  activeSchedule.value ? `${activeSchedule.value.trainNo} · 票价与库存` : '票价与库存'
)

// 库存编辑
const editInventoryVisible = ref(false)
const savingInventory = ref(false)
const editForm = reactive({ inventoryId: null, seatType: '', price: 0, totalStock: 0, occupied: 0 })

const previewAvailable = computed(() => Math.max(0, Number(editForm.totalStock || 0) - Number(editForm.occupied || 0)))

function disabledDate(date) {
  const d = new Date(date)
  d.setHours(0, 0, 0, 0)
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return d < today
}

async function loadSchedules() {
  loading.value = true
  try {
    const data = await adminApi.schedules({
      trainNo: query.trainNo.trim() || undefined,
      date: query.date || undefined,
      status: query.status || undefined,
      page: query.page,
      size: query.size
    })
    list.value = data.records || []
    total.value = data.total || 0
    if (query.page > 1 && list.value.length === 0 && total.value > 0) {
      query.page = Math.max(1, Math.ceil(total.value / query.size))
      await loadSchedules()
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
  loadSchedules()
}

function resetQuery() {
  query.trainNo = ''
  query.date = ''
  query.status = ''
  query.page = 1
  loadSchedules()
}

function handlePageChange(page) {
  query.page = page
  loadSchedules()
}

function handleSizeChange(size) {
  query.size = size
  query.page = 1
  loadSchedules()
}

async function openCreate() {
  trainOptions.value = []
  createForm.trainId = null
  createForm.scheduleDate = addDays(todayStr(), 1)
  createVisible.value = true
  nextTick(() => createFormRef.value?.clearValidate())
  trainOptionsLoading.value = true
  try {
    trainOptions.value = await adminApi.trainOptions()
  } catch {
    trainOptions.value = []
  } finally {
    trainOptionsLoading.value = false
  }
}

async function submitCreate() {
  if (creating.value) return
  try {
    await createFormRef.value.validate()
  } catch {
    return
  }
  creating.value = true
  try {
    const created = await adminApi.createSchedule({
      trainId: createForm.trainId,
      scheduleDate: createForm.scheduleDate
    })
    ElMessage.success(`发车计划创建成功：${created.trainNo} · ${formatDate(created.departDatetime)}`)
    createVisible.value = false
    // 自动定位到新计划所在日期
    query.trainNo = ''
    query.status = ''
    query.date = createForm.scheduleDate
    query.page = 1
    await loadSchedules()
  } catch {
    // 拦截器已提示
  } finally {
    creating.value = false
  }
}

async function openInventory(row) {
  inventoryDrawer.value = true
  activeSchedule.value = row
  drawerLoading.value = true
  try {
    activeSchedule.value = await adminApi.scheduleDetail(row.id)
  } catch {
    // 使用列表中的快照数据
  } finally {
    drawerLoading.value = false
  }
}

function openInventoryEdit(inv) {
  editForm.inventoryId = inv.id
  editForm.seatType = inv.seatType
  editForm.price = Number(inv.price)
  editForm.totalStock = inv.totalStock
  editForm.occupied = inv.occupiedStock ?? inv.totalStock - inv.availableStock
  editInventoryVisible.value = true
}

async function saveInventory() {
  if (savingInventory.value || !activeSchedule.value) return
  if (Number(editForm.totalStock) < Number(editForm.occupied)) {
    ElMessage.warning(`定员不能小于当前有效订单占用量 ${editForm.occupied} 张`)
    return
  }
  if (editForm.price == null || Number(editForm.price) <= 0) {
    ElMessage.warning('票价必须大于 0')
    return
  }
  savingInventory.value = true
  try {
    await adminApi.updateInventory(activeSchedule.value.id, editForm.inventoryId, {
      price: Number(editForm.price),
      totalStock: Number(editForm.totalStock)
    })
    ElMessage.success('票价与定员已更新，可用库存已按有效订单重新计算')
    editInventoryVisible.value = false
    const scheduleId = activeSchedule.value.id
    activeSchedule.value = await adminApi.scheduleDetail(scheduleId)
    await loadSchedules()
  } catch {
    // 拦截器已提示
  } finally {
    savingInventory.value = false
  }
}

async function changeStatus(row, target) {
  const textMap = {
    OPEN: '恢复售票后，用户可重新查询并预订该车次，确认恢复吗？',
    SUSPENDED: '停售后用户将无法查询和预订该计划，已有订单不受影响。确认停售吗？',
    CANCELLED: '停运后该计划不可再预订。仅当不存在待支付/已支付订单时才允许停运，确认继续吗？'
  }
  const titleMap = { OPEN: '恢复售票', SUSPENDED: '停售计划', CANCELLED: '停运计划' }
  try {
    await ElMessageBox.confirm(`${row.trainNo} · ${formatDate(row.departDatetime)}：${textMap[target]}`, titleMap[target], {
      confirmButtonText: '确认',
      cancelButtonText: '取消',
      type: target === 'CANCELLED' ? 'warning' : 'info'
    })
  } catch {
    return
  }
  try {
    await adminApi.updateScheduleStatus(row.id, target)
    ElMessage.success('发车计划状态已更新')
    await loadSchedules()
    if (inventoryDrawer.value && activeSchedule.value?.id === row.id) {
      activeSchedule.value = await adminApi.scheduleDetail(row.id)
    }
  } catch {
    // 拦截器已提示
  }
}

async function removeSchedule(row) {
  try {
    await ElMessageBox.confirm(
      `确定删除 ${row.trainNo} · ${formatDate(row.departDatetime)} 的发车计划吗？已存在关联订单的计划无法删除。`,
      '删除发车计划',
      { confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await adminApi.deleteSchedule(row.id)
    ElMessage.success('发车计划已删除')
    await loadSchedules()
  } catch {
    // 拦截器已提示
  }
}

onMounted(loadSchedules)
</script>

<style scoped>
.schedule-train {
  display: flex;
  align-items: center;
  gap: 6px;
}

.schedule-train strong {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-900);
}

.schedule-time {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-900);
}

.schedule-time sup {
  font-family: var(--font-sans);
  font-size: 9.5px;
  font-weight: 600;
  color: var(--primary);
}

.stock-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}

.stock-tag {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 7px;
  border-radius: 6px;
  background: #f2f7ff;
  color: var(--ink-600);
  font-size: 11.5px;
  white-space: nowrap;
}

.stock-tag b {
  color: var(--primary-dark);
  font-weight: 600;
}

.stock-tag.is-empty {
  background: #f5f7fa;
  color: var(--ink-400);
}

.stock-tag.is-empty b {
  color: var(--ink-500);
}

.schedule-actions {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px 10px;
}

/* 新建计划预览 */
.train-preview {
  padding: 14px 15px;
  margin-bottom: 16px;
  border: 1px solid #d9e7fb;
  border-radius: 13px;
  background: #f7faff;
}

.train-preview__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 11px;
}

.train-preview__head > div {
  display: flex;
  align-items: center;
  gap: 6px;
}

.train-preview__head strong {
  font-size: 17px;
  color: var(--ink-900);
}

.train-preview__head > span {
  font-size: 12px;
  font-weight: 500;
  color: var(--ink-500);
}

.train-preview__seats {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}

.train-preview__seat {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 5px 9px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid var(--line);
  font-size: 11.5px;
  color: var(--ink-600);
}

.train-preview__seat b {
  color: var(--primary-dark);
  font-weight: 600;
}

.train-preview__seat small {
  color: var(--ink-400);
}

/* 抽屉 */
.inv-drawer {
  min-height: 200px;
}

.inv-trip {
  padding: 16px 18px;
  border-radius: 15px;
  background: linear-gradient(145deg, #f3f8ff 0%, #fbfdff 100%);
  border: 1px solid #dce9fb;
}

.inv-trip__left {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 9px;
}

.inv-trip__left strong {
  font-size: 22px;
  font-weight: 700;
  color: var(--ink-900);
}

.inv-trip__route {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-800);
}

.inv-trip__time {
  margin-top: 4px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.inv-note {
  display: flex;
  gap: 8px;
  margin: 14px 0 16px;
  padding: 11px 13px;
  border-radius: 11px;
  background: #fffaf0;
  color: #8a5a12;
  font-size: 12.5px;
  line-height: 1.7;
}

.inv-note .el-icon {
  flex-shrink: 0;
  margin-top: 3px;
}

.inv-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.inv-card {
  padding: 15px 16px 14px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: #fff;
}

.inv-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 13px;
}

.inv-card__head > div {
  display: flex;
  align-items: baseline;
  gap: 10px;
}

.inv-card__head strong {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-900);
}

.inv-card__price {
  font-size: 17px;
  font-weight: 700;
  color: var(--primary-dark);
}

.inv-stats {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.inv-stats > div {
  padding: 9px 11px;
  border-radius: 10px;
  background: var(--surface-soft);
}

.inv-stats small {
  display: block;
  margin-bottom: 2px;
  font-size: 11px;
  color: var(--ink-400);
}

.inv-stats b {
  font-size: 17px;
  font-weight: 700;
  color: var(--ink-800);
}

.inv-stats b.is-primary {
  color: var(--primary-dark);
}

/* 库存编辑 */
.edit-seat-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 16px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.edit-seat-head b {
  color: var(--ink-800);
  font-weight: 700;
}

.edit-preview {
  padding: 12px 14px;
  border-radius: 12px;
  background: var(--primary-soft);
  color: var(--ink-700);
}

.edit-preview > span {
  font-size: 12px;
  color: var(--ink-500);
}

.edit-preview > strong {
  display: block;
  margin: 2px 0;
  font-size: 21px;
  color: var(--primary-dark);
}

.edit-preview > small {
  display: block;
  font-size: 11.5px;
  color: var(--ink-500);
}

.edit-preview.is-error {
  background: var(--danger-soft);
}

.edit-preview.is-error > strong,
.edit-preview.is-error > small {
  color: var(--danger);
}
</style>
