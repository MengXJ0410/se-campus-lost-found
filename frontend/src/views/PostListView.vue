<template>
  <div class="posts-page">
    <div class="container page-shell">
      <!-- 搜索栏 -->
      <div class="posts-search card">
        <div class="posts-search__top">
          <div class="posts-search__title">
            <span class="section-heading__eyebrow">LOST &amp; FOUND HALL</span>
            <h1>信息大厅</h1>
          </div>
          <router-link to="/publish">
            <el-button type="primary" size="large">
              <el-icon style="margin-right: 5px"><Plus /></el-icon>发布信息
            </el-button>
          </router-link>
        </div>
        <form class="posts-search__form" @submit.prevent="submitSearch">
          <div class="field field--keyword">
            <label>关键词</label>
            <el-input
              v-model="header.keyword"
              size="large"
              placeholder="搜索物品名称、特征或具体地点"
              :prefix-icon="Search"
              clearable
            />
          </div>
          <div class="field">
            <label>信息类型</label>
            <el-select v-model="header.postType" placeholder="全部类型" size="large" clearable>
              <el-option v-for="t in POST_TYPES" :key="t.value" :label="t.label" :value="t.value" />
            </el-select>
          </div>
          <div class="field">
            <label>物品分类</label>
            <el-select v-model="header.categoryId" placeholder="全部分类" size="large" clearable>
              <el-option v-for="c in categories" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </div>
          <div class="field">
            <label>校园地点</label>
            <el-select v-model="header.locationId" placeholder="全部地点" size="large" clearable filterable>
              <el-option v-for="l in locations" :key="l.id" :label="l.name" :value="l.id" />
            </el-select>
          </div>
          <el-button type="primary" size="large" class="posts-search__btn" @click="submitSearch">
            <el-icon style="margin-right: 5px"><Search /></el-icon>查询
          </el-button>
        </form>
      </div>

      <div class="posts-layout">
        <!-- 侧边筛选 -->
        <aside class="posts-aside">
          <div class="filter-panel card">
            <div class="filter-panel__head">
              <h3>筛选条件</h3>
              <button type="button" class="filter-reset" @click="resetFilters">重置</button>
            </div>

            <div class="filter-group">
              <span class="filter-group__title">信息类型</span>
              <div class="filter-chips">
                <button type="button" class="chip" :class="{ active: !params.postType }" @click="setType('')">全部</button>
                <button
                  v-for="t in POST_TYPES"
                  :key="t.value"
                  type="button"
                  class="chip"
                  :class="{ active: params.postType === t.value }"
                  @click="setType(t.value)"
                >
                  {{ t.label }}
                </button>
              </div>
            </div>

            <div class="filter-group">
              <span class="filter-group__title">物品分类</span>
              <div class="filter-chips">
                <button type="button" class="chip" :class="{ active: !params.categoryId }" @click="setCategory(null)">全部</button>
                <button
                  v-for="c in categories"
                  :key="c.id"
                  type="button"
                  class="chip"
                  :class="{ active: params.categoryId === c.id }"
                  @click="setCategory(c.id)"
                >
                  {{ c.name }}
                </button>
              </div>
            </div>

            <div class="filter-group">
              <span class="filter-group__title">丢失 / 拾获日期</span>
              <el-date-picker
                v-model="dateRange"
                type="daterange"
                range-separator="至"
                start-placeholder="开始日期"
                end-placeholder="结束日期"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
              <el-button type="primary" plain size="small" class="date-apply" @click="applyDateRange">应用日期范围</el-button>
            </div>

            <div class="filter-group filter-group--last">
              <span class="filter-group__title">校园地点</span>
              <el-select v-model="header.locationId" placeholder="全部地点" clearable filterable style="width: 100%" @change="submitHeaderLocation">
                <el-option v-for="l in locations" :key="l.id" :label="`${l.name}（${l.area}）`" :value="l.id" />
              </el-select>
            </div>
          </div>

          <div class="tips-card card">
            <div class="tips-card__title"><el-icon><InfoFilled /></el-icon> 温馨提示</div>
            <ul>
              <li>信息大厅仅展示已通过管理员审核且正在公示的信息。</li>
              <li>认领他人拾获的物品时，请尽量详细描述物品特征、丢失经过等归属证明。</li>
              <li>物品交接建议选择图书馆、食堂等公共场所，注意保护个人隐私与财物安全。</li>
            </ul>
          </div>
        </aside>

        <!-- 结果区 -->
        <div class="posts-main">
          <div class="result-toolbar card">
            <div class="sort-tabs">
              <button type="button" class="sort-tab" :class="{ active: params.sort === 'latest' }" @click="setSort('latest')">最新发布</button>
              <button type="button" class="sort-tab" :class="{ active: params.sort === 'eventTime' }" @click="setSort('eventTime')">按发生时间</button>
            </div>
            <div class="result-toolbar__info">
              <span v-if="activeFilterText" class="active-filter">{{ activeFilterText }} <button type="button" @click="resetFilters">清除</button></span>
              <span class="result-toolbar__count">共 <b class="num">{{ result.total }}</b> 条信息</span>
            </div>
          </div>

          <div v-if="loading" class="post-grid">
            <div v-for="n in 6" :key="n" class="card result-skeleton"><el-skeleton :rows="4" animated /></div>
          </div>

          <template v-else-if="result.records.length">
            <div class="post-grid">
              <PostCard v-for="post in result.records" :key="post.id" :post="post" />
            </div>
            <div class="result-pagination">
              <el-pagination
                background
                layout="total, prev, pager, next"
                :total="result.total"
                :page-size="params.size"
                :current-page="params.page"
                @current-change="goPage"
              />
            </div>
          </template>

          <div v-else class="card empty-state">
            <div class="empty-state__icon"><el-icon><Search /></el-icon></div>
            <h3>没有找到符合条件的信息</h3>
            <p>可以尝试更换关键词、放宽日期范围，或清空部分筛选条件后再试。</p>
            <div class="empty-actions">
              <el-button type="primary" @click="resetFilters">重置筛选条件</el-button>
              <router-link to="/publish"><el-button>发布一条信息</el-button></router-link>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { InfoFilled, Plus, Search } from '@element-plus/icons-vue'
import PostCard from '@/components/PostCard.vue'
import { categoryApi, locationApi, postApi } from '@/api'
import { POST_TYPES, POST_TYPE_MAP } from '@/constants'

const route = useRoute()
const router = useRouter()

const categories = ref([])
const locations = ref([])
const loading = ref(false)
const result = ref({ records: [], total: 0, page: 1, size: 9, pages: 0 })
const dateRange = ref([])

const params = reactive({
  keyword: '',
  postType: '',
  categoryId: null,
  locationId: null,
  dateFrom: '',
  dateTo: '',
  sort: 'latest',
  page: 1,
  size: 9
})

const header = reactive({ keyword: '', postType: '', categoryId: null, locationId: null })

const activeFilterText = computed(() => {
  const parts = []
  if (params.keyword) parts.push(`关键词“${params.keyword}”`)
  if (params.postType) parts.push(POST_TYPE_MAP[params.postType]?.label || params.postType)
  if (params.categoryId) parts.push(categories.value.find((c) => c.id === params.categoryId)?.name || '指定分类')
  if (params.locationId) parts.push(locations.value.find((l) => l.id === params.locationId)?.name || '指定地点')
  if (params.dateFrom && params.dateTo) parts.push(`${params.dateFrom} 至 ${params.dateTo}`)
  if (params.sort === 'eventTime') parts.push('按发生时间排序')
  return parts.join(' · ')
})

function syncFromQuery() {
  const q = route.query
  params.keyword = typeof q.keyword === 'string' ? q.keyword : ''
  params.postType = typeof q.postType === 'string' && POST_TYPE_MAP[q.postType] ? q.postType : ''
  params.categoryId = q.categoryId ? Number(q.categoryId) || null : null
  params.locationId = q.locationId ? Number(q.locationId) || null : null
  params.dateFrom = typeof q.dateFrom === 'string' ? q.dateFrom : ''
  params.dateTo = typeof q.dateTo === 'string' ? q.dateTo : ''
  params.sort = q.sort === 'eventTime' ? 'eventTime' : 'latest'
  params.page = Math.max(Number(q.page) || 1, 1)

  header.keyword = params.keyword
  header.postType = params.postType
  header.categoryId = params.categoryId
  header.locationId = params.locationId
  dateRange.value = params.dateFrom && params.dateTo ? [params.dateFrom, params.dateTo] : []
}

function buildQuery(source) {
  const query = {}
  if (source.keyword) query.keyword = source.keyword
  if (source.postType) query.postType = source.postType
  if (source.categoryId) query.categoryId = String(source.categoryId)
  if (source.locationId) query.locationId = String(source.locationId)
  if (source.dateFrom && source.dateTo) {
    query.dateFrom = source.dateFrom
    query.dateTo = source.dateTo
  }
  if (source.sort === 'eventTime') query.sort = 'eventTime'
  if (source.page > 1) query.page = String(source.page)
  return query
}

function navigate(overrides = {}) {
  const next = { ...params, ...overrides }
  const query = buildQuery(next)
  const target = router.resolve({ name: 'posts', query }).fullPath
  if (target === route.fullPath) {
    syncFromQuery()
    fetchPosts()
  } else {
    router.push({ name: 'posts', query })
  }
}

async function fetchPosts() {
  loading.value = true
  try {
    const data = await postApi.search({
      keyword: params.keyword || undefined,
      postType: params.postType || undefined,
      categoryId: params.categoryId || undefined,
      locationId: params.locationId || undefined,
      dateFrom: params.dateFrom || undefined,
      dateTo: params.dateTo || undefined,
      sort: params.sort,
      page: params.page,
      size: params.size
    })
    result.value = data
  } catch {
    result.value = { records: [], total: 0, page: params.page, size: params.size, pages: 0 }
  } finally {
    loading.value = false
  }
}

function submitSearch() {
  if (params.dateFrom && params.dateTo && dateRange.value?.length === 2) {
    // 若用户修改了日期输入框但未点应用，以输入框当前值为准
  }
  navigate({
    keyword: header.keyword.trim(),
    postType: header.postType || '',
    categoryId: header.categoryId || null,
    locationId: header.locationId || null,
    page: 1
  })
}

function submitHeaderLocation() {
  navigate({ locationId: header.locationId || null, page: 1 })
}

function setType(value) {
  navigate({ postType: value, page: 1 })
}

function setCategory(value) {
  navigate({ categoryId: value, page: 1 })
}

function setSort(sort) {
  navigate({ sort, page: 1 })
}

function applyDateRange() {
  if (!dateRange.value || dateRange.value.length !== 2) {
    navigate({ dateFrom: '', dateTo: '', page: 1 })
    return
  }
  const [from, to] = dateRange.value
  if (from > to) {
    ElMessage.warning('开始日期不能晚于结束日期')
    return
  }
  navigate({ dateFrom: from, dateTo: to, page: 1 })
}

function resetFilters() {
  header.keyword = ''
  header.postType = ''
  header.categoryId = null
  header.locationId = null
  dateRange.value = []
  navigate({ keyword: '', postType: '', categoryId: null, locationId: null, dateFrom: '', dateTo: '', sort: 'latest', page: 1 })
}

function goPage(page) {
  navigate({ page })
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

watch(
  () => route.query,
  () => {
    syncFromQuery()
    fetchPosts()
  },
  { immediate: true }
)

onMounted(async () => {
  try {
    const [cats, locs] = await Promise.all([categoryApi.listEnabled(), locationApi.listEnabled()])
    categories.value = cats || []
    locations.value = locs || []
  } catch {
    categories.value = []
    locations.value = []
  }
})
</script>

<style scoped>
.posts-page {
  min-height: 70vh;
  background:
    radial-gradient(620px 280px at 90% 0%, rgba(16, 149, 127, 0.07), transparent 65%),
    var(--bg);
}

.posts-search {
  padding: 20px 24px 22px;
  border-radius: 20px;
}

.posts-search__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.posts-search__title h1 {
  font-size: 25px;
  line-height: 1.3;
  letter-spacing: -0.02em;
  color: var(--ink-900);
}

.posts-search__form {
  display: grid;
  grid-template-columns: 1.5fr 0.8fr 0.85fr 0.85fr auto;
  align-items: end;
  gap: 10px;
}

.field label {
  display: block;
  margin-bottom: 6px;
  font-size: 12px;
  font-weight: 600;
  color: var(--ink-500);
}

.field :deep(.el-select),
.field :deep(.el-input) {
  width: 100%;
}

.field :deep(.el-select__wrapper),
.field :deep(.el-input__wrapper) {
  min-height: 44px;
  border-radius: 11px;
  background: #f8fafd;
  box-shadow: 0 0 0 1px #e1e9f4 inset;
}

.field :deep(.el-select__wrapper.is-focused),
.field :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1.5px var(--primary) inset;
}

.posts-search__btn {
  height: 44px;
  border-radius: 11px;
  padding: 0 22px;
}

.posts-layout {
  display: grid;
  grid-template-columns: 270px minmax(0, 1fr);
  gap: 18px;
  align-items: start;
  margin-top: 18px;
}

.posts-aside {
  position: sticky;
  top: 90px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.filter-panel {
  padding: 18px 18px 16px;
}

.filter-panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--line);
}

.filter-panel__head h3 {
  font-size: 15px;
  font-weight: 700;
  color: var(--ink-900);
}

.filter-reset {
  padding: 0;
  border: none;
  background: transparent;
  color: var(--primary);
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
}

.filter-group {
  padding: 14px 0;
  border-bottom: 1px solid var(--line);
}

.filter-group--last {
  padding-bottom: 0;
  border-bottom: none;
}

.filter-group__title {
  display: block;
  margin-bottom: 9px;
  font-size: 12.5px;
  font-weight: 700;
  color: var(--ink-700);
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.chip {
  height: 28px;
  padding: 0 11px;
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
  border-color: #9ad8cb;
  color: #0e7d72;
}

.chip.active {
  border-color: #12937f;
  background: #e9f8f4;
  color: #0b6f65;
  font-weight: 700;
}

.date-apply {
  width: 100%;
  margin-top: 9px;
}

.tips-card {
  padding: 18px 18px 16px;
  background: linear-gradient(160deg, #fffaf0 0%, #fff 100%);
  border-color: #f5e7cb;
  box-shadow: none;
}

.tips-card__title {
  display: flex;
  align-items: center;
  gap: 6px;
  margin-bottom: 10px;
  font-size: 13.5px;
  font-weight: 700;
  color: #9a5b05;
}

.tips-card ul {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.tips-card li {
  position: relative;
  padding-left: 13px;
  font-size: 12px;
  line-height: 1.75;
  color: var(--ink-600);
}

.tips-card li::before {
  content: '';
  position: absolute;
  left: 0;
  top: 8px;
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: #e3a63a;
}

.posts-main {
  min-width: 0;
}

.result-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
  padding: 9px 14px;
  margin-bottom: 14px;
  border-radius: 14px;
  box-shadow: none;
}

.sort-tabs {
  display: flex;
  gap: 4px;
}

.sort-tab {
  padding: 8px 14px;
  border: none;
  border-radius: 9px;
  background: transparent;
  color: var(--ink-500);
  font-size: 13.5px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.16s ease;
}

.sort-tab:hover {
  color: var(--ink-900);
  background: var(--surface-soft);
}

.sort-tab.active {
  color: #0e7d72;
  background: #e8f7f3;
}

.result-toolbar__info {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.active-filter {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 4px 10px;
  border-radius: 999px;
  background: #fff5e3;
  color: #9a5b05;
  font-size: 12px;
  font-weight: 600;
}

.active-filter button {
  padding: 0;
  border: none;
  background: transparent;
  color: var(--primary);
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}

.result-toolbar__count {
  font-size: 12.5px;
  color: var(--ink-500);
}

.result-toolbar__count b {
  color: #0e7d72;
  font-size: 16px;
}

.post-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
}

.result-skeleton {
  padding: 18px;
  min-height: 300px;
}

.result-pagination {
  display: flex;
  justify-content: center;
  padding-top: 22px;
}

.empty-actions {
  display: flex;
  gap: 10px;
  justify-content: center;
  margin-top: 18px;
}

@media (max-width: 1080px) {
  .posts-search__form {
    grid-template-columns: 1fr 1fr;
  }

  .field--keyword {
    grid-column: 1 / 3;
  }

  .posts-search__btn {
    grid-column: 1 / 3;
  }

  .posts-layout {
    grid-template-columns: 1fr;
  }

  .posts-aside {
    position: static;
    display: grid;
    grid-template-columns: 1.4fr 1fr;
    align-items: start;
  }

  .post-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .posts-search {
    padding: 16px;
  }

  .posts-search__form {
    grid-template-columns: 1fr;
  }

  .field--keyword,
  .posts-search__btn {
    grid-column: auto;
  }

  .posts-aside {
    grid-template-columns: 1fr;
  }

  .post-grid {
    grid-template-columns: 1fr;
  }
}
</style>
