<template>
  <div>
    <div class="page-header">
      <div>
        <h2>材料审核</h2>
        <p class="page-subtitle">按初审和终审阶段处理待审核档案材料</p>
      </div>
      <div class="header-actions">
        <el-radio-group v-model="reviewStage" size="default" @change="fetchData">
          <el-radio-button v-if="userStore.isReviewer" value="initial">
            学院初审 ({{ initialCount }})
          </el-radio-button>
          <el-radio-button v-if="userStore.isArchivist" value="final">
            档案馆终审 ({{ finalCount }})
          </el-radio-button>
        </el-radio-group>
      </div>
    </div>

    <el-card shadow="never" class="table-card">
      <div class="table-toolbar">
        <div>
          <div class="table-title">待审核材料</div>
          <div class="table-meta">{{ reviewHint }}</div>
        </div>
      </div>
      <el-table
        ref="tableRef"
        :data="tableData"
        v-loading="loading"
        :empty-text="emptyText"
        stripe
        highlight-current-row
        @row-click="selectRow"
        @selection-change="rows => (selected = rows)"
      >
        <el-table-column type="selection" width="45" />
        <el-table-column prop="materialNo" label="材料编号" width="200" />
        <el-table-column prop="studentName" label="学生" width="100" />
        <el-table-column prop="materialTypeLabel" label="类型" width="140" />
        <el-table-column prop="uploadTime" label="上传时间" width="160" />
        <el-table-column label="预检" width="130">
          <template #default="{ row }">
            <span v-if="row.precheckFlags?.length >= 3" class="ok-text">通过</span>
            <span v-else class="warn-text">有异常</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="reviewTag(row.reviewStatus)" size="small">{{ row.reviewStatus }}</el-tag>
          </template>
        </el-table-column>
      </el-table>

      <div class="batch-actions table-footer">
        <el-button type="success" :disabled="selected.length === 0" @click="batchApprove">
          批量通过 ({{ selected.length }})
        </el-button>
        <el-button type="danger" :disabled="selected.length === 0" @click="batchReturnDialog = true">
          批量退回 ({{ selected.length }})
        </el-button>
      </div>
    </el-card>

    <el-drawer v-model="drawerVisible" title="材料审核" size="500px">
      <template v-if="current">
        <el-descriptions :column="1" border class="material-detail">
          <el-descriptions-item label="材料编号">{{ current.materialNo }}</el-descriptions-item>
          <el-descriptions-item label="学生">{{ current.studentName }} / {{ current.college }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ current.materialTypeLabel }}</el-descriptions-item>
          <el-descriptions-item label="文件">{{ current.fileName }} ({{ formatSize(current.fileSize) }})</el-descriptions-item>
          <el-descriptions-item label="上传人">{{ current.uploadUserName }}</el-descriptions-item>
          <el-descriptions-item label="上传时间">{{ current.uploadTime }}</el-descriptions-item>
        </el-descriptions>

        <div class="precheck-section">
          <div class="section-title">预检结果</div>
          <span v-for="flag in current.precheckFlags" :key="flag" class="precheck-tag">{{ flag }}</span>
        </div>

        <div class="review-actions">
          <el-button type="success" @click="handleApprove">通过</el-button>
          <el-button type="danger" @click="showReturnInput">退回</el-button>
        </div>

        <div v-if="returnVisible" class="return-box">
          <el-input v-model="returnReason" type="textarea" :rows="3" placeholder="请填写退回原因（必填）" />
          <el-button type="danger" size="small" :disabled="!returnReason" @click="handleReturn">确认退回</el-button>
        </div>
      </template>
    </el-drawer>

    <el-dialog v-model="batchReturnDialog" title="批量退回" width="450px">
      <el-input v-model="batchReturnReason" type="textarea" :rows="3" placeholder="请填写退回原因（必填，适用于所选全部材料）" />
      <template #footer>
        <el-button @click="batchReturnDialog = false">取消</el-button>
        <el-button type="danger" :disabled="!batchReturnReason" @click="confirmBatchReturn">
          确认退回 ({{ selected.length }} 条)
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { batchReviewMaterials, getMaterialList, reviewMaterial } from '@/api/material'
import { useUserStore } from '@/stores/userStore'
import { REVIEW_STATUS, REVIEW_STATUS_META } from '@/utils/constants'

const userStore = useUserStore()
const tableData = ref([])
const loading = ref(false)
const current = ref(null)
const drawerVisible = ref(false)
const returnVisible = ref(false)
const returnReason = ref('')
const selected = ref([])
const batchReturnDialog = ref(false)
const batchReturnReason = ref('')
const initialCount = ref(0)
const finalCount = ref(0)
const reviewStage = ref(userStore.isArchivist ? 'final' : 'initial')

const reviewHint = computed(() => {
  if (reviewStage.value === 'final') {
    return `当前待档案馆终审 ${tableData.value.length} 条；只有“初审通过”的材料会进入这里`
  }
  return `当前待学院初审 ${tableData.value.length} 条；支持批量通过或退回`
})

const emptyText = computed(() => {
  if (reviewStage.value === 'final') return '暂无待终审材料，已归档材料请到“材料列表”查看'
  return '暂无待初审材料'
})

async function fetchData() {
  loading.value = true
  try {
    const status = reviewStage.value === 'initial' ? REVIEW_STATUS.PENDING : REVIEW_STATUS.INITIAL_PASSED
    const res = await getMaterialList({ reviewStatus: status, page: 1, size: 100 })
    if (res.code === 200) {
      tableData.value = res.data.records
    }

    const initial = await getMaterialList({ reviewStatus: REVIEW_STATUS.PENDING, page: 1, size: 1 })
    const final = await getMaterialList({ reviewStatus: REVIEW_STATUS.INITIAL_PASSED, page: 1, size: 1 })
    initialCount.value = initial.data?.total || 0
    finalCount.value = final.data?.total || 0
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载材料失败')
  } finally {
    loading.value = false
  }
}

function selectRow(row) {
  current.value = row
  drawerVisible.value = true
  returnVisible.value = false
  returnReason.value = ''
}

function reviewTag(status) {
  return REVIEW_STATUS_META[status]?.type || ''
}

function formatSize(bytes) {
  if (!bytes) return '0KB'
  return bytes >= 1048576 ? `${(bytes / 1048576).toFixed(1)}MB` : `${(bytes / 1024).toFixed(0)}KB`
}

async function handleApprove() {
  await reviewMaterial(current.value.id, 'approve', '')
  ElMessage.success('审核通过')
  drawerVisible.value = false
  fetchData()
}

function showReturnInput() {
  returnVisible.value = !returnVisible.value
}

async function handleReturn() {
  if (!returnReason.value) {
    ElMessage.warning('请填写退回原因')
    return
  }
  await reviewMaterial(current.value.id, 'return', returnReason.value)
  ElMessage.success('已退回')
  drawerVisible.value = false
  fetchData()
}

async function batchApprove() {
  const ids = selected.value.map(row => row.id)
  await batchReviewMaterials(ids, 'approve', '')
  ElMessage.success(`批量通过 ${ids.length} 条`)
  fetchData()
}

async function confirmBatchReturn() {
  const ids = selected.value.map(row => row.id)
  await batchReviewMaterials(ids, 'return', batchReturnReason.value)
  ElMessage.success(`批量退回 ${ids.length} 条`)
  batchReturnDialog.value = false
  batchReturnReason.value = ''
  fetchData()
}

onMounted(fetchData)
</script>

<style scoped>
.page-header {
  margin-bottom: 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.page-header h2 {
  font-size: 18px;
  font-weight: 600;
  color: #333;
}

.material-detail,
.precheck-section {
  margin-bottom: 16px;
}

.section-title {
  font-weight: 500;
  margin-bottom: 8px;
}

.precheck-tag {
  display: inline-block;
  margin: 2px 4px;
  padding: 2px 8px;
  background: #f0f9eb;
  border-radius: 4px;
  font-size: 12px;
  color: #67c23a;
}

.review-actions {
  display: flex;
  gap: 8px;
}

.review-actions .el-button {
  flex: 1;
}

.return-box {
  margin-top: 12px;
}

.return-box .el-button {
  margin-top: 8px;
}

.ok-text {
  color: #67c23a;
}

.warn-text {
  color: #e6a23c;
}
</style>
