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
            <div v-for="item in archiveItems" :key="item.type" class="archive-item">
              <div class="item-icon">
                <el-icon :size="24" :color="statusColor(item.status, true)">
                  <component :is="item.status === '已归档' ? 'CircleCheckFilled' : item.status === '已退回' ? 'CircleCloseFilled' : 'WarningFilled'" />
                </el-icon>
              </div>
              <div class="item-info">
                <div class="item-name">{{ item.label }}</div>
                <div class="item-meta">
                  <el-tag :type="statusTagType(item.status)" size="small">{{ item.status }}</el-tag>
                  <span style="margin-left: 8px; color: #999;">{{ item.fileName || '未上传' }}</span>
                </div>
              </div>
            </div>
          </div>
          <el-divider />
          <div style="color: #999; font-size: 14px;">
            档案齐备性：<strong :style="{ color: completenessNum >= 3 ? '#67C23A' : '#E6A23C' }">{{ completenessNum }}/3</strong> 必需材料已归档
          </div>
        </el-tab-pane>

        <el-tab-pane label="成绩" name="grade">
          <el-table :data="grades" stripe size="small" empty-text="暂无成绩">
            <el-table-column prop="courseName" label="课程名称" />
            <el-table-column prop="courseNature" label="性质" width="80" />
            <el-table-column prop="score" label="成绩" width="80" />
            <el-table-column prop="credit" label="学分" width="80" />
            <el-table-column prop="semester" label="学期" width="140" />
          </el-table>
        </el-tab-pane>

        <el-tab-pane label="奖惩" name="reward">
          <el-timeline v-if="rewards.length > 0">
            <el-timeline-item v-for="r in rewards" :key="r.id" :timestamp="r.issueDate" placement="top"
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
import { getStudentDetail } from '@/api/student'
import { getGradeList } from '@/api/grade'
import { getRewardList } from '@/api/reward'
import { getMaterialList } from '@/api/material'
import { ArrowLeft, CircleCheckFilled, CircleCloseFilled, WarningFilled } from '@element-plus/icons-vue'

const REQUIRED_TYPES = [
  { type: 'GRADUATION_FORM', label: '毕业生登记表' },
  { type: 'PHYSICAL_EXAM', label: '体检表' },
  { type: 'INTERNSHIP_REPORT', label: '实习报告' }
]

const route = useRoute()
const loading = ref(false)
const student = ref({})
const activeTab = ref('archive')
const completenessNum = ref(0)
const grades = ref([])
const rewards = ref([])
const archiveItems = ref(REQUIRED_TYPES.map(t => ({ ...t, status: '未上传', fileName: '' })))

function statusTagType(status) {
  const map = { '待审核': 'info', '初审通过': 'primary', '已归档': 'success', '已退回': 'danger', '未上传': '' }
  return map[status] || ''
}

function statusColor(status, icon) {
  const map = { '已归档': '#67C23A', '已退回': '#F56C6C', '未上传': '#C0C4CC' }
  return map[status] || (icon ? '#E6A23C' : '')
}

onMounted(async () => {
  loading.value = true
  const id = Number(route.params.id)

  const [studentRes, gradeRes, rewardRes, materialRes] = await Promise.all([
    getStudentDetail(id),
    getGradeList({ studentId: id, size: 200 }),
    getRewardList({ studentId: id, size: 200 }),
    getMaterialList({ studentId: id, size: 50 })
  ])

  if (studentRes.code === 200) student.value = studentRes.data

  if (gradeRes.code === 200) grades.value = gradeRes.data.records
  if (rewardRes.code === 200) rewards.value = rewardRes.data.records

  if (materialRes.code === 200) {
    const matList = materialRes.data.records
    archiveItems.value = REQUIRED_TYPES.map(t => {
      const m = matList.find(v => v.materialType === t.type)
      return m
        ? { ...t, status: m.reviewStatus, fileName: m.fileName }
        : { ...t, status: '未上传', fileName: '' }
    })
    completenessNum.value = matList.filter(v => v.reviewStatus === '已归档').length
  }

  loading.value = false
})
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.archive-overview { display: flex; flex-direction: column; gap: 16px; }
.archive-item { display: flex; align-items: center; gap: 16px; padding: 12px; background: #fafafa; border-radius: 6px; }
.item-name { font-weight: 500; }
.item-meta { font-size: 13px; color: #999; margin-top: 4px; }
</style>
