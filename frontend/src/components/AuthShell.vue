<template>
  <div class="auth-page">
    <div class="auth-shell">
      <section class="auth-visual">
        <div class="auth-visual__glow auth-visual__glow--one"></div>
        <div class="auth-visual__glow auth-visual__glow--two"></div>
        <div class="auth-visual__rail"></div>

        <BrandLogo light />

        <div class="auth-visual__content">
          <span class="auth-visual__eyebrow">LIANGXUN · 让失物回家</span>
          <h1>{{ headline }}</h1>
          <p>{{ description }}</p>
          <ul class="auth-points">
            <li>
              <span class="auth-points__dot"><el-icon><Check /></el-icon></span>
              <div><strong>发布寻物 / 招领</strong><small>几分钟填写信息，让更多同学看到</small></div>
            </li>
            <li>
              <span class="auth-points__dot"><el-icon><Check /></el-icon></span>
              <div><strong>认领审核与交接</strong><small>提交归属证明，发布者审核后线下交接</small></div>
            </li>
            <li>
              <span class="auth-points__dot"><el-icon><Check /></el-icon></span>
              <div><strong>站内消息通知</strong><small>申请结果与交接进度第一时间知晓</small></div>
            </li>
          </ul>
        </div>

        <div class="auth-ticket">
          <div class="auth-ticket__head">
            <span class="auth-ticket__no">失物招领</span>
            <span class="auth-ticket__class">公示中 · 图书馆</span>
          </div>
          <div class="auth-ticket__route auth-ticket__notice">
            <div><strong>捡到黑色雨伞</strong><small>伞柄有蓝色校徽挂件</small></div>
          </div>
          <div class="auth-ticket__foot">
            <span>量寻失物招领 · 今日 10:20</span>
            <span class="auth-ticket__barcode"></span>
          </div>
        </div>

        <div class="auth-visual__foot">© 2026 量寻失物招领 · 校园失物招领平台</div>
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
  width: min(1160px, 100%);
  min-height: 700px;
  display: grid;
  grid-template-columns: 1.04fr 1fr;
  overflow: hidden;
  border-radius: 30px;
  background: #fff;
  box-shadow: 0 36px 90px rgba(7, 38, 40, 0.18);
}

.auth-visual {
  position: relative;
  display: flex;
  flex-direction: column;
  padding: 42px 46px 36px;
  overflow: hidden;
  color: #fff;
  background:
    radial-gradient(520px 320px at 85% 18%, rgba(56, 196, 160, 0.38), transparent 65%),
    linear-gradient(155deg, #08353a 0%, #072a34 48%, #051d26 100%);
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
  background: radial-gradient(circle, rgba(45, 196, 160, 0.42), transparent 68%);
}

.auth-visual__glow--two {
  width: 280px;
  height: 280px;
  bottom: -130px;
  left: -80px;
  background: radial-gradient(circle, rgba(245, 158, 11, 0.22), transparent 68%);
}

.auth-visual__rail {
  position: absolute;
  inset: auto -10% -40px -10%;
  height: 210px;
  background: repeating-linear-gradient(90deg, rgba(255, 255, 255, 0.05) 0 2px, transparent 2px 44px);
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
  margin-top: 52px;
  max-width: 430px;
}

.auth-visual__eyebrow {
  display: inline-block;
  margin-bottom: 14px;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.2em;
  color: #8fe3d0;
}

.auth-visual__content h1 {
  font-size: 36px;
  line-height: 1.28;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.auth-visual__content > p {
  margin-top: 14px;
  font-size: 14.5px;
  line-height: 1.85;
  color: rgba(222, 246, 241, 0.72);
}

.auth-points {
  display: flex;
  flex-direction: column;
  gap: 17px;
  margin-top: 30px;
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
  background: rgba(67, 201, 168, 0.22);
  color: #9cebd8;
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
  color: rgba(212, 240, 234, 0.62);
}

.auth-ticket {
  align-self: flex-end;
  width: 266px;
  margin-top: auto;
  padding: 18px 18px 14px;
  border-radius: 18px;
  background: linear-gradient(145deg, rgba(255, 255, 255, 0.16), rgba(255, 255, 255, 0.07));
  border: 1px solid rgba(255, 255, 255, 0.18);
  backdrop-filter: blur(10px);
  box-shadow: 0 22px 40px rgba(0, 0, 0, 0.24);
  transform: rotate(-2.5deg);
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
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.04em;
}

.auth-ticket__class {
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  color: #c9f3e8;
  background: rgba(255, 255, 255, 0.12);
}

.auth-ticket__route strong {
  display: block;
  font-size: 17px;
  font-weight: 700;
}

.auth-ticket__route small {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  color: rgba(214, 242, 236, 0.72);
}

.auth-ticket__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
  padding-top: 10px;
  border-top: 1px dashed rgba(255, 255, 255, 0.22);
  font-size: 10px;
  letter-spacing: 0.04em;
  color: rgba(214, 242, 236, 0.58);
}

.auth-ticket__barcode {
  width: 72px;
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
  color: rgba(214, 242, 236, 0.42);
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
