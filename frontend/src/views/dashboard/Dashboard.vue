<template>
  <div>
    <div style="margin-bottom: 20px;">
      <h3 style="font-weight: 600; color: #333;">欢迎回来，{{ userStore.roleLabel }} {{ userStore.userInfo?.realName }}</h3>
    </div>

    <el-row :gutter="16" style="margin-bottom: 20px;">
      <el-col :span="6" v-for="card in statsCards" :key="card.label">
        <el-card shadow="never" class="stat-card" v-loading="loading">
          <div class="stat-value" :style="{ color: card.color || '#333' }">{{ card.value }}</div>
          <div class="stat-label">{{ card.label }}</div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 学生基本信息面板 -->
    <el-row v-if="userStore.isStudent" :gutter="16" style="margin-bottom: 20px;">
      <el-col :span="24">
        <el-card shadow="never">
          <template #header><span style="font-weight: 600;">个人信息</span></template>
          <el-descriptions :column="4" size="small" border>
            <el-descriptions-item label="姓名">{{ summary.studentName || '-' }}</el-descriptions-item>
            <el-descriptions-item label="学号">{{ summary.studentNo || '-' }}</el-descriptions-item>
            <el-descriptions-item label="学院">{{ summary.college || '-' }}</el-descriptions-item>
            <el-descriptions-item label="专业">{{ summary.major || '-' }}</el-descriptions-item>
            <el-descriptions-item label="班级">{{ summary.className || '-' }}</el-descriptions-item>
            <el-descriptions-item label="档案状态">
              <el-tag :type="summary.myArchiveStatus === '已归档' ? 'success' : 'warning'" size="small">
                {{ summary.myArchiveStatus }}
              </el-tag>
            </el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><span style="font-weight: 600;">快捷操作</span></template>
          <el-row :gutter="12">
            <el-col :span="12" v-for="action in quickActions" :key="action.label" style="margin-bottom: 12px;">
              <el-button style="width: 100%; height: 56px;" @click="$router.push(action.path)">
                <el-icon style="margin-right: 6px;"><component :is="action.icon" /></el-icon>
                {{ action.label }}
              </el-button>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="never">
          <template #header><span style="font-weight: 600;">系统信息</span></template>
          <el-descriptions :column="1" size="small">
            <el-descriptions-item label="数据库">MySQL 8.0.42</el-descriptions-item>
            <el-descriptions-item label="后端">Spring Boot 3.2.5</el-descriptions-item>
            <el-descriptions-item label="前端">Vue 3 + Element Plus</el-descriptions-item>
            <el-descriptions-item label="认证方式">JWT (2h过期)</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { User, Upload, Search, Promotion, Folder } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/userStore'
import { getDashboardSummary } from '@/api/dashboard'

const userStore = useUserStore()
const loading = ref(false)
const summary = ref({})

const statDefs = {
  ADMIN: [
    { key: 'studentTotal', label: '学生总数' },
    { key: 'archivedCount', label: '已归档', color: '#67c23a' },
    { key: 'userCount', label: '系统用户' },
    { key: 'pendingTransfer', label: '待处理调档', color: '#e6a23c' }
  ],
  COUNSELOR: [
    { key: 'collegeStudentTotal', label: '本学院学生' },
    { key: 'uploadedMaterialCount', label: '已上传材料' },
    { key: 'pendingMaterial', label: '待审核材料', color: '#e6a23c' },
    { key: 'returnedMaterial', label: '被退回材料', color: '#f56c6c' }
  ],
  REVIEWER: [
    { key: 'pendingInitialReview', label: '待初审材料', color: '#e6a23c' },
    { key: 'approvedThisMonth', label: '本月审核通过', color: '#67c23a' },
    { key: 'returnedThisMonth', label: '本月退回', color: '#f56c6c' },
    { key: 'collegeStudentTotal', label: '本学院学生' }
  ],
  ARCHIVIST: [
    { key: 'pendingFinalReview', label: '待终审材料', color: '#e6a23c' },
    { key: 'pendingTransfer', label: '待审核调档' },
    { key: 'organizingCount', label: '整理中' },
    { key: 'shippedThisMonth', label: '本月寄出', color: '#67c23a' }
  ],
  STUDENT: [
    { key: 'myArchiveStatus', label: '档案状态', color: '#409eff' },
    { key: 'archivedMaterialCount', label: '已归档材料' },
    { key: 'totalRequiredMaterials', label: '需归档总数' },
    { key: 'myTransferStatus', label: '调档状态', color: '#e6a23c' }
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
    { label: '导入学生', path: '/students/import', icon: 'Upload' },
    { label: '学生列表', path: '/students', icon: 'User' },
    { label: '上传材料', path: '/materials/upload', icon: 'Upload' },
    { label: '材料审核', path: '/materials/review', icon: 'Folder' },
    { label: '转递管理', path: '/transfer', icon: 'Promotion' },
    { label: '用户管理', path: '/system/users', icon: 'User' }
  ],
  COUNSELOR: [
    { label: '上传材料', path: '/materials/upload', icon: 'Upload' },
    { label: '成绩导入', path: '/grades/import', icon: 'Upload' },
    { label: '奖惩录入', path: '/rewards/entry', icon: 'User' },
    { label: '材料列表', path: '/materials', icon: 'Folder' }
  ],
  REVIEWER: [
    { label: '材料审核', path: '/materials/review', icon: 'Folder' },
    { label: '材料列表', path: '/materials', icon: 'Folder' },
    { label: '学生列表', path: '/students', icon: 'User' }
  ],
  ARCHIVIST: [
    { label: '材料终审', path: '/materials/review', icon: 'Folder' },
    { label: '转递管理', path: '/transfer', icon: 'Promotion' },
    { label: '档案查询', path: '/search', icon: 'Search' }
  ],
  STUDENT: [
    { label: '调档申请', path: '/transfer/apply', icon: 'Promotion' },
    { label: '转递记录', path: '/transfer', icon: 'Promotion' },
    { label: '档案查询', path: '/search', icon: 'Search' }
  ]
}

const quickActions = computed(() => roleActions[userStore.role] || roleActions.ADMIN)

onMounted(async () => {
  loading.value = true
  const res = await getDashboardSummary()
  if (res.code === 200) {
    summary.value = res.data
  }
  loading.value = false
})
</script>

<style scoped>
.stat-card { text-align: center; cursor: default; }
.stat-value { font-size: 32px; font-weight: 700; }
.stat-label { font-size: 14px; color: #999; margin-top: 4px; }
</style>
