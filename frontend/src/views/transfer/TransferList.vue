<template>
  <div>
    <div class="page-header"><h2>档案转递管理</h2></div>

    <el-card shadow="never" style="margin-bottom: 16px;">
      <el-form :inline="true" :model="query" size="default">
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 140px;">
            <el-option v-for="(label, key) in TRANSFER_STATUS" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item label="学生姓名">
          <el-input v-model="query.studentName" placeholder="请输入" clearable style="width: 160px;" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <el-table :data="tableData" v-loading="loading" stripe @row-click="showDetail">
        <el-table-column prop="transferNo" label="转递单号" width="200" />
        <el-table-column prop="studentName" label="学生" width="100" />
        <el-table-column prop="receiverUnit" label="接收单位" min-width="160" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="applyTime" label="申请时间" width="160" />
        <el-table-column label="操作" width="140" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click.stop="showDetail(row)">详情</el-button>
            <el-button v-if="row.status === '已寄出' && userStore.isArchivist" type="primary" link
              @click.stop="openShipDialog(row)">录入快递</el-button>
            <el-button v-if="row.status === '已寄出' && userStore.isArchivist" type="success" link
              @click.stop="doConfirmReceive(row)">确认签收</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="margin-top: 16px; display: flex; justify-content: flex-end;">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size"
          :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="fetchData" />
      </div>
    </el-card>

    <!-- Detail Drawer -->
    <el-drawer v-model="drawerVisible" title="转递详情" size="500px">
      <template v-if="current">
        <el-timeline style="margin-bottom: 20px;">
          <el-timeline-item v-for="s in statusSteps" :key="s.label" :timestamp="s.time"
            :color="s.active ? '#1677FF' : '#ccc'" :type="s.active ? 'primary' : 'info'">
            {{ s.label }}
          </el-timeline-item>
        </el-timeline>
        <el-descriptions :column="1" border>
          <el-descriptions-item label="转递单号">{{ current.transferNo }}</el-descriptions-item>
          <el-descriptions-item label="学生">{{ current.studentName }} ({{ current.studentNo }})</el-descriptions-item>
          <el-descriptions-item label="接收单位">{{ current.receiverUnit }}</el-descriptions-item>
          <el-descriptions-item label="地址">{{ current.receiverAddress }}</el-descriptions-item>
          <el-descriptions-item label="联系人">{{ current.receiverContact }} / {{ current.receiverPhone }}</el-descriptions-item>
          <el-descriptions-item v-if="current.expressCompany" label="快递">{{ current.expressCompany }} {{ current.expressNo }}</el-descriptions-item>
        </el-descriptions>
        <div v-if="userStore.isArchivist" style="margin-top: 16px; display: flex; gap: 8px;">
          <el-button v-if="current.status === '待审核'" type="success" @click="handleReview">审核通过</el-button>
          <el-button v-if="current.status === '审核通过'" type="primary" @click="handleOrganize">开始整理</el-button>
        </div>
      </template>
    </el-drawer>

    <!-- Ship Dialog -->
    <el-dialog v-model="shipDialogVisible" title="录入快递信息" width="400px">
      <el-form :model="shipForm" label-width="80px">
        <el-form-item label="快递公司"><el-input v-model="shipForm.company" placeholder="如：顺丰速运" /></el-form-item>
        <el-form-item label="快递单号"><el-input v-model="shipForm.no" placeholder="请输入快递单号" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="shipDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="doShip">确认寄出</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { getTransferList, reviewTransfer, organizeTransfer, shipTransfer, confirmReceive } from '@/api/transfer'
import { TRANSFER_STATUS } from '@/utils/constants'
import { useUserStore } from '@/stores/userStore'

const userStore = useUserStore()
const tableData = ref([])
const loading = ref(false)
const total = ref(0)
const drawerVisible = ref(false)
const current = ref(null)
const shipDialogVisible = ref(false)
const shipForm = reactive({ company: '', no: '' })

const query = reactive({ status: '', studentName: '', page: 1, size: 20 })

const statusSteps = computed(() => {
  if (!current.value) return []
  const steps = ['待审核', '审核通过', '整理中', '已寄出', '已签收']
  const idx = steps.indexOf(current.value.status)
  return steps.map((s, i) => ({
    label: s, active: i <= idx,
    time: i === 0 ? current.value.applyTime : i === 1 ? current.value.reviewTime || '' : i === 3 ? current.value.shipDate || '' : ''
  }))
})

function statusTagType(s) {
  const map = { '待审核': 'info', '审核通过': 'primary', '整理中': 'warning', '已寄出': '', '已签收': 'success', '已退回': 'danger' }
  return map[s] || ''
}

async function fetchData() {
  loading.value = true
  const res = await getTransferList(query)
  if (res.code === 200) { tableData.value = res.data.records; total.value = res.data.total }
  loading.value = false
}

function handleSearch() { query.page = 1; fetchData() }
function handleReset() { query.status = ''; query.studentName = ''; query.page = 1; fetchData() }
function showDetail(row) { current.value = row; drawerVisible.value = true }
function openShipDialog(row) { current.value = row; shipDialogVisible.value = true }
async function handleReview() { await reviewTransfer(current.value.id, 'approve'); ElMessage.success('审核通过'); fetchData() }
async function handleOrganize() { await organizeTransfer(current.value.id); ElMessage.success('已进入整理阶段'); fetchData() }
async function doShip() { await shipTransfer(current.value.id, shipForm.company, shipForm.no); current.value.status = '已寄出'; shipDialogVisible.value = false; ElMessage.success('已寄出'); fetchData() }
async function doConfirmReceive(row) { await confirmReceive(row.id); row.status = '已签收'; ElMessage.success('已确认签收'); fetchData() }

onMounted(() => fetchData())
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
</style>
