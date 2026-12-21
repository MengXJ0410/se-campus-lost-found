<template>
  <div class="admin-page dashboard">
    <div class="admin-page__head">
      <div>
        <h1>数据看板</h1>
        <p>汇总平台信息发布、认领进度、招领成功率与失物高发地点等核心运营指标，数据来源于当前业务库。</p>
      </div>
      <el-button :loading="loading" @click="loadDashboard">
        <el-icon style="margin-right: 5px"><Refresh /></el-icon>刷新数据
      </el-button>
    </div>

    <template v-if="data">
      <!-- 核心指标 -->
      <div class="stat-grid">
        <div class="stat-card card">
          <div class="stat-card__top">
            <span class="stat-card__icon stat-card__icon--green"><el-icon><CircleCheck /></el-icon></span>
            <span class="stat-card__label">招领成功率</span>
          </div>
          <strong class="stat-card__value num">{{ Number(data.successRate || 0).toFixed(2) }}<small>%</small></strong>
          <div class="stat-card__sub">
            <span>已完成 <b class="num">{{ data.completedPostCount }}</b></span>
            <span>交接中 <b class="num">{{ data.reservedPostCount }}</b></span>
            <span>公示中 <b class="num">{{ data.publishedPostCount }}</b></span>
          </div>
          <div class="stat-card__hint">已完成 ÷（公示中 + 交接中 + 已完成）× 100%</div>
        </div>

        <div class="stat-card card">
          <div class="stat-card__top">
            <span class="stat-card__icon stat-card__icon--blue"><el-icon><Document /></el-icon></span>
            <span class="stat-card__label">信息发布总数</span>
          </div>
          <strong class="stat-card__value num">{{ formatNumber(data.postCount) }}</strong>
          <div class="stat-card__sub">
            <span>今日新增 <b class="num">{{ data.todayPostCount }}</b></span>
            <span>寻物 <b class="num">{{ data.lostPostCount }}</b></span>
            <span>招领 <b class="num">{{ data.foundPostCount }}</b></span>
          </div>
          <div class="stat-card__hint">待审核 <b class="num">{{ data.pendingPostCount }}</b> 条，请及时处理</div>
        </div>

        <div class="stat-card card">
          <div class="stat-card__top">
            <span class="stat-card__icon stat-card__icon--violet"><el-icon><Tickets /></el-icon></span>
            <span class="stat-card__label">认领申请总数</span>
          </div>
          <strong class="stat-card__value num">{{ formatNumber(data.claimCount) }}</strong>
          <div class="stat-card__sub">
            <span>待审核 <b class="num">{{ data.pendingClaimCount }}</b></span>
            <span>待交接 <b class="num">{{ data.approvedClaimCount }}</b></span>
            <span>已完成 <b class="num">{{ data.completedClaimCount }}</b></span>
          </div>
          <div class="stat-card__hint">已驳回 {{ data.rejectedClaimCount }} 条 · 已撤销 {{ data.cancelledClaimCount }} 条</div>
        </div>

        <div class="stat-card card">
          <div class="stat-card__top">
            <span class="stat-card__icon stat-card__icon--amber"><el-icon><User /></el-icon></span>
            <span class="stat-card__label">注册用户</span>
          </div>
          <strong class="stat-card__value num">{{ formatNumber(data.userCount) }}</strong>
          <div class="stat-card__sub">
            <span>正常用户 <b class="num">{{ data.activeUserCount }}</b></span>
            <span>物品分类 <b class="num">{{ data.categoryCount }}</b></span>
            <span>校园地点 <b class="num">{{ data.locationCount }}</b></span>
          </div>
          <div class="stat-card__hint">今日新增认领申请 <b class="num">{{ data.todayClaimCount }}</b> 条</div>
        </div>
      </div>

      <!-- 图表 -->
      <div class="chart-grid">
        <section class="card chart-card">
          <div class="chart-card__head">
            <div>
              <h2>近 7 天发布与认领趋势</h2>
              <p>柱状图表示每日新增寻物/招领信息与认领申请数量，折线表示每日确认完成的认领数量。</p>
            </div>
            <div class="chart-card__legend">
              <span><i class="dot dot--blue"></i>发布信息</span>
              <span><i class="dot dot--green"></i>认领申请</span>
              <span><i class="dot dot--violet"></i>完成认领</span>
            </div>
          </div>
          <div ref="trendChartRef" class="chart-card__canvas"></div>
        </section>

        <section class="card chart-card">
          <div class="chart-card__head">
            <div>
              <h2>有效信息分类分布</h2>
              <p>统计公示中、交接中与已完成的信息在各类物品中的数量。</p>
            </div>
          </div>
          <div class="type-chart-wrap">
            <div ref="typeChartRef" class="chart-card__canvas chart-card__canvas--donut"></div>
            <div v-if="!data.categoryDistribution.length" class="chart-empty">暂无有效信息数据</div>
          </div>
        </section>
      </div>

      <!-- 高发地点与快捷入口 -->
      <div class="bottom-grid">
        <section class="card routes-card">
          <div class="routes-card__head">
            <div>
              <h2>失物高发地点 Top 5</h2>
              <p>按有效信息（公示中、交接中、已完成）数量排序，包含寻物与招领信息。</p>
            </div>
          </div>
          <div v-if="data.hotLocations.length" class="route-rank-list">
            <div v-for="(loc, index) in data.hotLocations" :key="loc.name" class="route-rank">
              <span class="route-rank__no" :class="{ 'is-top': index < 3 }">{{ index + 1 }}</span>
              <div class="route-rank__main">
                <div class="route-rank__top">
                  <strong>{{ loc.name }} <small>{{ loc.area }}</small></strong>
                  <span>寻物 <b>{{ loc.lostCount }}</b> · 招领 <b>{{ loc.foundCount }}</b></span>
                </div>
                <div class="route-rank__bar">
                  <i :style="{ width: `${routePercent(loc.postCount)}%` }"></i>
                </div>
              </div>
              <strong class="route-rank__amount num">{{ loc.postCount }} 条</strong>
            </div>
          </div>
          <div v-else class="routes-empty">暂无有效信息数据</div>
        </section>

        <section class="card quick-card">
          <h2>运营快捷入口</h2>
          <p>快速进入常用管理功能</p>
          <div class="quick-list">
            <router-link to="/admin/posts" class="quick-item">
              <span class="quick-item__icon quick-item__icon--blue"><el-icon><Document /></el-icon></span>
              <div>
                <strong>信息审核 <span v-if="data.pendingPostCount > 0" class="quick-item__badge">{{ data.pendingPostCount }} 待审</span></strong>
                <small>审核发布信息、处理违规内容</small>
              </div>
              <el-icon class="quick-item__arrow"><ArrowRight /></el-icon>
            </router-link>
            <router-link to="/admin/claims" class="quick-item">
              <span class="quick-item__icon quick-item__icon--green"><el-icon><Tickets /></el-icon></span>
              <div><strong>认领记录</strong><small>查看全部认领申请与交接进度</small></div>
              <el-icon class="quick-item__arrow"><ArrowRight /></el-icon>
            </router-link>
            <router-link to="/admin/categories" class="quick-item">
              <span class="quick-item__icon quick-item__icon--amber"><el-icon><Collection /></el-icon></span>
              <div><strong>分类管理</strong><small>维护物品分类与展示顺序</small></div>
              <el-icon class="quick-item__arrow"><ArrowRight /></el-icon>
            </router-link>
            <router-link to="/admin/locations" class="quick-item">
              <span class="quick-item__icon quick-item__icon--violet"><el-icon><Location /></el-icon></span>
              <div><strong>地点管理</strong><small>维护校园地点与所属区域</small></div>
              <el-icon class="quick-item__arrow"><ArrowRight /></el-icon>
            </router-link>
          </div>
        </section>
      </div>
    </template>

    <div v-else class="dash-skeleton">
      <div class="stat-grid">
        <div v-for="n in 4" :key="n" class="card dash-skeleton__card"><el-skeleton :rows="2" animated /></div>
      </div>
      <div class="card dash-skeleton__chart"><el-skeleton :rows="6" animated /></div>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import {
  ArrowRight,
  CircleCheck,
  Collection,
  Document,
  Location,
  Refresh,
  Tickets,
  User
} from '@element-plus/icons-vue'
import { adminApi } from '@/api'
import { formatNumber } from '@/utils/format'

const loading = ref(true)
const data = ref(null)
const trendChartRef = ref(null)
const typeChartRef = ref(null)
let trendChart = null
let typeChart = null

const CHART_COLORS = ['#1565e0', '#16a085', '#f5a623', '#6a5ae0', '#ef6f6c', '#38a3d8', '#8e9db3']

function routePercent(count) {
  const list = data.value?.hotLocations || []
  const max = Math.max(...list.map((item) => item.postCount), 1)
  return Math.max(8, Math.round((count / max) * 100))
}

function renderCharts() {
  if (!data.value) return
  const trend = data.value.postTrend || []
  const labels = trend.map((item) => String(item.date).slice(5))
  const postCounts = trend.map((item) => item.postCount)
  const claimCounts = trend.map((item) => item.claimCount)
  const completedCounts = trend.map((item) => item.completedCount)

  if (trendChartRef.value) {
    if (!trendChart) trendChart = echarts.init(trendChartRef.value)
    trendChart.setOption({
      color: ['#1565e0', '#18a58c', '#7c6cf0'],
      tooltip: {
        trigger: 'axis',
        backgroundColor: 'rgba(14,30,56,0.92)',
        borderWidth: 0,
        textStyle: { color: '#fff', fontSize: 12 },
        axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(21,101,224,0.06)' } },
        formatter(params) {
          const title = params[0]?.axisValue || ''
          const lines = params.map((item) => `<div style="margin-top:4px">${item.marker}${item.seriesName}：<b>${item.value}</b></div>`)
          return `<div style="font-weight:600;margin-bottom:2px">${title}</div>${lines.join('')}`
        }
      },
      grid: { left: 42, right: 24, top: 28, bottom: 30 },
      xAxis: {
        type: 'category',
        data: labels,
        axisLine: { lineStyle: { color: '#dfe7f2' } },
        axisTick: { show: false },
        axisLabel: { color: '#7c8da6', fontSize: 11 }
      },
      yAxis: [
        {
          type: 'value',
          name: '数量',
          minInterval: 1,
          nameTextStyle: { color: '#94a3b8', fontSize: 11, padding: [0, 0, 0, -22] },
          splitLine: { lineStyle: { color: '#eef2f8', type: 'dashed' } },
          axisLabel: { color: '#7c8da6', fontSize: 11 }
        }
      ],
      series: [
        {
          name: '发布信息',
          type: 'bar',
          barWidth: 16,
          barGap: '20%',
          data: postCounts,
          itemStyle: {
            borderRadius: [6, 6, 0, 0],
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: '#4b92f5' },
              { offset: 1, color: '#1565e0' }
            ])
          }
        },
        {
          name: '认领申请',
          type: 'bar',
          barWidth: 16,
          data: claimCounts,
          itemStyle: {
            borderRadius: [6, 6, 0, 0],
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: '#39c7ac' },
              { offset: 1, color: '#12937f' }
            ])
          }
        },
        {
          name: '完成认领',
          type: 'line',
          smooth: true,
          symbol: 'circle',
          symbolSize: 7,
          data: completedCounts,
          lineStyle: { width: 3, color: '#7c6cf0' },
          itemStyle: { color: '#7c6cf0', borderColor: '#fff', borderWidth: 2 }
        }
      ]
    })
  }

  if (typeChartRef.value) {
    if (!typeChart) typeChart = echarts.init(typeChartRef.value)
    const distribution = data.value.categoryDistribution || []
    typeChart.setOption({
      color: CHART_COLORS,
      tooltip: {
        trigger: 'item',
        backgroundColor: 'rgba(14,30,56,0.92)',
        borderWidth: 0,
        textStyle: { color: '#fff', fontSize: 12 },
        formatter: '{b}：{c} 条（{d}%）'
      },
      legend: {
        bottom: 0,
        left: 'center',
        icon: 'circle',
        itemWidth: 8,
        itemHeight: 8,
        itemGap: 12,
        textStyle: { color: '#64748b', fontSize: 11.5 }
      },
      series: [
        {
          name: '有效信息',
          type: 'pie',
          radius: ['54%', '76%'],
          center: ['50%', '43%'],
          avoidLabelOverlap: true,
          padAngle: 3,
          itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
          label: { show: false },
          labelLine: { show: false },
          data: distribution.map((item) => ({ name: item.label || item.name, value: item.value }))
        }
      ]
    })
  }
}

function resizeCharts() {
  trendChart?.resize()
  typeChart?.resize()
}

async function loadDashboard() {
  loading.value = true
  try {
    data.value = await adminApi.dashboard()
    await nextTick()
    renderCharts()
  } catch {
    // 拦截器已提示
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadDashboard()
  window.addEventListener('resize', resizeCharts)
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', resizeCharts)
  trendChart?.dispose()
  typeChart?.dispose()
  trendChart = null
  typeChart = null
})
</script>

<style scoped>
.stat-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.stat-card {
  padding: 20px 20px 16px;
  border-radius: 18px;
  transition: transform 0.2s ease, box-shadow 0.2s ease;
}

.stat-card:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-md);
}

.stat-card__top {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-bottom: 12px;
}

.stat-card__icon {
  display: grid;
  place-items: center;
  width: 36px;
  height: 36px;
  border-radius: 11px;
  font-size: 18px;
}

.stat-card__icon--blue {
  background: var(--primary-soft);
  color: var(--primary);
}

.stat-card__icon--green {
  background: #e8f7f3;
  color: #0f8f7a;
}

.stat-card__icon--violet {
  background: var(--violet-soft);
  color: var(--violet);
}

.stat-card__icon--amber {
  background: var(--accent-soft);
  color: #c47a08;
}

.stat-card__label {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-500);
}

.stat-card__value {
  display: block;
  font-size: 29px;
  line-height: 1.2;
  font-weight: 700;
  color: var(--ink-900);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.stat-card__value small {
  margin-left: 2px;
  font-size: 16px;
  font-weight: 600;
  color: var(--ink-500);
}

.stat-card__sub {
  display: flex;
  flex-wrap: wrap;
  gap: 3px 11px;
  margin-top: 11px;
  padding-top: 10px;
  border-top: 1px dashed var(--line);
  font-size: 11.5px;
  color: var(--ink-400);
}

.stat-card__sub b {
  font-weight: 600;
  color: var(--ink-700);
}

.stat-card__hint {
  margin-top: 7px;
  font-size: 11px;
  color: var(--ink-400);
}

.stat-card__hint b {
  color: var(--ink-600);
}

.chart-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.65fr) minmax(0, 1fr);
  gap: 16px;
}

.chart-card {
  padding: 20px 22px 16px;
  border-radius: 18px;
  min-width: 0;
}

.chart-card__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.chart-card__head h2,
.routes-card__head h2,
.quick-card h2 {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-900);
}

.chart-card__head p,
.routes-card__head p,
.quick-card > p {
  margin-top: 3px;
  font-size: 12px;
  color: var(--ink-500);
}

.chart-card__legend {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  font-size: 12px;
  color: var(--ink-500);
}

.chart-card__legend span {
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
}

.dot--blue {
  background: #1565e0;
}

.dot--green {
  background: #18a58c;
}

.dot--violet {
  background: #7c6cf0;
}

.chart-card__canvas {
  width: 100%;
  height: 290px;
  margin-top: 8px;
}

.chart-card__canvas--donut {
  height: 290px;
}

.type-chart-wrap {
  position: relative;
}

.chart-empty {
  position: absolute;
  inset: 0 0 40px;
  display: grid;
  place-items: center;
  font-size: 12.5px;
  color: var(--ink-400);
  pointer-events: none;
}

.bottom-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.65fr) minmax(0, 1fr);
  gap: 16px;
  align-items: stretch;
}

.routes-card {
  padding: 20px 22px 18px;
  border-radius: 18px;
}

.route-rank-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
  margin-top: 18px;
}

.route-rank {
  display: flex;
  align-items: center;
  gap: 12px;
}

.route-rank__no {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 26px;
  height: 26px;
  border-radius: 9px;
  background: #f1f5fa;
  color: var(--ink-500);
  font-family: var(--font-num);
  font-size: 12px;
  font-weight: 700;
}

.route-rank__no.is-top {
  background: #e8f7f3;
  color: #0e7d72;
}

.route-rank__main {
  flex: 1;
  min-width: 0;
}

.route-rank__top {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 6px;
}

.route-rank__top strong {
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-800);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.route-rank__top strong small {
  margin-left: 4px;
  font-size: 11px;
  font-weight: 500;
  color: var(--ink-400);
}

.route-rank__top span {
  flex-shrink: 0;
  font-size: 11.5px;
  color: var(--ink-400);
}

.route-rank__top b {
  color: var(--ink-700);
  font-weight: 600;
}

.route-rank__bar {
  height: 6px;
  border-radius: 999px;
  background: #eef2f8;
  overflow: hidden;
}

.route-rank__bar i {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #35c7a2, #0f8f7a);
  transition: width 0.5s ease;
}

.route-rank__amount {
  flex-shrink: 0;
  min-width: 54px;
  text-align: right;
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-900);
}

.routes-empty {
  padding: 40px 0;
  text-align: center;
  font-size: 13px;
  color: var(--ink-400);
}

.quick-card {
  padding: 20px 20px 16px;
  border-radius: 18px;
}

.quick-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-top: 12px;
}

.quick-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 9px 8px;
  border-radius: 11px;
  transition: background-color 0.18s ease;
}

.quick-item:hover {
  background: var(--surface-soft);
}

.quick-item__icon {
  display: grid;
  place-items: center;
  flex-shrink: 0;
  width: 34px;
  height: 34px;
  border-radius: 10px;
  font-size: 16px;
}

.quick-item__icon--blue {
  background: var(--primary-soft);
  color: var(--primary);
}

.quick-item__icon--green {
  background: #e8f7f3;
  color: #0f8f7a;
}

.quick-item__icon--amber {
  background: var(--accent-soft);
  color: #c47a08;
}

.quick-item__icon--violet {
  background: var(--violet-soft);
  color: var(--violet);
}

.quick-item div {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  line-height: 1.4;
}

.quick-item strong {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-800);
}

.quick-item__badge {
  padding: 1px 7px;
  border-radius: 999px;
  background: var(--danger-soft);
  color: #b52b36;
  font-size: 10.5px;
  font-weight: 700;
}

.quick-item small {
  font-size: 11px;
  color: var(--ink-400);
}

.quick-item__arrow {
  color: var(--ink-300, #b6c3d4);
  font-size: 14px;
  transition: transform 0.18s ease, color 0.18s ease;
}

.quick-item:hover .quick-item__arrow {
  color: #0f8f7a;
  transform: translateX(3px);
}

.dash-skeleton {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.dash-skeleton__card {
  padding: 22px;
}

.dash-skeleton__chart {
  padding: 26px;
}

@media (max-width: 1180px) {
  .stat-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .chart-grid,
  .bottom-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .stat-grid {
    grid-template-columns: 1fr;
  }

  .stat-card__value {
    font-size: 26px;
  }

  .chart-card,
  .routes-card,
  .quick-card {
    padding: 16px;
  }

  .chart-card__canvas {
    height: 250px;
  }
}
</style>
