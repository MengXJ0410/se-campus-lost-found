<template>
  <span class="badge" :class="`badge--${info.tone}`">{{ info.label }}</span>
</template>

<script setup>
import { computed } from 'vue'
import { CLAIM_STATUS, POST_STATUS } from '@/constants'

const props = defineProps({
  status: { type: String, required: true },
  kind: { type: String, default: 'post' }
})

const info = computed(() => {
  const map = props.kind === 'claim' ? CLAIM_STATUS : POST_STATUS
  return map[props.status] || { label: props.status, tone: 'muted' }
})
</script>
