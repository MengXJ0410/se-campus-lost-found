<template>
  <span class="badge" :class="`badge--${info.tone}`">{{ info.label }}</span>
</template>

<script setup>
import { computed } from 'vue'
import { ORDER_STATUS, SCHEDULE_STATUS } from '@/constants'

const props = defineProps({
  status: { type: String, required: true },
  kind: { type: String, default: 'order' }
})

const info = computed(() => {
  const map = props.kind === 'schedule' ? SCHEDULE_STATUS : ORDER_STATUS
  return map[props.status] || { label: props.status, tone: 'muted' }
})
</script>
