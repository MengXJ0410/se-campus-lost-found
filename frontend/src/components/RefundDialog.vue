<template>
  <el-dialog v-model="visible" title="申请退票" width="540px" :close-on-click-modal="false" destroy-on-close>
    <div v-if="loading" class="refund-loading">
      <el-skeleton :rows="5" animated />
    </div>

    <template v-else-if="preview">
      <div class="refund-trip">
        <div class="refund-trip__main">
          <span class="type-badge">{{ order?.trainNo }}</span>
          <strong>{{ order?.startStationName }} → {{ order?.endStationName }}</strong>
        </div>
        <div class="refund-trip__sub">
          {{ formatDateCn(order?.departDatetime) }} {{ formatTime(order?.departDatetime) }} 发车 ·
          {{ order?.seatTypeLabel }} × {{ order?.quantity }} 张
        </div>
      </div>

      <template v-if="preview.refundable">
        <div class="refund-amount-card">
          <div class="refund-amount-card__label">预计退款金额</div>
          <div class="refund-amount-card__value num">{{ formatMoney(preview.refundAmount) }}</div>
          <div class="refund-amount-card__note">{{ preview.message }}</div>
        </div>

        <dl class="refund-breakdown">
          <div>
            <dt>票面总额</dt>
            <dd class="num">{{ formatMoney(preview.totalAmount) }}</dd>
          </div>
          <div>
            <dt>退票手续费（{{ ratePercent }}）</dt>
            <dd class="num text-danger">-{{ formatMoney(preview.feeAmount) }}</dd>
          </div>
          <div class="refund-breakdown__total">
            <dt>实际退款（模拟原路退回）</dt>
            <dd class="num">{{ formatMoney(preview.refundAmount) }}</dd>
          </div>
        </dl>

        <div class="refund-policy">
          <span class="refund-policy__title">退票手续费规则</span>
          <div class="refund-policy__grid">
            <span v-for="item in REFUND_POLICY" :key="item.label">{{ item.label }} <b>{{ item.rate }}</b></span>
          </div>
        </div>

        <el-form label-position="top" class="refund-form" @submit.prevent>
          <el-form-item label="退票原因（选填）">
            <el-input
              v-model="reason"
              type="textarea"
              :rows="2"
              maxlength="200"
              show-word-limit
              placeholder="例如：行程变更、临时有事等"
            />
          </el-form-item>
        </el-form>
      </template>

      <div v-else class="refund-unavailable">
        <div class="refund-unavailable__icon">!</div>
        <h4>当前订单暂不可退票</h4>
        <p>{{ preview.message }}</p>
        <div class="refund-unavailable__amount">
          订单金额 <b class="num">{{ formatMoney(order?.totalAmount) }}</b>
        </div>
      </div>
    </template>

    <template #footer>
      <div class="refund-footer">
        <el-button @click="visible = false">{{ preview?.refundable ? '再想想' : '知道了' }}</el-button>
        <el-button
          v-if="preview?.refundable"
          type="primary"
          :loading="submitting"
          @click="submitRefund"
        >
          确认退票
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { orderApi } from '@/api'
import { REFUND_POLICY } from '@/constants'
import { formatDateCn, formatMoney, formatTime } from '@/utils/format'

const props = defineProps({
  modelValue: { type: Boolean, default: false },
  order: { type: Object, default: null }
})
const emit = defineEmits(['update:modelValue', 'refunded'])

const visible = computed({
  get: () => props.modelValue,
  set: (value) => emit('update:modelValue', value)
})

const loading = ref(false)
const submitting = ref(false)
const preview = ref(null)
const reason = ref('')

const ratePercent = computed(() => {
  if (preview.value?.feeRate === null || preview.value?.feeRate === undefined) return '—'
  return `${(Number(preview.value.feeRate) * 100).toFixed(0)}%`
})

async function loadPreview() {
  if (!props.order?.id) return
  loading.value = true
  preview.value = null
  reason.value = ''
  try {
    preview.value = await orderApi.refundPreview(props.order.id)
  } catch {
    visible.value = false
  } finally {
    loading.value = false
  }
}

async function submitRefund() {
  if (!props.order?.id) return
  submitting.value = true
  try {
    const updated = await orderApi.refund(props.order.id, { reason: reason.value.trim() || undefined })
    ElMessage.success(`退票成功，已模拟退款 ${formatMoney(updated.refundAmount)}`)
    emit('refunded', updated)
    visible.value = false
  } finally {
    submitting.value = false
  }
}

watch(
  () => [props.modelValue, props.order?.id],
  ([open]) => {
    if (open) loadPreview()
  },
  { immediate: true }
)
</script>

<style scoped>
.refund-trip {
  padding: 14px 16px;
  margin-bottom: 16px;
  border-radius: 14px;
  background: var(--surface-soft);
  border: 1px solid var(--line);
}

.refund-trip__main {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 15px;
  color: var(--ink-900);
}

.refund-trip__sub {
  margin-top: 5px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.refund-amount-card {
  padding: 18px 20px;
  border-radius: 16px;
  background: linear-gradient(135deg, #eef5ff 0%, #f7faff 100%);
  border: 1px solid #d7e6fd;
  text-align: center;
}

.refund-amount-card__label {
  font-size: 12.5px;
  color: var(--ink-600);
}

.refund-amount-card__value {
  margin: 4px 0 2px;
  font-size: 32px;
  font-weight: 700;
  color: var(--primary-dark);
}

.refund-amount-card__note {
  font-size: 12.5px;
  color: var(--ink-500);
}

.refund-breakdown {
  margin: 16px 0 0;
  padding: 0 4px;
}

.refund-breakdown > div {
  display: flex;
  justify-content: space-between;
  gap: 16px;
  padding: 7px 0;
  font-size: 13.5px;
}

.refund-breakdown dt {
  color: var(--ink-600);
}

.refund-breakdown dd {
  margin: 0;
  font-weight: 600;
  color: var(--ink-900);
}

.refund-breakdown__total {
  margin-top: 6px;
  padding-top: 12px !important;
  border-top: 1px dashed var(--line-strong);
}

.refund-breakdown__total dd {
  font-size: 19px;
  color: var(--primary-dark);
}

.refund-policy {
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 12px;
  background: #fbfcfe;
  border: 1px solid var(--line);
}

.refund-policy__title {
  display: block;
  margin-bottom: 7px;
  font-size: 12px;
  font-weight: 700;
  color: var(--ink-600);
}

.refund-policy__grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 5px 14px;
  font-size: 12px;
  color: var(--ink-500);
}

.refund-policy__grid b {
  color: var(--ink-700);
  font-weight: 600;
}

.refund-form {
  margin-top: 16px;
}

.refund-form :deep(.el-form-item) {
  margin-bottom: 0;
}

.refund-unavailable {
  padding: 16px 12px 8px;
  text-align: center;
}

.refund-unavailable__icon {
  display: grid;
  place-items: center;
  width: 48px;
  height: 48px;
  margin: 0 auto 12px;
  border-radius: 50%;
  background: var(--accent-soft);
  color: #c67806;
  font-size: 22px;
  font-weight: 800;
}

.refund-unavailable h4 {
  font-size: 16px;
  color: var(--ink-900);
}

.refund-unavailable p {
  margin: 6px 0 14px;
  color: var(--ink-500);
  font-size: 13px;
}

.refund-unavailable__amount {
  display: inline-flex;
  gap: 8px;
  padding: 8px 16px;
  border-radius: 10px;
  background: var(--surface-soft);
  color: var(--ink-600);
  font-size: 13px;
}

.refund-unavailable__amount b {
  color: var(--ink-900);
}

.refund-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
