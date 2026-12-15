<template>
  <div class="detail-page">
    <div class="container detail-container page-shell">
      <div class="breadcrumb">
        <router-link to="/orders">我的订单</router-link>
        <el-icon><ArrowRight /></el-icon>
        <span>订单详情</span>
      </div>

      <div v-if="loading" class="card detail-skeleton">
        <el-skeleton :rows="9" animated />
      </div>

      <div v-else-if="error || !order" class="card empty-state">
        <div class="empty-state__icon"><el-icon><Warning /></el-icon></div>
        <h3>订单信息加载失败</h3>
        <p>{{ error || '订单不存在或无权查看。' }}</p>
        <el-button type="primary" @click="router.push('/orders')">返回我的订单</el-button>
      </div>

      <template v-else>
        <transition name="page">
          <div v-if="order.status === 'PAID' && route.query.paid === '1'" class="paid-banner">
            <span class="paid-banner__icon"><el-icon><CircleCheckFilled /></el-icon></span>
            <div>
              <h3>支付成功，行程已确认</h3>
              <p>祝你旅途愉快！车次与乘车人信息已保存在订单中，可随时返回查看。</p>
            </div>
          </div>
        </transition>

        <section class="detail-hero card" :class="`detail-hero--${order.status.toLowerCase()}`">
          <div class="detail-hero__main">
            <span class="detail-hero__icon">
              <el-icon>
                <Clock v-if="order.status === 'PENDING_PAYMENT'" />
                <CircleCheck v-else-if="order.status === 'PAID'" />
                <RefreshLeft v-else-if="order.status === 'REFUNDED'" />
                <CircleClose v-else />
              </el-icon>
            </span>
            <div>
              <div class="detail-hero__title">
                <h1>{{ heroTitle }}</h1>
                <StatusBadge :status="order.status" />
              </div>
              <p>{{ heroDesc }}</p>
              <div class="detail-hero__order">订单号 <b class="mono">{{ order.orderNo }}</b></div>
            </div>
          </div>
          <div class="detail-hero__actions">
            <el-button size="large" @click="router.push('/orders')">返回列表</el-button>
            <template v-if="order.status === 'PENDING_PAYMENT'">
              <el-button size="large" @click="cancelOrder">取消订单</el-button>
              <el-button type="primary" size="large" @click="router.push({ name: 'pay', params: { orderId: order.id } })">
                去支付
              </el-button>
            </template>
            <el-button v-else-if="order.status === 'PAID'" type="primary" size="large" @click="refundVisible = true">
              <el-icon style="margin-right: 5px"><RefreshLeft /></el-icon>申请退票
            </el-button>
            <el-button v-else-if="order.status === 'REFUNDED'" type="primary" size="large" @click="router.push({ name: 'search' })">
              重新预订
            </el-button>
            <el-button v-else type="primary" size="large" @click="router.push({ name: 'search' })">
              重新预订
            </el-button>
          </div>
        </section>

        <div class="detail-grid">
          <div class="detail-main">
            <!-- 行程车票 -->
            <section class="card ticket-card">
              <div class="ticket-card__head">
                <div class="ticket-card__train">
                  <span class="ticket-card__no num">{{ order.trainNo }}</span>
                  <span class="type-badge">{{ order.trainTypeLabel }}</span>
                  <span class="ticket-card__seat">{{ order.seatTypeLabel }}</span>
                </div>
                <div class="ticket-card__date">
                  <el-icon><Calendar /></el-icon>
                  {{ formatDateCn(order.departDatetime) }}
                </div>
              </div>

              <div class="ticket-route">
                <div class="ticket-route__station">
                  <strong class="num">{{ formatTime(order.departDatetime) }}</strong>
                  <span>{{ order.startStationName }}</span>
                  <small>{{ order.startStationCity }}</small>
                </div>
                <div class="ticket-route__middle">
                  <span>{{ formatDuration(order.durationMinutes) }}</span>
                  <div class="ticket-route__line">
                    <i></i>
                    <b></b>
                    <el-icon><Right /></el-icon>
                  </div>
                  <small>全程直达</small>
                </div>
                <div class="ticket-route__station ticket-route__station--right">
                  <strong class="num">
                    {{ formatTime(order.arriveDatetime) }}
                    <sup v-if="arrivalOffset(order.departDatetime, order.arriveDatetime) > 0">+{{ arrivalOffset(order.departDatetime, order.arriveDatetime) }}天</sup>
                  </strong>
                  <span>{{ order.endStationName }}</span>
                  <small>{{ order.endStationCity }}</small>
                </div>
              </div>

              <div class="ticket-perforation"><span></span></div>

              <div class="ticket-passengers">
                <div class="ticket-passengers__head">
                  <h3>乘车人信息</h3>
                  <span>{{ order.seatTypeLabel }} × {{ order.quantity }} 张</span>
                </div>
                <div class="ticket-passenger" v-for="(p, index) in order.passengers" :key="p.id">
                  <span class="ticket-passenger__index num">0{{ index + 1 }}</span>
                  <div class="ticket-passenger__name">
                    <strong>{{ p.passengerName }}</strong>
                    <small>居民身份证</small>
                  </div>
                  <span class="ticket-passenger__id mono">{{ p.idCard }}</span>
                </div>
              </div>
            </section>

            <!-- 订单信息 -->
            <section class="card info-card">
              <h2>订单信息</h2>
              <div class="info-grid">
                <div>
                  <span>订单编号</span>
                  <strong class="mono">{{ order.orderNo }}</strong>
                </div>
                <div>
                  <span>下单时间</span>
                  <strong>{{ formatFullDateTime(order.createdAt) }}</strong>
                </div>
                <div>
                  <span>联系电话</span>
                  <strong>{{ order.contactPhone }}</strong>
                </div>
                <div>
                  <span>订单状态</span>
                  <strong>{{ order.statusLabel }}</strong>
                </div>
                <div v-if="order.status === 'PENDING_PAYMENT'">
                  <span>支付截止时间</span>
                  <strong>{{ formatFullDateTime(order.payDeadline) }}</strong>
                </div>
                <div v-if="order.paymentMethod">
                  <span>支付方式</span>
                  <strong>{{ order.paymentMethodLabel }}（模拟）</strong>
                </div>
                <div v-if="order.payTime">
                  <span>支付时间</span>
                  <strong>{{ formatFullDateTime(order.payTime) }}</strong>
                </div>
                <div v-if="order.cancelTime">
                  <span>取消时间</span>
                  <strong>{{ formatFullDateTime(order.cancelTime) }}</strong>
                </div>
                <div v-if="order.refundTime">
                  <span>退票时间</span>
                  <strong>{{ formatFullDateTime(order.refundTime) }}</strong>
                </div>
                <div v-if="order.refundNo">
                  <span>退款单号</span>
                  <strong class="mono">{{ order.refundNo }}</strong>
                </div>
              </div>
            </section>
          </div>

          <!-- 费用与说明 -->
          <aside class="detail-aside">
            <section class="card amount-card">
              <h2>费用明细</h2>
              <div class="amount-row">
                <span>{{ order.seatTypeLabel }}票面单价</span>
                <strong class="num">{{ formatMoney(order.unitPrice) }}</strong>
              </div>
              <div class="amount-row">
                <span>乘车人数</span>
                <strong class="num">× {{ order.quantity }}</strong>
              </div>
              <div class="amount-row amount-row--total">
                <span>订单总额</span>
                <strong class="num">{{ formatMoney(order.totalAmount) }}</strong>
              </div>

              <template v-if="order.status === 'REFUNDED'">
                <div class="amount-divider"></div>
                <div class="amount-row">
                  <span>退票手续费</span>
                  <strong class="num text-danger">-{{ formatMoney(order.refundFee) }}</strong>
                </div>
                <div class="amount-row amount-row--refund">
                  <span>实际退款（模拟）</span>
                  <strong class="num">{{ formatMoney(order.refundAmount) }}</strong>
                </div>
                <div v-if="order.refundReason" class="refund-reason">
                  <span>退票原因</span>
                  <p>{{ order.refundReason }}</p>
                </div>
              </template>

              <div v-else-if="order.status === 'PAID'" class="amount-actions">
                <el-button type="primary" plain size="large" @click="refundVisible = true">
                  <el-icon style="margin-right: 5px"><RefreshLeft /></el-icon>申请退票
                </el-button>
              </div>
            </section>

            <section class="card policy-card">
              <h2><el-icon><InfoFilled /></el-icon> 退票手续费说明</h2>
              <div v-for="item in REFUND_POLICY" :key="item.label" class="policy-row">
                <span>{{ item.label }}</span>
                <b>{{ item.rate }}</b>
              </div>
              <p class="policy-note">手续费按订单总额计算，四舍五入保留两位小数；退款为模拟原路退回，不产生真实资金变动。</p>
            </section>
          </aside>
        </div>
      </template>
    </div>

    <RefundDialog v-model="refundVisible" :order="order" @refunded="handleRefunded" />
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowRight,
  Calendar,
  CircleCheck,
  CircleCheckFilled,
  CircleClose,
  Clock,
  InfoFilled,
  RefreshLeft,
  Right,
  Warning
} from '@element-plus/icons-vue'
import { orderApi } from '@/api'
import RefundDialog from '@/components/RefundDialog.vue'
import StatusBadge from '@/components/StatusBadge.vue'
import { REFUND_POLICY } from '@/constants'
import {
  arrivalOffset,
  formatDateCn,
  formatDuration,
  formatFullDateTime,
  formatMoney,
  formatTime
} from '@/utils/format'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const error = ref('')
const order = ref(null)
const refundVisible = ref(false)

const heroTitle = computed(() => {
  if (!order.value) return ''
  const map = {
    PENDING_PAYMENT: '等待支付',
    PAID: '支付成功，行程已确认',
    REFUNDED: '退票已完成',
    CANCELLED: '订单已取消'
  }
  return map[order.value.status] || '订单详情'
})

const heroDesc = computed(() => {
  if (!order.value) return ''
  if (order.value.status === 'PENDING_PAYMENT') {
    return `请在 ${formatFullDateTime(order.value.payDeadline)} 前完成支付，超时订单将自动取消并释放库存。`
  }
  if (order.value.status === 'PAID') {
    return '请提前到达车站乘车，如需变更行程可在发车前申请退票，手续费按距发车时间阶梯计算。'
  }
  if (order.value.status === 'REFUNDED') {
    return `已按规则模拟退款 ${formatMoney(order.value.refundAmount)}，手续费 ${formatMoney(order.value.refundFee)}。`
  }
  return '订单已取消，占用的车票库存已释放，你可以重新选择车次预订。'
})

async function loadOrder(showLoading = true) {
  if (showLoading) loading.value = true
  error.value = ''
  try {
    order.value = await orderApi.detail(route.params.orderId)
  } catch (e) {
    if (showLoading) error.value = e.message || '订单信息加载失败'
  } finally {
    if (showLoading) loading.value = false
  }
}

async function cancelOrder() {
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
    await orderApi.cancel(order.value.id)
    ElMessage.success('订单已取消，库存已释放')
    await loadOrder(false)
  } catch {
    await loadOrder(false)
  }
}

async function handleRefunded() {
  refundVisible.value = false
  if (route.query.paid) {
    await router.replace({ name: 'orderDetail', params: { orderId: order.value.id } })
  }
  await loadOrder(false)
}

onMounted(() => loadOrder())
</script>

<style scoped>
.detail-page {
  min-height: 70vh;
  background:
    radial-gradient(600px 280px at 90% 0%, rgba(21, 101, 224, 0.06), transparent 65%),
    var(--bg);
}

.detail-container {
  max-width: 1100px;
}

.breadcrumb {
  display: flex;
  align-items: center;
  gap: 7px;
  margin-bottom: 16px;
  font-size: 13px;
  color: var(--ink-400);
}

.breadcrumb a {
  color: var(--ink-600);
  font-weight: 500;
}

.breadcrumb a:hover {
  color: var(--primary);
}

.breadcrumb span {
  color: var(--ink-800);
  font-weight: 600;
}

.detail-skeleton {
  padding: 28px;
}

.paid-banner {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 16px 20px;
  margin-bottom: 16px;
  border: 1px solid #bde9d7;
  border-radius: 16px;
  background: linear-gradient(120deg, #ecfbf4 0%, #f8fffc 100%);
}

.paid-banner__icon {
  font-size: 34px;
  color: var(--success);
  line-height: 1;
}

.paid-banner h3 {
  font-size: 16px;
  font-weight: 700;
  color: #086e4e;
}

.paid-banner p {
  margin-top: 2px;
  font-size: 12.5px;
  color: #3f7d68;
}

.detail-hero {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 22px;
  flex-wrap: wrap;
  padding: 24px 26px;
  margin-bottom: 16px;
  overflow: hidden;
  background:
    radial-gradient(300px 160px at 100% 0%, rgba(245, 158, 11, 0.1), transparent 70%),
    #fff;
}

.detail-hero--paid {
  background:
    radial-gradient(300px 160px at 100% 0%, rgba(10, 155, 108, 0.1), transparent 70%),
    #fff;
}

.detail-hero--refunded {
  background:
    radial-gradient(300px 160px at 100% 0%, rgba(106, 90, 224, 0.1), transparent 70%),
    #fff;
}

.detail-hero--cancelled {
  background:
    radial-gradient(300px 160px at 100% 0%, rgba(112, 130, 157, 0.1), transparent 70%),
    #fff;
}

.detail-hero__main {
  display: flex;
  align-items: center;
  gap: 16px;
  min-width: 0;
}

.detail-hero__icon {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 62px;
  height: 62px;
  border-radius: 20px;
  background: var(--accent-soft);
  color: #c47a08;
  font-size: 29px;
}

.detail-hero--paid .detail-hero__icon {
  background: var(--success-soft);
  color: var(--success);
}

.detail-hero--refunded .detail-hero__icon {
  background: var(--violet-soft);
  color: var(--violet);
}

.detail-hero--cancelled .detail-hero__icon {
  background: #eef2f7;
  color: var(--ink-500);
}

.detail-hero__title {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.detail-hero__title h1 {
  font-size: 23px;
  line-height: 1.3;
  letter-spacing: -0.02em;
  color: var(--ink-900);
}

.detail-hero__main p {
  margin-top: 5px;
  font-size: 13px;
  color: var(--ink-500);
}

.detail-hero__order {
  margin-top: 8px;
  font-size: 12px;
  color: var(--ink-400);
}

.detail-hero__order b {
  font-weight: 600;
  color: var(--ink-700);
}

.detail-hero__actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.detail-hero__actions .el-button + .el-button {
  margin-left: 0;
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 18px;
  align-items: start;
}

.detail-main {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

.ticket-card {
  padding: 24px 26px 22px;
}

.ticket-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 24px;
}

.ticket-card__train {
  display: flex;
  align-items: center;
  gap: 8px;
}

.ticket-card__no {
  font-size: 24px;
  font-weight: 700;
  line-height: 1;
  color: var(--ink-900);
}

.ticket-card__seat {
  padding: 3px 9px;
  border-radius: 7px;
  background: #f1f5fa;
  color: var(--ink-600);
  font-size: 12px;
  font-weight: 600;
}

.ticket-card__date {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-600);
}

.ticket-route {
  display: flex;
  align-items: center;
  gap: 16px;
}

.ticket-route__station {
  min-width: 110px;
}

.ticket-route__station--right {
  text-align: right;
}

.ticket-route__station strong {
  display: block;
  font-size: 34px;
  line-height: 1.1;
  font-weight: 700;
  color: var(--ink-900);
}

.ticket-route__station strong sup {
  margin-left: 2px;
  font-family: var(--font-sans);
  font-size: 11px;
  font-weight: 600;
  color: var(--primary);
  vertical-align: super;
}

.ticket-route__station span {
  display: block;
  margin-top: 8px;
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-800);
}

.ticket-route__station small {
  display: block;
  font-size: 12px;
  color: var(--ink-400);
}

.ticket-route__middle {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  min-width: 90px;
}

.ticket-route__middle > span {
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-600);
}

.ticket-route__middle > small {
  font-size: 10.5px;
  color: var(--ink-400);
}

.ticket-route__line {
  display: flex;
  align-items: center;
  width: 100%;
  color: var(--primary);
  font-size: 13px;
}

.ticket-route__line i {
  width: 8px;
  height: 8px;
  border: 2px solid var(--primary);
  border-radius: 50%;
}

.ticket-route__line b {
  flex: 1;
  height: 2px;
  margin: 0 4px;
  background: repeating-linear-gradient(90deg, #9dc0f2 0 6px, transparent 6px 11px);
}

.ticket-perforation {
  position: relative;
  height: 1px;
  margin: 24px -26px 20px;
  background: repeating-linear-gradient(90deg, var(--line-strong) 0 7px, transparent 7px 13px);
}

.ticket-perforation span::before,
.ticket-perforation span::after {
  content: '';
  position: absolute;
  top: -9px;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  background: var(--bg);
}

.ticket-perforation span::before {
  left: -9px;
}

.ticket-perforation span::after {
  right: -9px;
}

.ticket-passengers__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.ticket-passengers__head h3 {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-900);
}

.ticket-passengers__head span {
  font-size: 12px;
  color: var(--ink-500);
}

.ticket-passenger {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 12px;
  border-radius: 11px;
  background: var(--surface-soft);
}

.ticket-passenger + .ticket-passenger {
  margin-top: 8px;
}

.ticket-passenger__index {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  border-radius: 9px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-size: 11px;
  font-weight: 700;
}

.ticket-passenger__name {
  display: flex;
  flex-direction: column;
  line-height: 1.4;
  min-width: 90px;
}

.ticket-passenger__name strong {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink-800);
}

.ticket-passenger__name small {
  font-size: 10.5px;
  color: var(--ink-400);
}

.ticket-passenger__id {
  margin-left: auto;
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: var(--ink-700);
}

.info-card {
  padding: 22px 26px;
}

.info-card h2,
.amount-card h2,
.policy-card h2 {
  margin-bottom: 16px;
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-900);
}

.info-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px 24px;
}

.info-grid div {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.info-grid span {
  font-size: 12px;
  color: var(--ink-400);
}

.info-grid strong {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-800);
  word-break: break-all;
}

.detail-aside {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.amount-card {
  padding: 22px 22px 20px;
}

.amount-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 6px 0;
  font-size: 13px;
  color: var(--ink-500);
}

.amount-row strong {
  font-weight: 600;
  color: var(--ink-800);
}

.amount-row--total {
  margin-top: 8px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
}

.amount-row--total strong {
  font-size: 24px;
  font-weight: 700;
  color: var(--primary-dark);
}

.amount-divider {
  height: 1px;
  margin: 12px 0;
  background: repeating-linear-gradient(90deg, var(--line-strong) 0 6px, transparent 6px 11px);
}

.amount-row--refund strong {
  font-size: 20px;
  font-weight: 700;
  color: var(--violet);
}

.refund-reason {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 10px;
  background: var(--surface-soft);
}

.refund-reason span {
  display: block;
  margin-bottom: 2px;
  font-size: 11.5px;
  color: var(--ink-400);
}

.refund-reason p {
  font-size: 12.5px;
  color: var(--ink-700);
}

.amount-actions {
  margin-top: 16px;
}

.amount-actions .el-button {
  width: 100%;
}

.policy-card {
  padding: 20px 22px;
  background: #fbfcff;
  box-shadow: none;
}

.policy-card h2 {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 12px;
  font-size: 14px;
}

.policy-card h2 .el-icon {
  color: var(--primary);
}

.policy-row {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  padding: 4px 0;
  font-size: 12.5px;
  color: var(--ink-500);
}

.policy-row b {
  font-weight: 600;
  color: var(--ink-700);
  white-space: nowrap;
}

.policy-note {
  margin-top: 10px;
  padding-top: 10px;
  border-top: 1px dashed var(--line-strong);
  font-size: 11.5px;
  line-height: 1.7;
  color: var(--ink-400);
}

@media (max-width: 900px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .detail-hero {
    padding: 20px 16px;
  }

  .detail-hero__title h1 {
    font-size: 20px;
  }

  .ticket-card,
  .info-card,
  .amount-card {
    padding-left: 16px;
    padding-right: 16px;
  }

  .ticket-perforation {
    margin-left: -16px;
    margin-right: -16px;
  }

  .ticket-route__station {
    min-width: 76px;
  }

  .ticket-route__station strong {
    font-size: 27px;
  }

  .info-grid {
    grid-template-columns: 1fr;
  }

  .ticket-passenger {
    flex-wrap: wrap;
    gap: 6px 10px;
  }

  .ticket-passenger__id {
    width: 100%;
    margin-left: 40px;
    font-size: 12px;
  }
}
</style>
