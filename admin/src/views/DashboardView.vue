<script setup>
import * as echarts from 'echarts'
import { nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import {
  getHostingBillStatusDistribution,
  getHostingBusinessOverview,
  getHostingPaymentAnalysis,
  getHostingSchoolAnalysis,
  getHostingTrendOverview,
  getHostingUserAnalysis,
} from '@/api/modules/hosting-dashboard'

const periodOptions = [
  { label: '按天查询', value: 1 },
  { label: '按月查询', value: 2 },
  { label: '按年查询', value: 3 },
]

const rangePresets = [
  { key: 'today', label: '今日' },
  { key: '7d', label: '近7天' },
  { key: '30d', label: '近30天' },
  { key: 'month', label: '本月' },
  { key: 'custom', label: '自定义' },
]

const activeTab = ref('user')
const activeRange = ref('7d')
const dateRange = ref([])
const updatedAt = ref('--:--:--')
const loading = ref(false)

const panelFilters = reactive({
  user: { flag: 1, date: today() },
  school: { flag: 2, date: monthText() },
  payment: { flag: 3, date: `${new Date().getFullYear()}` },
})

const business = ref({
  todayIncome: 0,
  monthIncome: 0,
  todayOrderCount: 0,
  pendingBillCount: 0,
  todayNewUsers: 0,
  totalUsers: 0,
  todoTotal: 0,
  attendanceRate: 0,
  leaveCount: 0,
  homeworkCompletionRate: 0,
  wrongPendingCorrectCount: 0,
  pendingLeaveCount: 0,
  pendingPickupCount: 0,
  overtimePickupCount: 0,
  pendingBillAmount: 0,
  contractExpireIn7Days: 0,
})

const userAnalysisCards = ref([])
const schoolAnalysisRows = ref([])
const paymentAnalysisCards = ref([])

const dataCenterRef = ref()
const orderIncomeChartRef = ref()
const userGrowthChartRef = ref()
const incomeChartRef = ref()
const billStatusChartRef = ref()
let orderIncomeChart = null
let userGrowthChart = null
let incomeChart = null
let billStatusChart = null
let resizeObserver = null

function pad(value) {
  return `${value}`.padStart(2, '0')
}

function today() {
  const date = new Date()
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function monthText() {
  const date = new Date()
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}`
}

function formatClock(date = new Date()) {
  return `${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`
}

function pickerType(flag) {
  return flag === 1 ? 'date' : flag === 2 ? 'month' : 'year'
}

function amount(value) {
  return Number(value || 0).toLocaleString('zh-CN', { maximumFractionDigits: 2 })
}

function count(value) {
  return Number(value || 0).toLocaleString('zh-CN')
}

function addDays(base, days) {
  const date = new Date(base)
  date.setDate(date.getDate() + days)
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function monthStartText() {
  const date = new Date()
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-01`
}

function applyRangePreset(key) {
  activeRange.value = key
  const end = today()
  if (key === 'today') {
    dateRange.value = [end, end]
  } else if (key === '7d') {
    dateRange.value = [addDays(new Date(), -6), end]
  } else if (key === '30d') {
    dateRange.value = [addDays(new Date(), -29), end]
  } else if (key === 'month') {
    dateRange.value = [monthStartText(), end]
  }
}

function resolvedRange() {
  const start = dateRange.value?.[0] || addDays(new Date(), -6)
  const end = dateRange.value?.[1] || today()
  return { startDate: start, endDate: end }
}

const mainKpis = [
  {
    key: 'income',
    label: '今日实收',
    unit: '元',
    getValue: () => amount(business.value.todayIncome),
    tip: () => `本月实收 ${amount(business.value.monthIncome)} 元`,
  },
  {
    key: 'orders',
    label: '今日账单',
    unit: '单',
    getValue: () => count(business.value.todayOrderCount),
    tip: () => `待支付 ${count(business.value.pendingBillCount)} 单`,
  },
  {
    key: 'users',
    label: '今日新增',
    unit: '人',
    getValue: () => count(business.value.todayNewUsers),
    tip: () => `用户总数 ${count(business.value.totalUsers)} 人`,
  },
  {
    key: 'todo',
    label: '待办事项',
    unit: '项',
    getValue: () => count(business.value.todoTotal),
    tip: () => '请假 / 接送 / 账单 / 合约 / 错题',
  },
]

const secondaryMetrics = [
  { label: '今日到勤率', getValue: () => `${Number(business.value.attendanceRate || 0)}%` },
  { label: '今日请假', getValue: () => `${count(business.value.leaveCount)} 人` },
  { label: '作业完成率', getValue: () => `${Number(business.value.homeworkCompletionRate || 0)}%` },
  { label: '错题待订正', getValue: () => `${count(business.value.wrongPendingCorrectCount)} 题` },
]

const todoItems = [
  { label: '请假待审批', getValue: () => Number(business.value.pendingLeaveCount || 0), route: '/leaves' },
  { label: '待接送', getValue: () => Number(business.value.pendingPickupCount || 0), route: '/transfer-records' },
  { label: '滞留超时', getValue: () => Number(business.value.overtimePickupCount || 0), route: '/transfer-records' },
  { label: '待支付账单', getValue: () => Number(business.value.pendingBillCount || 0), route: '/orders' },
  { label: '合约7日到期', getValue: () => Number(business.value.contractExpireIn7Days || 0), route: '/services' },
  { label: '错题待订正', getValue: () => Number(business.value.wrongPendingCorrectCount || 0), route: '/mistake-notebook' },
]

function buildUserAnalysisCards(data = {}) {
  return [
    ['总用户统计', count(data.totalUsers), '人'],
    ['手机号用户', count(data.phoneUsers), '人'],
    ['教师用户', count(data.teacherUsers), '人'],
    ['学员用户', count(data.studentUsers), '人'],
    ['家长用户', count(data.parentUsers), '人'],
  ]
}

function buildPaymentAnalysisCards(data = {}) {
  return [
    ['支付总金额', amount(data.sumMoney), '元'],
    ['微信小程序支付金额', amount(data.weiXinXCXMoney), '元'],
    ['微信APP支付金额', amount(data.weiXinAppMoney), '元'],
    ['微信公众号支付金额', amount(data.weiXinGZHMoney), '元'],
    ['支付宝APP支付金额', amount(data.zhiFuBaoAppMoney), '元'],
    ['支付H5支付金额', amount(data.zhiFuBaoH5Money), '元'],
    ['系统支付金额', amount(data.xiTongMoney), '元'],
    ['退款金额', amount(data.refundMoney), '元'],
  ]
}

async function syncPanelData() {
  const [userData, schoolData, paymentData] = await Promise.all([
    getHostingUserAnalysis({ flag: panelFilters.user.flag, date: panelFilters.user.date }),
    getHostingSchoolAnalysis({ flag: panelFilters.school.flag, date: panelFilters.school.date }),
    getHostingPaymentAnalysis({ flag: panelFilters.payment.flag, date: panelFilters.payment.date }),
  ])
  userAnalysisCards.value = buildUserAnalysisCards(userData)
  schoolAnalysisRows.value = (schoolData || []).map((item) => ({
    ...item,
    revenue: amount(item.revenue),
  }))
  paymentAnalysisCards.value = buildPaymentAnalysisCards(paymentData)
}

function ensureCharts() {
  if (orderIncomeChartRef.value && !orderIncomeChart) {
    orderIncomeChart = echarts.init(orderIncomeChartRef.value)
  }
  if (userGrowthChartRef.value && !userGrowthChart) {
    userGrowthChart = echarts.init(userGrowthChartRef.value)
  }
  if (incomeChartRef.value && !incomeChart) {
    incomeChart = echarts.init(incomeChartRef.value)
  }
  if (billStatusChartRef.value && !billStatusChart) {
    billStatusChart = echarts.init(billStatusChartRef.value)
  }
}

function renderOrderIncomeChart(trend = {}) {
  if (!orderIncomeChart) return
  orderIncomeChart.setOption({
    color: ['var(--brand, #ff8c42)', '#4f7cff'],
    tooltip: { trigger: 'axis' },
    legend: {
      data: ['订单数', '订单金额'],
      top: 0,
      textStyle: { color: '#738095' },
    },
    grid: { left: 18, right: 28, top: 40, bottom: 20, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: trend.labels || [],
      axisLine: { lineStyle: { color: '#d8dee9' } },
      axisLabel: { color: '#738095' },
    },
    yAxis: [
      {
        type: 'value',
        name: '单',
        splitLine: { lineStyle: { color: 'rgba(36, 48, 65, 0.08)' } },
        axisLabel: { color: '#738095' },
      },
      {
        type: 'value',
        name: '元',
        splitLine: { show: false },
        axisLabel: { color: '#738095' },
      },
    ],
    series: [
      {
        name: '订单数',
        type: 'line',
        smooth: true,
        symbolSize: 7,
        lineStyle: { width: 3, color: '#ff8c42' },
        itemStyle: { color: '#ff8c42' },
        data: trend.orderCounts || [],
      },
      {
        name: '订单金额',
        type: 'line',
        yAxisIndex: 1,
        smooth: true,
        symbolSize: 7,
        lineStyle: { width: 3, color: '#ff9b57' },
        itemStyle: { color: '#ff9b57' },
        data: trend.orderAmounts || [],
      },
    ],
  })
}

function renderUserGrowthChart(trend = {}) {
  if (!userGrowthChart) return
  userGrowthChart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 18, right: 18, top: 30, bottom: 20, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: trend.labels || [],
      axisLine: { lineStyle: { color: '#d8dee9' } },
      axisLabel: { color: '#738095' },
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: 'rgba(36, 48, 65, 0.08)' } },
      axisLabel: { color: '#738095' },
    },
    series: [
      {
        name: '新增用户',
        type: 'line',
        smooth: true,
        symbolSize: 7,
        lineStyle: { width: 3, color: '#ff8c42' },
        itemStyle: { color: '#ff8c42' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(255, 140, 66, 0.28)' },
            { offset: 1, color: 'rgba(255, 140, 66, 0.02)' },
          ]),
        },
        data: trend.userGrowth || [],
      },
    ],
  })
}

function renderIncomeChart(trend = {}) {
  if (!incomeChart) return
  incomeChart.setOption({
    tooltip: { trigger: 'axis' },
    grid: { left: 18, right: 18, top: 30, bottom: 20, containLabel: true },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: trend.labels || [],
      axisLine: { lineStyle: { color: '#d8dee9' } },
      axisLabel: { color: '#738095' },
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: 'rgba(36, 48, 65, 0.08)' } },
      axisLabel: { color: '#738095' },
    },
    series: [
      {
        name: '平台收入',
        type: 'line',
        smooth: true,
        symbolSize: 7,
        lineStyle: { width: 3, color: '#43c593' },
        itemStyle: { color: '#43c593' },
        areaStyle: {
          color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
            { offset: 0, color: 'rgba(67, 197, 147, 0.25)' },
            { offset: 1, color: 'rgba(67, 197, 147, 0.02)' },
          ]),
        },
        data: trend.incomeAmounts || [],
      },
    ],
  })
}

function renderBillStatusChart(rows = []) {
  if (!billStatusChart) return
  const data = (rows || []).map((item) => ({
    name: item.name,
    value: Number(item.value || 0),
  }))
  const hasData = data.some((item) => item.value > 0)
  billStatusChart.setOption({
    color: ['#ff8c42', '#4f7cff', '#43c593', '#94a3b8', '#ef4444'],
    tooltip: { trigger: 'item' },
    legend: {
      bottom: 0,
      left: 'center',
      textStyle: { color: '#738095', fontSize: 12 },
    },
    series: [
      {
        name: '账单状态',
        type: 'pie',
        radius: ['48%', '72%'],
        center: ['50%', '44%'],
        label: { show: false },
        data: hasData ? data : [{ name: '暂无数据', value: 1, itemStyle: { color: '#e8edf3' } }],
      },
    ],
  })
}

async function loadCharts() {
  await nextTick()
  ensureCharts()
  const range = resolvedRange()
  const [trend, billStatus] = await Promise.all([
    getHostingTrendOverview(range),
    getHostingBillStatusDistribution(),
  ])
  renderOrderIncomeChart(trend)
  renderUserGrowthChart(trend)
  renderIncomeChart(trend)
  renderBillStatusChart(billStatus || [])
}

async function loadBusiness() {
  const data = await getHostingBusinessOverview()
  business.value = {
    ...business.value,
    ...data,
  }
}

async function refreshAll() {
  loading.value = true
  try {
    await Promise.all([loadBusiness(), syncPanelData(), loadCharts()])
    updatedAt.value = formatClock()
    await nextTick()
    handleResize()
  } finally {
    loading.value = false
  }
}

function handleResize() {
  orderIncomeChart?.resize()
  userGrowthChart?.resize()
  incomeChart?.resize()
  billStatusChart?.resize()
}

function onRangePresetClick(key) {
  if (key === 'custom') {
    activeRange.value = 'custom'
    return
  }
  applyRangePreset(key)
  refreshAll()
}

function onCustomRangeChange(value) {
  if (!value || value.length !== 2) return
  activeRange.value = 'custom'
  dateRange.value = value
  refreshAll()
}

watch(
  () => [panelFilters.user.flag, panelFilters.user.date, panelFilters.school.flag, panelFilters.school.date, panelFilters.payment.flag, panelFilters.payment.date],
  () => {
    syncPanelData()
  }
)

onMounted(async () => {
  applyRangePreset('7d')
  await refreshAll()
  window.addEventListener('resize', handleResize)
  await nextTick()
  if (dataCenterRef.value) {
    resizeObserver = new ResizeObserver(() => handleResize())
    resizeObserver.observe(dataCenterRef.value)
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', handleResize)
  resizeObserver?.disconnect()
  resizeObserver = null
  orderIncomeChart?.dispose()
  userGrowthChart?.dispose()
  incomeChart?.dispose()
  billStatusChart?.dispose()
  orderIncomeChart = null
  userGrowthChart = null
  incomeChart = null
  billStatusChart = null
})
</script>

<template>
  <div ref="dataCenterRef" v-loading="loading" class="data-center">
    <el-card shadow="never" class="page-card data-center__header-card">
      <div class="data-center__header">
        <div>
          <strong class="data-center__title">经营数据总览</strong>
          <p class="data-center__desc">支持多维筛选与托管经营指标实时刷新</p>
        </div>
        <div class="data-center__toolbar">
          <el-space wrap>
            <el-button
              v-for="item in rangePresets"
              :key="item.key"
              size="small"
              :type="activeRange === item.key ? 'primary' : 'default'"
              @click="onRangePresetClick(item.key)"
            >
              {{ item.label }}
            </el-button>
            <el-date-picker
              v-model="dateRange"
              type="daterange"
              value-format="YYYY-MM-DD"
              format="YYYY-MM-DD"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              class="data-center__daterange"
              @change="onCustomRangeChange"
            />
            <el-button type="primary" @click="refreshAll">刷新数据</el-button>
          </el-space>
          <span class="data-center__updated">更新于 {{ updatedAt }}</span>
        </div>
      </div>
    </el-card>

    <div class="data-center__kpi-grid">
      <el-card v-for="item in mainKpis" :key="item.key" shadow="hover" class="metric-card data-center__kpi">
        <div class="data-center__kpi-body">
          <div class="data-center__kpi-icon" :class="`is-${item.key}`" />
          <div class="data-center__kpi-content">
            <span class="metric-card__label">{{ item.label }}</span>
            <strong class="metric-card__value">{{ item.getValue() }} <small>{{ item.unit }}</small></strong>
            <span class="data-center__kpi-tip">{{ item.tip() }}</span>
          </div>
        </div>
      </el-card>
    </div>

    <el-card shadow="never" class="page-card">
      <div class="data-center__secondary-grid">
        <div v-for="item in secondaryMetrics" :key="item.label" class="data-center__secondary">
          <span>{{ item.label }}</span>
          <strong>{{ item.getValue() }}</strong>
        </div>
      </div>
    </el-card>

    <div class="data-center__trend-grid">
      <el-card shadow="never" class="page-card chart-card data-center__panel">
        <template #header>
          <div class="chart-header"><strong>订单与收入趋势</strong></div>
        </template>
        <div ref="orderIncomeChartRef" class="dashboard-chart" />
      </el-card>
      <el-card shadow="never" class="page-card data-center__panel data-center__todo-card-wrap">
        <template #header>
          <div class="chart-header"><strong>待办事项</strong></div>
        </template>
        <div class="data-center__todo-list">
          <div v-for="item in todoItems" :key="item.label" class="data-center__todo-item">
            <span>{{ item.label }}</span>
            <el-tag :type="item.getValue() > 0 ? 'danger' : 'info'" effect="plain" round>
              {{ item.getValue() }}
            </el-tag>
          </div>
        </div>
      </el-card>
    </div>

    <div class="data-center__chart-grid">
      <el-card shadow="never" class="page-card chart-card data-center__panel">
        <template #header>
          <div class="chart-header"><strong>用户增长</strong></div>
        </template>
        <div ref="userGrowthChartRef" class="dashboard-chart dashboard-chart--sm" />
      </el-card>
      <el-card shadow="never" class="page-card chart-card data-center__panel">
        <template #header>
          <div class="chart-header"><strong>平台收入</strong></div>
        </template>
        <div ref="incomeChartRef" class="dashboard-chart dashboard-chart--sm" />
      </el-card>
      <el-card shadow="never" class="page-card chart-card data-center__panel">
        <template #header>
          <div class="chart-header"><strong>账单状态分布</strong></div>
        </template>
        <div ref="billStatusChartRef" class="dashboard-chart dashboard-chart--pie" />
      </el-card>
    </div>

    <el-card shadow="never" class="page-card data-center__tabs-card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="用户分析" name="user">
          <div class="dashboard-toolbar dashboard-toolbar--panel">
            <strong>用户分析</strong>
            <el-space wrap class="dashboard-toolbar__actions">
              <el-select v-model="panelFilters.user.flag" class="dashboard-toolbar__select">
                <el-option v-for="item in periodOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
              <el-date-picker v-model="panelFilters.user.date" :type="pickerType(panelFilters.user.flag)" class="dashboard-toolbar__date" />
              <el-button type="primary" @click="syncPanelData">刷新数据</el-button>
            </el-space>
          </div>
          <div class="data-center__stat-grid data-center__stat-grid--5">
            <el-card v-for="item in userAnalysisCards" :key="item[0]" shadow="hover" class="dashboard-sub-card">
              <span class="metric-card__label">{{ item[0] }}</span>
              <strong class="dashboard-sub-card__value">{{ item[1] }}</strong>
              <span class="dashboard-metric__unit">{{ item[2] }}</span>
            </el-card>
          </div>
        </el-tab-pane>

        <el-tab-pane label="学校分析" name="school">
          <div class="dashboard-toolbar dashboard-toolbar--panel">
            <strong>学校分析</strong>
            <el-space wrap class="dashboard-toolbar__actions">
              <el-select v-model="panelFilters.school.flag" class="dashboard-toolbar__select">
                <el-option v-for="item in periodOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
              <el-date-picker v-model="panelFilters.school.date" :type="pickerType(panelFilters.school.flag)" class="dashboard-toolbar__date" />
              <el-button type="primary" @click="syncPanelData">刷新数据</el-button>
            </el-space>
          </div>
          <el-table :data="schoolAnalysisRows" border>
            <el-table-column prop="id" label="编号" width="88" />
            <el-table-column prop="schoolName" label="学校名称" min-width="180" />
            <el-table-column prop="address" label="学校地址" min-width="260" />
            <el-table-column prop="revenue" label="收益" min-width="140" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="支付统计" name="payment">
          <div class="dashboard-toolbar dashboard-toolbar--panel">
            <strong>支付统计</strong>
            <el-space wrap class="dashboard-toolbar__actions">
              <el-select v-model="panelFilters.payment.flag" class="dashboard-toolbar__select">
                <el-option v-for="item in periodOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
              <el-date-picker v-model="panelFilters.payment.date" :type="pickerType(panelFilters.payment.flag)" class="dashboard-toolbar__date" />
              <el-button type="primary" @click="syncPanelData">刷新数据</el-button>
            </el-space>
          </div>
          <div class="data-center__stat-grid data-center__stat-grid--4">
            <el-card v-for="item in paymentAnalysisCards" :key="item[0]" shadow="hover" class="dashboard-sub-card">
              <span class="metric-card__label">{{ item[0] }}</span>
              <strong class="dashboard-sub-card__value">{{ item[1] }}</strong>
              <span class="dashboard-metric__unit">{{ item[2] }}</span>
            </el-card>
          </div>
        </el-tab-pane>

        <el-tab-pane label="待办明细" name="todo">
          <div class="data-center__stat-grid data-center__stat-grid--3">
            <el-card v-for="item in todoItems" :key="`detail-${item.label}`" shadow="hover" class="dashboard-sub-card data-center__todo-card">
              <span class="metric-card__label">{{ item.label }}</span>
              <strong class="dashboard-sub-card__value">{{ item.getValue() }}</strong>
              <span class="dashboard-metric__unit">项</span>
            </el-card>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<style scoped>
.data-center {
  display: flex;
  flex-direction: column;
  gap: 16px;
  width: 100%;
  min-width: 0;
  box-sizing: border-box;
}

.data-center__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.data-center__title {
  color: var(--ink);
  font-size: 18px;
}

.data-center__desc,
.data-center__updated,
.dashboard-metric__unit,
.data-center__kpi-tip {
  color: var(--muted);
}

.data-center__desc {
  margin: 8px 0 0;
  font-size: 13px;
}

.data-center__toolbar {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}

.data-center__daterange {
  width: 260px;
}

.data-center__kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
  width: 100%;
}

.data-center__secondary-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  width: 100%;
}

.data-center__trend-grid {
  display: grid;
  grid-template-columns: minmax(0, 2fr) minmax(280px, 1fr);
  gap: 16px;
  width: 100%;
  align-items: stretch;
}

.data-center__chart-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 16px;
  width: 100%;
  align-items: stretch;
}

.data-center__stat-grid {
  display: grid;
  gap: 16px;
  width: 100%;
}

.data-center__stat-grid--5 {
  grid-template-columns: repeat(5, minmax(0, 1fr));
}

.data-center__stat-grid--4 {
  grid-template-columns: repeat(4, minmax(0, 1fr));
}

.data-center__stat-grid--3 {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

.data-center__tabs-card,
.data-center__panel {
  width: 100%;
  min-width: 0;
}

.data-center__panel {
  height: 100%;
}

.data-center__todo-card-wrap {
  min-height: 360px;
}

.data-center__kpi {
  min-height: 132px;
  width: 100%;
}

.data-center__kpi-body {
  display: flex;
  align-items: center;
  gap: 16px;
}

.data-center__kpi-icon {
  width: 52px;
  height: 52px;
  border-radius: 16px;
  flex-shrink: 0;
  background: rgba(255, 140, 66, 0.12);
  position: relative;
}

.data-center__kpi-icon::after {
  content: '';
  position: absolute;
  inset: 16px;
  border-radius: 6px;
  background: var(--brand);
  opacity: 0.85;
}

.data-center__kpi-icon.is-orders {
  background: rgba(79, 124, 255, 0.12);
}

.data-center__kpi-icon.is-orders::after {
  background: #4f7cff;
}

.data-center__kpi-icon.is-users {
  background: rgba(67, 197, 147, 0.12);
}

.data-center__kpi-icon.is-users::after {
  background: #43c593;
}

.data-center__kpi-icon.is-todo {
  background: rgba(239, 68, 68, 0.12);
}

.data-center__kpi-icon.is-todo::after {
  background: #ef4444;
}

.data-center__kpi-content .metric-card__value {
  margin: 8px 0 6px;
  font-size: 28px;
}

.data-center__kpi-content small {
  margin-left: 4px;
  font-size: 13px;
  font-weight: 500;
  color: var(--muted);
}

.data-center__kpi-tip {
  font-size: 12px;
}

.data-center__secondary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 54px;
  padding: 12px 16px;
  border: 1px solid rgba(36, 48, 65, 0.08);
  border-radius: 14px;
  background: rgba(255, 140, 66, 0.04);
}

.data-center__secondary span {
  color: var(--muted);
}

.data-center__secondary strong {
  color: var(--ink);
  font-size: 18px;
}

.data-center__todo-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
  height: 100%;
  min-height: 280px;
}

.data-center__todo-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex: 1;
  min-height: 42px;
  padding: 8px 4px;
  border-bottom: 1px dashed rgba(36, 48, 65, 0.08);
  color: var(--ink);
}

.data-center__todo-item:last-child {
  border-bottom: none;
}

.chart-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.chart-header strong {
  color: var(--ink);
}

.chart-card :deep(.el-card__body) {
  padding: 12px 12px 4px;
}

.dashboard-chart {
  width: 100%;
  min-width: 0;
  height: 320px;
}

.dashboard-chart--sm,
.dashboard-chart--pie {
  height: 280px;
}

.dashboard-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.dashboard-toolbar--panel {
  margin-bottom: 20px;
}

.dashboard-toolbar__select {
  width: 112px;
}

.dashboard-toolbar__date {
  width: 128px;
}

.dashboard-sub-card {
  min-height: 126px;
  width: 100%;
  box-sizing: border-box;
}

.dashboard-sub-card__value {
  display: block;
  margin: 12px 0 10px;
  font-size: 28px;
  color: var(--ink);
}

.data-center__todo-card {
  border-left: 3px solid var(--brand);
}

@media (max-width: 1400px) {
  .data-center__stat-grid--5 {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 1200px) {
  .data-center__kpi-grid,
  .data-center__secondary-grid,
  .data-center__chart-grid,
  .data-center__stat-grid--4,
  .data-center__stat-grid--3 {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .data-center__trend-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 992px) {
  .data-center__header,
  .data-center__toolbar,
  .dashboard-toolbar,
  .chart-header {
    align-items: stretch;
  }

  .data-center__toolbar {
    align-items: flex-start;
  }

  .data-center__daterange,
  .dashboard-toolbar__actions,
  .dashboard-toolbar__date {
    width: 100%;
  }

  .dashboard-toolbar {
    flex-direction: column;
  }

  .data-center__kpi-grid,
  .data-center__secondary-grid,
  .data-center__chart-grid,
  .data-center__stat-grid--5,
  .data-center__stat-grid--4,
  .data-center__stat-grid--3 {
    grid-template-columns: 1fr;
  }
}
</style>
