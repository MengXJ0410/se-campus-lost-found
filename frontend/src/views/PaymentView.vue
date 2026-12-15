<template>
  <div class="pay-page">
    <div class="container pay-container page-shell">
      <div class="breadcrumb">
        <router-link to="/orders">我的订单</router-link>
        <el-icon><ArrowRight /></el-icon>
        <span>订单支付</span>
      </div>

      <div v-if="loading" class="card pay-skeleton">
        <el-skeleton :rows="8" animated />
      </div>

      <div v-else-if="error || !order" class="card empty-state">
        <div class="empty-state__icon"><el-icon><Warning /></el-icon></div>
        <h3>订单信息加载失败</h3>
        <p>{{ error || '订单不存在或已被删除。' }}</p>
        <el-button type="primary" @click="router.push('/orders')">返回我的订单</el-button>
      </div>

      <!-- 非待支付状态 -->
      <div v-else-if="order.status !== 'PENDING_PAYMENT'" class="card pay-state">
        <div class="pay-state__icon" :class="`pay-state__icon--${order.status.toLowerCase()}`">
          <el-icon><CircleCheck v-if="order.status === 'PAID'" /><Clock v-else /></el-icon>
        </div>
        <h2>{{ stateTitle }}</h2>
        <p>{{ stateDesc }}</p>
        <div class="pay-state__order">订单号：<span class="mono">{{ order.orderNo }}</span></div>
        <div class="pay-state__actions">
          <el-button type="primary" size="large" @click="router.push({ name: 'orderDetail', params: { orderId: order.id } })">
            查看订单详情
          </el-button>
          <el-button size="large" @click="router.push('/orders')">返回我的订单</el-button>
        </div>
      </div>

      <template v-else>
        <div class="pay-head">
          <div>
            <h1>订单支付</h1>
            <p>订单已创建成功，请在支付时限内完成付款，超时订单将自动取消并释放库存。</p>
          </div>
          <div class="pay-timer" :class="{ 'is-urgent': remainSeconds <= 300 }">
            <el-icon><Timer /></el-icon>
            <div>
              <small>支付剩余时间</small>
              <strong class="num">{{ countdownText }}</strong>
            </div>
          </div>
        </div>

        <div class="pay-layout">
          <div class="pay-main">
            <section class="card cashier-card">
              <div class="cashier-card__head">
                <h2><span class="cashier-card__step">1</span>选择支付方式</h2>
                <span class="cashier-card__tag">模拟支付 · 不产生真实扣款</span>
              </div>

              <div class="pay-methods">
                <button
                  v-for="method in PAYMENT_METHODS"
                  :key="method.value"
                  type="button"
                  class="pay-method"
                  :class="{ active: payMethod === method.value }"
                  :style="{ '--method-color': method.color }"
                  @click="payMethod = method.value"
                >
                  <span class="pay-method__mark">{{ method.mark }}</span>
                  <span class="pay-method__info">
                    <strong>{{ method.label }}</strong>
                    <small>{{ method.desc }}</small>
                  </span>
                  <span class="pay-method__check"><el-icon><Check /></el-icon></span>
                </button>
              </div>

              <div class="cashier-card__divider"></div>

              <div class="cashier-card__amount">
                <div>
                  <span class="cashier-card__label">应付金额</span>
                  <strong class="num">{{ formatMoney(order.totalAmount) }}</strong>
                </div>
                <span class="cashier-card__count">{{ order.passengers.length }} 张车票 · {{ order.seatTypeLabel }}</span>
              </div>

              <el-button
                type="primary"
                size="large"
                class="pay-submit"
                :loading="paying"
                :disabled="expired"
                @click="pay"
              >
                <template v-if="!expired">
                  确认支付 <span class="num">{{ formatMoney(order.totalAmount) }}</span>
                </template>
                <template v-else>订单已超时，正在刷新状态…</template>
              </el-button>

              <div class="pay-sub-actions">
                <button type="button" class="pay-text-btn" @click="router.push('/orders')">稍后支付</button>
                <span></span>
                <button type="button" class="pay-text-btn pay-text-btn--danger" @click="cancelOrder">取消订单</button>
              </div>
            </section>

            <div class="pay-security">
              <span><el-icon><Lock /></el-icon> 本页面为课程设计模拟收银台，不会收集或传输任何真实支付信息</span>
            </div>
          </div>

          <!-- 订单摘要 -->
          <aside class="card pay-summary">
            <div class="pay-summary__head">
              <h2>订单信息</h2>
              <span class="badge badge--pending">{{ order.statusLabel }}</span>
            </div>
            <div class="pay-summary__order-no">
              <span>订单号</span>
              <strong class="mono">{{ order.orderNo }}</strong>
            </div>

            <div class="pay-trip">
              <div class="pay-trip__top">
                <div class="pay-trip__train">
                  <strong class="num">{{ order.trainNo }}</strong>
                  <span class="type-badge">{{ order.trainTypeLabel }}</span>
                </div>
                <strong class="num pay-trip__price">{{ formatMoney(order.unitPrice) }}<small> / 张</small></strong>
              </div>
              <div class="pay-trip__route">
                <div>
                  <strong class="num">{{ formatTime(order.departDatetime) }}</strong>
                  <span>{{ order.startStationName }}</span>
                </div>
                <div class="pay-trip__line"><i></i><el-icon><Right /></el-icon></div>
                <div class="pay-trip__right">
                  <strong class="num">{{ formatTime(order.arriveDatetime) }}</strong>
                  <span>{{ order.endStationName }}</span>
                </div>
              </div>
              <div class="pay-trip__date">
                <el-icon><Calendar /></el-icon>{{ formatDateCn(order.departDatetime) }} · {{ order.seatTypeLabel }} × {{ order.quantity }}
              </div>
            </div>

            <div class="pay-passengers">
              <span class="pay-summary__label">乘车人</span>
              <div v-for="p in order.passengers" :key="p.id" class="pay-passenger">
                <span class="pay-passenger__avatar">{{ p.passengerName.slice(0, 1) }}</span>
                <div>
                  <strong>{{ p.passengerName }}</strong>
                  <small>{{ maskIdCard(p.idCard) }}</small>
                </div>
              </div>
            </div>

            <div class="pay-summary__line">
              <span>联系电话</span>
              <span>{{ order.contactPhone }}</span>
            </div>
            <div class="pay-summary__line">
              <span>{{ order.seatTypeLabel }}票 × {{ order.quantity }}</span>
              <span class="num">{{ formatMoney(order.totalAmount) }}</span>
            </div>
            <div class="pay-summary__total">
              <span>应付总额</span>
              <strong class="num">{{ formatMoney(order.totalAmount) }}</strong>
            </div>

            <div class="pay-summary__tips">
              <el-icon><InfoFilled /></el-icon>
              <span>支付成功后可在“我的订单”中查看行程或申请退票。</span>
            </div>
          </aside>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  ArrowRight,
  Calendar,
  Check,
  CircleCheck,
  Clock,
  InfoFilled,
  Lock,
  Right,
  Timer,
  Warning
} from '@element-plus/icons-vue'
import { orderApi } from '@/api'
import { PAYMENT_METHODS } from '@/constants'
import { formatDateCn, formatMoney, formatTime, maskIdCard } from '@/utils/format'

const route = useRoute()
const router = useRouter()

const loading = ref(true)
const error = ref('')
const order = ref(null)
const payMethod = ref('ALIPAY')
const paying = ref(false)
const now = ref(Date.now())
const refreshing = ref(false)
let timer = null

const remainSeconds = computed(() => {
  if (!order.value || order.value.status !== 'PENDING_PAYMENT' || !order.value.payDeadline) return 0
  const deadline = new Date(String(order.value.payDeadline).replace(' ', 'T')).getTime()
  return Math.max(0, Math.floor((deadline - now.value) / 1000))
})

const expired = computed(() => remainSeconds.value <= 0)

const countdownText = computed(() => {
  const total = remainSeconds.value
  const h = Math.floor(total / 3600)
  const m = Math.floor((total % 3600) / 60)
  const s = total % 60
  return [h, m, s].map((v) => String(v).padStart(2, '0')).join(':')
})

const stateTitle = computed(() => {
  if (!order.value) return ''
  const map = {
    PAID: '该订单已完成支付',
    CANCELLED: '该订单已取消',
    REFUNDED: '该订单已退票'
  }
  return map[order.value.status] || '订单状态已更新'
})

const stateDesc = computed(() => {
  if (!order.value) return ''
  if (order.value.status === 'PAID') return '无需重复支付，你可以前往订单详情查看车次与乘车人信息。'
  if (order.value.status === 'CANCELLED') return '订单已取消，占用的库存已释放，你可以重新选择车次预订。'
  if (order.value.status === 'REFUNDED') return '退票已完成，退款金额已按规则模拟原路退回。'
  return '请刷新订单详情查看最新状态。'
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

async function refreshAfterExpire() {
  if (refreshing.value) return
  refreshing.value = true
  try {
    await loadOrder(false)
  } finally {
    refreshing.value = false
  }
}

async function pay() {
  if (paying.value || expired.value || !order.value) return
  paying.value = true
  try {
    await orderApi.pay(order.value.id, { paymentMethod: payMethod.value })
    ElMessage.success('支付成功，祝您旅途愉快')
    router.replace({ name: 'orderDetail', params: { orderId: order.value.id }, query: { paid: '1' } })
  } catch (e) {
    if (e.status === 409 || e.status === 400) {
      await loadOrder(false)
    }
  } finally {
    paying.value = false
  }
}

async function cancelOrder() {
  if (!order.value) return
  try {
    await ElMessageBox.confirm('取消后订单占用的车票库存将立即释放，确认取消该订单吗？', '取消订单', {
      confirmButtonText: '确认取消',
      cancelButtonText: '再想想',
      type: 'warning'
    })
  } catch {
    return
  }
  try {
    await orderApi.cancel(order.value.id)
    ElMessage.success('订单已取消')
    router.replace('/orders')
  } catch {
    await loadOrder(false)
  }
}

onMounted(() => {
  loadOrder()
  timer = setInterval(() => {
    now.value = Date.now()
    if (order.value?.status === 'PENDING_PAYMENT' && remainSeconds.value <= 0) {
      refreshAfterExpire()
    }
  }, 1000)
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.pay-page {
  min-height: 70vh;
  background:
    radial-gradient(600px 280px at 10% 0%, rgba(21, 101, 224, 0.06), transparent 65%),
    var(--bg);
}

.pay-container {
  max-width: 1060px;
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

.pay-skeleton {
  padding: 28px;
}

.pay-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 56px 24px;
  text-align: center;
}

.pay-state__icon {
  display: grid;
  place-items: center;
  width: 80px;
  height: 80px;
  margin-bottom: 20px;
  border-radius: 26px;
  font-size: 38px;
  background: #eef2f7;
  color: var(--ink-500);
}

.pay-state__icon--paid {
  background: var(--success-soft);
  color: var(--success);
}

.pay-state__icon--pending_payment {
  background: var(--accent-soft);
  color: #c47a08;
}

.pay-state__icon--refunded {
  background: var(--violet-soft);
  color: var(--violet);
}

.pay-state h2 {
  font-size: 23px;
  color: var(--ink-900);
}

.pay-state p {
  max-width: 420px;
  margin: 8px 0 14px;
  color: var(--ink-500);
  font-size: 13.5px;
}

.pay-state__order {
  padding: 7px 14px;
  border-radius: 9px;
  background: var(--surface-soft);
  color: var(--ink-500);
  font-size: 12.5px;
}

.pay-state__actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  justify-content: center;
  margin-top: 24px;
}

.pay-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  flex-wrap: wrap;
  margin-bottom: 20px;
}

.pay-head h1 {
  font-size: 27px;
  line-height: 1.3;
  letter-spacing: -0.02em;
  color: var(--ink-900);
}

.pay-head p {
  margin-top: 5px;
  font-size: 13.5px;
  color: var(--ink-500);
}

.pay-timer {
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 10px 18px 10px 14px;
  border: 1px solid #f2d9ae;
  border-radius: 14px;
  background: #fff9ef;
  color: #a86204;
}

.pay-timer > .el-icon {
  font-size: 24px;
}

.pay-timer div {
  display: flex;
  flex-direction: column;
  line-height: 1.25;
}

.pay-timer small {
  font-size: 11px;
  color: #b07a2a;
}

.pay-timer strong {
  font-size: 21px;
  font-weight: 700;
  letter-spacing: 0.03em;
}

.pay-timer.is-urgent {
  border-color: #f4c1c6;
  background: #fff3f4;
  color: #c5303c;
}

.pay-timer.is-urgent small {
  color: #cc6770;
}

.pay-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 350px;
  gap: 20px;
  align-items: start;
}

.pay-main {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.cashier-card {
  padding: 26px 28px 24px;
}

.cashier-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  margin-bottom: 18px;
}

.cashier-card__head h2 {
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 17px;
  font-weight: 700;
  color: var(--ink-900);
}

.cashier-card__step {
  display: grid;
  place-items: center;
  width: 24px;
  height: 24px;
  border-radius: 8px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-size: 12px;
  font-weight: 700;
}

.cashier-card__tag {
  padding: 4px 10px;
  border-radius: 999px;
  background: #f1f5fa;
  color: var(--ink-500);
  font-size: 11.5px;
  font-weight: 500;
}

.pay-methods {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
}

.pay-method {
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 15px 12px;
  border: 1.5px solid var(--line);
  border-radius: 14px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  transition: all 0.18s ease;
}

.pay-method:hover {
  border-color: color-mix(in srgb, var(--method-color) 45%, #fff);
  transform: translateY(-1px);
}

.pay-method.active {
  border-color: var(--method-color);
  background: color-mix(in srgb, var(--method-color) 5%, #fff);
  box-shadow: 0 10px 22px color-mix(in srgb, var(--method-color) 14%, transparent);
}

.pay-method__mark {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 38px;
  height: 38px;
  border-radius: 12px;
  background: var(--method-color);
  color: #fff;
  font-size: 15px;
  font-weight: 700;
}

.pay-method__info {
  display: flex;
  flex-direction: column;
  line-height: 1.4;
  min-width: 0;
}

.pay-method__info strong {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink-900);
  white-space: nowrap;
}

.pay-method__info small {
  font-size: 10.5px;
  color: var(--ink-500);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.pay-method__check {
  position: absolute;
  top: 7px;
  right: 7px;
  display: grid;
  place-items: center;
  width: 17px;
  height: 17px;
  border-radius: 50%;
  background: var(--method-color);
  color: #fff;
  font-size: 10px;
  opacity: 0;
  transform: scale(0.6);
  transition: all 0.18s ease;
}

.pay-method.active .pay-method__check {
  opacity: 1;
  transform: scale(1);
}

.cashier-card__divider {
  height: 1px;
  margin: 24px 0 20px;
  background: var(--line);
}

.cashier-card__amount {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
}

.cashier-card__label {
  display: block;
  margin-bottom: 2px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.cashier-card__amount strong {
  font-size: 38px;
  line-height: 1.1;
  font-weight: 700;
  color: var(--primary-dark);
}

.cashier-card__count {
  padding-bottom: 5px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.pay-submit {
  width: 100%;
  height: 50px;
  margin-top: 20px;
  border-radius: 13px;
  font-size: 16px;
  letter-spacing: 0.02em;
}

.pay-submit .num {
  margin-left: 6px;
  font-size: 17px;
}

.pay-sub-actions {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  margin-top: 16px;
  font-size: 12.5px;
}

.pay-sub-actions > span {
  width: 1px;
  height: 11px;
  background: var(--line-strong);
}

.pay-text-btn {
  padding: 0;
  border: none;
  background: transparent;
  color: var(--ink-500);
  font-size: 12.5px;
  cursor: pointer;
}

.pay-text-btn:hover {
  color: var(--primary);
}

.pay-text-btn--danger:hover {
  color: var(--danger);
}

.pay-security {
  text-align: center;
  font-size: 12px;
  color: var(--ink-400);
}

.pay-security span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

/* 摘要 */
.pay-summary {
  position: sticky;
  top: 90px;
  padding: 22px 22px 20px;
}

.pay-summary__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.pay-summary__head h2 {
  font-size: 17px;
  font-weight: 700;
  color: var(--ink-900);
}

.pay-summary__order-no {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 8px 11px;
  border-radius: 10px;
  background: var(--surface-soft);
  font-size: 11.5px;
  color: var(--ink-500);
}

.pay-summary__order-no strong {
  font-weight: 600;
  color: var(--ink-700);
  font-size: 11px;
  overflow: hidden;
  text-overflow: ellipsis;
}

.pay-trip {
  margin-top: 14px;
  padding: 14px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: #fbfcfe;
}

.pay-trip__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 13px;
}

.pay-trip__train {
  display: flex;
  align-items: center;
  gap: 7px;
}

.pay-trip__train strong {
  font-size: 18px;
  font-weight: 700;
  color: var(--ink-900);
}

.pay-trip__price {
  font-size: 16px;
  font-weight: 700;
  color: var(--primary-dark);
}

.pay-trip__price small {
  font-family: var(--font-sans);
  font-size: 10.5px;
  font-weight: 500;
  color: var(--ink-400);
}

.pay-trip__route {
  display: flex;
  align-items: center;
  gap: 8px;
}

.pay-trip__route > div:first-child strong,
.pay-trip__right strong {
  display: block;
  font-size: 22px;
  line-height: 1.1;
  color: var(--ink-900);
}

.pay-trip__route span {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-600);
}

.pay-trip__right {
  text-align: right;
}

.pay-trip__line {
  flex: 1;
  display: flex;
  align-items: center;
  color: var(--primary);
  font-size: 12px;
}

.pay-trip__line i {
  flex: 1;
  height: 1px;
  background: repeating-linear-gradient(90deg, #b4ccf0 0 5px, transparent 5px 9px);
}

.pay-trip__date {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-top: 12px;
  padding-top: 10px;
  border-top: 1px dashed var(--line-strong);
  font-size: 11.5px;
  color: var(--ink-500);
}

.pay-passengers {
  margin-top: 16px;
}

.pay-summary__label {
  display: block;
  margin-bottom: 8px;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-500);
}

.pay-passenger {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 5px 0;
}

.pay-passenger__avatar {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  border-radius: 10px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-size: 12px;
  font-weight: 700;
}

.pay-passenger div {
  display: flex;
  flex-direction: column;
  line-height: 1.4;
}

.pay-passenger strong {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-800);
}

.pay-passenger small {
  font-size: 11px;
  color: var(--ink-400);
  letter-spacing: 0.03em;
}

.pay-summary__line {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  margin-top: 6px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.pay-summary__line:first-of-type {
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid var(--line);
}

.pay-summary__total {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: 12px;
  padding-top: 12px;
  border-top: 1px solid var(--line);
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-900);
}

.pay-summary__total strong {
  font-size: 25px;
  color: var(--primary-dark);
}

.pay-summary__tips {
  display: flex;
  gap: 6px;
  margin-top: 14px;
  padding: 10px 11px;
  border-radius: 10px;
  background: #f7faff;
  color: var(--ink-500);
  font-size: 11.5px;
  line-height: 1.6;
}

.pay-summary__tips .el-icon {
  flex-shrink: 0;
  margin-top: 2px;
  color: var(--primary);
}

@media (max-width: 960px) {
  .pay-layout {
    grid-template-columns: 1fr;
  }

  .pay-summary {
    position: static;
  }
}

@media (max-width: 640px) {
  .pay-methods {
    grid-template-columns: 1fr;
  }

  .cashier-card {
    padding: 20px 16px;
  }

  .pay-head h1 {
    font-size: 23px;
  }

  .pay-timer {
    width: 100%;
    justify-content: center;
  }
}
</style>
