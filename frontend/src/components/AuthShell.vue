<template>
  <div class="auth-page">
    <div class="auth-shell">
      <section class="auth-visual">
        <div class="auth-visual__glow auth-visual__glow--one"></div>
        <div class="auth-visual__glow auth-visual__glow--two"></div>
        <div class="auth-visual__rail"></div>

        <BrandLogo light />

        <div class="auth-visual__content">
          <span class="auth-visual__eyebrow">RAILGO · 从容出发</span>
          <h1>{{ headline }}</h1>
          <p>{{ description }}</p>
          <ul class="auth-points">
            <li>
              <span class="auth-points__dot"><el-icon><Check /></el-icon></span>
              <div><strong>综合查询</strong><small>按车站、日期、车型与价格快速筛选</small></div>
            </li>
            <li>
              <span class="auth-points__dot"><el-icon><Check /></el-icon></span>
              <div><strong>清晰流程</strong><small>选座、填写乘车人、模拟支付一站式完成</small></div>
            </li>
            <li>
              <span class="auth-points__dot"><el-icon><Check /></el-icon></span>
              <div><strong>安心退改</strong><small>阶梯手续费透明计算，退款模拟原路退回</small></div>
            </li>
          </ul>
        </div>

        <div class="auth-ticket">
          <div class="auth-ticket__head">
            <span class="auth-ticket__no">G101</span>
            <span class="auth-ticket__class">高铁 · 二等座</span>
          </div>
          <div class="auth-ticket__route">
            <div><strong>北京南</strong><small>07:00</small></div>
            <div class="auth-ticket__line"><span></span><i>4时28分</i><span></span></div>
            <div class="auth-ticket__right"><strong>上海虹桥</strong><small>11:28</small></div>
          </div>
          <div class="auth-ticket__foot">
            <span>2026 · RAILGO</span>
            <span class="auth-ticket__barcode"></span>
          </div>
        </div>

        <div class="auth-visual__foot">© 2026 轨行票务 · 车票预订系统</div>
      </section>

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
import { ArrowLeft, Check } from '@element-plus/icons-vue'
import BrandLogo from '@/components/BrandLogo.vue'

defineProps({
  headline: { type: String, default: '下一程，从这里出发' },
  description: { type: String, default: '登录轨行票务，查询余票、预订车票并管理你的每一段旅程。' }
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
    radial-gradient(700px 400px at 10% 10%, rgba(21, 101, 224, 0.12), transparent 65%),
    radial-gradient(600px 360px at 95% 85%, rgba(245, 158, 11, 0.1), transparent 65%),
    #eef3fa;
}

.auth-shell {
  width: min(1160px, 100%);
  min-height: 700px;
  display: grid;
  grid-template-columns: 1.04fr 1fr;
  overflow: hidden;
  border-radius: 30px;
  background: #fff;
  box-shadow: 0 36px 90px rgba(9, 28, 62, 0.18);
}

.auth-visual {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 42px 46px 36px;
  overflow: hidden;
  color: #fff;
  background:
    radial-gradient(520px 320px at 85% 18%, rgba(60, 147, 255, 0.4), transparent 65%),
    linear-gradient(155deg, #0d2a59 0%, #0a1f42 46%, #07162e 100%);
}

.auth-visual__glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(8px);
  pointer-events: none;
}

.auth-visual__glow--one {
  width: 320px;
  height: 320px;
  top: -120px;
  right: -90px;
  background: radial-gradient(circle, rgba(59, 130, 246, 0.45), transparent 68%);
}

.auth-visual__glow--two {
  width: 280px;
  height: 280px;
  bottom: -130px;
  left: -80px;
  background: radial-gradient(circle, rgba(245, 158, 11, 0.24), transparent 68%);
}

.auth-visual__rail {
  position: absolute;
  inset: auto -10% -40px -10%;
  height: 210px;
  background: repeating-linear-gradient(
    90deg,
    rgba(255, 255, 255, 0.05) 0 2px,
    transparent 2px 44px
  );
  transform: perspective(300px) rotateX(58deg);
  transform-origin: bottom;
  mask-image: linear-gradient(to top, #000, transparent);
  pointer-events: none;
}

.auth-visual > :not(.auth-visual__glow):not(.auth-visual__rail) {
  position: relative;
  z-index: 1;
}

.auth-visual__content {
  margin-top: 58px;
  max-width: 420px;
}

.auth-visual__eyebrow {
  display: inline-block;
  margin-bottom: 14px;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.22em;
  color: #8fc0ff;
}

.auth-visual__content h1 {
  font-size: 38px;
  line-height: 1.25;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.auth-visual__content > p {
  margin-top: 14px;
  font-size: 14.5px;
  line-height: 1.85;
  color: rgba(226, 238, 255, 0.72);
}

.auth-points {
  display: flex;
  flex-direction: column;
  gap: 18px;
  margin-top: 32px;
}

.auth-points li {
  display: flex;
  align-items: flex-start;
  gap: 12px;
}

.auth-points__dot {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 24px;
  height: 24px;
  margin-top: 1px;
  border-radius: 8px;
  background: rgba(86, 158, 255, 0.22);
  color: #9bc5ff;
  font-size: 13px;
}

.auth-points strong {
  display: block;
  font-size: 14px;
  font-weight: 600;
  color: #fff;
}

.auth-points small {
  display: block;
  margin-top: 2px;
  font-size: 12.5px;
  color: rgba(214, 230, 252, 0.62);
}

.auth-ticket {
  align-self: flex-end;
  width: 260px;
  margin-top: auto;
  padding: 18px 18px 14px;
  border-radius: 18px;
  background: linear-gradient(145deg, rgba(255, 255, 255, 0.16), rgba(255, 255, 255, 0.07));
  border: 1px solid rgba(255, 255, 255, 0.18);
  backdrop-filter: blur(10px);
  box-shadow: 0 22px 40px rgba(0, 0, 0, 0.24);
  transform: rotate(-3deg);
  transition: transform 0.3s ease;
}

.auth-ticket:hover {
  transform: rotate(0deg) translateY(-4px);
}

.auth-ticket__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.auth-ticket__no {
  font-family: var(--font-num);
  font-size: 20px;
  font-weight: 700;
  letter-spacing: 0.04em;
}

.auth-ticket__class {
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  color: #cfe3ff;
  background: rgba(255, 255, 255, 0.12);
}

.auth-ticket__route {
  display: flex;
  align-items: center;
  gap: 8px;
}

.auth-ticket__route strong {
  display: block;
  font-size: 15px;
  font-weight: 700;
}

.auth-ticket__route small {
  display: block;
  margin-top: 2px;
  font-family: var(--font-num);
  font-size: 13px;
  color: rgba(214, 230, 252, 0.72);
}

.auth-ticket__right {
  text-align: right;
}

.auth-ticket__line {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  font-size: 10px;
  color: rgba(214, 230, 252, 0.62);
}

.auth-ticket__line::before {
  content: '';
  width: 100%;
  height: 1px;
  background: linear-gradient(90deg, transparent, rgba(255, 255, 255, 0.55), transparent);
  order: 0;
}

.auth-ticket__line span {
  display: none;
}

.auth-ticket__line i {
  font-style: normal;
}

.auth-ticket__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 14px;
  padding-top: 10px;
  border-top: 1px dashed rgba(255, 255, 255, 0.22);
  font-size: 10px;
  letter-spacing: 0.12em;
  color: rgba(214, 230, 252, 0.55);
}

.auth-ticket__barcode {
  width: 82px;
  height: 16px;
  background: repeating-linear-gradient(
    90deg,
    rgba(255, 255, 255, 0.75) 0 2px,
    transparent 2px 4px,
    rgba(255, 255, 255, 0.55) 4px 5px,
    transparent 5px 8px
  );
}

.auth-visual__foot {
  margin-top: 24px;
  font-size: 11.5px;
  color: rgba(214, 230, 252, 0.42);
}

.auth-panel {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 42px 48px;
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

@media (max-width: 960px) {
  .auth-shell {
    grid-template-columns: 1fr;
    max-width: 560px;
    min-height: auto;
  }

  .auth-visual {
    display: none;
  }

  .auth-panel {
    padding: 36px 30px 40px;
  }
}

@media (max-width: 560px) {
  .auth-page {
    padding: 0;
    background: #fff;
  }

  .auth-shell {
    border-radius: 0;
    box-shadow: none;
    min-height: 100vh;
  }

  .auth-panel {
    padding: 28px 22px 36px;
  }
}
</style>
