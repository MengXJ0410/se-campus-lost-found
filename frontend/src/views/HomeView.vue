<template>
  <div class="home">
    <!-- Hero -->
    <section class="hero">
      <div class="hero__glow hero__glow--one"></div>
      <div class="hero__glow hero__glow--two"></div>
      <div class="container hero__inner">
        <div class="hero__copy">
          <span class="hero__eyebrow"><i></i>智慧出行 · 轻松购票</span>
          <h1>下一程，<br /><em>从这里出发</em></h1>
          <p>
            连接城市与风景的车票预订平台。综合查询车次与余票，透明票价、便捷支付、清晰退票规则，让每一次出发都从容有序。
          </p>
          <div class="hero__metrics">
            <div><strong class="num">{{ stations.length || 15 }}</strong><span>座车站</span></div>
            <i></i>
            <div><strong class="num">16</strong><span>趟在售车次</span></div>
            <i></i>
            <div><strong class="num">6</strong><span>种列车类型</span></div>
            <i></i>
            <div><strong class="num">14</strong><span>天预售期</span></div>
          </div>
        </div>

        <div class="hero__visual" aria-hidden="true">
          <div class="hero-orbit hero-orbit--one"></div>
          <div class="hero-orbit hero-orbit--two"></div>

          <div class="hero-ticket">
            <div class="hero-ticket__top">
              <div>
                <span class="hero-ticket__label">今日推荐车次</span>
                <strong class="num">G101</strong>
              </div>
              <span class="hero-ticket__type">高铁 · 高速动车组</span>
            </div>
            <div class="hero-ticket__route">
              <div class="hero-ticket__station">
                <strong>北京南</strong>
                <small>Beijing South</small>
              </div>
              <div class="hero-ticket__journey">
                <span class="hero-ticket__time num">07:00</span>
                <div class="hero-ticket__line"><i></i><b></b><i></i></div>
                <small>4时28分</small>
              </div>
              <div class="hero-ticket__station hero-ticket__station--right">
                <strong>上海虹桥</strong>
                <small>Shanghai Hongqiao</small>
              </div>
            </div>
            <div class="hero-ticket__divider"><span></span></div>
            <div class="hero-ticket__bottom">
              <div><small>二等座</small><strong class="num">¥553<span>起</span></strong></div>
              <div><small>一等座</small><strong class="num">¥933</strong></div>
              <div class="hero-ticket__stub"><span>余票充足</span><small>立即预订 →</small></div>
            </div>
          </div>

          <div class="hero-float hero-float--top">
            <span class="hero-float__icon"><el-icon><CircleCheck /></el-icon></span>
            <div>
              <strong>库存实时同步</strong>
              <small>预订扣减与退票恢复安全可靠</small>
            </div>
          </div>
          <div class="hero-float hero-float--bottom">
            <div class="hero-float__avatars"><span>京</span><span>沪</span><span>杭</span></div>
            <div>
              <strong>覆盖 15 座城市</strong>
              <small>高铁 · 动车 · 城际 · 普速</small>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- Search panel -->
    <section class="search-section">
      <div class="container">
        <div class="search-card card">
          <div class="search-card__head">
            <div class="search-card__tab is-active">单程车票</div>
            <span class="search-card__hint"><el-icon><InfoFilled /></el-icon> 请至少提前 2 小时购票，预留充足出行时间</span>
          </div>

          <form class="search-form" @submit.prevent="handleSearch">
            <div class="search-field">
              <label>出发站</label>
              <el-select v-model="form.fromStationId" filterable placeholder="选择出发站" size="large">
                <el-option v-for="s in stations" :key="s.id" :label="s.name" :value="s.id">
                  <span class="station-option"><b>{{ s.name }}</b><small>{{ s.city }} · {{ s.code }}</small></span>
                </el-option>
              </el-select>
            </div>
            <button type="button" class="swap-btn" title="交换出发站与到达站" @click="swapStations">
              <el-icon><Switch /></el-icon>
            </button>
            <div class="search-field">
              <label>到达站</label>
              <el-select v-model="form.toStationId" filterable placeholder="选择到达站" size="large">
                <el-option v-for="s in stations" :key="s.id" :label="s.name" :value="s.id">
                  <span class="station-option"><b>{{ s.name }}</b><small>{{ s.city }} · {{ s.code }}</small></span>
                </el-option>
              </el-select>
            </div>
            <div class="search-field search-field--date">
              <label>乘车日期</label>
              <el-date-picker
                v-model="form.date"
                type="date"
                size="large"
                placeholder="选择乘车日期"
                value-format="YYYY-MM-DD"
                format="YYYY-MM-DD"
                :clearable="false"
                :disabled-date="disabledDate"
                style="width: 100%"
              />
            </div>
            <button type="submit" class="search-submit">
              <el-icon><Search /></el-icon>
              <span>查询车票</span>
            </button>
          </form>

          <div class="search-extras">
            <div class="search-extra">
              <span class="search-extra__label">列车类型</span>
              <div class="chips">
                <button
                  v-for="t in TRAIN_TYPES"
                  :key="t.value"
                  type="button"
                  class="chip"
                  :class="{ active: form.trainType === t.value }"
                  @click="form.trainType = form.trainType === t.value ? '' : t.value"
                >
                  {{ t.label }}
                </button>
              </div>
            </div>
            <div class="search-extra search-extra--price">
              <span class="search-extra__label">价格区间</span>
              <el-input-number v-model="form.minPrice" :min="0" :max="99999" :controls="false" placeholder="最低价" />
              <span class="price-sep">—</span>
              <el-input-number v-model="form.maxPrice" :min="0" :max="99999" :controls="false" placeholder="最高价" />
              <span class="price-unit">元</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- Popular routes -->
    <section class="home-section">
      <div class="container">
        <div class="section-heading">
          <div>
            <span class="section-heading__eyebrow">POPULAR ROUTES</span>
            <h2>热门线路</h2>
            <p>从繁忙的商务干线到惬意的短途旅程，挑选一条心仪线路出发吧。</p>
          </div>
          <router-link :to="{ name: 'search', query: defaultSearchQuery() }" class="heading-link">
            查看全部车次 <el-icon><ArrowRight /></el-icon>
          </router-link>
        </div>

        <div v-if="popularRoutes.length" class="route-grid">
          <button
            v-for="(route, index) in popularRoutes"
            :key="`${route.fromId}-${route.toId}`"
            type="button"
            class="route-card"
            :style="{ animationDelay: `${index * 60}ms` }"
            @click="searchRoute(route)"
          >
            <div class="route-card__top">
              <span class="route-card__index num">0{{ index + 1 }}</span>
              <span class="type-badge" :class="{ 'type-badge--warm': route.tag === '动车' }">{{ route.tag }}</span>
            </div>
            <div class="route-card__cities">
              <strong>{{ route.from }}</strong>
              <span class="route-card__line"><i></i><el-icon><Right /></el-icon></span>
              <strong>{{ route.to }}</strong>
            </div>
            <div class="route-card__bottom">
              <span>{{ route.desc }}</span>
              <span class="route-card__price num">¥{{ route.price }}<small>起</small></span>
            </div>
          </button>
        </div>
        <div v-else class="route-grid">
          <div v-for="n in 6" :key="n" class="route-card route-card--skeleton"><el-skeleton :rows="2" animated /></div>
        </div>
      </div>
    </section>

    <!-- Steps -->
    <section class="home-section steps-section">
      <div class="container">
        <div class="steps-panel">
          <div class="steps-panel__intro">
            <span class="section-heading__eyebrow">HOW IT WORKS</span>
            <h2>四步，完成一次从容出发</h2>
            <p>从查询到出行，每一步都清晰可见。系统会在下单时锁定库存、超时未支付自动释放，让余票信息真实可信。</p>
            <router-link :to="{ name: 'search', query: defaultSearchQuery() }">
              <el-button type="primary" size="large">立即查询车票 <el-icon class="el-icon--right"><ArrowRight /></el-icon></el-button>
            </router-link>
          </div>
          <div class="steps-grid">
            <div v-for="(step, index) in steps" :key="step.title" class="step-item">
              <span class="step-item__no num">0{{ index + 1 }}</span>
              <h3>{{ step.title }}</h3>
              <p>{{ step.desc }}</p>
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- Features -->
    <section class="home-section features-section">
      <div class="container">
        <div class="section-heading">
          <div>
            <span class="section-heading__eyebrow">WHY RAILGO</span>
            <h2>为每一段旅程考虑周全</h2>
            <p>专注购票核心体验，把复杂留给系统，把简单交给你。</p>
          </div>
        </div>
        <div class="feature-grid">
          <div v-for="feature in features" :key="feature.title" class="feature-card card">
            <span class="feature-card__icon"><el-icon><component :is="feature.icon" /></el-icon></span>
            <h3>{{ feature.title }}</h3>
            <p>{{ feature.desc }}</p>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  ArrowRight,
  CircleCheck,
  Clock,
  InfoFilled,
  Right,
  Search,
  Switch,
  Ticket,
  Wallet
} from '@element-plus/icons-vue'
import { stationApi } from '@/api'
import { TRAIN_TYPES } from '@/constants'
import { addDays, todayStr } from '@/utils/format'

const router = useRouter()

const stations = ref([])
const form = reactive({
  fromStationId: null,
  toStationId: null,
  date: addDays(todayStr(), 1),
  trainType: '',
  minPrice: undefined,
  maxPrice: undefined
})

const steps = [
  { title: '综合查询', desc: '选择出发站、到达站与日期，按车型和价格进一步筛选心仪车次。' },
  { title: '填写订单', desc: '选择席别并填写乘车人信息，系统实时校验余票并锁定库存。' },
  { title: '模拟支付', desc: '在 30 分钟支付时限内选择模拟支付方式完成付款。' },
  { title: '从容出行', desc: '在个人订单中随时查看行程，如需变更可在线申请退票退款。' }
]

const features = [
  {
    icon: Ticket,
    title: '余票清晰透明',
    desc: '各席别票价、定员与余票一目了然。下单与退票均在同一事务中同步库存，避免超售。'
  },
  {
    icon: Clock,
    title: '支付时限可控',
    desc: '待支付订单保留 30 分钟库存，超时自动取消并释放余票，不占用其他旅客的购票机会。'
  },
  {
    icon: Wallet,
    title: '阶梯退票规则',
    desc: '根据距发车时间自动计算 5% / 10% / 20% 手续费，退票前即可预览实际退款金额。'
  },
  {
    icon: CircleCheck,
    title: '全程实名守护',
    desc: '基于 JWT 的身份认证与严格的订单归属校验，每位用户只能查看和管理自己的订单。'
  }
]

const popularDefs = [
  { from: '北京南', to: '上海虹桥', tag: '高铁', desc: '京沪高铁 · 4时28分', price: '553' },
  { from: '上海虹桥', to: '杭州东', tag: '高铁', desc: '沪杭高铁 · 55分', price: '73' },
  { from: '广州南', to: '深圳北', tag: '高铁', desc: '广深港高铁 · 32分', price: '74.5' },
  { from: '成都东', to: '西安北', tag: '高铁', desc: '西成高铁 · 3时15分', price: '316' },
  { from: '武汉', to: '广州南', tag: '高铁', desc: '京广高铁 · 4时', price: '400' },
  { from: '上海虹桥', to: '厦门北', tag: '动车', desc: '东南沿海 · 6时15分', price: '263' }
]

const popularRoutes = computed(() =>
  popularDefs
    .map((route) => {
      const from = stations.value.find((s) => s.name === route.from)
      const to = stations.value.find((s) => s.name === route.to)
      return { ...route, fromId: from?.id, toId: to?.id }
    })
    .filter((route) => route.fromId && route.toId)
)

function disabledDate(date) {
  const d = new Date(date)
  d.setHours(0, 0, 0, 0)
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return d < today
}

function swapStations() {
  const temp = form.fromStationId
  form.fromStationId = form.toStationId
  form.toStationId = temp
}

function defaultSearchQuery() {
  const query = { date: addDays(todayStr(), 1) }
  if (form.fromStationId) query.from = String(form.fromStationId)
  if (form.toStationId) query.to = String(form.toStationId)
  return query
}

function validateAndNavigate() {
  if (!form.fromStationId || !form.toStationId) {
    ElMessage.warning('请选择出发站和到达站')
    return
  }
  if (form.fromStationId === form.toStationId) {
    ElMessage.warning('出发站和到达站不能相同')
    return
  }
  if (!form.date) {
    ElMessage.warning('请选择乘车日期')
    return
  }
  if (form.minPrice != null && form.maxPrice != null && Number(form.minPrice) > Number(form.maxPrice)) {
    ElMessage.warning('最低价格不能高于最高价格')
    return
  }
  const query = {
    from: String(form.fromStationId),
    to: String(form.toStationId),
    date: form.date
  }
  if (form.trainType) query.trainType = form.trainType
  if (form.minPrice != null && form.minPrice !== '') query.minPrice = String(form.minPrice)
  if (form.maxPrice != null && form.maxPrice !== '') query.maxPrice = String(form.maxPrice)
  router.push({ name: 'search', query })
}

function handleSearch() {
  validateAndNavigate()
}

function searchRoute(route) {
  router.push({
    name: 'search',
    query: {
      from: String(route.fromId),
      to: String(route.toId),
      date: addDays(todayStr(), 1)
    }
  })
}

onMounted(async () => {
  try {
    stations.value = await stationApi.listEnabled()
    const defaultFrom = stations.value.find((s) => s.name === '北京南') || stations.value[0]
    const defaultTo = stations.value.find((s) => s.name === '上海虹桥') || stations.value[1]
    form.fromStationId = defaultFrom?.id ?? null
    form.toStationId = defaultTo && defaultTo.id !== defaultFrom?.id ? defaultTo.id : stations.value.find((s) => s.id !== defaultFrom?.id)?.id ?? null
  } catch {
    // 拦截器已提示错误，页面其余内容仍可正常浏览
  }
})
</script>

<style scoped>
.home {
  overflow: hidden;
}

/* ================= Hero ================= */
.hero {
  position: relative;
  padding: 68px 0 128px;
  overflow: hidden;
  color: #fff;
  background:
    radial-gradient(640px 340px at 82% 20%, rgba(57, 141, 255, 0.34), transparent 68%),
    linear-gradient(132deg, #07152b 0%, #0a2754 46%, #0e438f 100%);
}

.hero::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.04) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.04) 1px, transparent 1px);
  background-size: 58px 58px;
  mask-image: linear-gradient(to bottom, #000 10%, transparent 92%);
  pointer-events: none;
}

.hero__glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(6px);
  pointer-events: none;
}

.hero__glow--one {
  width: 440px;
  height: 440px;
  top: -180px;
  left: -140px;
  background: radial-gradient(circle, rgba(45, 124, 243, 0.3), transparent 68%);
}

.hero__glow--two {
  width: 360px;
  height: 360px;
  bottom: -160px;
  right: 30%;
  background: radial-gradient(circle, rgba(245, 158, 11, 0.16), transparent 68%);
}

.hero__inner {
  position: relative;
  display: grid;
  grid-template-columns: 1.02fr 0.98fr;
  align-items: center;
  gap: 40px;
}

.hero__eyebrow {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  padding: 7px 14px;
  border: 1px solid rgba(255, 255, 255, 0.14);
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.07);
  font-size: 12.5px;
  font-weight: 500;
  letter-spacing: 0.08em;
  color: #cfe2ff;
  backdrop-filter: blur(6px);
}

.hero__eyebrow i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #4fd1a1;
  box-shadow: 0 0 0 4px rgba(79, 209, 161, 0.18);
}

.hero__copy h1 {
  margin-top: 22px;
  font-size: clamp(40px, 4.4vw, 60px);
  line-height: 1.16;
  font-weight: 800;
  letter-spacing: -0.03em;
}

.hero__copy h1 em {
  font-style: normal;
  background: linear-gradient(92deg, #ffffff 0%, #9bc9ff 55%, #6fb2ff 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.hero__copy > p {
  max-width: 500px;
  margin-top: 20px;
  font-size: 15.5px;
  line-height: 1.9;
  color: rgba(219, 234, 255, 0.76);
}

.hero__metrics {
  display: flex;
  align-items: center;
  gap: 24px;
  margin-top: 36px;
}

.hero__metrics div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.hero__metrics strong {
  font-size: 28px;
  line-height: 1.1;
  font-weight: 700;
  color: #fff;
}

.hero__metrics span {
  font-size: 12px;
  color: rgba(200, 220, 248, 0.62);
}

.hero__metrics > i {
  width: 1px;
  height: 32px;
  background: rgba(255, 255, 255, 0.14);
}

/* Hero visual */
.hero__visual {
  position: relative;
  min-height: 360px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.hero-orbit {
  position: absolute;
  border-radius: 50%;
  border: 1px solid rgba(126, 180, 255, 0.18);
  pointer-events: none;
}

.hero-orbit--one {
  width: 420px;
  height: 420px;
  top: -30px;
  right: -70px;
}

.hero-orbit--two {
  width: 300px;
  height: 300px;
  bottom: -60px;
  left: -30px;
  border-style: dashed;
  border-color: rgba(126, 180, 255, 0.16);
}

.hero-ticket {
  position: relative;
  z-index: 2;
  width: min(480px, 100%);
  padding: 26px 28px 22px;
  border-radius: 24px;
  background: linear-gradient(150deg, rgba(255, 255, 255, 0.96), rgba(238, 246, 255, 0.9));
  color: var(--ink-900);
  box-shadow: 0 36px 70px rgba(2, 12, 32, 0.42);
  transform: rotate(-2.2deg);
  transition: transform 0.35s ease, box-shadow 0.35s ease;
}

.hero-ticket:hover {
  transform: rotate(0deg) translateY(-6px);
  box-shadow: 0 44px 80px rgba(2, 12, 32, 0.48);
}

.hero-ticket__top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.hero-ticket__label {
  display: block;
  margin-bottom: 3px;
  font-size: 11.5px;
  font-weight: 600;
  letter-spacing: 0.08em;
  color: var(--ink-500);
}

.hero-ticket__top strong {
  font-size: 32px;
  line-height: 1.1;
  color: var(--primary-dark);
}

.hero-ticket__type {
  padding: 5px 11px;
  border-radius: 999px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-size: 11.5px;
  font-weight: 600;
  white-space: nowrap;
}

.hero-ticket__route {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-top: 26px;
}

.hero-ticket__station {
  min-width: 92px;
}

.hero-ticket__station--right {
  text-align: right;
}

.hero-ticket__station strong {
  display: block;
  font-size: 21px;
  line-height: 1.25;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.hero-ticket__station small {
  display: block;
  margin-top: 3px;
  font-size: 10.5px;
  color: var(--ink-400);
}

.hero-ticket__journey {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 5px;
}

.hero-ticket__time {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-900);
}

.hero-ticket__line {
  display: flex;
  align-items: center;
  width: 100%;
}

.hero-ticket__line i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--primary);
}

.hero-ticket__line b {
  flex: 1;
  height: 2px;
  margin: 0 4px;
  background: repeating-linear-gradient(90deg, #b9d0f3 0 6px, transparent 6px 11px);
}

.hero-ticket__journey small {
  font-size: 10.5px;
  color: var(--ink-500);
}

.hero-ticket__divider {
  position: relative;
  height: 1px;
  margin: 22px 0 18px;
  background: repeating-linear-gradient(90deg, #d6e1f0 0 7px, transparent 7px 13px);
}

.hero-ticket__bottom {
  display: flex;
  align-items: center;
  gap: 28px;
}

.hero-ticket__bottom small {
  display: block;
  margin-bottom: 2px;
  font-size: 11px;
  color: var(--ink-500);
}

.hero-ticket__bottom strong {
  font-size: 20px;
  font-weight: 700;
  color: var(--ink-900);
}

.hero-ticket__bottom strong span {
  margin-left: 2px;
  font-family: var(--font-sans);
  font-size: 11px;
  font-weight: 500;
  color: var(--ink-400);
}

.hero-ticket__stub {
  margin-left: auto;
  padding-left: 18px;
  border-left: 1px dashed #cfdceb;
  text-align: right;
}

.hero-ticket__stub span {
  display: inline-block;
  padding: 3px 9px;
  border-radius: 999px;
  background: var(--success-soft);
  color: var(--success);
  font-size: 11px;
  font-weight: 700;
}

.hero-ticket__stub small {
  margin-top: 6px;
  color: var(--primary);
  font-weight: 600;
}

.hero-float {
  position: absolute;
  z-index: 3;
  display: flex;
  align-items: center;
  gap: 11px;
  padding: 12px 16px;
  border-radius: 15px;
  background: rgba(255, 255, 255, 0.94);
  color: var(--ink-900);
  box-shadow: 0 20px 40px rgba(2, 12, 32, 0.3);
  backdrop-filter: blur(8px);
}

.hero-float strong {
  display: block;
  font-size: 12.5px;
  font-weight: 700;
}

.hero-float small {
  display: block;
  font-size: 10.5px;
  color: var(--ink-500);
  white-space: nowrap;
}

.hero-float--top {
  top: 4px;
  left: 0;
  animation: floatY 5s ease-in-out infinite;
}

.hero-float--bottom {
  right: -6px;
  bottom: 0;
  animation: floatY 6s ease-in-out infinite reverse;
}

.hero-float__icon {
  display: grid;
  place-items: center;
  width: 34px;
  height: 34px;
  border-radius: 11px;
  background: var(--success-soft);
  color: var(--success);
  font-size: 18px;
}

.hero-float__avatars {
  display: flex;
}

.hero-float__avatars span {
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  margin-left: -7px;
  border: 2px solid #fff;
  border-radius: 50%;
  background: linear-gradient(145deg, #4b8df4, #1565e0);
  color: #fff;
  font-size: 11px;
  font-weight: 700;
}

.hero-float__avatars span:first-child {
  margin-left: 0;
  background: linear-gradient(145deg, #fbbf4c, #e8940a);
}

.hero-float__avatars span:last-child {
  background: linear-gradient(145deg, #34c59b, #0a9b6c);
}

@keyframes floatY {
  0%,
  100% {
    transform: translateY(0);
  }
  50% {
    transform: translateY(-8px);
  }
}

/* ================= Search panel ================= */
.search-section {
  position: relative;
  z-index: 5;
  margin-top: -82px;
}

.search-card {
  padding: 22px 28px 20px;
  border-radius: 24px;
  border-color: rgba(255, 255, 255, 0.8);
  box-shadow: 0 26px 60px rgba(8, 28, 66, 0.13);
}

.search-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line);
}

.search-card__tab {
  position: relative;
  padding-bottom: 2px;
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-900);
}

.search-card__tab.is-active::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -17px;
  height: 3px;
  border-radius: 3px;
  background: var(--primary);
}

.search-card__hint {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 12px;
  color: var(--ink-500);
}

.search-form {
  display: grid;
  grid-template-columns: 1fr auto 1fr 188px auto;
  align-items: end;
  gap: 12px;
  padding: 20px 0 18px;
}

.search-field label {
  display: block;
  margin-bottom: 7px;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-500);
}

.search-field :deep(.el-select),
.search-field :deep(.el-date-editor) {
  width: 100%;
}

.search-field :deep(.el-select__wrapper),
.search-field :deep(.el-input__wrapper) {
  min-height: 48px;
  padding-left: 14px;
  padding-right: 14px;
  border-radius: 12px;
  background: #f8fafd;
  box-shadow: 0 0 0 1px #e0e8f3 inset;
}

.search-field :deep(.el-select__wrapper.is-focused),
.search-field :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1.5px var(--primary) inset, 0 0 0 4px rgba(21, 101, 224, 0.1);
}

.search-field :deep(.el-select__selected-item) {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-900);
}

.search-field :deep(.el-input__inner) {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-900);
}

.station-option {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
}

.station-option b {
  font-weight: 600;
  color: var(--ink-800);
}

.station-option small {
  font-size: 11.5px;
  color: var(--ink-400);
}

.swap-btn {
  display: grid;
  place-items: center;
  width: 38px;
  height: 38px;
  margin-bottom: 5px;
  border: 1px solid var(--line-strong);
  border-radius: 50%;
  background: #fff;
  color: var(--primary);
  font-size: 16px;
  cursor: pointer;
  transition: transform 0.25s ease, border-color 0.2s ease, box-shadow 0.2s ease;
}

.swap-btn:hover {
  transform: rotate(180deg);
  border-color: var(--primary);
  box-shadow: 0 6px 14px rgba(21, 101, 224, 0.16);
}

.search-submit {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  height: 48px;
  padding: 0 26px;
  border: none;
  border-radius: 12px;
  background: linear-gradient(135deg, #2b7bf2 0%, #1565e0 60%, #0f51bd 100%);
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.02em;
  cursor: pointer;
  box-shadow: 0 12px 24px rgba(21, 101, 224, 0.28);
  transition: transform 0.18s ease, box-shadow 0.18s ease;
  white-space: nowrap;
}

.search-submit:hover {
  transform: translateY(-1px);
  box-shadow: 0 16px 28px rgba(21, 101, 224, 0.34);
}

.search-submit:active {
  transform: translateY(0);
}

.search-extras {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 14px 26px;
  padding-top: 16px;
  border-top: 1px solid var(--line);
}

.search-extra {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.search-extra__label {
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-500);
  white-space: nowrap;
}

.chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.chip {
  height: 28px;
  padding: 0 12px;
  border: 1px solid var(--line);
  border-radius: 999px;
  background: #fff;
  color: var(--ink-600);
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.16s ease;
}

.chip:hover {
  border-color: #b6cdf1;
  color: var(--primary);
}

.chip.active {
  border-color: var(--primary);
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-weight: 700;
}

.search-extra--price :deep(.el-input-number) {
  width: 92px;
}

.search-extra--price :deep(.el-input__wrapper) {
  padding-left: 10px;
  padding-right: 10px;
  border-radius: 9px;
  background: #f8fafd;
}

.price-sep,
.price-unit {
  color: var(--ink-400);
  font-size: 12px;
}

/* ================= Home sections ================= */
.home-section {
  padding: 68px 0 0;
}

.heading-link {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 13.5px;
  font-weight: 600;
  color: var(--primary);
  white-space: nowrap;
  transition: gap 0.18s ease;
}

.heading-link:hover {
  gap: 9px;
}

.route-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 18px;
}

.route-card {
  display: flex;
  flex-direction: column;
  gap: 18px;
  padding: 20px 22px;
  border: 1px solid rgba(217, 226, 238, 0.82);
  border-radius: 18px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  box-shadow: var(--shadow-xs);
  transition: transform 0.22s ease, box-shadow 0.22s ease, border-color 0.22s ease;
  animation: fadeUp 0.5s ease both;
}

.route-card:hover {
  transform: translateY(-4px);
  border-color: #bcd2f3;
  box-shadow: 0 18px 36px rgba(14, 30, 56, 0.1);
}

.route-card__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.route-card__index {
  font-size: 12px;
  font-weight: 700;
  color: var(--ink-400);
  letter-spacing: 0.08em;
}

.route-card__cities {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 19px;
  color: var(--ink-900);
}

.route-card__cities strong {
  font-weight: 800;
  letter-spacing: -0.02em;
  white-space: nowrap;
}

.route-card__line {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 2px;
  color: var(--primary);
  font-size: 14px;
}

.route-card__line i {
  flex: 1;
  height: 1px;
  background: repeating-linear-gradient(90deg, #bdd3f2 0 5px, transparent 5px 9px);
}

.route-card__bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 12.5px;
  color: var(--ink-500);
}

.route-card__price {
  font-size: 20px;
  font-weight: 700;
  color: var(--primary-dark);
}

.route-card__price small {
  margin-left: 2px;
  font-family: var(--font-sans);
  font-size: 11px;
  font-weight: 500;
  color: var(--ink-400);
}

.route-card--skeleton {
  cursor: default;
  min-height: 124px;
}

/* Steps */
.steps-section {
  padding-top: 72px;
}

.steps-panel {
  position: relative;
  display: grid;
  grid-template-columns: 0.9fr 1.1fr;
  gap: 48px;
  padding: 44px 46px;
  overflow: hidden;
  border-radius: 26px;
  color: #fff;
  background:
    radial-gradient(480px 280px at 90% 10%, rgba(64, 147, 255, 0.3), transparent 65%),
    linear-gradient(140deg, #0b2147 0%, #0b2c60 52%, #0f3d82 100%);
  box-shadow: 0 26px 56px rgba(8, 28, 66, 0.2);
}

.steps-panel::after {
  content: '';
  position: absolute;
  right: -90px;
  bottom: -120px;
  width: 320px;
  height: 320px;
  border: 1px dashed rgba(255, 255, 255, 0.13);
  border-radius: 50%;
}

.steps-panel__intro {
  position: relative;
  z-index: 1;
}

.steps-panel .section-heading__eyebrow {
  color: #8fc0ff;
}

.steps-panel__intro h2 {
  font-size: 30px;
  line-height: 1.3;
  letter-spacing: -0.02em;
}

.steps-panel__intro p {
  margin: 14px 0 26px;
  font-size: 14px;
  line-height: 1.9;
  color: rgba(219, 234, 255, 0.72);
}

.steps-grid {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 24px 28px;
}

.step-item {
  padding-top: 16px;
  border-top: 1px solid rgba(255, 255, 255, 0.14);
}

.step-item__no {
  display: inline-block;
  margin-bottom: 8px;
  font-size: 20px;
  font-weight: 700;
  color: #7fb5ff;
}

.step-item h3 {
  font-size: 16px;
  font-weight: 700;
  color: #fff;
}

.step-item p {
  margin-top: 6px;
  font-size: 12.5px;
  line-height: 1.8;
  color: rgba(214, 230, 252, 0.65);
}

/* Features */
.features-section {
  padding-bottom: 30px;
}

.feature-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 18px;
}

.feature-card {
  padding: 24px 22px;
  transition: transform 0.22s ease, box-shadow 0.22s ease;
}

.feature-card:hover {
  transform: translateY(-4px);
  box-shadow: var(--shadow-md);
}

.feature-card__icon {
  display: grid;
  place-items: center;
  width: 46px;
  height: 46px;
  margin-bottom: 16px;
  border-radius: 14px;
  background: var(--primary-soft);
  color: var(--primary);
  font-size: 22px;
}

.feature-card:nth-child(2) .feature-card__icon {
  background: var(--accent-soft);
  color: #c97b05;
}

.feature-card:nth-child(3) .feature-card__icon {
  background: var(--success-soft);
  color: var(--success);
}

.feature-card:nth-child(4) .feature-card__icon {
  background: var(--violet-soft);
  color: var(--violet);
}

.feature-card h3 {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-900);
}

.feature-card p {
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.85;
  color: var(--ink-500);
}

/* ================= Responsive ================= */
@media (max-width: 1080px) {
  .hero__inner {
    grid-template-columns: 1fr;
    gap: 48px;
  }

  .hero__visual {
    display: none;
  }

  .hero__copy > p {
    max-width: 580px;
  }

  .feature-grid {
    grid-template-columns: repeat(2, 1fr);
  }

  .route-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 920px) {
  .hero {
    padding: 48px 0 118px;
  }

  .search-form {
    grid-template-columns: 1fr auto 1fr;
  }

  .search-field--date {
    grid-column: 1 / 3;
  }

  .search-submit {
    grid-column: 3;
  }

  .steps-panel {
    grid-template-columns: 1fr;
    gap: 32px;
    padding: 34px 28px;
  }
}

@media (max-width: 640px) {
  .hero {
    padding: 38px 0 108px;
  }

  .hero__copy h1 {
    font-size: 36px;
  }

  .hero__metrics {
    flex-wrap: wrap;
    gap: 16px 20px;
  }

  .hero__metrics > i {
    display: none;
  }

  .search-section {
    margin-top: -70px;
  }

  .search-card {
    padding: 18px 16px 16px;
    border-radius: 20px;
  }

  .search-card__hint {
    display: none;
  }

  .search-form {
    grid-template-columns: 1fr auto;
    gap: 10px;
    padding: 16px 0 14px;
  }

  .search-form > .search-field:nth-of-type(1) {
    grid-column: 1 / 3;
  }

  .swap-btn {
    grid-column: 1 / 3;
    justify-self: center;
    margin: -2px 0;
    transform: rotate(90deg);
  }

  .swap-btn:hover {
    transform: rotate(270deg);
  }

  .search-form > .search-field:nth-of-type(2) {
    grid-column: 1 / 3;
  }

  .search-field--date {
    grid-column: 1 / 2;
  }

  .search-submit {
    grid-column: 2 / 3;
    padding: 0 18px;
  }

  .search-extras {
    align-items: flex-start;
    flex-direction: column;
    gap: 12px;
  }

  .route-grid,
  .feature-grid {
    grid-template-columns: 1fr;
  }

  .steps-panel {
    padding: 28px 20px;
  }

  .steps-grid {
    grid-template-columns: 1fr;
  }

  .home-section {
    padding-top: 48px;
  }
}
</style>
