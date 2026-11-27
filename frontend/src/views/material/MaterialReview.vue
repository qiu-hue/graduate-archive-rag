<template>
  <div>
    <div class="page-header">
      <h2>材料审核</h2>
      <el-radio-group v-model="reviewStage" size="default" @change="handleSearch">
        <el-radio-button v-if="canReview" value="initial">待初审 ({{ initialCount }})</el-radio-button>
        <el-radio-button v-if="userStore.isAdmin || userStore.isArchivist" value="final">待终审 ({{ finalCount }})</el-radio-button>
      </el-radio-group>
    </div>

    <el-alert :title="`当前审核阶段：${reviewStage === 'initial' ? '学院初审' : '档案馆终审'} —— ${reviewStage === 'initial' ? '审查材料格式、完整性与规范性' : '最终确认材料真实性，通过后归档'}`"
      :type="reviewStage === 'initial' ? 'warning' : 'info'" show-icon :closable="false" style="margin-bottom:16px;">
      <template #default>
        <span style="font-size:13px; color:#666;">
          待审核 <strong>{{ reviewStage === 'initial' ? initialCount : finalCount }}</strong> 条 ·
          已筛选 {{ tableData.length }} 条 ·
          已选 <strong>{{ selected.length }}</strong> 条
        </span>
      </template>
    </el-alert>

    <el-card shadow="never" style="margin-bottom:16px;">
      <el-form :inline="true" :model="query" size="default">
        <el-form-item label="材料类型">
          <el-select v-model="query.materialType" placeholder="全部" clearable style="width:150px;">
            <el-option v-for="(label,key) in materialTypes" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item label="学生姓名">
          <el-input v-model="query.studentName" placeholder="搜索" clearable style="width:140px;" />
        </el-form-item>
        <el-form-item label="学号">
          <el-input v-model="query.studentNo" placeholder="搜索" clearable style="width:140px;" />
        </el-form-item>
        <el-form-item label="学院" v-if="userStore.isAdmin || userStore.isArchivist">
          <el-select v-model="query.college" placeholder="全部" clearable style="width:140px;">
            <el-option v-for="c in colleges" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">筛选</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <div style="margin-bottom:8px; color:#666; font-size:13px;">
        共 {{ total }} 条，已显示 {{ tableData.length }} 条
      </div>
      <el-table ref="tableRef" :data="tableData" v-loading="loading" stripe highlight-current-row
        @row-click="selectRow" @selection-change="rows => (selected = rows)" @sort-change="handleSort">
        <el-table-column type="selection" width="45" />
        <el-table-column prop="materialNo" label="材料编号" width="200" sortable="custom" />
        <el-table-column prop="studentName" label="学生" width="100" />
        <el-table-column prop="college" label="学院" width="120" />
        <el-table-column prop="materialTypeLabel" label="类型" width="140" />
        <el-table-column prop="uploadTime" label="上传时间" width="170" sortable="custom" />
        <el-table-column label="当前状态" width="120">
          <template #default="{ row }">
            <el-tag :type="reviewTag(row.reviewStatus)" size="default">{{ row.reviewStatus }}</el-tag>
          </template>
        </el-table-column>
      </el-table>

      <div style="margin-top:16px; display:flex; justify-content:space-between; align-items:center;">
        <div>
          <el-button type="success" :disabled="!selected.length" @click="batchApprove">批量通过 ({{ selected.length }})</el-button>
          <el-button type="danger" :disabled="!selected.length" @click="batchReturnDialog = true">批量退回 ({{ selected.length }})</el-button>
        </div>
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size"
          :total="total" :page-sizes="[20,50,200]" layout="total, sizes, prev, pager, next" @change="fetchData" />
      </div>
    </el-card>

    <el-drawer v-model="drawerVisible" title="材料审核" size="500px">
      <template v-if="current">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="材料编号">{{ current.materialNo }}</el-descriptions-item>
          <el-descriptions-item label="学生">{{ current.studentName }} / {{ current.college }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ current.materialTypeLabel }}</el-descriptions-item>
          <el-descriptions-item label="文件">{{ current.fileName }} ({{ formatSize(current.fileSize) }})</el-descriptions-item>
          <el-descriptions-item label="上传人">{{ current.uploadUserName }}</el-descriptions-item>
          <el-descriptions-item label="上传时间">{{ current.uploadTime }}</el-descriptions-item>
        </el-descriptions>
        <div style="margin-top:16px;">
          <span style="font-weight:500;">预检结果：</span>
          <span v-for="f in current.precheckFlags" :key="f" style="margin:2px 4px; padding:2px 8px; background:#f0f9eb; border-radius:4px; font-size:12px; color:#67c23a;">{{ f }}</span>
        </div>
        <div style="margin-top:20px; display:flex; gap:8px;">
          <el-button type="success" style="flex:1;" @click="handleApprove">通过</el-button>
          <el-button type="danger" style="flex:1;" @click="showReturnInput">退回</el-button>
        </div>
        <div v-if="returnVisible" style="margin-top:12px;">
          <el-input v-model="returnReason" type="textarea" :rows="3" placeholder="退回原因（必填）" />
          <el-button type="danger" size="small" :disabled="!returnReason" @click="handleReturn" style="margin-top:8px;">确认退回</el-button>
        </div>
      </template>
    </el-drawer>

    <el-dialog v-model="batchReturnDialog" title="批量退回" width="450px">
      <el-input v-model="batchReturnReason" type="textarea" :rows="3" placeholder="退回原因（必填）" />
      <template #footer>
        <el-button @click="batchReturnDialog = false">取消</el-button>
        <el-button type="danger" :disabled="!batchReturnReason" @click="confirmBatchReturn">确认退回 ({{ selected.length }}条)</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { batchReviewMaterials, getMaterialList, reviewMaterial } from '@/api/material'
import { useUserStore } from '@/stores/userStore'
import { REVIEW_STATUS, REVIEW_STATUS_META, MATERIAL_TYPES } from '@/utils/constants'

const userStore = useUserStore()
const tableData = ref([])
const loading = ref(false)
const total = ref(0)
const current = ref(null)
const drawerVisible = ref(false)
const returnVisible = ref(false)
const returnReason = ref('')
const selected = ref([])
const batchReturnDialog = ref(false)
const batchReturnReason = ref('')
const initialCount = ref(0)
const finalCount = ref(0)
const reviewStage = ref(userStore.isAdmin || userStore.isArchivist ? 'final' : 'initial')
const materialTypes = { '': '全部', ...MATERIAL_TYPES }
const canReview = computed(() => userStore.isAdmin || userStore.isReviewer)

const query = reactive({ materialType: '', studentName: '', studentNo: '', college: '', page: 1, size: 50, sortField: 'createdAt', sortOrder: 'descending' })
const colleges = ['计算机学院', '数学学院', '物理学院', '文学院', '化学学院']

const reviewTag = s => REVIEW_STATUS_META[s]?.type || ''
const formatSize = b => b ? (b >= 1048576 ? (b / 1048576).toFixed(1) + 'MB' : (b / 1024).toFixed(0) + 'KB') : '0KB'

async function fetchData() {
  loading.value = true
  try {
    const status = reviewStage.value === 'initial' ? REVIEW_STATUS.PENDING : REVIEW_STATUS.INITIAL_PASSED
    const res = await getMaterialList({ reviewStatus: status, ...query })
    if (res.code === 200) { tableData.value = res.data.records; total.value = res.data.total }
  } catch (e) { ElMessage.error('加载失败') } finally { loading.value = false }
}

onMounted(async () => {
  await fetchData()
  const [r1, r2] = await Promise.all([
    getMaterialList({ reviewStatus: REVIEW_STATUS.PENDING, page: 1, size: 1 }),
    getMaterialList({ reviewStatus: REVIEW_STATUS.INITIAL_PASSED, page: 1, size: 1 })
  ])
  initialCount.value = r1.data?.total || 0
  finalCount.value = r2.data?.total || 0
})

function handleSearch() { query.page = 1; fetchData() }
function handleReset() { query.materialType = ''; query.studentName = ''; query.studentNo = ''; handleSearch() }
function handleSort({ prop, order }) { query.sortField = prop || 'createdAt'; query.sortOrder = order || 'descending'; fetchData() }
function selectRow(row) { current.value = row; drawerVisible.value = true; returnVisible.value = false; returnReason.value = '' }
function showReturnInput() { returnVisible.value = !returnVisible.value }

async function handleApprove() { await reviewMaterial(current.value.id, 'approve', ''); ElMessage.success('通过'); drawerVisible.value = false; fetchData() }
async function handleReturn() { if (!returnReason.value) return ElMessage.warning('请填写原因'); await reviewMaterial(current.value.id, 'return', returnReason.value); ElMessage.success('已退回'); drawerVisible.value = false; fetchData() }
async function batchApprove() { await batchReviewMaterials(selected.value.map(r => r.id), 'approve', ''); ElMessage.success(`批量通过 ${selected.value.length} 条`); fetchData() }
async function confirmBatchReturn() { await batchReviewMaterials(selected.value.map(r => r.id), 'return', batchReturnReason.value); ElMessage.success(`批量退回 ${selected.value.length} 条`); batchReturnDialog.value = false; batchReturnReason.value = ''; fetchData() }
</script>

<style scoped>
.page-header { margin-bottom: 16px; display: flex; align-items: center; justify-content: space-between; }
.page-header h2 { font-size: 18px; font-weight: 600; }
</style>
