<template>
  <div class="booking-page">
    <div class="container page-shell">
      <div class="breadcrumb">
        <router-link :to="{ name: 'search' }">车票查询</router-link>
        <el-icon><ArrowRight /></el-icon>
        <span>填写订单</span>
      </div>

      <div v-if="loading" class="booking-layout">
        <div class="card booking-skeleton"><el-skeleton :rows="8" animated /></div>
        <div class="card booking-skeleton"><el-skeleton :rows="6" animated /></div>
      </div>

      <div v-else-if="error || !schedule" class="card empty-state">
        <div class="empty-state__icon"><el-icon><Warning /></el-icon></div>
        <h3>车次信息加载失败</h3>
        <p>{{ error || '该发车计划不存在或已下架，请重新查询车票。' }}</p>
        <el-button type="primary" @click="router.push({ name: 'search' })">重新查询车票</el-button>
      </div>

      <template v-else>
        <div class="booking-title">
          <div>
            <h1>确认行程与乘车人</h1>
            <p>请核对车次信息并填写真实乘车人信息，提交后请在 30 分钟内完成支付。</p>
          </div>
          <div class="booking-title__date">
            <el-icon><Calendar /></el-icon>
            <span>{{ formatDateCn(schedule.departDatetime) }}</span>
          </div>
        </div>

        <div v-if="!schedule.bookable" class="booking-alert">
          <el-icon><WarningFilled /></el-icon>
          <span>该车次当前{{ schedule.status === 'OPEN' ? '已发车或余票不足' : schedule.statusLabel }}，暂不可预订，请返回查询其他车次。</span>
        </div>

        <div class="booking-layout">
          <div class="booking-main">
            <!-- 行程卡片 -->
            <section class="card trip-card">
              <div class="trip-card__head">
                <div class="trip-card__train">
                  <span class="trip-card__no num">{{ schedule.trainNo }}</span>
                  <span class="type-badge">{{ schedule.trainTypeLabel }}</span>
                  <span class="trip-card__seat">{{ SEAT_TYPE_MAP[selectedInventory?.seatType]?.label || selectedInventory?.seatTypeLabel || '—' }}</span>
                </div>
                <span class="trip-card__hint">全程直达 · 模拟运行图</span>
              </div>
              <div class="trip-route">
                <div class="trip-route__station">
                  <strong class="num">{{ formatTime(schedule.departDatetime) }}</strong>
                  <span>{{ schedule.startStationName }}</span>
                  <small>{{ formatMonthDay(schedule.departDatetime) }} {{ weekday(schedule.departDatetime) }} 发车</small>
                </div>
                <div class="trip-route__middle">
                  <span class="trip-route__duration">{{ formatDuration(schedule.durationMinutes) }}</span>
                  <div class="trip-route__line"><i></i><b></b><el-icon><Right /></el-icon></div>
                  <span class="trip-route__tag">直达</span>
                </div>
                <div class="trip-route__station trip-route__station--right">
                  <strong class="num">
                    {{ formatTime(schedule.arriveDatetime) }}
                    <sup v-if="arrivalOffset(schedule.departDatetime, schedule.arriveDatetime) > 0">+{{ arrivalOffset(schedule.departDatetime, schedule.arriveDatetime) }}天</sup>
                  </strong>
                  <span>{{ schedule.endStationName }}</span>
                  <small>{{ formatMonthDay(schedule.arriveDatetime) }} {{ weekday(schedule.arriveDatetime) }} 到达</small>
                </div>
              </div>
            </section>

            <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="booking-form" @submit.prevent="submitOrder">
              <!-- 乘车人 -->
              <section class="card passenger-card">
                <div class="card-head">
                  <div>
                    <h2>乘车人信息</h2>
                    <p>车票为实名制（模拟），请确保姓名与身份证号一致，每单最多 4 人。</p>
                  </div>
                  <span class="passenger-count"><b class="num">{{ form.passengers.length }}</b> / 4</span>
                </div>

                <div class="passenger-list">
                  <div v-for="(passenger, index) in form.passengers" :key="passenger.key" class="passenger-item">
                    <div class="passenger-item__head">
                      <span class="passenger-item__index">乘车人 {{ index + 1 }}</span>
                      <button
                        v-if="form.passengers.length > 1"
                        type="button"
                        class="passenger-item__remove"
                        @click="removePassenger(index)"
                      >
                        <el-icon><Delete /></el-icon> 移除
                      </button>
                    </div>
                    <div class="passenger-item__fields">
                      <el-form-item
                        label="姓名"
                        :prop="`passengers.${index}.passengerName`"
                        :rules="nameRules"
                      >
                        <el-input
                          v-model="passenger.passengerName"
                          size="large"
                          maxlength="50"
                          placeholder="请输入乘车人真实姓名"
                          :prefix-icon="User"
                          clearable
                        />
                      </el-form-item>
                      <el-form-item
                        label="身份证号"
                        :prop="`passengers.${index}.idCard`"
                        :rules="idCardRules"
                      >
                        <el-input
                          v-model="passenger.idCard"
                          size="large"
                          maxlength="18"
                          placeholder="请输入 18 位居民身份证号"
                          :prefix-icon="Postcard"
                          clearable
                        />
                      </el-form-item>
                    </div>
                  </div>
                </div>

                <button
                  type="button"
                  class="add-passenger"
                  :disabled="form.passengers.length >= 4"
                  @click="addPassenger"
                >
                  <el-icon><Plus /></el-icon>
                  {{ form.passengers.length >= 4 ? '已达到每单 4 人上限' : '添加乘车人' }}
                </button>
              </section>

              <!-- 联系方式 -->
              <section class="card contact-card">
                <div class="card-head">
                  <div>
                    <h2>联系方式</h2>
                    <p>用于接收订单状态通知（本系统为模拟通知，不会发送真实短信）。</p>
                  </div>
                </div>
                <el-form-item label="手机号码" prop="contactPhone" class="contact-field">
                  <el-input
                    v-model="form.contactPhone"
                    size="large"
                    maxlength="11"
                    placeholder="请输入 11 位手机号码"
                    :prefix-icon="Iphone"
                    clearable
                  />
                </el-form-item>
              </section>
            </el-form>

            <div class="booking-notice card">
              <span class="booking-notice__icon"><el-icon><InfoFilled /></el-icon></span>
              <div>
                <strong>购票须知</strong>
                <p>提交订单后系统将为你锁定对应席别库存，请在 30 分钟内完成模拟支付；超过支付时限订单将自动取消并释放库存。退票手续费根据距发车时间按 5% / 10% / 20% 阶梯收取，距发车不足 2 小时或已发车不支持退票。</p>
              </div>
            </div>
          </div>

          <!-- 订单摘要 -->
          <aside class="booking-aside">
            <div class="card summary-card">
              <div class="summary-card__head">
                <h2>订单摘要</h2>
                <span class="summary-card__trip">{{ schedule.startStationName }} → {{ schedule.endStationName }}</span>
              </div>

              <div class="summary-seats">
                <span class="summary-label">选择席别</span>
                <div class="summary-seat-list">
                  <button
                    v-for="seat in schedule.inventories"
                    :key="seat.id"
                    type="button"
                    class="summary-seat"
                    :class="{ active: selectedInventoryId === seat.id, 'is-soldout': seat.availableStock <= 0 }"
                    :disabled="seat.availableStock <= 0 || !schedule.bookable"
                    @click="selectInventory(seat)"
                  >
                    <span class="summary-seat__left">
                      <strong>{{ seat.seatTypeLabel || SEAT_TYPE_MAP[seat.seatType]?.label }}</strong>
                      <small>{{ seat.availableStock > 0 ? `余票 ${seat.availableStock} 张` : '已售罄' }}</small>
                    </span>
                    <span class="summary-seat__price num">¥{{ Number(seat.price).toFixed(2) }}</span>
                  </button>
                </div>
              </div>

              <div class="summary-divider"></div>

              <div class="summary-line">
                <span>票面单价</span>
                <strong class="num">{{ selectedInventory ? formatMoney(selectedInventory.price) : '—' }}</strong>
              </div>
              <div class="summary-line">
                <span>乘车人数</span>
                <strong class="num">× {{ form.passengers.length }}</strong>
              </div>
              <div class="summary-total">
                <span>应付总额</span>
                <strong class="num">{{ formatMoney(totalAmount) }}</strong>
              </div>

              <el-button
                type="primary"
                size="large"
                class="summary-submit"
                :loading="submitting"
                :disabled="!canBook"
                @click="submitOrder"
              >
                {{ canBook ? '提交订单' : '当前不可预订' }}
              </el-button>
              <p class="summary-note">
                <el-icon><Lock /></el-icon>
                提交即表示同意购票须知，订单将在 30 分钟内保留库存
              </p>

              <div class="summary-policy">
                <span class="summary-policy__title">退票手续费</span>
                <div v-for="item in REFUND_POLICY" :key="item.label" class="summary-policy__row">
                  <span>{{ item.label }}</span>
                  <b>{{ item.rate }}</b>
                </div>
              </div>
            </div>
          </aside>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowRight,
  Calendar,
  Delete,
  InfoFilled,
  Iphone,
  Lock,
  Plus,
  Postcard,
  Right,
  User,
  Warning,
  WarningFilled
} from '@element-plus/icons-vue'
import { orderApi, ticketApi } from '@/api'
import { REFUND_POLICY, SEAT_TYPE_MAP } from '@/constants'
import { useAuthStore } from '@/stores/auth'
import {
  arrivalOffset,
  formatDateCn,
  formatDuration,
  formatMoney,
  formatMonthDay,
  formatTime,
  weekday
} from '@/utils/format'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const loading = ref(true)
const error = ref('')
const submitting = ref(false)
const schedule = ref(null)
const selectedInventoryId = ref(null)
const formRef = ref()
let passengerSeed = 0

function newPassenger(name = '', idCard = '') {
  passengerSeed += 1
  return { key: `p-${passengerSeed}`, passengerName: name, idCard }
}

const form = reactive({
  contactPhone: auth.user?.phone || '',
  passengers: [newPassenger(auth.user?.realName || '')]
})

const nameRules = [
  { required: true, message: '请输入乘车人姓名', trigger: 'blur' },
  { max: 50, message: '姓名不能超过 50 个字符', trigger: 'blur' }
]
const idCardRules = [
  { required: true, message: '请输入身份证号', trigger: 'blur' },
  {
    pattern: /^[1-9]\d{5}(19|20)\d{2}(0[1-9]|1[0-2])(0[1-9]|[12]\d|3[01])\d{3}[\dXx]$/,
    message: '身份证号格式不正确，请输入 18 位居民身份证号',
    trigger: 'blur'
  }
]
const rules = {
  contactPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^1[3-9]\d{9}$/, message: '手机号格式不正确', trigger: 'blur' }
  ]
}

const selectedInventory = computed(
  () => schedule.value?.inventories.find((item) => item.id === selectedInventoryId.value) || null
)

const totalAmount = computed(() => {
  if (!selectedInventory.value) return 0
  return Number(selectedInventory.value.price) * form.passengers.length
})

const canBook = computed(
  () => Boolean(schedule.value?.bookable && selectedInventory.value && selectedInventory.value.availableStock > 0)
)

function addPassenger() {
  if (form.passengers.length >= 4) return
  form.passengers.push(newPassenger())
}

function removePassenger(index) {
  if (form.passengers.length <= 1) return
  form.passengers.splice(index, 1)
}

function selectInventory(seat) {
  if (seat.availableStock <= 0 || !schedule.value?.bookable) return
  if (form.passengers.length > seat.availableStock) {
    ElMessage.warning(`该席别仅剩 ${seat.availableStock} 张，请减少乘车人数或选择其他席别`)
    return
  }
  selectedInventoryId.value = seat.id
}

async function loadSchedule() {
  loading.value = true
  error.value = ''
  try {
    const data = await ticketApi.detail(route.params.scheduleId)
    schedule.value = data
    const requestedId = Number(route.query.inventoryId)
    const requested = data.inventories.find((item) => item.id === requestedId)
    const availableSeats = data.inventories.filter((item) => item.availableStock > 0)
    if (requested && requested.availableStock > 0) {
      selectedInventoryId.value = requested.id
    } else if (availableSeats.length) {
      selectedInventoryId.value = availableSeats[0].id
      if (requested && requested.availableStock <= 0) {
        ElMessage.info('原所选席别已售罄，已为你切换至其他有票席别')
      }
    } else {
      selectedInventoryId.value = requested?.id ?? data.inventories[0]?.id ?? null
    }
    if (data.inventories.length === 0) {
      error.value = '该车次暂未配置可售席别'
    }
  } catch (e) {
    error.value = e.message || '车次信息加载失败'
  } finally {
    loading.value = false
  }
}

async function submitOrder() {
  if (submitting.value) return
  if (!canBook.value || !selectedInventory.value) {
    ElMessage.warning('当前车次或席别不可预订，请重新选择')
    return
  }
  try {
    await formRef.value.validate()
  } catch {
    ElMessage.warning('请完善乘车人与联系方式信息')
    return
  }
  const seen = new Set()
  for (const passenger of form.passengers) {
    const idCard = passenger.idCard.trim().toUpperCase()
    if (seen.has(idCard)) {
      ElMessage.warning('同一订单中不能包含重复乘车人')
      return
    }
    seen.add(idCard)
  }
  if (form.passengers.length > selectedInventory.value.availableStock) {
    ElMessage.warning(`所选席别仅剩 ${selectedInventory.value.availableStock} 张，请调整乘车人数或更换席别`)
    await loadSchedule()
    return
  }

  submitting.value = true
  try {
    const order = await orderApi.create({
      scheduleId: schedule.value.id,
      inventoryId: selectedInventory.value.id,
      contactPhone: form.contactPhone.trim(),
      passengers: form.passengers.map((p) => ({
        passengerName: p.passengerName.trim(),
        idCard: p.idCard.trim().toUpperCase()
      }))
    })
    ElMessage.success('订单创建成功，请尽快完成支付')
    router.push({ name: 'pay', params: { orderId: order.id } })
  } catch (e) {
    // 若因余票不足失败，刷新最新余票信息
    if (e.status === 409) loadSchedule()
  } finally {
    submitting.value = false
  }
}

onMounted(loadSchedule)
</script>

<style scoped>
.booking-page {
  min-height: 70vh;
  background:
    radial-gradient(600px 280px at 90% 0%, rgba(21, 101, 224, 0.06), transparent 65%),
    var(--bg);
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

.booking-title {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 18px;
  flex-wrap: wrap;
  margin-bottom: 20px;
}

.booking-title h1 {
  font-size: 27px;
  line-height: 1.3;
  letter-spacing: -0.02em;
  color: var(--ink-900);
}

.booking-title p {
  margin-top: 5px;
  font-size: 13.5px;
  color: var(--ink-500);
}

.booking-title__date {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  padding: 8px 14px;
  border-radius: 11px;
  background: #fff;
  border: 1px solid var(--line);
  color: var(--ink-700);
  font-size: 13px;
  font-weight: 600;
}

.booking-alert {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  margin-bottom: 16px;
  border: 1px solid #f6d7a5;
  border-radius: 13px;
  background: #fff8ec;
  color: #9a5b05;
  font-size: 13px;
  font-weight: 500;
}

.booking-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 350px;
  gap: 20px;
  align-items: start;
}

.booking-main {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

.booking-skeleton {
  padding: 26px;
}

/* 行程卡片 */
.trip-card {
  position: relative;
  padding: 24px 26px 26px;
  overflow: hidden;
}

.trip-card::after {
  content: '';
  position: absolute;
  right: -60px;
  top: -70px;
  width: 190px;
  height: 190px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(21, 101, 224, 0.08), transparent 68%);
  pointer-events: none;
}

.trip-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 24px;
}

.trip-card__train {
  display: flex;
  align-items: center;
  gap: 8px;
}

.trip-card__no {
  font-size: 23px;
  font-weight: 700;
  color: var(--ink-900);
  line-height: 1;
}

.trip-card__seat {
  padding: 3px 9px;
  border-radius: 7px;
  background: #f1f5fa;
  color: var(--ink-600);
  font-size: 12px;
  font-weight: 600;
}

.trip-card__hint {
  font-size: 12px;
  color: var(--ink-400);
}

.trip-route {
  display: flex;
  align-items: center;
  gap: 16px;
}

.trip-route__station {
  min-width: 110px;
}

.trip-route__station--right {
  text-align: right;
}

.trip-route__station strong {
  display: block;
  font-size: 34px;
  line-height: 1.1;
  font-weight: 700;
  color: var(--ink-900);
}

.trip-route__station strong sup {
  margin-left: 2px;
  font-family: var(--font-sans);
  font-size: 11px;
  font-weight: 600;
  color: var(--primary);
  vertical-align: super;
}

.trip-route__station span {
  display: block;
  margin-top: 8px;
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-800);
}

.trip-route__station small {
  display: block;
  margin-top: 2px;
  font-size: 12px;
  color: var(--ink-400);
}

.trip-route__middle {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
  min-width: 100px;
}

.trip-route__duration {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--ink-600);
}

.trip-route__line {
  display: flex;
  align-items: center;
  width: 100%;
  color: var(--primary);
  font-size: 14px;
}

.trip-route__line i {
  width: 8px;
  height: 8px;
  border: 2px solid var(--primary);
  border-radius: 50%;
}

.trip-route__line b {
  flex: 1;
  height: 2px;
  margin: 0 4px;
  background: repeating-linear-gradient(90deg, #9dc0f2 0 6px, transparent 6px 11px);
}

.trip-route__tag {
  font-size: 11px;
  color: var(--ink-400);
}

/* 表单卡片 */
.passenger-card,
.contact-card {
  padding: 22px 26px 24px;
}

.card-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.card-head h2 {
  font-size: 17px;
  font-weight: 700;
  color: var(--ink-900);
}

.card-head p {
  margin-top: 4px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.passenger-count {
  flex-shrink: 0;
  padding: 4px 10px;
  border-radius: 999px;
  background: var(--primary-soft);
  color: var(--ink-600);
  font-size: 12px;
}

.passenger-count b {
  color: var(--primary-dark);
  font-size: 14px;
}

.passenger-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.passenger-item {
  padding: 14px 16px 2px;
  border: 1px solid var(--line);
  border-radius: 14px;
  background: #fbfcfe;
  transition: border-color 0.18s ease, box-shadow 0.18s ease;
}

.passenger-item:focus-within {
  border-color: #b8cff2;
  box-shadow: 0 0 0 3px rgba(21, 101, 224, 0.06);
}

.passenger-item__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.passenger-item__index {
  font-size: 12.5px;
  font-weight: 700;
  color: var(--ink-700);
}

.passenger-item__remove {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  padding: 0;
  border: none;
  background: transparent;
  color: var(--ink-400);
  font-size: 12px;
  cursor: pointer;
  transition: color 0.16s ease;
}

.passenger-item__remove:hover {
  color: var(--danger);
}

.passenger-item__fields {
  display: grid;
  grid-template-columns: 1fr 1.4fr;
  gap: 0 16px;
}

.passenger-item__fields :deep(.el-form-item) {
  margin-bottom: 14px;
}

.passenger-item__fields :deep(.el-form-item__label) {
  padding-bottom: 4px;
  font-size: 12px;
  line-height: 1.4;
}

.passenger-item__fields :deep(.el-input__wrapper),
.contact-field :deep(.el-input__wrapper) {
  min-height: 42px;
  background: #fff;
}

.add-passenger {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  width: 100%;
  height: 42px;
  margin-top: 14px;
  border: 1px dashed #bdd2f0;
  border-radius: 12px;
  background: #f8fbff;
  color: var(--primary);
  font-size: 13.5px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.18s ease;
}

.add-passenger:hover:not(:disabled) {
  border-color: var(--primary);
  background: var(--primary-soft);
}

.add-passenger:disabled {
  border-color: var(--line);
  background: #f8fafd;
  color: var(--ink-400);
  cursor: not-allowed;
}

.contact-card .card-head {
  margin-bottom: 14px;
}

.contact-field {
  max-width: 360px;
  margin-bottom: 0;
}

.contact-field :deep(.el-form-item__label) {
  padding-bottom: 4px;
  font-size: 12px;
  line-height: 1.4;
}

.booking-notice {
  display: flex;
  gap: 12px;
  padding: 16px 18px;
  border-color: #d9e7fb;
  background: #f7faff;
  box-shadow: none;
}

.booking-notice__icon {
  flex-shrink: 0;
  margin-top: 1px;
  color: var(--primary);
  font-size: 17px;
}

.booking-notice strong {
  display: block;
  margin-bottom: 3px;
  font-size: 13px;
  color: var(--ink-800);
}

.booking-notice p {
  font-size: 12.5px;
  line-height: 1.8;
  color: var(--ink-500);
}

/* 订单摘要 */
.booking-aside {
  position: sticky;
  top: 90px;
}

.summary-card {
  padding: 22px 22px 20px;
}

.summary-card__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 18px;
}

.summary-card__head h2 {
  font-size: 17px;
  font-weight: 700;
  color: var(--ink-900);
}

.summary-card__trip {
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-500);
}

.summary-label {
  display: block;
  margin-bottom: 8px;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-500);
}

.summary-seat-list {
  display: flex;
  flex-direction: column;
  gap: 7px;
}

.summary-seat {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  padding: 9px 12px;
  border: 1px solid var(--line);
  border-radius: 11px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  transition: all 0.16s ease;
}

.summary-seat:hover:not(:disabled) {
  border-color: #b3ccf2;
}

.summary-seat.active {
  border-color: var(--primary);
  background: var(--primary-soft);
  box-shadow: 0 0 0 3px rgba(21, 101, 224, 0.07);
}

.summary-seat.is-soldout {
  opacity: 0.55;
  cursor: not-allowed;
  background: #f8fafc;
}

.summary-seat__left {
  display: flex;
  flex-direction: column;
  line-height: 1.4;
}

.summary-seat__left strong {
  font-size: 13px;
  font-weight: 700;
  color: var(--ink-800);
}

.summary-seat__left small {
  font-size: 11px;
  color: var(--ink-500);
}

.summary-seat__price {
  font-size: 16px;
  font-weight: 700;
  color: var(--primary-dark);
}

.summary-divider {
  height: 1px;
  margin: 18px 0 12px;
  background: repeating-linear-gradient(90deg, var(--line-strong) 0 6px, transparent 6px 11px);
}

.summary-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 5px 0;
  font-size: 13px;
  color: var(--ink-500);
}

.summary-line strong {
  font-weight: 600;
  color: var(--ink-800);
}

.summary-total {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-top: 10px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
}

.summary-total span {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-900);
}

.summary-total strong {
  font-size: 30px;
  line-height: 1;
  font-weight: 700;
  color: var(--primary-dark);
}

.summary-submit {
  width: 100%;
  height: 48px;
  margin-top: 18px;
  border-radius: 12px;
  font-size: 15px;
}

.summary-note {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 5px;
  margin-top: 10px;
  font-size: 11px;
  color: var(--ink-400);
  text-align: center;
}

.summary-policy {
  margin-top: 18px;
  padding: 12px 13px;
  border-radius: 12px;
  background: #fafcff;
  border: 1px solid var(--line);
}

.summary-policy__title {
  display: block;
  margin-bottom: 6px;
  font-size: 11.5px;
  font-weight: 700;
  color: var(--ink-600);
}

.summary-policy__row {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  padding: 2px 0;
  font-size: 11.5px;
  color: var(--ink-500);
}

.summary-policy__row b {
  color: var(--ink-700);
  font-weight: 600;
  white-space: nowrap;
}

@media (max-width: 1000px) {
  .booking-layout {
    grid-template-columns: 1fr;
  }

  .booking-aside {
    position: static;
  }
}

@media (max-width: 640px) {
  .booking-title h1 {
    font-size: 23px;
  }

  .trip-card,
  .passenger-card,
  .contact-card {
    padding: 18px 16px;
  }

  .trip-route__station strong {
    font-size: 27px;
  }

  .trip-route__station {
    min-width: 78px;
  }

  .passenger-item__fields {
    grid-template-columns: 1fr;
  }

  .trip-card__hint {
    display: none;
  }
}
</style>
