<template>
  <div>
    <div class="page-header">
      <div>
        <h2>档案转递管理</h2>
        <p class="page-subtitle">跟踪调档申请、整理寄出和签收状态</p>
      </div>
      <div class="header-actions">
        <el-button @click="exportTransfers">导出调档记录</el-button>
      </div>
    </div>

    <el-card shadow="never" class="table-card">
      <div class="table-toolbar">
        <div>
          <div class="table-title">转递记录</div>
          <div class="table-meta">共 {{ list.length }} 条记录，点击行查看流转详情</div>
        </div>
      </div>
      <el-table :data="list" v-loading="loading" stripe @row-click="openDetail">
        <el-table-column prop="transferNo" label="转递单号" width="200" />
        <el-table-column prop="studentName" label="学生" width="100" />
        <el-table-column prop="receiverUnit" label="接收单位" min-width="160" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="tag(row.status)" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="applyTime" label="申请时间" width="160" />
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click.stop="openDetail(row)">详情</el-button>
            <el-button
              v-if="userStore.isArchivist"
              type="primary"
              link
              @click.stop="$router.push(`/transfer/letter/${row.id}`)"
            >
              调档函
            </el-button>
            <template v-if="userStore.isArchivist">
              <el-button v-if="row.status === TRANSFER_STATUS.PENDING" type="success" link @click.stop="doReview(row)">
                审核通过
              </el-button>
              <el-button v-if="row.status === TRANSFER_STATUS.APPROVED" type="primary" link @click.stop="doOrganize(row)">
                整理
              </el-button>
              <el-button v-if="row.status === TRANSFER_STATUS.ORGANIZING" type="warning" link @click.stop="openShipDialog(row)">
                寄出
              </el-button>
              <el-button v-if="row.status === TRANSFER_STATUS.SHIPPED" type="success" link @click.stop="doReceive(row)">
                签收
              </el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
      <el-empty v-if="!loading && list.length === 0" description="暂无转递记录" />
    </el-card>

    <el-dialog v-model="shipDialog" title="录入快递信息" width="400px">
      <el-form label-width="80px">
        <el-form-item label="快递公司"><el-input v-model="shipCompany" /></el-form-item>
        <el-form-item label="快递单号"><el-input v-model="shipNo" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="shipDialog = false">取消</el-button>
        <el-button type="primary" @click="doShip">确认寄出</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="drawer" title="转递详情" size="500px">
      <template v-if="current">
        <el-timeline>
          <el-timeline-item
            v-for="step in steps"
            :key="step.label"
            :timestamp="step.time"
            :color="step.done ? '#1677ff' : '#ccc'"
            placement="top"
          >
            {{ step.label }}
          </el-timeline-item>
        </el-timeline>
        <el-descriptions :column="1" border class="detail-descriptions">
          <el-descriptions-item label="转递单号">{{ current.transferNo }}</el-descriptions-item>
          <el-descriptions-item label="学生">{{ current.studentName }} {{ current.studentNoField }}</el-descriptions-item>
          <el-descriptions-item label="接收单位">{{ current.receiverUnit }}</el-descriptions-item>
          <el-descriptions-item label="地址">{{ current.receiverAddress }}</el-descriptions-item>
          <el-descriptions-item label="联系人">{{ current.receiverContact }} {{ current.receiverPhone }}</el-descriptions-item>
          <el-descriptions-item label="证明材料">
            <div v-if="current.proofFileName" class="proof-row">
              <el-tag size="small" effect="plain">{{ current.proofFileExt?.toUpperCase() || 'FILE' }}</el-tag>
              <span class="proof-name">{{ current.proofFileName }}</span>
              <el-button type="primary" link @click="handleDownloadProof(current)">下载查看</el-button>
            </div>
            <span v-else class="muted-text">未上传</span>
          </el-descriptions-item>
          <el-descriptions-item v-if="current.expressCompany" label="快递">
            {{ current.expressCompany }} {{ current.expressNo }}
          </el-descriptions-item>
        </el-descriptions>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { confirmReceive, downloadTransferProof, getTransferList, organizeTransfer, reviewTransfer, shipTransfer } from '@/api/transfer'
import { useUserStore } from '@/stores/userStore'
import { TRANSFER_STATUS, TRANSFER_STATUS_META } from '@/utils/constants'
import { exportRowsToExcel, todayText } from '@/utils/exportExcel'

const userStore = useUserStore()
const list = ref([])
const loading = ref(false)
const current = ref(null)
const drawer = ref(false)
const shipDialog = ref(false)
const shipRow = ref(null)
const shipCompany = ref('')
const shipNo = ref('')

const transferSteps = [
  TRANSFER_STATUS.PENDING,
  TRANSFER_STATUS.APPROVED,
  TRANSFER_STATUS.ORGANIZING,
  TRANSFER_STATUS.SHIPPED,
  TRANSFER_STATUS.RECEIVED
]

const steps = computed(() => {
  if (!current.value) return []
  const index = transferSteps.indexOf(current.value.status)
  return transferSteps.map((label, i) => ({
    label,
    done: index >= 0 && i <= index,
    time: i === 0 ? current.value.applyTime : ''
  }))
})

function tag(status) {
  return TRANSFER_STATUS_META[status]?.type || ''
}

function openDetail(row) {
  current.value = row
  drawer.value = true
}

function openShipDialog(row) {
  shipRow.value = row
  shipCompany.value = ''
  shipNo.value = ''
  shipDialog.value = true
}

async function load() {
  loading.value = true
  try {
    const res = await getTransferList({ page: 1, size: 200 })
    if (res.code === 200) {
      list.value = res.data.records
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载失败')
  } finally {
    loading.value = false
  }
}

function exportTransfers() {
  exportRowsToExcel(list.value, [
    { title: '转递单号', value: 'transferNo' },
    { title: '学生', value: 'studentName' },
    { title: '学号', value: 'studentNoField' },
    { title: '接收单位', value: 'receiverUnit' },
    { title: '接收地址', value: 'receiverAddress' },
    { title: '联系人', value: 'receiverContact' },
    { title: '联系电话', value: 'receiverPhone' },
    { title: '状态', value: 'status' },
    { title: '快递公司', value: 'expressCompany' },
    { title: '快递单号', value: 'expressNo' },
    { title: '申请时间', value: 'applyTime' },
    { title: '寄出时间', value: 'shipDate' },
    { title: '签收时间', value: 'receiveDate' }
  ], `调档记录-${todayText()}.xlsx`, '调档记录')
}

async function doReview(row) {
  await reviewTransfer(row.id, 'approve')
  ElMessage.success('已通过')
  load()
}

async function handleDownloadProof(row) {
  try {
    const res = await downloadTransferProof(row.id)
    const url = window.URL.createObjectURL(res)
    const a = document.createElement('a')
    a.href = url
    a.download = row.proofFileName || '转递证明材料'
    a.click()
    window.URL.revokeObjectURL(url)
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '下载证明材料失败')
  }
}

async function doOrganize(row) {
  await organizeTransfer(row.id)
  ElMessage.success('已开始整理')
  load()
}

async function doShip() {
  if (!shipRow.value) return
  await shipTransfer(shipRow.value.id, shipCompany.value, shipNo.value)
  shipDialog.value = false
  ElMessage.success('已寄出')
  load()
}

async function doReceive(row) {
  await confirmReceive(row.id)
  ElMessage.success('已签收')
  load()
}

onMounted(load)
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

.detail-descriptions {
  margin-top: 16px;
}

.proof-row {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.proof-name {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.muted-text {
  color: #8993a4;
}
</style>
