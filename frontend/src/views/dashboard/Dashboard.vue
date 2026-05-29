<template>
  <div>
    <div style="margin-bottom: 20px;">
      <h3 style="font-weight: 600; color: #333;">欢迎回来，{{ userStore.roleLabel }} {{ userStore.userInfo?.realName }}</h3>
    </div>

    <el-row :gutter="16" style="margin-bottom: 20px;">
      <el-col :span="6" v-for="card in statsCards" :key="card.label">
        <el-card shadow="never" class="stat-card" v-loading="loading">
          <div class="stat-value">{{ card.value }}</div>
          <div class="stat-label">{{ card.label }}</div>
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
import { getStudentList } from '@/api/student'
import { getMaterialList } from '@/api/material'
import { getTransferList } from '@/api/transfer'

const userStore = useUserStore()
const loading = ref(false)
const summary = ref({ studentTotal: 0, archivedCount: 0, pendingMaterial: 0, pendingTransfer: 0 })

const statsCards = computed(() => {
  const s = summary.value
  return [
    { label: '学生总数', value: s.studentTotal },
    { label: '已归档', value: s.archivedCount },
    { label: '待审核材料', value: s.pendingMaterial },
    { label: '调档处理中', value: s.pendingTransfer }
  ]
})

const roleActions = {
  ADMIN: [
    { label: '导入学生', path: '/students/import', icon: 'Upload' },
    { label: '学生列表', path: '/students', icon: 'User' },
    { label: '材料列表', path: '/materials', icon: 'Folder' },
    { label: '档案查询', path: '/search', icon: 'Search' }
  ],
  COUNSELOR: [
    { label: '上传材料', path: '/materials/upload', icon: 'Upload' },
    { label: '成绩导入', path: '/grades/import', icon: 'Upload' },
    { label: '材料列表', path: '/materials', icon: 'Folder' },
    { label: '学生列表', path: '/students', icon: 'User' }
  ],
  REVIEWER: [
    { label: '材料审核', path: '/materials/review', icon: 'Folder' },
    { label: '材料列表', path: '/materials', icon: 'Folder' },
    { label: '学生列表', path: '/students', icon: 'User' }
  ],
  ARCHIVIST: [
    { label: '材料审核', path: '/materials/review', icon: 'Folder' },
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
.stat-value { font-size: 32px; font-weight: 700; color: #333; }
.stat-label { font-size: 14px; color: #999; margin-top: 4px; }
</style>
