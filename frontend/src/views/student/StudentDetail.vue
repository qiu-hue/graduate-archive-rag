<template>
  <div v-loading="loading">
    <div class="page-header">
      <el-button link @click="$router.back()"><el-icon><ArrowLeft /></el-icon> 返回列表</el-button>
    </div>

    <el-card shadow="never" style="margin-bottom: 16px;">
      <template #header><span style="font-weight: 600;">学生基本信息</span></template>
      <el-descriptions :column="3" border>
        <el-descriptions-item label="学号">{{ student.studentNo }}</el-descriptions-item>
        <el-descriptions-item label="姓名">{{ student.name }}</el-descriptions-item>
        <el-descriptions-item label="性别">{{ student.gender }}</el-descriptions-item>
        <el-descriptions-item label="学院">{{ student.college }}</el-descriptions-item>
        <el-descriptions-item label="专业">{{ student.major }}</el-descriptions-item>
        <el-descriptions-item label="班级">{{ student.className }}</el-descriptions-item>
        <el-descriptions-item label="入学年份">{{ student.enrollmentYear }}</el-descriptions-item>
        <el-descriptions-item label="毕业年份">{{ student.graduationYear }}</el-descriptions-item>
        <el-descriptions-item label="电话">{{ student.phone }}</el-descriptions-item>
        <el-descriptions-item label="邮箱">{{ student.email }}</el-descriptions-item>
        <el-descriptions-item label="档案状态">
          <el-tag :type="student.archiveStatus === '已归档' ? 'success' : 'warning'" size="small">{{ student.archiveStatus }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="学生状态">
          <el-tag :type="student.status === '正常' ? '' : student.status === '已离校' ? 'info' : 'danger'" size="small">{{ student.status }}</el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card shadow="never">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="档案袋" name="archive">
          <div class="archive-overview">
            <div v-for="item in archiveItems" :key="item.name" class="archive-item">
              <div class="item-icon">
                <el-icon :size="24" :color="item.done ? '#67C23A' : '#E6A23C'"><component :is="item.done ? 'CircleCheckFilled' : 'WarningFilled'" /></el-icon>
              </div>
              <div class="item-info">
                <div class="item-name">{{ item.name }}</div>
                <div class="item-meta">{{ item.status }} · {{ item.date || '—' }}</div>
              </div>
            </div>
          </div>
          <el-divider />
          <div style="color: #999; font-size: 14px;">
            档案齐备性：<strong :style="{ color: completenessNum >= 3 ? '#67C23A' : '#E6A23C' }">{{ student.archiveCompleteness || '2/3' }}</strong> 必需材料已归档
          </div>
        </el-tab-pane>

        <el-tab-pane label="成绩" name="grade">
          <el-table :data="mockGrades" stripe size="small" empty-text="暂无成绩">
            <el-table-column prop="courseName" label="课程名称" />
            <el-table-column prop="courseNature" label="性质" width="80" />
            <el-table-column prop="score" label="成绩" width="80" />
            <el-table-column prop="credit" label="学分" width="80" />
            <el-table-column prop="semester" label="学期" width="140" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="奖惩" name="reward">
          <el-timeline v-if="mockRewards.length > 0">
            <el-timeline-item v-for="r in mockRewards" :key="r.id" :timestamp="r.issueDate" placement="top"
              :color="r.type === '奖励' ? '#67C23A' : '#F56C6C'">
              <el-tag :type="r.type === '奖励' ? 'success' : 'danger'" size="small">{{ r.type }}</el-tag>
              <span style="margin-left: 8px; font-weight: 500;">{{ r.name }}</span>
              <div style="color: #999; font-size: 13px; margin-top: 4px;">{{ r.level }} · {{ r.issuingUnit }}</div>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-else description="暂无奖惩记录" />
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { mockGetStudentDetail } from '@/mock/student'
import { ArrowLeft, CircleCheckFilled, WarningFilled } from '@element-plus/icons-vue'

const route = useRoute()
const loading = ref(false)
const student = ref({})
const activeTab = ref('archive')

const archiveItems = ref([
  { name: '毕业生登记表', done: true, status: '已归档', date: '2026-03-15' },
  { name: '体检表', done: true, status: '已归档', date: '2026-03-18' },
  { name: '实习报告', done: false, status: '待审核', date: '' }
])

const completenessNum = ref(2)

const mockGrades = [
  { courseName: '数据结构', courseNature: '必修', score: '92', credit: 4, semester: '2023-2024-1' },
  { courseName: '操作系统', courseNature: '必修', score: '85', credit: 3.5, semester: '2023-2024-2' },
  { courseName: '大学英语(四)', courseNature: '必修', score: 'A', credit: 2, semester: '2023-2024-1' }
]

const mockRewards = [
  { id: 1, type: '奖励', name: '优秀学生奖学金', level: '校级', issuingUnit: 'XX大学学工部', issueDate: '2024-12-15' },
  { id: 2, type: '奖励', name: 'ACM程序设计大赛二等奖', level: '省级', issuingUnit: 'XX省教育厅', issueDate: '2024-06-20' }
]

onMounted(async () => {
  loading.value = true
  const res = await mockGetStudentDetail(route.params.id)
  if (res.code === 200) {
    student.value = res.data
    completenessNum.value = student.value.archiveStatus === '已归档' ? 3 : 2
    archiveItems.value[2].done = student.value.archiveStatus === '已归档'
    archiveItems.value[2].status = student.value.archiveStatus === '已归档' ? '已归档' : '待审核'
  }
  loading.value = false
})
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.archive-overview { display: flex; flex-direction: column; gap: 16px; }
.archive-item { display: flex; align-items: center; gap: 16px; padding: 12px; background: #fafafa; border-radius: 6px; }
.item-name { font-weight: 500; }
.item-meta { font-size: 13px; color: #999; margin-top: 2px; }
</style>
