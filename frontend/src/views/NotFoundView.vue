<template>
  <div class="notfound-page">
    <div class="notfound-card">
      <BrandLogo />
      <div class="notfound-visual">
        <span class="notfound-code num">404</span>
        <div class="notfound-track">
          <span class="notfound-train">
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M7.2 3h9.6A3.2 3.2 0 0 1 20 6.2v7.3a3.2 3.2 0 0 1-3.2 3.2H7.2A3.2 3.2 0 0 1 4 13.5V6.2A3.2 3.2 0 0 1 7.2 3Z" fill="currentColor" />
              <path d="M6.4 8.3h11.2" stroke="#fff" stroke-width="1.5" stroke-linecap="round" />
              <circle cx="8.4" cy="12.1" r="1.15" fill="#fff" />
              <circle cx="15.6" cy="12.1" r="1.15" fill="#fff" />
              <path d="m8 19 2-2.3M16 19l-2-2.3M5 21h14" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" />
            </svg>
          </span>
        </div>
      </div>
      <h1>这趟列车没有停靠本站</h1>
      <p>你访问的页面不存在或已被移动。可以返回首页，或重新查询心仪的车次。</p>
      <div class="notfound-actions">
        <el-button type="primary" size="large" @click="router.push('/')">返回首页</el-button>
        <el-button size="large" @click="router.push('/search')">查询车票</el-button>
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
    radial-gradient(600px 360px at 15% 10%, rgba(21, 101, 224, 0.1), transparent 65%),
    radial-gradient(500px 320px at 90% 90%, rgba(245, 158, 11, 0.1), transparent 65%),
    #f1f5fb;
}

.notfound-card {
  width: min(560px, 100%);
  padding: 40px 40px 38px;
  border-radius: 28px;
  background: #fff;
  text-align: center;
  box-shadow: 0 30px 70px rgba(9, 28, 62, 0.13);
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
  background: linear-gradient(145deg, #eef5ff 0%, #f8fbff 100%);
  border: 1px solid #dce8fa;
}

.notfound-code {
  font-size: 76px;
  line-height: 1;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: #c5dbfb;
}

.notfound-track {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 22px;
  height: 2px;
  background: repeating-linear-gradient(90deg, #b9cfee 0 12px, transparent 12px 22px);
}

.notfound-train {
  position: absolute;
  right: 42px;
  bottom: 8px;
  display: grid;
  place-items: center;
  width: 44px;
  height: 44px;
  border-radius: 14px;
  background: linear-gradient(145deg, #3d86f5, #1358c8);
  color: #fff;
  box-shadow: 0 10px 20px rgba(21, 101, 224, 0.26);
}

.notfound-train svg {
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
  max-width: 380px;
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
