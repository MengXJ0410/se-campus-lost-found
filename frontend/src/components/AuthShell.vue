<template>
  <div class="auth-page">
    <div class="auth-shell">
      <section class="auth-panel">
        <div class="auth-panel__inner">
          <router-link to="/" class="auth-back">
            <el-icon><ArrowLeft /></el-icon>
            返回首页
          </router-link>
          <slot />
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { ArrowLeft } from '@element-plus/icons-vue'

defineProps({
  headline: { type: String, default: '让每一件失物，都能找到回家的路' },
  description: { type: String, default: '登录量寻失物招领，发布寻物启事与失物招领信息，提交认领申请并跟踪交接进度。' }
})
</script>

<style scoped>
.auth-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28px;
  background:
    radial-gradient(700px 400px at 10% 10%, rgba(16, 149, 127, 0.12), transparent 65%),
    radial-gradient(600px 360px at 95% 85%, rgba(245, 158, 11, 0.1), transparent 65%),
    #eef5f4;
}

.auth-shell {
  width: min(520px, 100%);
  overflow: hidden;
  border-radius: 30px;
  background: #fff;
  box-shadow: 0 36px 90px rgba(7, 38, 40, 0.18);
}

.auth-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 42px 48px 46px;
  background: #fff;
}

.auth-panel__inner {
  width: min(380px, 100%);
}

.auth-back {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  margin-bottom: 34px;
  font-size: 13px;
  font-weight: 500;
  color: var(--ink-500);
  transition: color 0.18s ease;
}

.auth-back:hover {
  color: var(--primary);
}

@media (max-width: 560px) {
  .auth-page {
    padding: 0;
    background: #fff;
  }

  .auth-shell {
    width: 100%;
    border-radius: 0;
    box-shadow: none;
  }

  .auth-panel {
    min-height: 100vh;
    padding: 28px 22px 36px;
  }
}
</style>
