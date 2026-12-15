<template>
  <div class="search-page">
    <div class="container page-shell">
      <!-- 顶部紧凑搜索栏 -->
      <div class="search-bar card">
        <div class="search-bar__fields">
          <div class="search-bar__field search-bar__field--station">
            <el-select v-model="header.fromStationId" filterable placeholder="出发站" size="large">
              <el-option v-for="s in stations" :key="s.id" :label="s.name" :value="s.id">
                <span class="station-option"><b>{{ s.name }}</b><small>{{ s.city }} · {{ s.code }}</small></span>
              </el-option>
            </el-select>
          </div>
          <button type="button" class="swap-btn" title="交换出发站与到达站" @click="swapHeader">
            <el-icon><Switch /></el-icon>
          </button>
          <div class="search-bar__field search-bar__field--station">
            <el-select v-model="header.toStationId" filterable placeholder="到达站" size="large">
              <el-option v-for="s in stations" :key="s.id" :label="s.name" :value="s.id">
                <span class="station-option"><b>{{ s.name }}</b><small>{{ s.city }} · {{ s.code }}</small></span>
              </el-option>
            </el-select>
          </div>
          <div class="search-bar__field search-bar__field--date">
            <el-date-picker
              v-model="header.date"
              type="date"
              size="large"
              value-format="YYYY-MM-DD"
              format="YYYY-MM-DD"
              :clearable="false"
              :disabled-date="disabledDate"
              placeholder="乘车日期"
            />
          </div>
          <el-button type="primary" size="large" class="search-bar__btn" @click="submitHeader">
            <el-icon style="margin-right: 6px"><Search /></el-icon>查询
          </el-button>
        </div>
      </div>

      <!-- 查询摘要 -->
      <div class="search-summary">
        <div class="search-summary__route">
          <div class="search-summary__stations">
            <span>{{ fromStationName }}</span>
            <span class="search-summary__arrow"><i></i><el-icon><Right /></el-icon></span>
            <span>{{ toStationName }}</span>
          </div>
          <div class="search-summary__date">
            <el-icon><Calendar /></el-icon>
            {{ params.date ? formatDateCn(params.date) : '' }}
          </div>
        </div>
        <div class="search-summary__count" v-if="!loading">
          共找到 <strong class="num">{{ result.total }}</strong> 趟符合条件的列车
        </div>
      </div>

      <div class="search-layout">
        <!-- 结果列表 -->
        <div class="search-main">
          <div class="result-toolbar card">
            <div class="sort-tabs">
              <button
                v-for="item in sortOptions"
                :key="item.value"
                type="button"
                class="sort-tab"
                :class="{ active: params.sort === item.value }"
                @click="setSort(item.value)"
              >
                {{ item.label }}
              </button>
            </div>
            <div class="result-toolbar__filters">
              <span v-if="activeFilterText" class="active-filter">
                {{ activeFilterText }}
                <button type="button" @click="resetFilters">清除</button>
              </span>
              <span class="result-toolbar__unit">单程 · 成人票</span>
            </div>
          </div>

          <div v-if="loading" class="result-list">
            <div v-for="n in 3" :key="n" class="result-card card result-card--skeleton">
              <el-skeleton :rows="3" animated />
            </div>
          </div>

          <div v-else-if="result.records.length" class="result-list">
            <article
              v-for="(schedule, index) in result.records"
              :key="schedule.id"
              class="result-card card"
              :style="{ animationDelay: `${index * 55}ms` }"
            >
              <div class="result-card__trip">
                <div class="result-card__head">
                  <div class="result-card__train">
                    <span class="result-card__no num">{{ schedule.trainNo }}</span>
                    <span class="type-badge">{{ schedule.trainTypeLabel }}</span>
                  </div>
                  <span
                    class="result-card__stock"
                    :class="{ 'is-tight': schedule.totalAvailable > 0 && schedule.totalAvailable <= 20, 'is-empty': !schedule.totalAvailable }"
                  >
                    {{ stockText(schedule) }}
                  </span>
                </div>

                <div class="trip-timeline">
                  <div class="trip-timeline__station">
                    <strong class="num">{{ formatTime(schedule.departDatetime) }}</strong>
                    <span>{{ schedule.startStationName }}</span>
                    <small>{{ schedule.startStationCity }}</small>
                  </div>
                  <div class="trip-timeline__middle">
                    <span class="trip-timeline__duration">{{ formatDuration(schedule.durationMinutes) }}</span>
                    <div class="trip-timeline__line">
                      <i></i>
                      <b></b>
                      <el-icon><Right /></el-icon>
                    </div>
                    <span class="trip-timeline__direct">直达</span>
                  </div>
                  <div class="trip-timeline__station trip-timeline__station--right">
                    <strong class="num">
                      {{ formatTime(schedule.arriveDatetime) }}
                      <sup v-if="arrivalOffset(schedule.departDatetime, schedule.arriveDatetime) > 0">+{{ arrivalOffset(schedule.departDatetime, schedule.arriveDatetime) }}天</sup>
                    </strong>
                    <span>{{ schedule.endStationName }}</span>
                    <small>{{ schedule.endStationCity }}</small>
                  </div>
                </div>
              </div>

              <div class="result-card__seats">
                <div
                  v-for="seat in schedule.inventories"
                  :key="seat.id"
                  class="seat-row"
                  :class="{ 'is-soldout': seat.availableStock <= 0 || !schedule.bookable }"
                >
                  <div class="seat-row__info">
                    <span class="seat-row__name">{{ seat.seatTypeLabel || SEAT_TYPE_MAP[seat.seatType]?.label }}</span>
                    <span class="seat-row__stock" v-if="seat.availableStock > 0">
                      {{ seat.availableStock <= 10 ? `仅剩 ${seat.availableStock} 张` : `余票 ${seat.availableStock} 张` }}
                    </span>
                    <span class="seat-row__stock seat-row__stock--empty" v-else>已售罄</span>
                  </div>
                  <div class="seat-row__price num">
                    <small>¥</small>{{ Number(seat.price).toFixed(2) }}
                  </div>
                  <el-button
                    :type="seat.availableStock > 0 && schedule.bookable ? 'primary' : 'info'"
                    :plain="seat.availableStock <= 0 || !schedule.bookable"
                    size="default"
                    :disabled="seat.availableStock <= 0 || !schedule.bookable"
                    class="seat-row__btn"
                    @click="book(schedule, seat)"
                  >
                    {{ !schedule.bookable ? '不可预订' : seat.availableStock > 0 ? '预订' : '已售罄' }}
                  </el-button>
                </div>
              </div>
            </article>

            <div class="result-pagination" v-if="result.total > 0">
              <el-pagination
                background
                layout="total, prev, pager, next"
                :total="result.total"
                :page-size="result.size"
                :current-page="result.page"
                @current-change="goPage"
              />
            </div>
          </div>

          <div v-else class="card empty-state">
            <div class="empty-state__icon"><el-icon><Search /></el-icon></div>
            <h3>没有找到符合条件的车次</h3>
            <p>可以尝试调整乘车日期、放宽价格区间或更换出发/到达站。</p>
            <el-button type="primary" @click="resetFilters">重置筛选条件</el-button>
          </div>
        </div>

        <!-- 侧边筛选 -->
        <aside class="search-aside">
          <div class="filter-panel card">
            <div class="filter-panel__head">
              <h3>筛选条件</h3>
              <button type="button" class="filter-reset" @click="resetFilters">重置</button>
            </div>

            <div class="filter-group">
              <span class="filter-group__title">列车类型</span>
              <div class="filter-chips">
                <button
                  v-for="t in TRAIN_TYPES"
                  :key="t.value"
                  type="button"
                  class="chip"
                  :class="{ active: params.trainType === t.value }"
                  @click="setTrainType(t.value)"
                >
                  {{ t.label }}
                </button>
              </div>
            </div>

            <div class="filter-group">
              <span class="filter-group__title">价格区间（元）</span>
              <div class="price-range">
                <el-input-number v-model="priceMin" :min="0" :max="99999" :controls="false" placeholder="最低价" />
                <span>—</span>
                <el-input-number v-model="priceMax" :min="0" :max="99999" :controls="false" placeholder="最高价" />
              </div>
              <el-button class="price-apply" type="primary" plain size="small" @click="applyPrice">应用价格区间</el-button>
              <div class="price-quick">
                <button type="button" @click="setPriceRange('', '100')">¥100 以下</button>
                <button type="button" @click="setPriceRange('100', '300')">¥100–300</button>
                <button type="button" @click="setPriceRange('300', '600')">¥300–600</button>
                <button type="button" @click="setPriceRange('600', '')">¥600 以上</button>
              </div>
            </div>

            <div class="filter-group">
              <span class="filter-group__title">出发时段</span>
              <p class="filter-group__hint">当前支持按出发时间、历时与最低票价排序，可在结果上方切换。</p>
            </div>
          </div>

          <div class="tips-card card">
            <div class="tips-card__title"><el-icon><InfoFilled /></el-icon> 购票提示</div>
            <ul>
              <li>每笔订单最多预订 4 张车票，需填写与证件一致的乘车人姓名。</li>
              <li>下单后请在 30 分钟内完成模拟支付，超时订单将自动取消并释放库存。</li>
              <li>退票手续费按距发车时间阶梯计算，提交退票前可预览实际退款金额。</li>
            </ul>
          </div>
        </aside>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Calendar, InfoFilled, Right, Search, Switch } from '@element-plus/icons-vue'
import { stationApi, ticketApi } from '@/api'
import { SEAT_TYPE_MAP, TRAIN_TYPES, TRAIN_TYPE_MAP } from '@/constants'
import { useAuthStore } from '@/stores/auth'
import {
  addDays,
  arrivalOffset,
  formatDateCn,
  formatDuration,
  formatTime,
  todayStr
} from '@/utils/format'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const stations = ref([])
const loading = ref(false)
const result = ref({ records: [], total: 0, page: 1, size: 10, pages: 0 })

const sortOptions = [
  { value: 'departTime', label: '出发时间' },
  { value: 'duration', label: '历时最短' },
  { value: 'price', label: '价格最低' }
]

const params = reactive({
  fromStationId: null,
  toStationId: null,
  date: '',
  trainType: '',
  minPrice: '',
  maxPrice: '',
  sort: 'departTime',
  page: 1,
  size: 10
})

const header = reactive({ fromStationId: null, toStationId: null, date: '' })
const priceMin = ref(null)
const priceMax = ref(null)

const fromStationName = computed(
  () => stations.value.find((s) => s.id === params.fromStationId)?.name || '出发站'
)
const toStationName = computed(
  () => stations.value.find((s) => s.id === params.toStationId)?.name || '到达站'
)

const activeFilterText = computed(() => {
  const parts = []
  if (params.trainType) parts.push(TRAIN_TYPE_MAP[params.trainType]?.label || params.trainType)
  if (params.minPrice !== '' || params.maxPrice !== '') {
    const min = params.minPrice === '' ? '不限' : `¥${params.minPrice}`
    const max = params.maxPrice === '' ? '不限' : `¥${params.maxPrice}`
    parts.push(`价格 ${min} – ${max}`)
  }
  return parts.join(' · ')
})

function disabledDate(date) {
  const d = new Date(date)
  d.setHours(0, 0, 0, 0)
  const today = new Date()
  today.setHours(0, 0, 0, 0)
  return d < today
}

function syncFromQuery() {
  const q = route.query
  params.fromStationId = q.from ? Number(q.from) : null
  params.toStationId = q.to ? Number(q.to) : null
  params.date = typeof q.date === 'string' ? q.date : ''
  params.trainType = typeof q.trainType === 'string' && TRAIN_TYPE_MAP[q.trainType] ? q.trainType : ''
  params.minPrice = typeof q.minPrice === 'string' && q.minPrice !== '' ? q.minPrice : ''
  params.maxPrice = typeof q.maxPrice === 'string' && q.maxPrice !== '' ? q.maxPrice : ''
  params.sort = ['departTime', 'duration', 'price'].includes(q.sort) ? q.sort : 'departTime'
  params.page = Math.max(Number(q.page) || 1, 1)
  params.size = Math.min(Math.max(Number(q.size) || 10, 1), 50)

  header.fromStationId = params.fromStationId
  header.toStationId = params.toStationId
  header.date = params.date
  priceMin.value = params.minPrice === '' ? null : Number(params.minPrice)
  priceMax.value = params.maxPrice === '' ? null : Number(params.maxPrice)
}

function buildQuery(source) {
  const query = {
    from: String(source.fromStationId),
    to: String(source.toStationId),
    date: source.date
  }
  if (source.trainType) query.trainType = source.trainType
  if (source.minPrice !== '' && source.minPrice !== null && source.minPrice !== undefined) {
    query.minPrice = String(source.minPrice)
  }
  if (source.maxPrice !== '' && source.maxPrice !== null && source.maxPrice !== undefined) {
    query.maxPrice = String(source.maxPrice)
  }
  if (source.sort && source.sort !== 'departTime') query.sort = source.sort
  if (source.page > 1) query.page = String(source.page)
  if (source.size !== 10) query.size = String(source.size)
  return query
}

function navigate(overrides = {}) {
  const next = { ...params, ...overrides }
  const query = buildQuery(next)
  const target = router.resolve({ name: 'search', query }).fullPath
  if (target === route.fullPath) {
    syncFromQuery()
    fetchResults()
  } else {
    router.push({ name: 'search', query })
  }
}

async function fetchResults() {
  if (!params.fromStationId || !params.toStationId || !params.date) return
  loading.value = true
  try {
    const data = await ticketApi.search({
      fromStationId: params.fromStationId,
      toStationId: params.toStationId,
      date: params.date,
      trainType: params.trainType || undefined,
      minPrice: params.minPrice !== '' ? params.minPrice : undefined,
      maxPrice: params.maxPrice !== '' ? params.maxPrice : undefined,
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

function validateHeader() {
  if (!header.fromStationId || !header.toStationId) {
    ElMessage.warning('请选择出发站和到达站')
    return false
  }
  if (header.fromStationId === header.toStationId) {
    ElMessage.warning('出发站和到达站不能相同')
    return false
  }
  if (!header.date) {
    ElMessage.warning('请选择乘车日期')
    return false
  }
  return true
}

function submitHeader() {
  if (!validateHeader()) return
  navigate({
    fromStationId: Number(header.fromStationId),
    toStationId: Number(header.toStationId),
    date: header.date,
    page: 1
  })
}

function swapHeader() {
  const temp = header.fromStationId
  header.fromStationId = header.toStationId
  header.toStationId = temp
}

function setSort(sort) {
  navigate({ sort, page: 1 })
}

function setTrainType(type) {
  navigate({ trainType: params.trainType === type ? '' : type, page: 1 })
}

function applyPrice() {
  const min = priceMin.value
  const max = priceMax.value
  if (min != null && max != null && Number(min) > Number(max)) {
    ElMessage.warning('最低价格不能高于最高价格')
    return
  }
  navigate({
    minPrice: min == null ? '' : String(min),
    maxPrice: max == null ? '' : String(max),
    page: 1
  })
}

function setPriceRange(min, max) {
  priceMin.value = min === '' ? null : Number(min)
  priceMax.value = max === '' ? null : Number(max)
  navigate({ minPrice: min === '' ? '' : String(min), maxPrice: max === '' ? '' : String(max), page: 1 })
}

function resetFilters() {
  priceMin.value = null
  priceMax.value = null
  navigate({ trainType: '', minPrice: '', maxPrice: '', sort: 'departTime', page: 1 })
}

function goPage(page) {
  navigate({ page })
  window.scrollTo({ top: 0, behavior: 'smooth' })
}

function stockText(schedule) {
  if (!schedule.totalAvailable) return '已售罄'
  if (schedule.totalAvailable <= 20) return `余票紧张 · 仅剩 ${schedule.totalAvailable} 张`
  return '余票充足'
}

function book(schedule, seat) {
  const target = {
    name: 'booking',
    params: { scheduleId: schedule.id },
    query: { inventoryId: seat.id }
  }
  if (!auth.isLoggedIn) {
    ElMessage.info('请先登录后再预订车票')
    router.push({ name: 'login', query: { redirect: `/booking/${schedule.id}?inventoryId=${seat.id}` } })
    return
  }
  router.push(target)
}

watch(
  () => route.query,
  () => {
    if (!route.query.from || !route.query.to || !route.query.date) return
    syncFromQuery()
    fetchResults()
  },
  { immediate: true }
)

onMounted(async () => {
  try {
    stations.value = await stationApi.listEnabled()
  } catch {
    stations.value = []
  }
  if (!route.query.from || !route.query.to || !route.query.date) {
    const from = stations.value.find((s) => s.name === '北京南') || stations.value[0]
    const to = stations.value.find((s) => s.name === '上海虹桥') || stations.value[1]
    if (from && to) {
      router.replace({
        name: 'search',
        query: { from: String(from.id), to: String(to.id), date: addDays(todayStr(), 1) }
      })
    }
  }
})
</script>

<style scoped>
.search-page {
  min-height: 70vh;
  background:
    radial-gradient(620px 280px at 90% 0%, rgba(21, 101, 224, 0.07), transparent 65%),
    var(--bg);
}

/* 搜索栏 */
.search-bar {
  padding: 16px 18px;
  border-radius: 20px;
}

.search-bar__fields {
  display: flex;
  align-items: center;
  gap: 10px;
}

.search-bar__field {
  flex: 1;
}

.search-bar__field--station {
  min-width: 0;
  flex: 1.2;
}

.search-bar__field--date {
  flex: 0.95;
  max-width: 190px;
}

.search-bar__field :deep(.el-select),
.search-bar__field :deep(.el-date-editor) {
  width: 100%;
}

.search-bar__field :deep(.el-select__wrapper),
.search-bar__field :deep(.el-input__wrapper) {
  min-height: 44px;
  border-radius: 11px;
  background: #f8fafd;
  box-shadow: 0 0 0 1px #e1e9f4 inset;
}

.search-bar__field :deep(.el-select__wrapper.is-focused),
.search-bar__field :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1.5px var(--primary) inset;
}

.search-bar__field :deep(.el-select__selected-item),
.search-bar__field :deep(.el-input__inner) {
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
  flex-shrink: 0;
  width: 34px;
  height: 34px;
  border: 1px solid var(--line-strong);
  border-radius: 50%;
  background: #fff;
  color: var(--primary);
  cursor: pointer;
  transition: transform 0.25s ease, border-color 0.2s ease;
}

.swap-btn:hover {
  transform: rotate(180deg);
  border-color: var(--primary);
}

.search-bar__btn {
  height: 44px;
  padding: 0 24px;
  border-radius: 11px;
  flex-shrink: 0;
}

/* 摘要 */
.search-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  flex-wrap: wrap;
  padding: 22px 4px 18px;
}

.search-summary__route {
  display: flex;
  align-items: center;
  gap: 18px;
  flex-wrap: wrap;
}

.search-summary__stations {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 24px;
  font-weight: 800;
  letter-spacing: -0.02em;
  color: var(--ink-900);
}

.search-summary__arrow {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  color: var(--primary);
  font-size: 16px;
}

.search-summary__arrow i {
  width: 38px;
  height: 1px;
  background: repeating-linear-gradient(90deg, #9cbdec 0 5px, transparent 5px 9px);
}

.search-summary__date {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 12px;
  border-radius: 10px;
  background: var(--primary-soft);
  color: var(--primary-dark);
  font-size: 13px;
  font-weight: 600;
}

.search-summary__count {
  font-size: 13.5px;
  color: var(--ink-500);
}

.search-summary__count strong {
  margin: 0 2px;
  font-size: 19px;
  color: var(--primary-dark);
}

/* 布局 */
.search-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 292px;
  gap: 20px;
  align-items: start;
}

.search-main {
  display: flex;
  flex-direction: column;
  gap: 14px;
  min-width: 0;
}

.result-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  flex-wrap: wrap;
  padding: 10px 16px;
  border-radius: 14px;
  box-shadow: none;
}

.sort-tabs {
  display: flex;
  align-items: center;
  gap: 4px;
}

.sort-tab {
  position: relative;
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
  color: var(--primary-dark);
  background: var(--primary-soft);
}

.result-toolbar__filters {
  display: flex;
  align-items: center;
  gap: 12px;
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

.result-toolbar__unit {
  font-size: 12px;
  color: var(--ink-400);
}

.result-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

/* 结果卡片 */
.result-card {
  display: grid;
  grid-template-columns: minmax(0, 1.12fr) minmax(0, 1fr);
  overflow: hidden;
  border-radius: 18px;
  animation: fadeUp 0.45s ease both;
  transition: box-shadow 0.22s ease, border-color 0.22s ease;
}

.result-card:hover {
  border-color: #c5d8f5;
  box-shadow: var(--shadow-md);
}

.result-card--skeleton {
  display: block;
  padding: 24px;
}

.result-card__trip {
  padding: 20px 22px;
}

.result-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 20px;
}

.result-card__train {
  display: flex;
  align-items: center;
  gap: 8px;
}

.result-card__no {
  font-size: 22px;
  font-weight: 700;
  color: var(--ink-900);
  line-height: 1;
}

.result-card__stock {
  font-size: 11.5px;
  font-weight: 600;
  color: var(--success);
}

.result-card__stock.is-tight {
  color: #c47a08;
}

.result-card__stock.is-empty {
  color: var(--ink-400);
}

.trip-timeline {
  display: flex;
  align-items: center;
  gap: 12px;
}

.trip-timeline__station {
  min-width: 80px;
}

.trip-timeline__station--right {
  text-align: right;
}

.trip-timeline__station strong {
  display: block;
  font-size: 27px;
  line-height: 1.1;
  font-weight: 700;
  color: var(--ink-900);
}

.trip-timeline__station strong sup {
  margin-left: 2px;
  font-family: var(--font-sans);
  font-size: 10px;
  font-weight: 600;
  color: var(--primary);
  vertical-align: super;
}

.trip-timeline__station span {
  display: block;
  margin-top: 6px;
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-800);
}

.trip-timeline__station small {
  display: block;
  font-size: 11.5px;
  color: var(--ink-400);
}

.trip-timeline__middle {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  min-width: 72px;
}

.trip-timeline__duration {
  font-size: 11.5px;
  font-weight: 600;
  color: var(--ink-500);
}

.trip-timeline__line {
  display: flex;
  align-items: center;
  width: 100%;
  color: var(--primary);
  font-size: 12px;
}

.trip-timeline__line i {
  width: 7px;
  height: 7px;
  border: 2px solid var(--primary);
  border-radius: 50%;
}

.trip-timeline__line b {
  flex: 1;
  height: 2px;
  margin: 0 3px;
  background: linear-gradient(90deg, #9dc0f2, #cddff8);
}

.trip-timeline__direct {
  font-size: 10.5px;
  color: var(--ink-400);
}

/* 席别区域 */
.result-card__seats {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 2px;
  padding: 14px 18px;
  border-left: 1px solid var(--line);
  background: #fbfcfe;
}

.seat-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 6px;
  border-radius: 10px;
  transition: background-color 0.16s ease;
}

.seat-row:hover {
  background: #f3f7fe;
}

.seat-row.is-soldout {
  opacity: 0.66;
}

.seat-row__info {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 1px;
}

.seat-row__name {
  font-size: 13.5px;
  font-weight: 700;
  color: var(--ink-800);
}

.seat-row__stock {
  font-size: 11px;
  color: var(--success);
}

.seat-row__stock--empty {
  color: var(--ink-400);
}

.seat-row__price {
  min-width: 82px;
  text-align: right;
  font-size: 20px;
  font-weight: 700;
  color: var(--primary-dark);
  white-space: nowrap;
}

.seat-row__price small {
  margin-right: 1px;
  font-size: 12px;
  font-weight: 600;
}

.seat-row__btn {
  min-width: 72px;
}

.result-pagination {
  display: flex;
  justify-content: center;
  padding: 12px 0 4px;
}

/* 侧边栏 */
.search-aside {
  position: sticky;
  top: 90px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.filter-panel {
  padding: 20px 20px 18px;
}

.filter-panel__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 14px;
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
  padding: 16px 0;
  border-bottom: 1px solid var(--line);
}

.filter-group:last-child {
  padding-bottom: 0;
  border-bottom: none;
}

.filter-group__title {
  display: block;
  margin-bottom: 10px;
  font-size: 12.5px;
  font-weight: 700;
  color: var(--ink-700);
}

.filter-group__hint {
  font-size: 12px;
  line-height: 1.75;
  color: var(--ink-500);
}

.filter-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 7px;
}

.chip {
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

.price-range {
  display: flex;
  align-items: center;
  gap: 7px;
  color: var(--ink-400);
}

.price-range :deep(.el-input-number) {
  width: 100%;
  flex: 1;
}

.price-range :deep(.el-input__wrapper) {
  padding-left: 10px;
  padding-right: 10px;
  border-radius: 9px;
  background: #f8fafd;
}

.price-apply {
  width: 100%;
  margin-top: 10px;
}

.price-quick {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px;
  margin-top: 10px;
}

.price-quick button {
  padding: 5px 4px;
  border: 1px dashed var(--line-strong);
  border-radius: 8px;
  background: #fff;
  color: var(--ink-600);
  font-size: 11.5px;
  cursor: pointer;
  transition: all 0.16s ease;
}

.price-quick button:hover {
  border-color: var(--primary);
  color: var(--primary);
  background: var(--primary-soft);
}

.tips-card {
  padding: 18px 20px;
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

@media (max-width: 1020px) {
  .search-layout {
    grid-template-columns: 1fr;
  }

  .search-aside {
    position: static;
    display: grid;
    grid-template-columns: 1.3fr 1fr;
    align-items: start;
  }
}

@media (max-width: 820px) {
  .search-bar__fields {
    flex-wrap: wrap;
  }

  .search-bar__field--station {
    flex: 1 1 40%;
  }

  .search-bar__field--date {
    flex: 1 1 45%;
    max-width: none;
  }

  .search-bar__btn {
    flex: 1 1 30%;
  }

  .result-card {
    grid-template-columns: 1fr;
  }

  .result-card__seats {
    border-left: none;
    border-top: 1px solid var(--line);
  }
}

@media (max-width: 640px) {
  .search-bar {
    padding: 12px;
  }

  .search-bar__field--station {
    flex: 1 1 100%;
  }

  .swap-btn {
    margin: -2px auto;
    transform: rotate(90deg);
  }

  .swap-btn:hover {
    transform: rotate(270deg);
  }

  .search-bar__field--date {
    flex: 1 1 100%;
  }

  .search-summary__stations {
    font-size: 20px;
  }

  .result-toolbar {
    padding: 8px 10px;
  }

  .result-toolbar__unit {
    display: none;
  }

  .result-card__trip {
    padding: 16px;
  }

  .trip-timeline__station strong {
    font-size: 23px;
  }

  .search-aside {
    grid-template-columns: 1fr;
  }
}
</style>
