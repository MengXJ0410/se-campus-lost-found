<template>
  <router-link :to="to" class="brand" :class="{ 'brand--light': light }" aria-label="量寻失物招领首页">
    <span class="brand__mark">
      <svg viewBox="0 0 24 24" aria-hidden="true">
        <path d="M12 2.6a7.1 7.1 0 0 0-7.1 7.1c0 5.4 7.1 11.3 7.1 11.3s7.1-5.9 7.1-11.3A7.1 7.1 0 0 0 12 2.6Z" fill="currentColor" />
        <circle cx="12" cy="9.7" r="2.75" fill="var(--brand-cut, #0f8f7a)" />
        <path d="M12 13.1c-2 0-3.5 1.1-3.5 2.4 0 .3.3.5.6.5h5.8c.3 0 .6-.2.6-.5 0-1.3-1.5-2.4-3.5-2.4Z" fill="var(--brand-cut, #0f8f7a)" opacity=".9" />
      </svg>
    </span>
    <span class="brand__text">
      <strong>量寻失物招领</strong>
      <small>LIANGXUN LOST &amp; FOUND</small>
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
  background: linear-gradient(145deg, #2bc39a 0%, #10957f 55%, #0b6f7c 100%);
  box-shadow: 0 8px 18px rgba(16, 149, 127, 0.3);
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
  font-size: 17.5px;
  font-weight: 800;
  letter-spacing: 0.03em;
  color: var(--ink-900);
  white-space: nowrap;
}

.brand__text small {
  margin-top: 2px;
  font-size: 8.5px;
  font-weight: 600;
  letter-spacing: 0.14em;
  color: var(--ink-400);
  white-space: nowrap;
}

.brand--light .brand__text strong {
  color: #fff;
}

.brand--light .brand__text small {
  color: rgba(255, 255, 255, 0.5);
}

.brand--light .brand__mark {
  background: linear-gradient(145deg, #39d3aa, #10957f);
  box-shadow: 0 8px 22px rgba(0, 0, 0, 0.25);
}
</style>
