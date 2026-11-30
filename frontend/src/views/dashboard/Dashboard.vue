<template>
  <div>
    <div class="dashboard-hero">
      <div>
        <div class="eyebrow">工作台</div>
        <h2>欢迎回来，{{ userStore.roleLabel }} {{ userStore.userInfo?.realName }}</h2>
        <p>{{ heroText }}</p>
      </div>
      <el-button v-if="primaryAction" type="primary" @click="$router.push(primaryAction.path)">
        {{ primaryAction.label }}
      </el-button>
    </div>

    <el-row :gutter="16" style="margin-bottom: 18px;">
      <el-col :span="6" :xs="12" class="dashboard-stat" v-for="card in statsCards" :key="card.label">
        <el-card shadow="never" class="stat-card" v-loading="loading">
          <div class="stat-value" :style="{ color: card.color || '#333' }">{{ card.value }}</div>
          <div class="stat-label">{{ card.label }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row v-if="userStore.isStudent" :gutter="16" style="margin-bottom: 18px;">
      <el-col :span="24">
        <el-card shadow="never">
          <template #header><span style="font-weight: 600;">个人档案概览</span></template>
          <el-descriptions :column="4" size="small" border>
            <el-descriptions-item label="姓名">{{ summary.studentName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="学号">{{ summary.studentNo || '-' }}</el-descriptions-item>
            <el-descriptions-item label="学院">{{ summary.college || '-' }}</el-descriptions-item>
            <el-descriptions-item label="专业">{{ summary.major || '-' }}</el-descriptions-item>
            <el-descriptions-item label="班级">{{ summary.className || '-' }}</el-descriptions-item>
            <el-descriptions-item label="档案状态">
              <el-tag :type="summary.myArchiveStatus === ARCHIVE_STATUS.ARCHIVED ? 'success' : 'warning'" size="small">
                {{ summary.myArchiveStatus }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="齐备性">{{ summary.archiveCompleteness || '0/3' }}</el-descriptions-item>
            <el-descriptions-item label="缺失材料">
              {{ summary.missingMaterials?.length ? summary.missingMaterials.join('、') : '无' }}
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>

    <el-row v-if="dashboardCharts.length" :gutter="16" style="margin-bottom: 16px;">
      <el-col v-for="chart in dashboardCharts" :key="chart.key" :span="chartColSpan" :xs="24" style="margin-bottom: 16px;">
        <el-card shadow="never" class="chart-card" v-loading="analyticsLoading">
          <template #header><span style="font-weight: 600;">{{ chart.title }}</span></template>
          <div class="bar-list">
            <div v-for="item in chart.items" :key="item.name" class="bar-item">
              <div class="bar-meta">
                <span>{{ item.name }}</span>
                <strong>{{ item.displayValue ?? item.value }}</strong>
              </div>
              <div class="bar-track">
                <div class="bar-fill" :class="chart.className" :style="{ width: chartWidth(item, chart) + '%' }" />
              </div>
              <div v-if="item.detail" class="sub-meta">{{ item.detail }}</div>
            </div>
            <el-empty v-if="!chart.items.length" description="暂无数据" :image-size="80" />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="12" :xs="24">
        <el-card shadow="never" class="work-card">
          <template #header><span style="font-weight: 600;">待办预警</span></template>
          <div v-loading="todoLoading">
            <div v-if="todos.length > 0" class="todo-list">
              <div v-for="item in todos" :key="item.title + item.description" class="todo-item" @click="$router.push(item.path)">
                <el-tag :type="item.type" size="small">{{ item.title }}</el-tag>
                <div class="todo-text">{{ item.description }}</div>
              </div>
            </div>
            <el-empty v-else description="暂无待办" :image-size="80" />
          </div>
        </el-card>
      </el-col>

      <el-col :span="12" :xs="24">
        <el-card shadow="never" class="work-card">
          <template #header><span style="font-weight: 600;">快捷操作</span></template>
          <el-row :gutter="12">
            <el-col :span="12" v-for="action in quickActions" :key="action.label" style="margin-bottom: 12px;">
              <el-button class="quick-action" @click="$router.push(action.path)">
                <el-icon><component :is="action.icon" /></el-icon>
                {{ action.label }}
              </el-button>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { Folder, Promotion, Search, Upload, User } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/userStore'
import { getDashboardAnalytics, getDashboardSummary, getDashboardTodos } from '@/api/dashboard'
import { ARCHIVE_STATUS } from '@/utils/constants'

const userStore = useUserStore()
const loading = ref(false)
const todoLoading = ref(false)
const analyticsLoading = ref(false)
const summary = ref({})
const todos = ref([])
const analytics = ref({})

const roleHeroText = {
  ADMIN: '维护基础账号、学生数据和系统运行审计，关注平台整体数据质量。',
  COUNSELOR: '跟进本学院学生基础信息、材料上传、成绩奖惩和缺失材料补齐。',
  REVIEWER: '处理本学院材料初审，关注待审核、退回和通过情况。',
  ARCHIVIST: '完成材料终审、归档确认和调档转递流转管理。',
  STUDENT: '查看本人档案状态、材料齐备性和调档进度。'
}

const rolePrimaryAction = {
  ADMIN: { label: '用户管理', path: '/system/users' },
  COUNSELOR: { label: '上传材料', path: '/materials/upload' },
  REVIEWER: { label: '材料审核', path: '/materials/review' },
  ARCHIVIST: { label: '转递管理', path: '/transfer' },
  STUDENT: { label: '查看档案', path: '/search' }
}

const heroText = computed(() => roleHeroText[userStore.role] || roleHeroText.ADMIN)
const primaryAction = computed(() => rolePrimaryAction[userStore.role] || rolePrimaryAction.ADMIN)

const statDefs = {
  ADMIN: [
    { key: 'studentTotal', label: '学生总数' },
    { key: 'archivedCount', label: '已归档', color: '#2f9e44' },
    { key: 'userCount', label: '系统用户' },
    { key: 'collegeCount', label: '学院数量', color: '#13a8a8' }
  ],
  COUNSELOR: [
    { key: 'collegeStudentTotal', label: '本学院学生' },
    { key: 'uploadedMaterialCount', label: '已上传材料' },
    { key: 'pendingMaterial', label: '待审核材料', color: '#d48806' },
    { key: 'returnedMaterial', label: '被退回材料', color: '#cf1322' }
  ],
  REVIEWER: [
    { key: 'pendingInitialReview', label: '待初审材料', color: '#d48806' },
    { key: 'approvedThisMonth', label: '本月审核通过', color: '#2f9e44' },
    { key: 'returnedThisMonth', label: '本月退回', color: '#cf1322' },
    { key: 'collegeStudentTotal', label: '本学院学生' }
  ],
  ARCHIVIST: [
    { key: 'pendingFinalReview', label: '待终审材料', color: '#d48806' },
    { key: 'pendingTransfer', label: '待审核调档' },
    { key: 'organizingCount', label: '整理中' },
    { key: 'shippedThisMonth', label: '本月寄出', color: '#2f9e44' }
  ],
  STUDENT: [
    { key: 'myArchiveStatus', label: '档案状态', color: '#1266d6' },
    { key: 'archiveCompleteness', label: '档案齐备性' },
    { key: 'archivedMaterialCount', label: '已归档材料' },
    { key: 'myTransferStatus', label: '调档状态', color: '#d48806' }
  ]
}

const statsCards = computed(() => {
  const defs = statDefs[userStore.role] || statDefs.ADMIN
  return defs.map(d => ({
    label: d.label,
    value: summary.value[d.key] ?? '-',
    color: d.color || undefined
  }))
})

const roleActions = {
  ADMIN: [
    { label: '导入学生', path: '/students/import', icon: Upload },
    { label: '学生列表', path: '/students', icon: User },
    { label: '用户管理', path: '/system/users', icon: User },
    { label: '系统日志', path: '/system/logs', icon: Folder },
    { label: '档案查询', path: '/search', icon: Search }
  ],
  COUNSELOR: [
    { label: '上传材料', path: '/materials/upload', icon: Upload },
    { label: '成绩导入', path: '/grades/import', icon: Upload },
    { label: '奖惩录入', path: '/rewards/entry', icon: User },
    { label: '材料列表', path: '/materials', icon: Folder }
  ],
  REVIEWER: [
    { label: '材料审核', path: '/materials/review', icon: Folder },
    { label: '材料列表', path: '/materials', icon: Folder },
    { label: '学生列表', path: '/students', icon: User }
  ],
  ARCHIVIST: [
    { label: '材料终审', path: '/materials/review', icon: Folder },
    { label: '转递管理', path: '/transfer', icon: Promotion },
    { label: '档案查询', path: '/search', icon: Search }
  ],
  STUDENT: [
    { label: '调档申请', path: '/transfer/apply', icon: Promotion },
    { label: '转递记录', path: '/transfer', icon: Promotion },
    { label: '档案查询', path: '/search', icon: Search }
  ]
}

const quickActions = computed(() => roleActions[userStore.role] || roleActions.ADMIN)
const chartColSpan = computed(() => (dashboardCharts.value.length === 1 ? 24 : 12))

const dashboardCharts = computed(() => {
  const charts = {
    ADMIN: [
      chartConfig('archiveStatus', '全校归档分布', analytics.value.archiveStatus, 'archive'),
      chartConfig('collegeArchiveRates', '学院归档率', normalizeRateRows(analytics.value.collegeArchiveRates), 'college', 100)
    ],
    COUNSELOR: [
      chartConfig('archiveStatus', '本学院归档分布', analytics.value.archiveStatus, 'archive'),
      chartConfig('materialStatus', '本学院材料状态', analytics.value.materialStatus, 'material')
    ],
    REVIEWER: [
      chartConfig('materialStatus', '本学院材料初审状态', analytics.value.materialStatus, 'material'),
      chartConfig('archiveStatus', '本学院归档分布', analytics.value.archiveStatus, 'archive')
    ],
    ARCHIVIST: [
      chartConfig('materialStatus', '材料终审状态', analytics.value.materialStatus, 'material'),
      chartConfig('transferStatus', '调档流程状态', analytics.value.transferStatus, 'transfer')
    ],
    STUDENT: [
      chartConfig('myTransferStatus', '我的调档进度', analytics.value.myTransferStatus, 'transfer')
    ]
  }
  return (charts[userStore.role] || charts.ADMIN).filter(chart => chart.items.length > 0)
})

function chartConfig(key, title, items = [], className, base = null) {
  return {
    key,
    title,
    items: Array.isArray(items) ? items : [],
    className,
    base
  }
}

function normalizeRateRows(rows = []) {
  if (!Array.isArray(rows)) return []
  return rows.map(row => ({
    ...row,
    value: Number(row.rate || 0),
    displayValue: `${row.rate || 0}%`,
    detail: `${row.archived || 0}/${row.total || 0} 已归档`
  }))
}

function chartWidth(item, chart) {
  const value = Number(item.value || 0)
  if (chart.base) {
    return Math.max(0, Math.min(100, value))
  }
  const total = chart.items.reduce((sum, row) => sum + Number(row.value || 0), 0)
  return total === 0 ? 0 : Math.round((value / total) * 100)
}

async function loadSummary() {
  loading.value = true
  try {
    const res = await getDashboardSummary()
    if (res.code === 200) summary.value = res.data
  } finally {
    loading.value = false
  }
}

async function loadTodos() {
  todoLoading.value = true
  try {
    const res = await getDashboardTodos()
    if (res.code === 200) todos.value = res.data
  } finally {
    todoLoading.value = false
  }
}

async function loadAnalytics() {
  analyticsLoading.value = true
  try {
    const res = await getDashboardAnalytics()
    if (res.code === 200) analytics.value = res.data
  } finally {
    analyticsLoading.value = false
  }
}

onMounted(() => {
  loadSummary()
  loadTodos()
  loadAnalytics()
})
</script>

<style scoped>
.dashboard-hero {
  min-height: 128px;
  padding: 24px 26px;
  margin-bottom: 18px;
  border-radius: 8px;
  background:
    linear-gradient(90deg, rgba(18, 102, 214, 0.94), rgba(16, 35, 63, 0.9)),
    url('/src/assets/hero.png') center / cover;
  color: #fff;
  display: flex;
  justify-content: space-between;
  align-items: center;
  box-shadow: 0 14px 30px rgba(18, 102, 214, 0.18);
}

.eyebrow {
  font-size: 13px;
  color: rgba(255, 255, 255, 0.72);
  margin-bottom: 8px;
}

.dashboard-hero h2 {
  font-size: 26px;
  margin-bottom: 8px;
}

.dashboard-hero p {
  color: rgba(255, 255, 255, 0.82);
}

.stat-card {
  text-align: center;
  cursor: default;
  transition: transform 0.2s;
}

.stat-card:hover {
  transform: translateY(-2px);
}

.stat-value {
  font-size: 34px;
  font-weight: 800;
}

.stat-label,
.sub-meta {
  font-size: 14px;
  color: #8993a4;
  margin-top: 4px;
}

.chart-card,
.work-card {
  min-height: 270px;
}

.bar-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.bar-meta {
  display: flex;
  justify-content: space-between;
  font-size: 14px;
  color: #333;
  margin-bottom: 6px;
}

.bar-track {
  height: 10px;
  background: #eef2f7;
  border-radius: 999px;
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  min-width: 4px;
  border-radius: 999px;
}

.bar-fill.archive {
  background: #2f9e44;
}

.bar-fill.material {
  background: #1266d6;
}

.bar-fill.transfer {
  background: #d48806;
}

.bar-fill.college {
  background: #13a8a8;
}

.todo-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.todo-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 12px;
  border: 1px solid #e6ebf2;
  border-radius: 7px;
  cursor: pointer;
  transition: background-color 0.2s, border-color 0.2s;
}

.todo-item:hover {
  background: #f7f9fc;
  border-color: #cfd8e6;
}

.todo-text {
  flex: 1;
  color: #333;
  font-size: 14px;
  line-height: 20px;
}

.quick-action {
  width: 100%;
  height: 56px;
  justify-content: flex-start;
  gap: 8px;
}
@media (max-width: 768px) {
  .dashboard-hero {
    flex-direction: column;
    align-items: flex-start;
    gap: 10px;
    padding: 16px;
  }

  .dashboard-stat, .work-card {
    margin-bottom: 10px;
  }
}
</style>
