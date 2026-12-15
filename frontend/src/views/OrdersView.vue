<template>
  <div class="orders-page">
    <div class="container page-shell">
      <div class="orders-head">
        <div>
          <span class="section-heading__eyebrow">MY JOURNEYS</span>
          <h1>我的订单</h1>
          <p>查看车票订单状态、完成支付或申请退票，每一段行程都清晰可查。</p>
        </div>
        <router-link :to="{ name: 'search' }">
          <el-button type="primary" size="large">
            <el-icon style="margin-right: 6px"><Plus /></el-icon>预订新车票
          </el-button>
        </router-link>
      </div>

      <div class="orders-toolbar card">
        <div class="status-tabs">
          <button
            v-for="tab in tabs"
            :key="tab.value"
            type="button"
            class="status-tab"
            :class="{ active: status === tab.value }"
            @click="changeStatus(tab.value)"
          >
            {{ tab.label }}
          </button>
        </div>
        <div class="orders-search">
          <el-input
            v-model="keywordInput"
            placeholder="搜索订单号 / 车次"
            clearable
            :prefix-icon="Search"
            @keyup.enter="searchOrders"
            @clear="searchOrders"
          />
          <el-button type="primary" plain @click="searchOrders">搜索</el-button>
        </div>
      </div>

      <div v-if="loading" class="orders-list">
        <div v-for="n in 3" :key="n" class="card order-skeleton"><el-skeleton :rows="3" animated /></div>
      </div>

      <div v-else-if="orders.length === 0" class="card empty-state">
        <div class="empty-state__icon"><el-icon><Tickets /></el-icon></div>
        <h3>{{ keyword ? '没有找到匹配的订单' : '还没有相关订单' }}</h3>
        <p>{{ keyword ? '请检查订单号或车次是否输入正确，或尝试清空搜索条件。' : '挑选一座想去的城市，开启你的下一段旅程吧。' }}</p>
        <el-button v-if="keyword" @click="clearSearch">清空搜索</el-button>
        <router-link v-else :to="{ name: 'search' }">
          <el-button type="primary">去查询车票</el-button>
        </router-link>
      </div>

      <template v-else>
        <div class="orders-list">
          <article
            v-for="(order, index) in orders"
            :key="order.id"
            class="order-card card"
            :style="{ animationDelay: `${index * 50}ms` }"
          >
            <header class="order-card__head">
              <div class="order-card__meta">
                <span>订单号 <b class="mono">{{ order.orderNo }}</b></span>
                <i></i>
                <span>下单时间 {{ formatDateTime(order.createdAt) }}</span>
              </div>
              <StatusBadge :status="order.status" />
            </header>

            <div class="order-card__body">
              <div class="order-date">
                <strong class="num">{{ formatMonthDay(order.departDatetime) }}</strong>
                <span>{{ weekday(order.departDatetime) }}</span>
              </div>

              <div class="order-trip">
                <div class="order-trip__train">
                  <span class="order-trip__no num">{{ order.trainNo }}</span>
                  <span class="type-badge">{{ order.trainTypeLabel }}</span>
                  <span class="order-trip__seat">{{ order.seatTypeLabel }} × {{ order.quantity }}</span>
                  <span v-if="order.paymentMethod" class="order-trip__pay">{{ order.paymentMethodLabel }}</span>
                </div>
                <div class="order-trip__route">
                  <div class="order-trip__station">
                    <strong class="num">{{ formatTime(order.departDatetime) }}</strong>
                    <span>{{ order.startStationName }}</span>
                  </div>
                  <div class="order-trip__line">
                    <i></i>
                    <small>{{ formatDuration(order.durationMinutes) }}</small>
                    <i></i>
                  </div>
                  <div class="order-trip__station">
                    <strong class="num">
                      {{ formatTime(order.arriveDatetime) }}
                      <sup v-if="arrivalOffset(order.departDatetime, order.arriveDatetime) > 0">+{{ arrivalOffset(order.departDatetime, order.arriveDatetime) }}天</sup>
                    </strong>
                    <span>{{ order.endStationName }}</span>
                  </div>
                </div>
                <div class="order-trip__passengers">
                  <el-icon><User /></el-icon>
                  <span>乘车人：{{ passengerText(order) }}</span>
                </div>
              </div>

              <div class="order-amount">
                <small>订单金额</small>
                <strong class="num">{{ formatMoney(order.totalAmount) }}</strong>
                <span v-if="order.status === 'REFUNDED'" class="order-amount__refund">已退 {{ formatMoney(order.refundAmount) }}</span>
              </div>
            </div>

            <footer class="order-card__foot">
              <div class="order-card__note">
                <template v-if="order.status === 'PENDING_PAYMENT'">
                  <el-icon><Clock /></el-icon>
                  请在 <b>{{ formatDateTime(order.payDeadline) }}</b> 前完成支付，超时订单将自动取消
                </template>
                <template v-else-if="order.status === 'PAID'">
                  <el-icon><CircleCheck /></el-icon>
                  支付成功，可按规定申请退票（距发车越近手续费越高）
                </template>
                <template v-else-if="order.status === 'REFUNDED'">
                  <el-icon><CircleCheck /></el-icon>
                  退票已完成，退款 {{ formatMoney(order.refundAmount) }}，手续费 {{ formatMoney(order.refundFee) }}
                </template>
                <template v-else>
                  <el-icon><InfoFilled /></el-icon>
                  订单已取消，占用的库存已释放
                </template>
              </div>
              <div class="order-card__actions">
                <el-button @click="viewDetail(order)">查看详情</el-button>
                <el-button v-if="order.status === 'PENDING_PAYMENT'" @click="cancelOrder(order)">取消订单</el-button>
                <el-button v-if="order.status === 'PENDING_PAYMENT'" type="primary" @click="payNow(order)">
                  去支付
                </el-button>
                <el-button v-if="order.status === 'PAID'" type="primary" plain @click="openRefund(order)">
                  <el-icon style="margin-right: 4px"><RefreshLeft /></el-icon>申请退票
                </el-button>
              </div>
            </footer>
          </article>
        </div>

        <div class="orders-pager">
          <el-pagination
            background
            layout="total, prev, pager, next"
            :total="total"
            :page-size="size"
            :current-page="page"
            @current-change="changePage"
          />
        </div>
      </template>
    </div>

    <RefundDialog v-model="refundVisible" :order="refundTarget" @refunded="handleRefunded" />
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  CircleCheck,
  Clock,
  InfoFilled,
  Plus,
  RefreshLeft,
  Search,
  Tickets,
  User
} from '@element-plus/icons-vue'
import { orderApi } from '@/api'
import RefundDialog from '@/components/RefundDialog.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import {
  arrivalOffset,
  formatDateTime,
  formatDuration,
  formatMoney,
  formatMonthDay,
  formatTime,
  weekday
} from '@/utils/format'

const router = useRouter()

const tabs = [
  { value: '', label: '全部订单' },
  { value: 'PENDING_PAYMENT', label: '待支付' },
  { value: 'PAID', label: '已支付' },
  { value: 'REFUNDED', label: '已退票' },
  { value: 'CANCELLED', label: '已取消' }
]

const loading = ref(true)
const orders = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(5)
const status = ref('')
const keyword = ref('')
const keywordInput = ref('')

const refundVisible = ref(false)
const refundTarget = ref(null)

function passengerText(order) {
  return (order.passengers || []).map((p) => p.passengerName).join('、') || '—'
}

async function loadOrders() {
  loading.value = true
  try {
    const data = await orderApi.list({
      status: status.value || undefined,
      keyword: keyword.value || undefined,
      page: page.value,
      size: size.value
    })
    orders.value = data.records || []
    total.value = data.total || 0
    if (page.value > 1 && orders.value.length === 0 && total.value > 0) {
      page.value = Math.max(1, Math.ceil(total.value / size.value))
      await loadOrders()
    }
  } catch {
    orders.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function changeStatus(value) {
  if (status.value === value) return
  status.value = value
  page.value = 1
  loadOrders()
}

function searchOrders() {
  keyword.value = keywordInput.value.trim()
  page.value = 1
  loadOrders()
}

function clearSearch() {
  keywordInput.value = ''
  keyword.value = ''
  page.value = 1
  loadOrders()
}

function changePage(next) {
  page.value = next
  loadOrders()
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function viewDetail(order) {
  router.push({ name: 'orderDetail', params: { orderId: order.id } })
}

function payNow(order) {
  router.push({ name: 'pay', params: { orderId: order.id } })
}

async function cancelOrder(order) {
  try {
    await ElMessageBox.confirm('取消后该订单占用的车票库存将立即释放，确认取消吗？', '取消订单', {
      confirmButtonText: '确认取消',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await orderApi.cancel(order.id)
    ElMessage.success('订单已取消，库存已释放')
    await loadOrders()
  } catch {
    await loadOrders()
  }
}

function openRefund(order) {
  refundTarget.value = order
  refundVisible.value = true
}

async function handleRefunded() {
  refundVisible.value = false
  await loadOrders()
}

onMounted(loadOrders)
</script>

<style scoped>
.orders-page {
  min-height: 70vh;
  background:
    radial-gradient(600px 280px at 92% 0%, rgba(21, 101, 224, 0.06), transparent 65%),
    var(--bg);
}

.orders-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
  margin-bottom: 22px;
}

.orders-head h1 {
  font-size: 30px;
  line-height: 1.25;
  letter-spacing: -0.02em;
  color: var(--ink-900);
}

.orders-head p {
  margin-top: 6px;
  font-size: 13.5px;
  color: var(--ink-500);
}

.orders-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
  padding: 12px 16px;
  margin-bottom: 16px;
  border-radius: 16px;
  box-shadow: var(--shadow-xs);
}

.status-tabs {
  display: flex;
  align-items: center;
  gap: 4px;
  flex-wrap: wrap;
}

.status-tab {
  padding: 8px 15px;
  border: none;
  border-radius: 9px;
  background: transparent;
  color: var(--ink-500);
  font-size: 13.5px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.16s ease;
}

.status-tab:hover {
  color: var(--ink-900);
  background: var(--surface-soft);
}

.status-tab.active {
  color: var(--primary-dark);
  background: var(--primary-soft);
}

.orders-search {
  display: flex;
  align-items: center;
  gap: 8px;
}

.orders-search .el-input {
  width: 220px;
}

.orders-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.order-skeleton {
  padding: 24px;
}

.order-card {
  overflow: hidden;
  border-radius: 18px;
  animation: fadeUp 0.45s ease both;
  transition: box-shadow 0.22s ease, border-color 0.22s ease;
}

.order-card:hover {
  border-color: #c7d9f5;
  box-shadow: var(--shadow-md);
}

.order-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 13px 22px;
  background: #fafcff;
  border-bottom: 1px solid var(--line);
}

.order-card__meta {
  display: flex;
  align-items: center;
  gap: 11px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--ink-500);
}

.order-card__meta b {
  font-weight: 600;
  color: var(--ink-700);
}

.order-card__meta i {
  width: 1px;
  height: 11px;
  background: var(--line-strong);
}

.order-card__body {
  display: flex;
  align-items: center;
  gap: 22px;
  padding: 22px 22px 20px;
}

.order-date {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  width: 84px;
  height: 84px;
  border-radius: 16px;
  background: linear-gradient(150deg, #eef5ff 0%, #f8fbff 100%);
  border: 1px solid #dce8fa;
  color: var(--primary-dark);
}

.order-date strong {
  font-size: 19px;
  line-height: 1.2;
  font-weight: 700;
}

.order-date span {
  margin-top: 3px;
  font-size: 12px;
  color: var(--ink-500);
}

.order-trip {
  flex: 1;
  min-width: 0;
}

.order-trip__train {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.order-trip__no {
  font-size: 19px;
  font-weight: 700;
  line-height: 1;
  color: var(--ink-900);
}

.order-trip__seat,
.order-trip__pay {
  padding: 2px 8px;
  border-radius: 6px;
  background: #f1f5fa;
  color: var(--ink-600);
  font-size: 11.5px;
  font-weight: 500;
}

.order-trip__pay {
  background: #fff7e8;
  color: #9a5b05;
}

.order-trip__route {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 12px;
}

.order-trip__station {
  display: flex;
  align-items: baseline;
  gap: 6px;
}

.order-trip__station strong {
  font-size: 19px;
  font-weight: 700;
  color: var(--ink-900);
  line-height: 1.1;
}

.order-trip__station strong sup {
  font-family: var(--font-sans);
  font-size: 9px;
  font-weight: 600;
  color: var(--primary);
}

.order-trip__station span {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-700);
}

.order-trip__line {
  flex: 1;
  max-width: 120px;
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--ink-400);
}

.order-trip__line i {
  flex: 1;
  height: 1px;
  background: repeating-linear-gradient(90deg, #b8cdea 0 5px, transparent 5px 9px);
}

.order-trip__line small {
  font-size: 10.5px;
  color: var(--ink-400);
  white-space: nowrap;
}

.order-trip__passengers {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-top: 10px;
  font-size: 12px;
  color: var(--ink-500);
}

.order-amount {
  flex-shrink: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  padding-left: 22px;
  border-left: 1px dashed var(--line-strong);
}

.order-amount small {
  font-size: 11.5px;
  color: var(--ink-400);
}

.order-amount strong {
  margin-top: 2px;
  font-size: 25px;
  line-height: 1.2;
  font-weight: 700;
  color: var(--ink-900);
}

.order-amount__refund {
  margin-top: 4px;
  font-size: 11.5px;
  font-weight: 600;
  color: var(--violet);
}

.order-card__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
  padding: 13px 22px;
  border-top: 1px solid var(--line);
  background: #fff;
}

.order-card__note {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.order-card__note b {
  font-weight: 600;
  color: var(--ink-700);
}

.order-card__note .el-icon {
  color: var(--ink-400);
}

.order-card__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.order-card__actions .el-button + .el-button {
  margin-left: 0;
}

.orders-pager {
  display: flex;
  justify-content: center;
  padding-top: 20px;
}

@media (max-width: 820px) {
  .order-card__body {
    flex-wrap: wrap;
    gap: 14px;
  }

  .order-amount {
    flex-direction: row;
    align-items: baseline;
    gap: 8px;
    width: 100%;
    padding: 12px 0 0;
    border-left: none;
    border-top: 1px dashed var(--line-strong);
  }

  .order-amount strong {
    margin-left: auto;
  }
}

@media (max-width: 640px) {
  .orders-head h1 {
    font-size: 25px;
  }

  .orders-search {
    width: 100%;
  }

  .orders-search .el-input {
    flex: 1;
    width: auto;
  }

  .order-card__head,
  .order-card__body,
  .order-card__foot {
    padding-left: 16px;
    padding-right: 16px;
  }

  .order-date {
    width: 68px;
    height: 68px;
  }

  .order-trip__route {
    flex-wrap: wrap;
    gap: 6px;
  }

  .order-trip__line {
    max-width: 60px;
  }
}
</style>
