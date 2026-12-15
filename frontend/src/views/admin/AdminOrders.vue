<template>
  <div class="admin-page">
    <div class="admin-page__head">
      <div>
        <h1>订单管理</h1>
        <p>查询全部用户订单、查看行程与乘车人详情，并可取消尚未支付的待支付订单以释放库存。</p>
      </div>
    </div>

    <div class="filter-card">
      <div class="filter-item">
        <label>关键词</label>
        <el-input v-model="query.keyword" placeholder="订单号 / 用户名 / 姓名 / 车次" clearable :prefix-icon="Search" @keyup.enter="search" style="width: 230px" />
      </div>
      <div class="filter-item">
        <label>订单状态</label>
        <el-select v-model="query.status" placeholder="全部状态" clearable>
          <el-option v-for="(item, key) in ORDER_STATUS" :key="key" :label="item.label" :value="key" />
        </el-select>
      </div>
      <div class="filter-item">
        <label>下单日期</label>
        <el-date-picker
          v-model="query.dateRange"
          type="daterange"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          value-format="YYYY-MM-DD"
          style="width: 260px"
        />
      </div>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button @click="resetQuery">重置</el-button>
    </div>

    <div class="table-card">
      <el-table v-loading="loading" :data="list" row-key="id" empty-text="暂无订单数据">
        <el-table-column label="订单号 / 下单时间" min-width="196">
          <template #default="{ row }">
            <div class="cell-stack">
              <span class="cell-title mono">{{ row.orderNo }}</span>
              <span class="cell-sub">{{ formatDateTime(row.createdAt) }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="下单用户" min-width="112">
          <template #default="{ row }">
            <div class="cell-stack">
              <span class="cell-title">{{ row.userRealName }}</span>
              <span class="cell-sub">@{{ row.username }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="车次 / 区间" min-width="196">
          <template #default="{ row }">
            <div class="order-train-cell">
              <span class="type-badge" :class="{ 'type-badge--warm': ['DIRECT', 'EXPRESS', 'FAST'].includes(row.trainType) }">{{ row.trainNo }}</span>
              <span class="cell-title">{{ row.startStationName }} → {{ row.endStationName }}</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="乘车时间" width="140">
          <template #default="{ row }">
            <div class="cell-stack">
              <span>{{ formatDate(row.departDatetime) }}</span>
              <span class="cell-sub">{{ formatTime(row.departDatetime) }} 发车</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="席别 / 票数" width="118">
          <template #default="{ row }">
            <div class="cell-stack">
              <span>{{ row.seatTypeLabel }}</span>
              <span class="cell-sub">× {{ row.quantity }} 张</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="订单金额" width="110" align="right">
          <template #default="{ row }">
            <strong class="num order-amount-cell">{{ formatMoney(row.totalAmount) }}</strong>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="92">
          <template #default="{ row }">
            <StatusBadge :status="row.status" />
          </template>
        </el-table-column>
        <el-table-column label="操作" width="124" fixed="right">
          <template #default="{ row }">
            <div class="table-actions">
              <button type="button" class="action-link" @click="openDetail(row.id)">查看详情</button>
              <button
                v-if="row.status === 'PENDING_PAYMENT'"
                type="button"
                class="action-link action-link--danger"
                @click="cancelOrder(row)"
              >
                取消订单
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

    <!-- 订单详情 -->
    <el-drawer v-model="drawerVisible" title="订单详情" size="680px">
      <div v-loading="drawerLoading" class="order-drawer">
        <template v-if="activeOrder">
          <div class="drawer-head">
            <div>
              <span class="drawer-head__no mono">{{ activeOrder.orderNo }}</span>
              <div class="drawer-head__user">
                <span class="drawer-head__avatar">{{ (activeOrder.userRealName || activeOrder.username || 'U').slice(0, 1) }}</span>
                <div>
                  <strong>{{ activeOrder.userRealName }}</strong>
                  <small>@{{ activeOrder.username }} · 联系电话 {{ activeOrder.contactPhone }}</small>
                </div>
              </div>
            </div>
            <StatusBadge :status="activeOrder.status" />
          </div>

          <section class="drawer-section drawer-trip">
            <div class="drawer-trip__head">
              <div class="drawer-trip__train">
                <strong class="num">{{ activeOrder.trainNo }}</strong>
                <span class="type-badge">{{ activeOrder.trainTypeLabel }}</span>
                <span class="drawer-trip__seat">{{ activeOrder.seatTypeLabel }} × {{ activeOrder.quantity }}</span>
              </div>
              <span class="drawer-trip__price num">{{ formatMoney(activeOrder.unitPrice) }} <small>/ 张</small></span>
            </div>
            <div class="drawer-trip__route">
              <div>
                <strong class="num">{{ formatTime(activeOrder.departDatetime) }}</strong>
                <span>{{ activeOrder.startStationName }}</span>
              </div>
              <div class="drawer-trip__line"><i></i><span>{{ formatDuration(activeOrder.durationMinutes) }}</span><i></i></div>
              <div class="drawer-trip__right">
                <strong class="num">
                  {{ formatTime(activeOrder.arriveDatetime) }}
                  <sup v-if="arrivalOffset(activeOrder.departDatetime, activeOrder.arriveDatetime) > 0">+{{ arrivalOffset(activeOrder.departDatetime, activeOrder.arriveDatetime) }}天</sup>
                </strong>
                <span>{{ activeOrder.endStationName }}</span>
              </div>
            </div>
            <div class="drawer-trip__date">
              <el-icon><Calendar /></el-icon>{{ formatDateCn(activeOrder.departDatetime) }} 发车
            </div>
          </section>

          <section class="drawer-section">
            <h4>乘车人（{{ activeOrder.passengers.length }}）</h4>
            <div class="drawer-passenger" v-for="(p, index) in activeOrder.passengers" :key="p.id">
              <span class="drawer-passenger__index num">{{ index + 1 }}</span>
              <strong>{{ p.passengerName }}</strong>
              <span class="mono">{{ p.idCard }}</span>
            </div>
          </section>

          <section class="drawer-section">
            <h4>订单与支付信息</h4>
            <div class="drawer-info-grid">
              <div><span>下单时间</span><strong>{{ formatFullDateTime(activeOrder.createdAt) }}</strong></div>
              <div><span>支付截止时间</span><strong>{{ formatFullDateTime(activeOrder.payDeadline) }}</strong></div>
              <div><span>支付方式</span><strong>{{ activeOrder.paymentMethodLabel || '—' }}</strong></div>
              <div><span>支付时间</span><strong>{{ formatFullDateTime(activeOrder.payTime) }}</strong></div>
              <div v-if="activeOrder.cancelTime"><span>取消时间</span><strong>{{ formatFullDateTime(activeOrder.cancelTime) }}</strong></div>
              <div v-if="activeOrder.refundTime"><span>退票时间</span><strong>{{ formatFullDateTime(activeOrder.refundTime) }}</strong></div>
              <div v-if="activeOrder.refundNo"><span>退款单号</span><strong class="mono">{{ activeOrder.refundNo }}</strong></div>
              <div v-if="activeOrder.refundReason"><span>退票原因</span><strong>{{ activeOrder.refundReason }}</strong></div>
            </div>
          </section>

          <section class="drawer-section drawer-amount">
            <div><span>票面单价</span><span class="num">{{ formatMoney(activeOrder.unitPrice) }} × {{ activeOrder.quantity }}</span></div>
            <div><span>订单总额</span><strong class="num">{{ formatMoney(activeOrder.totalAmount) }}</strong></div>
            <template v-if="activeOrder.status === 'REFUNDED'">
              <div><span>退票手续费</span><span class="num text-danger">-{{ formatMoney(activeOrder.refundFee) }}</span></div>
              <div class="drawer-amount__refund"><span>实际退款（模拟）</span><strong class="num">{{ formatMoney(activeOrder.refundAmount) }}</strong></div>
            </template>
          </section>

          <div v-if="activeOrder.status === 'PENDING_PAYMENT'" class="drawer-actions">
            <el-button type="danger" plain @click="cancelOrder(activeOrder)">取消待支付订单并释放库存</el-button>
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Calendar, Search } from '@element-plus/icons-vue'
import { adminApi } from '@/api'
import StatusBadge from '@/components/StatusBadge.vue'
import { ORDER_STATUS } from '@/constants'
import {
  arrivalOffset,
  formatDate,
  formatDateCn,
  formatDateTime,
  formatDuration,
  formatFullDateTime,
  formatMoney,
  formatTime
} from '@/utils/format'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ keyword: '', status: '', dateRange: [], page: 1, size: 10 })

const drawerVisible = ref(false)
const drawerLoading = ref(false)
const activeOrder = ref(null)

async function loadOrders() {
  loading.value = true
  try {
    const data = await adminApi.orders({
      keyword: query.keyword.trim() || undefined,
      status: query.status || undefined,
      dateFrom: query.dateRange?.[0] || undefined,
      dateTo: query.dateRange?.[1] || undefined,
      page: query.page,
      size: query.size
    })
    list.value = data.records || []
    total.value = data.total || 0
    if (query.page > 1 && list.value.length === 0 && total.value > 0) {
      query.page = Math.max(1, Math.ceil(total.value / query.size))
      await loadOrders()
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
  loadOrders()
}

function resetQuery() {
  query.keyword = ''
  query.status = ''
  query.dateRange = []
  query.page = 1
  loadOrders()
}

function handlePageChange(page) {
  query.page = page
  loadOrders()
}

function handleSizeChange(size) {
  query.size = size
  query.page = 1
  loadOrders()
}

async function openDetail(id) {
  drawerVisible.value = true
  drawerLoading.value = true
  try {
    activeOrder.value = await adminApi.orderDetail(id)
  } catch {
    drawerVisible.value = false
  } finally {
    drawerLoading.value = false
  }
}

async function cancelOrder(order) {
  try {
    await ElMessageBox.confirm(
      `确定取消订单 ${order.orderNo} 吗？取消后该订单占用的 ${order.quantity} 张库存将立即释放。`,
      '取消待支付订单',
      { confirmButtonText: '确认取消', cancelButtonText: '再想想', type: 'warning' }
    )
  } catch {
    return
  }
  try {
    await adminApi.cancelOrder(order.id)
    ElMessage.success('订单已取消，库存已释放')
    await loadOrders()
    if (drawerVisible.value && activeOrder.value?.id === order.id) {
      activeOrder.value = await adminApi.orderDetail(order.id)
    }
  } catch {
    await loadOrders()
  }
}

onMounted(loadOrders)
</script>

<style scoped>
.order-train-cell {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.order-amount-cell {
  font-size: 14px;
  color: var(--ink-900);
}

.order-drawer {
  min-height: 240px;
}

.drawer-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line);
}

.drawer-head__no {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-900);
  letter-spacing: 0.02em;
}

.drawer-head__user {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-top: 10px;
}

.drawer-head__avatar {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border-radius: 11px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-size: 13px;
  font-weight: 700;
}

.drawer-head__user div {
  display: flex;
  flex-direction: column;
  line-height: 1.4;
}

.drawer-head__user strong {
  font-size: 13px;
  color: var(--ink-800);
}

.drawer-head__user small {
  font-size: 11.5px;
  color: var(--ink-500);
}

.drawer-section {
  margin-top: 16px;
  padding: 16px 17px;
  border: 1px solid var(--line);
  border-radius: 14px;
}

.drawer-section h4 {
  margin-bottom: 11px;
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink-900);
}

.drawer-trip {
  background: linear-gradient(145deg, #f5f9ff 0%, #fcfdff 100%);
  border-color: #dce9fb;
}

.drawer-trip__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 14px;
}

.drawer-trip__train {
  display: flex;
  align-items: center;
  gap: 7px;
  flex-wrap: wrap;
}

.drawer-trip__train strong {
  font-size: 21px;
  font-weight: 700;
  color: var(--ink-900);
}

.drawer-trip__seat {
  padding: 2px 8px;
  border-radius: 6px;
  background: #eaf0f8;
  color: var(--ink-600);
  font-size: 11.5px;
  font-weight: 600;
}

.drawer-trip__price {
  font-size: 17px;
  font-weight: 700;
  color: var(--primary-dark);
}

.drawer-trip__price small {
  font-family: var(--font-sans);
  font-size: 10.5px;
  font-weight: 500;
  color: var(--ink-400);
}

.drawer-trip__route {
  display: flex;
  align-items: center;
  gap: 12px;
}

.drawer-trip__route > div:first-child strong,
.drawer-trip__right strong {
  display: block;
  font-size: 27px;
  line-height: 1.1;
  font-weight: 700;
  color: var(--ink-900);
}

.drawer-trip__right {
  text-align: right;
}

.drawer-trip__right sup {
  font-family: var(--font-sans);
  font-size: 10px;
  font-weight: 600;
  color: var(--primary);
}

.drawer-trip__route span {
  display: block;
  margin-top: 5px;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--ink-700);
}

.drawer-trip__line {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
  color: var(--ink-400);
  white-space: nowrap;
}

.drawer-trip__line i {
  flex: 1;
  height: 1px;
  background: repeating-linear-gradient(90deg, #b5cdef 0 5px, transparent 5px 9px);
}

.drawer-trip__date {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-top: 13px;
  padding-top: 11px;
  border-top: 1px dashed var(--line-strong);
  font-size: 12px;
  color: var(--ink-500);
}

.drawer-passenger {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 10px;
  border-radius: 10px;
  background: var(--surface-soft);
  font-size: 12.5px;
}

.drawer-passenger + .drawer-passenger {
  margin-top: 7px;
}

.drawer-passenger__index {
  display: grid;
  place-items: center;
  width: 22px;
  height: 22px;
  border-radius: 7px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-size: 11px;
  font-weight: 700;
}

.drawer-passenger strong {
  min-width: 62px;
  color: var(--ink-800);
  font-weight: 600;
}

.drawer-passenger > span:last-child {
  margin-left: auto;
  color: var(--ink-600);
  letter-spacing: 0.03em;
}

.drawer-info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px 18px;
}

.drawer-info-grid div {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.drawer-info-grid span {
  font-size: 11.5px;
  color: var(--ink-400);
}

.drawer-info-grid strong {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-800);
  word-break: break-all;
}

.drawer-amount {
  background: #fbfcff;
}

.drawer-amount > div {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 5px 0;
  font-size: 13px;
  color: var(--ink-500);
}

.drawer-amount > div strong,
.drawer-amount > div > span:last-child {
  color: var(--ink-800);
  font-weight: 600;
}

.drawer-amount__refund strong {
  font-size: 20px;
  font-weight: 700;
  color: var(--violet) !important;
}

.drawer-actions {
  margin-top: 18px;
}

.drawer-actions .el-button {
  width: 100%;
}

@media (max-width: 640px) {
  .drawer-info-grid {
    grid-template-columns: 1fr;
  }

  .drawer-trip__route > div:first-child strong,
  .drawer-trip__right strong {
    font-size: 23px;
  }
}
</style>
