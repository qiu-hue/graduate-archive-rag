<template>
  <div>
    <div style="margin-bottom: 20px;">
      <h3 style="font-weight: 600; color: #333;">欢迎回来，{{ userStore.roleLabel }} {{ userStore.userInfo?.realName }}</h3>
    </div>

    <!-- Stats Cards -->
    <el-row :gutter="16" style="margin-bottom: 20px;">
      <el-col :span="6" v-for="card in statsCards" :key="card.label">
        <el-card shadow="never" class="stat-card">
          <div class="stat-value">{{ card.value }}</div>
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-trend">{{ card.trend }}</div>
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
          <template #header><span style="font-weight: 600;">最近动态</span></template>
          <el-timeline>
            <el-timeline-item v-for="(item, i) in recentActivities" :key="i" :timestamp="item.time" placement="top"
              :color="item.color">
              {{ item.text }}
            </el-timeline-item>
          </el-timeline>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { User, Upload, Search, Promotion, Folder } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/userStore'

const userStore = useUserStore()

const roleStats = {
  ADMIN: [
    { label: '学生总数', value: '1,200', trend: '↑12 本月' },
    { label: '已归档', value: '856', trend: '↑8%' },
    { label: '待审核材料', value: '42', trend: '↓3' },
    { label: '进行中转递', value: '15', trend: '→' }
  ],
  COUNSELOR: [
    { label: '本学院学生', value: '240', trend: '' },
    { label: '待补材料', value: '18', trend: '↑3' },
    { label: '被退回材料', value: '5', trend: '↓2' },
    { label: '已归档', value: '180', trend: '↑6%' }
  ],
  REVIEWER: [
    { label: '待初审材料', value: '12', trend: '↑4' },
    { label: '今日已审', value: '8', trend: '' },
    { label: '退回数', value: '2', trend: '' },
    { label: '本学院学生', value: '240', trend: '' }
  ],
  ARCHIVIST: [
    { label: '待终审材料', value: '6', trend: '↑2' },
    { label: '待调档审核', value: '3', trend: '' },
    { label: '待寄出', value: '4', trend: '↑1' },
    { label: '已签收', value: '156', trend: '↑8%' }
  ],
  STUDENT: [
    { label: '我的材料', value: '3', trend: '2/3已归档' },
    { label: '调档进度', value: '审核中', trend: '' },
    { label: '通知', value: '2', trend: '未读' },
    { label: '档案状态', value: '未归档', trend: '' }
  ]
}

const roleActions = {
  ADMIN: [
    { label: '导入学生', path: '/students/import', icon: 'Upload' },
    { label: '学生列表', path: '/students', icon: 'User' },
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

const statsCards = computed(() => roleStats[userStore.role] || roleStats.ADMIN)
const quickActions = computed(() => roleActions[userStore.role] || roleActions.ADMIN)
const recentActivities = [
  { text: '张三的档案已寄出（顺丰 SF1234567890）', time: '2小时前', color: '#1677FF' },
  { text: '李四的材料被退回（格式不符合要求）', time: '3小时前', color: '#F56C6C' },
  { text: '王五的调档申请待审核', time: '5小时前', color: '#E6A23C' },
  { text: '6份材料完成初审', time: '昨天', color: '#67C23A' }
]
</script>

<style scoped>
.stat-card { text-align: center; cursor: default; }
.stat-value { font-size: 32px; font-weight: 700; color: #333; }
.stat-label { font-size: 14px; color: #999; margin-top: 4px; }
.stat-trend { font-size: 12px; color: #bbb; margin-top: 2px; }
</style>
