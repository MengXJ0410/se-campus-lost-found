<template>
  <div class="admin-page dashboard">
    <div class="admin-page__head">
      <div>
        <h1>数据看板</h1>
        <p>实时汇总平台用户、车次、订单与营收等核心业务指标，数据来源于当前业务库。</p>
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
            <span class="stat-card__icon stat-card__icon--blue"><el-icon><Coin /></el-icon></span>
            <span class="stat-card__label">累计有效营收</span>
          </div>
          <strong class="stat-card__value num">{{ formatMoney(data.totalRevenue) }}</strong>
          <div class="stat-card__sub">
            <span>今日营收 <b class="num">{{ formatMoney(data.todayRevenue) }}</b></span>
            <span>累计退款 <b class="num">{{ formatMoney(data.totalRefundAmount) }}</b></span>
          </div>
        </div>

        <div class="stat-card card">
          <div class="stat-card__top">
            <span class="stat-card__icon stat-card__icon--green"><el-icon><Tickets /></el-icon></span>
            <span class="stat-card__label">订单总数</span>
          </div>
          <strong class="stat-card__value num">{{ formatNumber(data.orderCount) }}</strong>
          <div class="stat-card__sub">
            <span>已支付 <b class="num">{{ data.paidOrderCount }}</b></span>
            <span>待支付 <b class="num">{{ data.pendingOrderCount }}</b></span>
            <span>已退票 <b class="num">{{ data.refundedOrderCount }}</b></span>
          </div>
        </div>

        <div class="stat-card card">
          <div class="stat-card__top">
            <span class="stat-card__icon stat-card__icon--violet"><el-icon><User /></el-icon></span>
            <span class="stat-card__label">注册用户</span>
          </div>
          <strong class="stat-card__value num">{{ formatNumber(data.userCount) }}</strong>
          <div class="stat-card__sub">
            <span>正常用户 <b class="num">{{ data.activeUserCount }}</b></span>
            <span>车站 <b class="num">{{ data.stationCount }}</b></span>
            <span>列车 <b class="num">{{ data.trainCount }}</b></span>
          </div>
        </div>

        <div class="stat-card card">
          <div class="stat-card__top">
            <span class="stat-card__icon stat-card__icon--amber"><el-icon><Calendar /></el-icon></span>
            <span class="stat-card__label">发车计划</span>
          </div>
          <strong class="stat-card__value num">{{ formatNumber(data.scheduleCount) }}</strong>
          <div class="stat-card__sub">
            <span>可售计划 <b class="num">{{ data.upcomingScheduleCount }}</b></span>
            <span>已售车票 <b class="num">{{ data.ticketsSold }}</b> 张</span>
          </div>
        </div>
      </div>

      <!-- 图表 -->
      <div class="chart-grid">
        <section class="card chart-card">
          <div class="chart-card__head">
            <div>
              <h2>近 7 天订单趋势</h2>
              <p>柱状图表示每日新增订单数，折线表示当日新增订单中已支付的金额（模拟支付）。</p>
            </div>
            <div class="chart-card__legend">
              <span><i class="dot dot--blue"></i>订单数</span>
              <span><i class="dot dot--amber"></i>成交金额</span>
            </div>
          </div>
          <div ref="trendChartRef" class="chart-card__canvas"></div>
        </section>

        <section class="card chart-card">
          <div class="chart-card__head">
            <div>
              <h2>已售车票车型分布</h2>
              <p>按已支付（含后续退票）订单的票数统计。</p>
            </div>
          </div>
          <div class="type-chart-wrap">
            <div ref="typeChartRef" class="chart-card__canvas chart-card__canvas--donut"></div>
            <div v-if="!data.trainTypeDistribution.length" class="chart-empty">暂无已售车票数据</div>
          </div>
        </section>
      </div>

      <!-- 热门线路与快捷入口 -->
      <div class="bottom-grid">
        <section class="card routes-card">
          <div class="routes-card__head">
            <div>
              <h2>热门线路 Top 5</h2>
              <p>按已支付订单售出的车票数量排序。</p>
            </div>
          </div>
          <div v-if="data.popularRoutes.length" class="route-rank-list">
            <div v-for="(route, index) in data.popularRoutes" :key="route.route" class="route-rank">
              <span class="route-rank__no" :class="{ 'is-top': index < 3 }">{{ index + 1 }}</span>
              <div class="route-rank__main">
                <div class="route-rank__top">
                  <strong>{{ route.route }}</strong>
                  <span><b class="num">{{ route.tickets }}</b> 张 · {{ route.orderCount }} 单</span>
                </div>
                <div class="route-rank__bar">
                  <i :style="{ width: `${routePercent(route.tickets)}%` }"></i>
                </div>
              </div>
              <strong class="route-rank__amount num">{{ formatMoney(route.amount) }}</strong>
            </div>
          </div>
          <div v-else class="routes-empty">暂无成交订单数据</div>
        </section>

        <section class="card quick-card">
          <h2>运营快捷入口</h2>
          <p>快速进入常用管理功能</p>
          <div class="quick-list">
            <router-link to="/admin/schedules" class="quick-item">
              <span class="quick-item__icon quick-item__icon--blue"><el-icon><Calendar /></el-icon></span>
              <div><strong>发车计划</strong><small>新增排班、调整票价与定员</small></div>
              <el-icon class="quick-item__arrow"><ArrowRight /></el-icon>
            </router-link>
            <router-link to="/admin/trains" class="quick-item">
              <span class="quick-item__icon quick-item__icon--green"><el-icon><Van /></el-icon></span>
              <div><strong>列车管理</strong><small>维护车次与席别模板</small></div>
              <el-icon class="quick-item__arrow"><ArrowRight /></el-icon>
            </router-link>
            <router-link to="/admin/stations" class="quick-item">
              <span class="quick-item__icon quick-item__icon--amber"><el-icon><Location /></el-icon></span>
              <div><strong>车站管理</strong><small>维护车站基础信息</small></div>
              <el-icon class="quick-item__arrow"><ArrowRight /></el-icon>
            </router-link>
            <router-link to="/admin/orders" class="quick-item">
              <span class="quick-item__icon quick-item__icon--violet"><el-icon><Tickets /></el-icon></span>
              <div><strong>订单管理</strong><small>查询订单、取消未支付订单</small></div>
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
  Calendar,
  Coin,
  Location,
  Refresh,
  Tickets,
  User,
  Van
} from '@element-plus/icons-vue'
import { adminApi } from '@/api'
import { formatMoney, formatNumber } from '@/utils/format'

const loading = ref(true)
const data = ref(null)
const trendChartRef = ref(null)
const typeChartRef = ref(null)
let trendChart = null
let typeChart = null

const CHART_COLORS = ['#1565e0', '#2fbf9b', '#f5a623', '#6a5ae0', '#ef6f6c', '#38a3d8']

function routePercent(tickets) {
  const list = data.value?.popularRoutes || []
  const max = Math.max(...list.map((item) => item.tickets), 1)
  return Math.max(8, Math.round((tickets / max) * 100))
}

function renderCharts() {
  if (!data.value) return
  const trend = data.value.orderTrend || []
  const labels = trend.map((item) => String(item.date).slice(5))
  const counts = trend.map((item) => item.orderCount)
  const amounts = trend.map((item) => Number(item.paidAmount || 0))

  if (trendChartRef.value) {
    if (!trendChart) trendChart = echarts.init(trendChartRef.value)
    trendChart.setOption({
      color: ['#1565e0', '#f5a623'],
      tooltip: {
        trigger: 'axis',
        backgroundColor: 'rgba(14,30,56,0.92)',
        borderWidth: 0,
        textStyle: { color: '#fff', fontSize: 12 },
        axisPointer: { type: 'shadow', shadowStyle: { color: 'rgba(21,101,224,0.06)' } },
        formatter(params) {
          const title = params[0]?.axisValue || ''
          const lines = params.map((item) => {
            const value = item.seriesName === '成交金额' ? formatMoney(item.value) : `${item.value} 单`
            return `<div style="margin-top:4px">${item.marker}${item.seriesName}：<b>${value}</b></div>`
          })
          return `<div style="font-weight:600;margin-bottom:2px">${title}</div>${lines.join('')}`
        }
      },
      grid: { left: 46, right: 58, top: 26, bottom: 30 },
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
          name: '订单数',
          minInterval: 1,
          nameTextStyle: { color: '#94a3b8', fontSize: 11, padding: [0, 0, 0, -20] },
          splitLine: { lineStyle: { color: '#eef2f8', type: 'dashed' } },
          axisLabel: { color: '#7c8da6', fontSize: 11 }
        },
        {
          type: 'value',
          name: '金额（元）',
          nameTextStyle: { color: '#94a3b8', fontSize: 11, padding: [0, -24, 0, 0] },
          splitLine: { show: false },
          axisLabel: { color: '#7c8da6', fontSize: 11 }
        }
      ],
      series: [
        {
          name: '订单数',
          type: 'bar',
          barWidth: 22,
          data: counts,
          itemStyle: {
            borderRadius: [7, 7, 0, 0],
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: '#4b92f5' },
              { offset: 1, color: '#1565e0' }
            ])
          }
        },
        {
          name: '成交金额',
          type: 'line',
          yAxisIndex: 1,
          smooth: true,
          symbol: 'circle',
          symbolSize: 7,
          data: amounts,
          lineStyle: { width: 3, color: '#f5a623' },
          itemStyle: { color: '#f5a623', borderColor: '#fff', borderWidth: 2 },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(245,166,35,0.22)' },
              { offset: 1, color: 'rgba(245,166,35,0.01)' }
            ])
          }
        }
      ]
    })
  }

  if (typeChartRef.value) {
    if (!typeChart) typeChart = echarts.init(typeChartRef.value)
    const distribution = data.value.trainTypeDistribution || []
    typeChart.setOption({
      color: CHART_COLORS,
      tooltip: {
        trigger: 'item',
        backgroundColor: 'rgba(14,30,56,0.92)',
        borderWidth: 0,
        textStyle: { color: '#fff', fontSize: 12 },
        formatter: '{b}：{c} 张（{d}%）'
      },
      legend: {
        bottom: 0,
        left: 'center',
        icon: 'circle',
        itemWidth: 8,
        itemHeight: 8,
        itemGap: 14,
        textStyle: { color: '#64748b', fontSize: 11.5 }
      },
      series: [
        {
          name: '已售车票',
          type: 'pie',
          radius: ['54%', '76%'],
          center: ['50%', '43%'],
          avoidLabelOverlap: true,
          padAngle: 3,
          itemStyle: { borderRadius: 6, borderColor: '#fff', borderWidth: 2 },
          label: { show: false },
          labelLine: { show: false },
          data: distribution.map((item) => ({ name: item.label, value: item.value }))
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
  padding: 20px 20px 17px;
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
  background: var(--success-soft);
  color: var(--success);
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

.stat-card__sub {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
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
  gap: 14px;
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

.dot--amber {
  background: #f5a623;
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
  background: var(--primary-soft);
  color: var(--primary-dark);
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
  background: linear-gradient(90deg, #4b92f5, #1565e0);
  transition: width 0.5s ease;
}

.route-rank__amount {
  flex-shrink: 0;
  min-width: 86px;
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
  background: var(--success-soft);
  color: var(--success);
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
  font-size: 13px;
  font-weight: 600;
  color: var(--ink-800);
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
  color: var(--primary);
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
