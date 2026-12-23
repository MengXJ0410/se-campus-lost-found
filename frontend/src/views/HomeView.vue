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
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Bell, CircleCheck, Clock, InfoFilled, Location, Search } from '@element-plus/icons-vue'
import PostCard from '@/components/PostCard.vue'
import { categoryApi, locationApi, postApi } from '@/api'
import { POST_TYPES } from '@/constants'

const router = useRouter()

const categories = ref([])
const locations = ref([])
const hotLocations = ref([])
const latestPosts = ref([])
const loadingPosts = ref(true)
const form = reactive({ keyword: '', postType: '', categoryId: null, locationId: null })

function handleSearch() {
  const query = {}
  if (form.keyword.trim()) query.keyword = form.keyword.trim()
  if (form.postType) query.postType = form.postType
  if (form.categoryId) query.categoryId = String(form.categoryId)
  if (form.locationId) query.locationId = String(form.locationId)
  router.push({ name: 'posts', query })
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

/* ================= Responsive ================= */
@media (max-width: 1120px) {
  .hero__inner {
    grid-template-columns: 1fr;
    gap: 44px;
  }

  .hero__visual {
    display: none;
  }

  .post-grid {
    grid-template-columns: repeat(3, 1fr);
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
  .post-grid {
    grid-template-columns: 1fr;
  }

  .home-section {
    padding-top: 48px;
  }
}
</style>
