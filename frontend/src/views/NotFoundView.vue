<template>
  <div class="notfound-page">
    <div class="notfound-card">
      <BrandLogo />
      <div class="notfound-visual">
        <span class="notfound-code num">404</span>
        <div class="notfound-track"></div>
        <span class="notfound-pin">
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <path d="M12 2.6a7.1 7.1 0 0 0-7.1 7.1c0 5.4 7.1 11.3 7.1 11.3s7.1-5.9 7.1-11.3A7.1 7.1 0 0 0 12 2.6Z" fill="currentColor" />
            <circle cx="12" cy="9.7" r="2.75" fill="#eef6f4" />
          </svg>
        </span>
      </div>
      <h1>这条信息好像也走丢了</h1>
      <p>你访问的页面不存在或已被移动。可以返回首页，或去信息大厅看看有没有你正在寻找的物品。</p>
      <div class="notfound-actions">
        <el-button type="primary" size="large" @click="router.push('/')">返回首页</el-button>
        <el-button size="large" @click="router.push('/posts')">进入信息大厅</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { useRouter } from 'vue-router'
import BrandLogo from '@/components/BrandLogo.vue'

const router = useRouter()
</script>

<style scoped>
.notfound-page {
  min-height: 100vh;
  display: grid;
  place-items: center;
  padding: 30px;
  background:
    radial-gradient(600px 360px at 15% 10%, rgba(16, 149, 127, 0.1), transparent 65%),
    radial-gradient(500px 320px at 90% 90%, rgba(245, 158, 11, 0.1), transparent 65%),
    #f1f7f5;
}

.notfound-card {
  width: min(560px, 100%);
  padding: 40px 40px 38px;
  border-radius: 28px;
  background: #fff;
  text-align: center;
  box-shadow: 0 30px 70px rgba(7, 46, 52, 0.13);
}

.notfound-card :deep(.brand) {
  margin-bottom: 26px;
}

.notfound-visual {
  position: relative;
  height: 150px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  margin-bottom: 20px;
  overflow: hidden;
  border-radius: 20px;
  background: linear-gradient(145deg, #e9f7f4 0%, #f7fcfb 100%);
  border: 1px solid #d3ebe6;
}

.notfound-code {
  font-size: 76px;
  line-height: 1;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: #bfe2dc;
}

.notfound-track {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 22px;
  height: 2px;
  background: repeating-linear-gradient(90deg, #a9d5ce 0 12px, transparent 12px 22px);
}

.notfound-pin {
  position: absolute;
  right: 44px;
  bottom: 8px;
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  border-radius: 14px;
  background: linear-gradient(145deg, #35c7a2, #108f7d);
  color: #fff;
  box-shadow: 0 10px 20px rgba(16, 143, 125, 0.28);
}

.notfound-pin svg {
  width: 28px;
  height: 28px;
}

.notfound-card h1 {
  font-size: 25px;
  line-height: 1.3;
  letter-spacing: -0.02em;
  color: var(--ink-900);
}

.notfound-card p {
  max-width: 390px;
  margin: 10px auto 0;
  font-size: 13.5px;
  line-height: 1.8;
  color: var(--ink-500);
}

.notfound-actions {
  display: flex;
  justify-content: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 26px;
}
</style>
