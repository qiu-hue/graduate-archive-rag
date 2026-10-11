<template>
  <div v-loading="loading">
    <div class="page-header">
      <div>
        <h2>{{ student.name || '学生档案详情' }}</h2>
        <p class="page-subtitle">{{ student.studentNo || '-' }} · {{ student.college || '-' }} · {{ student.major || '-' }}</p>
      </div>
      <div class="header-actions">
        <el-button link @click="$router.back()"><el-icon><ArrowLeft /></el-icon> 返回列表</el-button>
      </div>
    </div>

    <el-card shadow="never" class="content-card detail-card">
      <template #header><span class="table-title">学生基本信息</span></template>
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
          <el-tag :type="student.archiveStatus === ARCHIVE_STATUS.ARCHIVED ? 'success' : 'warning'" size="small">{{ student.archiveStatus }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="学生状态">
          <el-tag :type="studentStatusTag(student.status)" size="small">{{ student.status }}</el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card shadow="never" class="content-card">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="档案袋" name="archive">
          <div class="archive-summary">
            <el-progress :percentage="student.archiveCompletenessRate || 0" :status="archiveProgressStatus" />
            <div class="summary-text">
              档案齐备性：
              <strong :style="{ color: archiveComplete ? '#67C23A' : '#E6A23C' }">{{ student.archiveCompleteness || '0/3' }}</strong>
              必需材料已归档
            </div>
            <div v-if="student.missingMaterials?.length" class="missing-text">
              缺失材料：{{ student.missingMaterials.join('、') }}
            </div>
          </div>

          <div class="archive-section-title">必需材料状态</div>
          <div class="archive-overview">
            <div v-for="item in archiveItems" :key="item.materialType" class="archive-item">
              <div class="item-icon">
                <el-icon :size="24" :color="item.done ? '#67C23A' : '#E6A23C'">
                  <component :is="item.done ? CircleCheckFilled : WarningFilled" />
                </el-icon>
              </div>
              <div class="item-info">
                <div class="item-name">{{ item.name }}</div>
                <div class="item-meta">{{ item.status }} · {{ item.date || '-' }}</div>
              </div>
            </div>
          </div>

          <div class="archive-section-title material-title">档案材料清单</div>
          <el-table :data="archiveMaterials" stripe empty-text="暂无档案材料">
            <el-table-column prop="materialNo" label="材料编号" width="180" />
            <el-table-column prop="materialTypeLabel" label="材料类型" width="150" />
            <el-table-column prop="fileName" label="文件名称" min-width="180" show-overflow-tooltip />
            <el-table-column label="文件大小" width="100">
              <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
            </el-table-column>
            <el-table-column label="审核状态" width="110">
              <template #default="{ row }">
                <el-tag :type="materialStatusTag(row.reviewStatus)" size="small">{{ row.reviewStatus }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="uploadTime" label="上传时间" width="170" />
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link @click="handlePreview(row)">预览</el-button>
                <el-button type="primary" link @click="handleDownload(row)">下载</el-button>
              </template>
            </el-table-column>
          </el-table>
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
            <el-timeline-item
              v-for="r in rewards"
              :key="r.id"
              :timestamp="r.issueDate"
              placement="top"
              :color="r.type === '奖励' ? '#67C23A' : '#F56C6C'"
            >
              <el-tag :type="r.type === '奖励' ? 'success' : 'danger'" size="small">{{ r.type }}</el-tag>
              <span style="margin-left: 8px; font-weight: 500;">{{ r.name }}</span>
              <div style="color: #999; font-size: 13px; margin-top: 4px;">{{ r.level }} · {{ r.issuingUnit }}</div>
            </el-timeline-item>
          </el-timeline>
          <el-empty v-else description="暂无奖惩记录" />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="previewDialog" :title="previewFile?.fileName || '预览'" width="800px" top="5vh" @closed="resetPreview">
      <div v-loading="previewLoading" style="min-height:400px; display:flex; align-items:center; justify-content:center;">
        <iframe v-if="previewUrl && previewFile?.fileName?.toLowerCase().endsWith('.pdf')" :src="previewUrl" width="100%" height="600px" style="border:none;" />
        <img v-else-if="previewUrl && /\.(jpg|jpeg|png)$/i.test(previewFile?.fileName||'')" :src="previewUrl" style="max-width:100%; max-height:600px;" />
        <div v-else-if="previewExcelHtml" class="excel-preview" v-html="previewExcelHtml" />
        <span v-else-if="previewError" style="color:#999;">{{ previewError }}</span>
        <span v-else style="color:#999;">无法预览此格式</span>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { getStudentDetail } from '@/api/student'
import { getGradeList } from '@/api/grade'
import { getRewardList } from '@/api/reward'
import { downloadMaterial } from '@/api/material'
import { ARCHIVE_STATUS, REVIEW_STATUS, STUDENT_STATUS } from '@/utils/constants'
import { excelBlobToHtml, isExcelFile } from '@/utils/excelPreview'
import { ArrowLeft, CircleCheckFilled, WarningFilled } from '@element-plus/icons-vue'

const route = useRoute()
const loading = ref(false)
const student = ref({})
const activeTab = ref('archive')
const grades = ref([])
const rewards = ref([])

const archiveItems = computed(() => student.value.archiveItems || [])
const archiveMaterials = computed(() => student.value.archiveMaterials || [])
const archiveComplete = computed(() => student.value.archiveCompletenessRate >= 100)
const archiveProgressStatus = computed(() => (archiveComplete.value ? 'success' : undefined))

function studentStatusTag(status) {
  if (status === STUDENT_STATUS.NORMAL) return ''
  if (status === STUDENT_STATUS.GRADUATED) return 'info'
  return 'danger'
}

function materialStatusTag(status) {
  if (status === REVIEW_STATUS.ARCHIVED) return 'success'
  if (status === REVIEW_STATUS.RETURNED) return 'danger'
  if (status === REVIEW_STATUS.INITIAL_PASSED) return 'primary'
  return 'warning'
}

function formatSize(bytes) {
  if (!bytes) return '-'
  return bytes >= 1048576 ? `${(bytes / 1048576).toFixed(1)}MB` : `${(bytes / 1024).toFixed(0)}KB`
}

const previewDialog = ref(false)
const previewFile = ref(null)
const previewUrl = ref('')
const previewLoading = ref(false)
const previewExcelHtml = ref('')
const previewError = ref('')

async function handlePreview(row) {
  previewFile.value = row
  previewDialog.value = true
  previewLoading.value = true
  previewError.value = ''
  resetPreview()
  try {
    const blob = await downloadMaterial(row.id, true)
    if (isExcelFile(row.fileName)) {
      previewExcelHtml.value = await excelBlobToHtml(blob)
    } else {
      previewUrl.value = URL.createObjectURL(blob)
    }
  } catch {
    previewError.value = '无法加载预览'
  } finally {
    previewLoading.value = false
  }
}

function resetPreview() {
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
  previewUrl.value = ''
  previewExcelHtml.value = ''
  previewError.value = ''
}

async function handleDownload(row) {
  const res = await downloadMaterial(row.id)
  const url = window.URL.createObjectURL(res)
  const a = document.createElement('a')
  a.href = url
  a.download = row.fileName
  a.click()
  window.URL.revokeObjectURL(url)
}

onMounted(async () => {
  loading.value = true
  try {
    const [studentRes, gradeRes, rewardRes] = await Promise.all([
      getStudentDetail(route.params.id),
      getGradeList({ studentId: Number(route.params.id), size: 50 }),
      getRewardList({ studentId: Number(route.params.id), size: 50 })
    ])
    if (studentRes.code === 200) student.value = studentRes.data
    if (gradeRes.code === 200) grades.value = gradeRes.data.records
    if (rewardRes.code === 200) rewards.value = rewardRes.data.records
  } finally {
    loading.value = false
  }
})
</script>

<style scoped>
.page-header {
  margin-bottom: 16px;
}

.archive-summary {
  margin-bottom: 16px;
}

.summary-text {
  margin-top: 10px;
  color: #666;
  font-size: 14px;
}

.missing-text {
  margin-top: 6px;
  color: #e6a23c;
  font-size: 13px;
}

.archive-overview {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.archive-section-title {
  margin: 18px 0 12px;
  font-weight: 700;
  color: #253858;
}

.material-title {
  margin-top: 22px;
}

.archive-item {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 12px;
  background: #fafafa;
  border-radius: 6px;
}

.item-name {
  font-weight: 500;
}

.item-meta {
  font-size: 13px;
  color: #999;
  margin-top: 2px;
}

.excel-preview {
  width: 100%;
  max-height: 600px;
  overflow: auto;
  align-self: stretch;
}

.excel-preview :deep(table) {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}

.excel-preview :deep(th),
.excel-preview :deep(td) {
  padding: 8px 10px;
  border: 1px solid #e4e7ed;
  text-align: left;
  white-space: nowrap;
}

.excel-preview :deep(th) {
  background: #f5f7fa;
  font-weight: 600;
}
</style>
