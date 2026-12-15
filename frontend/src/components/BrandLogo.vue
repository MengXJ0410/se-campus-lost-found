<template>
  <router-link :to="to" class="brand" :class="{ 'brand--light': light }" aria-label="轨行票务首页">
    <span class="brand__mark">
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path d="M7.2 3h9.6A3.2 3.2 0 0 1 20 6.2v7.3a3.2 3.2 0 0 1-3.2 3.2H7.2A3.2 3.2 0 0 1 4 13.5V6.2A3.2 3.2 0 0 1 7.2 3Z" fill="currentColor" />
        <path d="M6.4 8.3h11.2" stroke="var(--brand-cut, #1565e0)" stroke-width="1.5" stroke-linecap="round" />
        <circle cx="8.4" cy="12.1" r="1.15" fill="var(--brand-cut, #1565e0)" />
        <circle cx="15.6" cy="12.1" r="1.15" fill="var(--brand-cut, #1565e0)" />
        <path d="m8 19 2-2.3M16 19l-2-2.3M5 21h14" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
      </svg>
    </span>
    <span class="brand__text">
      <strong>轨行票务</strong>
      <small>RAILGO TICKETING</small>
    </span>
  </router-link>
</template>

<script setup>
defineProps({
  light: { type: Boolean, default: false },
  to: { type: String, default: '/' }
})
</script>

<style scoped>
.brand {
  display: inline-flex;
  align-items: center;
  gap: 11px;
  flex-shrink: 0;
}

.brand__mark {
  display: grid;
  place-items: center;
  width: 40px;
  height: 40px;
  border-radius: 13px;
  color: #fff;
  background: linear-gradient(145deg, #2d7cf3 0%, #1565e0 55%, #0b3f9e 100%);
  box-shadow: 0 8px 18px rgba(21, 101, 224, 0.28);
}

.brand__mark svg {
  width: 25px;
  height: 25px;
}

.brand__text {
  display: flex;
  flex-direction: column;
  line-height: 1.15;
}

.brand__text strong {
  font-size: 18px;
  font-weight: 800;
  letter-spacing: 0.04em;
  color: var(--ink-900);
}

.brand__text small {
  margin-top: 2px;
  font-size: 9px;
  font-weight: 600;
  letter-spacing: 0.17em;
  color: var(--ink-400);
}

.brand--light .brand__text strong {
  color: #fff;
}

.brand--light .brand__text small {
  color: rgba(255, 255, 255, 0.5);
}

.brand--light .brand__mark {
  background: linear-gradient(145deg, #4b95ff, #1a6df0);
  box-shadow: 0 8px 22px rgba(0, 0, 0, 0.25);
}
</style>
