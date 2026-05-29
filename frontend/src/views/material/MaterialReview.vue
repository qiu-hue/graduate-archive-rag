<template>
  <div>
    <div class="page-header">
      <h2>材料审核</h2>
      <el-radio-group v-model="reviewStage" size="default">
        <el-radio-button value="initial" v-if="userStore.isReviewer">学院初审 ({{ initialCount }})</el-radio-button>
        <el-radio-button value="final" v-if="userStore.isArchivist">档案馆终审 ({{ finalCount }})</el-radio-button>
      </el-radio-group>
    </div>

    <el-card shadow="never">
      <div style="display: flex; gap: 16px;">
        <div style="flex: 1;">
          <el-table :data="tableData" v-loading="loading" stripe @row-click="selectRow" highlight-current-row
            @selection-change="(rows) => selected = rows" ref="tableRef">
            <el-table-column type="selection" width="45" />
            <el-table-column prop="materialNo" label="材料编号" width="200" />
            <el-table-column label="学生" width="100">
              <template #default="{ row }">{{ row.studentName }}</template>
            </el-table-column>
            <el-table-column prop="materialTypeLabel" label="类型" width="120" />
            <el-table-column prop="uploadTime" label="上传时间" width="150" />
            <el-table-column label="预检" width="120">
              <template #default="{ row }">
                <span v-if="row.precheckFlags?.length === 3" style="color: #67C23A;">✅ 全部通过</span>
                <span v-else style="color: #E6A23C;">⚠️ 有异常</span>
              </template>
            </el-table-column>
          </el-table>
          <div style="margin-top: 12px;">
            <el-button type="success" :disabled="selected.length === 0" @click="batchApprove">批量通过 ({{ selected.length }})</el-button>
            <el-button type="danger" :disabled="selected.length === 0" @click="batchReturnDialog = true">批量退回 ({{ selected.length }})</el-button>
          </div>
        </div>
      </div>
    </el-card>

    <!-- Detail Drawer -->
    <el-drawer v-model="drawerVisible" title="材料审核" size="500px">
      <template v-if="current">
        <el-descriptions :column="1" border style="margin-bottom: 16px;">
          <el-descriptions-item label="材料编号">{{ current.materialNo }}</el-descriptions-item>
          <el-descriptions-item label="学生">{{ current.studentName }} / {{ current.college }}</el-descriptions-item>
          <el-descriptions-item label="类型">{{ current.materialTypeLabel }}</el-descriptions-item>
          <el-descriptions-item label="文件">{{ current.fileName }} ({{ (current.fileSize / 1048576).toFixed(1) }}MB)</el-descriptions-item>
          <el-descriptions-item label="上传人">{{ current.uploadUserName }}</el-descriptions-item>
          <el-descriptions-item label="上传时间">{{ current.uploadTime }}</el-descriptions-item>
        </el-descriptions>

        <div class="precheck-section" style="margin-bottom: 16px;">
          <div style="font-weight: 500; margin-bottom: 8px;">预检结果</div>
          <span v-for="f in current.precheckFlags" :key="f" class="precheck-tag">✅ {{ f }}</span>
        </div>

        <div style="display: flex; gap: 8px;">
          <el-button type="success" style="flex: 1;" @click="handleApprove">通过</el-button>
          <el-button type="danger" style="flex: 1;" @click="showReturnInput">退回</el-button>
        </div>
        <div v-if="returnVisible" style="margin-top: 12px;">
          <el-input v-model="returnReason" type="textarea" :rows="3" placeholder="请填写退回原因（必填）" />
          <el-button type="danger" size="small" style="margin-top: 8px;" :disabled="!returnReason" @click="handleReturn">确认退回</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- Batch Return Dialog -->
    <el-dialog v-model="batchReturnDialog" title="批量退回" width="450px">
      <el-input v-model="batchReturnReason" type="textarea" :rows="3" placeholder="请填写退回原因（必填，适用于所选全部材料）" />
      <template #footer>
        <el-button @click="batchReturnDialog = false">取消</el-button>
        <el-button type="danger" :disabled="!batchReturnReason" @click="confirmBatchReturn">确认退回 ({{ selected.length }}条)</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getMaterialList, reviewMaterial, batchReviewMaterials } from '@/api/material'
import { useUserStore } from '@/stores/userStore'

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
const total = ref(0)
const initialCount = ref(0)
const finalCount = ref(0)

const reviewStage = ref('initial')

async function fetchData() {
  loading.value = true
  const status = reviewStage.value === 'initial' ? '待审核' : '初审通过'
  const res = await getMaterialList({ reviewStatus: status, page: 1, size: 100 })
  if (res.code === 200) {
    tableData.value = res.data.records
    total.value = res.data.total
  }
  // 统计数
  const r1 = await getMaterialList({ reviewStatus: '待审核', page: 1, size: 1 })
  const r2 = await getMaterialList({ reviewStatus: '初审通过', page: 1, size: 1 })
  initialCount.value = r1.data?.total || 0
  finalCount.value = r2.data?.total || 0
  loading.value = false
}

function selectRow(row) {
  current.value = row
  drawerVisible.value = true
  returnVisible.value = false
  returnReason.value = ''
}

async function handleApprove() {
  await reviewMaterial(current.value.id, 'approve', '')
  ElMessage.success('审核通过')
  drawerVisible.value = false
  fetchData()
}

function showReturnInput() { returnVisible.value = !returnVisible.value }
async function handleReturn() {
  if (!returnReason.value) return ElMessage.warning('请填写退回原因')
  await reviewMaterial(current.value.id, 'return', returnReason.value)
  ElMessage.success('已退回')
  drawerVisible.value = false
  fetchData()
}

async function batchApprove() {
  const ids = selected.value.map(r => r.id)
  await batchReviewMaterials(ids, 'approve', '')
  ElMessage.success(`批量通过 ${ids.length} 条`)
  fetchData()
}

async function confirmBatchReturn() {
  const ids = selected.value.map(r => r.id)
  await batchReviewMaterials(ids, 'return', batchReturnReason.value)
  ElMessage.success(`批量退回 ${ids.length} 条`)
  batchReturnDialog.value = false
  batchReturnReason.value = ''
  fetchData()
}

onMounted(() => fetchData())
</script>

<style scoped>
.page-header { margin-bottom: 16px; display: flex; align-items: center; justify-content: space-between; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
.precheck-tag { display: inline-block; margin: 2px 4px; padding: 2px 8px; background: #f0f9eb; border-radius: 4px; font-size: 12px; color: #67C23A; }
</style>
