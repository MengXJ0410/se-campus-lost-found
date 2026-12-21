<template>
  <div class="home">
    <!-- Hero -->
    <section class="hero">
      <div class="hero__glow hero__glow--one"></div>
      <div class="hero__glow hero__glow--two"></div>
      <div class="container hero__inner">
        <div class="hero__copy">
          <span class="hero__eyebrow"><i></i>LIANGXUN LOST &amp; FOUND · 校园失物招领</span>
          <h1>让每一件失物，<br /><em>都能找到回家的路</em></h1>
          <p>
            连接失主与拾获者的校园公益平台。发布寻物启事或失物招领，按类别、地点与时间快速检索，在线提交认领申请与归属证明，让每一次归还都清晰、安心。
          </p>
          <div class="hero__metrics">
            <div><strong class="num">{{ stats.publishedCount }}</strong><span>条公示信息</span></div>
            <i></i>
            <div><strong class="num">{{ stats.categoryCount }}</strong><span>个物品分类</span></div>
            <i></i>
            <div><strong class="num">{{ stats.locationCount }}</strong><span>个校园地点</span></div>
            <i></i>
            <div><strong class="num">100%</strong><span>站内流程闭环</span></div>
          </div>
          <div class="hero__actions">
            <router-link to="/publish">
              <el-button type="primary" size="large">发布失物 / 招领 <el-icon class="el-icon--right"><ArrowRight /></el-icon></el-button>
            </router-link>
            <router-link to="/posts">
              <el-button size="large" class="hero__ghost-btn">浏览信息大厅</el-button>
            </router-link>
          </div>
        </div>

        <div class="hero__visual" aria-hidden="true">
          <div class="hero-orbit hero-orbit--one"></div>
          <div class="hero-orbit hero-orbit--two"></div>

          <div class="notice-board">
            <div class="notice-board__head">
              <div>
                <span class="notice-board__label">失物招领 · 公示中</span>
                <strong>捡到一把黑色雨伞</strong>
              </div>
              <span class="notice-board__tag">图书馆</span>
            </div>
            <p class="notice-board__desc">
              今天上午在图书馆三楼东侧自习区捡到，伞柄上挂着一个蓝色校徽挂件，伞面收拢处有白色绑带。
            </p>
            <div class="notice-board__meta">
              <span><el-icon><Location /></el-icon> 图书馆三楼自习区</span>
              <span><el-icon><Clock /></el-icon> 今天 10:20</span>
            </div>
            <div class="notice-board__foot">
              <div class="notice-board__people"><span>王</span><span>李</span><span>+1</span></div>
              <span class="notice-board__status">认领审核中</span>
            </div>
          </div>

          <div class="hero-float hero-float--top">
            <span class="hero-float__icon"><el-icon><CircleCheck /></el-icon></span>
            <div>
              <strong>认领申请已通过</strong>
              <small>请到图书馆一楼服务台交接</small>
            </div>
          </div>
          <div class="hero-float hero-float--bottom">
            <span class="hero-float__icon hero-float__icon--amber"><el-icon><Bell /></el-icon></span>
            <div>
              <strong>站内通知实时送达</strong>
              <small>申请结果、交接进度不错过</small>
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
            <div class="search-card__tab is-active">综合查询</div>
            <span class="search-card__hint"><el-icon><InfoFilled /></el-icon> 支持按关键词、信息类型、物品分类与校园地点组合检索</span>
          </div>

          <form class="search-form" @submit.prevent="handleSearch">
            <div class="search-field search-field--keyword">
              <label>关键词</label>
              <el-input
                v-model="form.keyword"
                size="large"
                placeholder="搜索物品名称、特征或地点，如：雨伞、学生卡"
                :prefix-icon="Search"
                clearable
              />
            </div>
            <div class="search-field search-field--type">
              <label>信息类型</label>
              <el-select v-model="form.postType" placeholder="全部类型" size="large" clearable>
                <el-option v-for="t in POST_TYPES" :key="t.value" :label="t.label" :value="t.value" />
              </el-select>
            </div>
            <div class="search-field">
              <label>物品分类</label>
              <el-select v-model="form.categoryId" placeholder="全部分类" size="large" clearable>
                <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
              </el-select>
            </div>
            <div class="search-field">
              <label>校园地点</label>
              <el-select v-model="form.locationId" placeholder="全部地点" size="large" clearable filterable>
                <el-option v-for="l in locations" :key="l.id" :label="`${l.name}（${l.area}）`" :value="l.id" />
              </el-select>
            </div>
            <button type="submit" class="search-submit">
              <el-icon><Search /></el-icon>
              <span>立即查询</span>
            </button>
          </form>

          <div class="search-quick">
            <span class="search-quick__label">热门分类</span>
            <button
              v-for="c in categories.slice(0, 6)"
              :key="c.id"
              type="button"
              class="chip"
              @click="searchCategory(c)"
            >
              {{ c.name }}<small>{{ c.postCount || 0 }}</small>
            </button>
          </div>
        </div>
      </div>
    </section>

    <!-- Hot locations -->
    <section class="home-section">
      <div class="container">
        <div class="section-heading">
          <div>
            <span class="section-heading__eyebrow">HOT LOCATIONS</span>
            <h2>失物高发地点</h2>
            <p>根据已公示的寻物与招领信息统计，路过这些地方时不妨多留意一眼。</p>
          </div>
          <router-link :to="{ name: 'posts' }" class="heading-link">
            查看全部信息 <el-icon><ArrowRight /></el-icon>
          </router-link>
        </div>

        <div v-if="hotLocations.length" class="location-grid">
          <button
            v-for="(loc, index) in hotLocations"
            :key="loc.id"
            type="button"
            class="location-card"
            :style="{ animationDelay: `${index * 55}ms` }"
            @click="searchLocation(loc)"
          >
            <span class="location-card__index num">0{{ index + 1 }}</span>
            <span class="location-card__icon"><el-icon><Location /></el-icon></span>
            <div class="location-card__info">
              <strong>{{ loc.name }}</strong>
              <small>{{ loc.area }}</small>
            </div>
            <span class="location-card__count"><b class="num">{{ loc.postCount }}</b> 条信息</span>
          </button>
        </div>
        <div v-else class="location-grid">
          <div v-for="n in 6" :key="n" class="location-card location-card--skeleton"><el-skeleton :rows="1" animated /></div>
        </div>
      </div>
    </section>

    <!-- Latest posts -->
    <section class="home-section">
      <div class="container">
        <div class="section-heading">
          <div>
            <span class="section-heading__eyebrow">LATEST POSTS</span>
            <h2>最新寻物与招领</h2>
            <p>刚刚发布、正在公示的校园信息，也许其中就有你正在寻找的那一件。</p>
          </div>
          <router-link :to="{ name: 'posts' }" class="heading-link">
            进入信息大厅 <el-icon><ArrowRight /></el-icon>
          </router-link>
        </div>

        <div v-if="loadingPosts" class="post-grid">
          <div v-for="n in 4" :key="n" class="card latest-skeleton"><el-skeleton :rows="4" animated /></div>
        </div>
        <div v-else-if="latestPosts.length" class="post-grid">
          <PostCard v-for="post in latestPosts" :key="post.id" :post="post" />
        </div>
        <div v-else class="card empty-state">
          <div class="empty-state__icon"><el-icon><Search /></el-icon></div>
          <h3>暂时还没有公示信息</h3>
          <p>如果捡到了物品或丢失了东西，欢迎发布第一条校园信息。</p>
          <router-link to="/publish"><el-button type="primary">发布信息</el-button></router-link>
        </div>
      </div>
    </section>

    <!-- Steps -->
    <section class="home-section steps-section">
      <div class="container">
        <div class="steps-panel">
          <div class="steps-panel__intro">
            <span class="section-heading__eyebrow">HOW IT WORKS</span>
            <h2>四步，让物品回到主人身边</h2>
            <p>从发布到交接，每一步都有记录、有通知。管理员审核信息内容，发布者审核认领证明，公开透明的流程让善意更安心。</p>
            <router-link to="/publish">
              <el-button type="primary" size="large">立即发布信息 <el-icon class="el-icon--right"><ArrowRight /></el-icon></el-button>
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
            <span class="section-heading__eyebrow">WHY LIANGXUN</span>
            <h2>为校园里的每一次归还保驾护航</h2>
            <p>专注失物招领核心流程，把简单留给同学，把严谨留给系统。</p>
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
import { markRaw, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  ArrowRight,
  Bell,
  CircleCheck,
  Clock,
  Collection,
  InfoFilled,
  Location,
  Search,
  Tickets
} from '@element-plus/icons-vue'
import PostCard from '@/components/PostCard.vue'
import { categoryApi, locationApi, postApi } from '@/api'
import { POST_TYPES } from '@/constants'

const router = useRouter()

const categories = ref([])
const locations = ref([])
const hotLocations = ref([])
const latestPosts = ref([])
const loadingPosts = ref(true)
const stats = reactive({ publishedCount: 0, categoryCount: 0, locationCount: 0 })
const form = reactive({ keyword: '', postType: '', categoryId: null, locationId: null })

const steps = [
  { title: '发布信息', desc: '失主发布寻物启事，拾获者发布失物招领，填写分类、地点、时间与物品特征并上传图片。' },
  { title: '浏览查询', desc: '按关键词、类型、分类、地点与时间范围检索，快速找到与自己物品匹配的信息。' },
  { title: '提交认领', desc: '在信息详情页提交认领申请，说明物品归属特征与联系方式，等待发布者审核。' },
  { title: '审核交接', desc: '发布者核对证明并选择通过或驳回，双方线下交接后由发布者确认归还，流程完成。' }
]

const features = [
  {
    icon: markRaw(Collection),
    title: '分类检索清晰',
    desc: '物品分类与校园地点由管理员统一维护，支持关键词、类型、时间等多条件组合查询。'
  },
  {
    icon: markRaw(CircleCheck),
    title: '双重审核更安心',
    desc: '信息经管理员审核后公示；同一信息同一时间只允许一条认领通过，避免误领与重复认领。'
  },
  {
    icon: markRaw(Bell),
    title: '站内通知不遗漏',
    desc: '申请提交、审核结果、撤销与交接完成都会生成站内消息，未读数量在导航栏实时提醒。'
  },
  {
    icon: markRaw(Tickets),
    title: '全流程可追踪',
    desc: '从待审核、公示中、交接中到已完成，信息与认领状态清晰可查，管理端提供数据统计。'
  }
]

function handleSearch() {
  const query = {}
  if (form.keyword.trim()) query.keyword = form.keyword.trim()
  if (form.postType) query.postType = form.postType
  if (form.categoryId) query.categoryId = String(form.categoryId)
  if (form.locationId) query.locationId = String(form.locationId)
  router.push({ name: 'posts', query })
}

function searchCategory(category) {
  router.push({ name: 'posts', query: { categoryId: String(category.id) } })
}

function searchLocation(loc) {
  router.push({ name: 'posts', query: { locationId: String(loc.id) } })
}

onMounted(async () => {
  try {
    const [cats, locs, hot, posts] = await Promise.all([
      categoryApi.listEnabled(),
      locationApi.listEnabled(),
      locationApi.hot(),
      postApi.search({ page: 1, size: 8, sort: 'latest' })
    ])
    categories.value = cats || []
    locations.value = locs || []
    hotLocations.value = hot || []
    latestPosts.value = posts?.records || []
    stats.categoryCount = categories.value.length
    stats.locationCount = locations.value.length
    stats.publishedCount = posts?.total || 0
  } catch {
    // 错误提示由请求拦截器统一展示，页面其余内容仍可浏览
  } finally {
    loadingPosts.value = false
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
  padding: 64px 0 128px;
  overflow: hidden;
  color: #fff;
  background:
    radial-gradient(640px 340px at 82% 20%, rgba(45, 200, 165, 0.3), transparent 68%),
    linear-gradient(132deg, #06272d 0%, #093a42 46%, #0d5360 100%);
}

.hero::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(255, 255, 255, 0.035) 1px, transparent 1px),
    linear-gradient(90deg, rgba(255, 255, 255, 0.035) 1px, transparent 1px);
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
  background: radial-gradient(circle, rgba(43, 195, 154, 0.3), transparent 68%);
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
  grid-template-columns: 1.08fr 0.92fr;
  align-items: center;
  gap: 36px;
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
  letter-spacing: 0.06em;
  color: #c9f3e8;
  backdrop-filter: blur(6px);
}

.hero__eyebrow i {
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: #ffcd6b;
  box-shadow: 0 0 0 4px rgba(255, 205, 107, 0.18);
}

.hero__copy h1 {
  margin-top: 22px;
  font-size: clamp(38px, 4.2vw, 56px);
  line-height: 1.18;
  font-weight: 800;
  letter-spacing: -0.03em;
}

.hero__copy h1 em {
  font-style: normal;
  background: linear-gradient(92deg, #ffffff 0%, #b9f1e4 55%, #7fe2cc 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.hero__copy > p {
  max-width: 530px;
  margin-top: 20px;
  font-size: 15.5px;
  line-height: 1.9;
  color: rgba(219, 244, 240, 0.76);
}

.hero__metrics {
  display: flex;
  align-items: center;
  gap: 22px;
  margin-top: 32px;
}

.hero__metrics div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.hero__metrics strong {
  font-size: 27px;
  line-height: 1.1;
  font-weight: 700;
  color: #fff;
}

.hero__metrics span {
  font-size: 12px;
  color: rgba(200, 236, 230, 0.62);
  white-space: nowrap;
}

.hero__metrics > i {
  width: 1px;
  height: 32px;
  background: rgba(255, 255, 255, 0.14);
}

.hero__actions {
  display: flex;
  gap: 10px;
  flex-wrap: wrap;
  margin-top: 30px;
}

.hero__ghost-btn {
  color: #e6fbf6;
  background: rgba(255, 255, 255, 0.1);
  border-color: rgba(255, 255, 255, 0.22);
}

.hero__ghost-btn:hover {
  color: #06272d;
  background: #fff;
  border-color: #fff;
}

/* Hero visual */
.hero__visual {
  position: relative;
  min-height: 370px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.hero-orbit {
  position: absolute;
  border-radius: 50%;
  border: 1px solid rgba(157, 235, 218, 0.18);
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
  bottom: -70px;
  left: -24px;
  border-style: dashed;
  border-color: rgba(157, 235, 218, 0.16);
}

.notice-board {
  position: relative;
  z-index: 2;
  width: min(450px, 100%);
  padding: 24px 26px 20px;
  border-radius: 24px;
  background: linear-gradient(155deg, rgba(255, 255, 255, 0.97), rgba(236, 250, 246, 0.94));
  color: var(--ink-900);
  box-shadow: 0 36px 70px rgba(1, 16, 22, 0.42);
  transform: rotate(-2deg);
  transition: transform 0.35s ease, box-shadow 0.35s ease;
}

.notice-board:hover {
  transform: rotate(0deg) translateY(-6px);
  box-shadow: 0 44px 80px rgba(1, 16, 22, 0.48);
}

.notice-board__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 14px;
}

.notice-board__label {
  display: inline-block;
  margin-bottom: 6px;
  padding: 3px 10px;
  border-radius: 999px;
  background: var(--success-soft);
  color: var(--success);
  font-size: 11px;
  font-weight: 700;
}

.notice-board__head strong {
  display: block;
  font-size: 22px;
  line-height: 1.35;
  font-weight: 800;
  letter-spacing: -0.02em;
}

.notice-board__tag {
  flex-shrink: 0;
  padding: 4px 11px;
  border-radius: 999px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-size: 11.5px;
  font-weight: 600;
}

.notice-board__desc {
  margin-top: 14px;
  font-size: 13px;
  line-height: 1.85;
  color: var(--ink-600);
}

.notice-board__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  margin-top: 14px;
  padding: 11px 12px;
  border-radius: 11px;
  background: #f4f9f8;
  font-size: 12px;
  color: var(--ink-600);
}

.notice-board__meta span {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.notice-board__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
  padding-top: 13px;
  border-top: 1px dashed #cfe1de;
}

.notice-board__people {
  display: flex;
}

.notice-board__people span {
  display: grid;
  place-items: center;
  width: 28px;
  height: 28px;
  margin-left: -7px;
  border: 2px solid #fff;
  border-radius: 50%;
  background: linear-gradient(145deg, #3ecda8, #128f7f);
  color: #fff;
  font-size: 10.5px;
  font-weight: 700;
}

.notice-board__people span:first-child {
  margin-left: 0;
  background: linear-gradient(145deg, #fbbf4c, #e8940a);
}

.notice-board__people span:last-child {
  background: #334a6b;
}

.notice-board__status {
  font-size: 12px;
  font-weight: 700;
  color: #0b8f75;
}

.hero-float {
  position: absolute;
  z-index: 3;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 11px 14px;
  border-radius: 15px;
  background: rgba(255, 255, 255, 0.95);
  color: var(--ink-900);
  box-shadow: 0 20px 40px rgba(1, 16, 22, 0.3);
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
  top: 2px;
  left: -4px;
  animation: floatY 5s ease-in-out infinite;
}

.hero-float--bottom {
  right: -8px;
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

.hero-float__icon--amber {
  background: var(--accent-soft);
  color: #c47a08;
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
  box-shadow: 0 26px 60px rgba(6, 36, 42, 0.14);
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
  grid-template-columns: 1.65fr 0.75fr 0.85fr 0.95fr auto;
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
.search-field :deep(.el-input) {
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
  font-size: 14px;
  font-weight: 600;
  color: var(--ink-900);
}

.search-field :deep(.el-input__inner) {
  font-size: 14px;
  color: var(--ink-900);
}

.search-submit {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  height: 48px;
  padding: 0 24px;
  border: none;
  border-radius: 12px;
  background: linear-gradient(135deg, #2b8f85 0%, #147d79 60%, #0e5f73 100%);
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  cursor: pointer;
  box-shadow: 0 12px 24px rgba(16, 125, 121, 0.25);
  transition: transform 0.18s ease, box-shadow 0.18s ease;
  white-space: nowrap;
}

.search-submit:hover {
  transform: translateY(-1px);
  box-shadow: 0 16px 28px rgba(16, 125, 121, 0.32);
}

.search-quick {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  padding-top: 15px;
  border-top: 1px solid var(--line);
}

.search-quick__label {
  margin-right: 2px;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-500);
}

.chip {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  height: 29px;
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

.chip small {
  font-size: 10.5px;
  color: var(--ink-400);
}

.chip:hover {
  border-color: #8fd3c6;
  color: #0e7d72;
  background: #f2fbf9;
}

/* ================= Home sections ================= */
.home-section {
  padding: 66px 0 0;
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

.location-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}

.location-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px 18px;
  border: 1px solid rgba(217, 226, 238, 0.82);
  border-radius: 16px;
  background: #fff;
  text-align: left;
  cursor: pointer;
  box-shadow: var(--shadow-xs);
  animation: fadeUp 0.45s ease both;
  transition: transform 0.2s ease, box-shadow 0.2s ease, border-color 0.2s ease;
}

.location-card:hover {
  transform: translateY(-3px);
  border-color: #b7dcd6;
  box-shadow: 0 16px 32px rgba(8, 56, 62, 0.09);
}

.location-card__index {
  font-size: 11.5px;
  font-weight: 700;
  color: var(--ink-400);
  letter-spacing: 0.06em;
}

.location-card__icon {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 38px;
  height: 38px;
  border-radius: 12px;
  background: #e8f7f3;
  color: #0f8f7a;
  font-size: 18px;
}

.location-card__info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  line-height: 1.4;
}

.location-card__info strong {
  font-size: 14.5px;
  font-weight: 700;
  color: var(--ink-900);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.location-card__info small {
  font-size: 11.5px;
  color: var(--ink-400);
}

.location-card__count {
  flex-shrink: 0;
  font-size: 11.5px;
  color: var(--ink-500);
  white-space: nowrap;
}

.location-card__count b {
  font-size: 16px;
  color: #0e7d72;
}

.location-card--skeleton {
  cursor: default;
  min-height: 72px;
  display: block;
}

.post-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 16px;
}

.latest-skeleton {
  padding: 20px;
  min-height: 280px;
}

/* Steps */
.steps-section {
  padding-top: 70px;
}

.steps-panel {
  position: relative;
  display: grid;
  grid-template-columns: 0.92fr 1.08fr;
  gap: 46px;
  padding: 44px 46px;
  overflow: hidden;
  border-radius: 26px;
  color: #fff;
  background:
    radial-gradient(480px 280px at 90% 10%, rgba(56, 196, 160, 0.28), transparent 65%),
    linear-gradient(140deg, #07282f 0%, #093b46 52%, #0d5360 100%);
  box-shadow: 0 26px 56px rgba(6, 36, 42, 0.2);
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
  color: #8fe3d0;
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
  color: rgba(219, 244, 240, 0.72);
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
  color: #7fe2cc;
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
  color: rgba(214, 240, 236, 0.65);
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
  background: #e8f7f3;
  color: #0f8f7a;
  font-size: 22px;
}

.feature-card:nth-child(2) .feature-card__icon {
  background: var(--accent-soft);
  color: #c97b05;
}

.feature-card:nth-child(3) .feature-card__icon {
  background: var(--primary-soft);
  color: var(--primary);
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
@media (max-width: 1120px) {
  .hero__inner {
    grid-template-columns: 1fr;
    gap: 44px;
  }

  .hero__visual {
    display: none;
  }

  .hero__copy > p {
    max-width: 620px;
  }

  .post-grid {
    grid-template-columns: repeat(3, 1fr);
  }

  .feature-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 960px) {
  .hero {
    padding: 46px 0 118px;
  }

  .search-form {
    grid-template-columns: 1fr 1fr;
  }

  .search-field--keyword {
    grid-column: 1 / 3;
  }

  .search-submit {
    grid-column: 1 / 3;
  }

  .steps-panel {
    grid-template-columns: 1fr;
    gap: 30px;
    padding: 34px 28px;
  }

  .location-grid {
    grid-template-columns: 1fr 1fr;
  }

  .post-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 640px) {
  .hero {
    padding: 36px 0 108px;
  }

  .hero__copy h1 {
    font-size: 33px;
  }

  .hero__metrics {
    flex-wrap: wrap;
    gap: 14px 18px;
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
    grid-template-columns: 1fr;
    gap: 10px;
  }

  .search-field--keyword,
  .search-submit {
    grid-column: auto;
  }

  .location-grid,
  .post-grid,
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
