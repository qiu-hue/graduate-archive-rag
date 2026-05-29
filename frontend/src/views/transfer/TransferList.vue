<template>
  <div>
    <div class="page-header"><h2>档案转递管理</h2></div>

    <el-card shadow="never">
      <el-table :data="list" v-loading="loading" stripe @row-click="(r) => { current = r; drawer = true }">
        <el-table-column prop="transferNo" label="转递单号" width="200" />
        <el-table-column prop="studentName" label="学生" width="100" />
        <el-table-column prop="receiverUnit" label="接收单位" min-width="160" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="tag(row.status)" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="applyTime" label="申请时间" width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click.stop="current = row; drawer = true">详情</el-button>
            <template v-if="userStore.isArchivist">
              <el-button v-if="row.status === '待审核'" type="success" link @click.stop="doReview(row)">审核通过</el-button>
              <el-button v-if="row.status === '审核通过'" type="primary" link @click.stop="doOrganize(row)">整理</el-button>
              <el-button v-if="row.status === '整理中'" type="warning" link @click.stop="shipRow = row; shipDialog = true">寄出</el-button>
              <el-button v-if="row.status === '已寄出'" type="success" link @click.stop="doReceive(row)">签收</el-button>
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
          <el-timeline-item v-for="s in steps" :key="s.label" :timestamp="s.time" :color="s.done ? '#1677FF' : '#ccc'" placement="top">{{ s.label }}</el-timeline-item>
        </el-timeline>
        <el-descriptions :column="1" border style="margin-top:16px">
          <el-descriptions-item label="转递单号">{{ current.transferNo }}</el-descriptions-item>
          <el-descriptions-item label="学生">{{ current.studentName }} {{ current.studentNoField }}</el-descriptions-item>
          <el-descriptions-item label="接收单位">{{ current.receiverUnit }}</el-descriptions-item>
          <el-descriptions-item label="地址">{{ current.receiverAddress }}</el-descriptions-item>
          <el-descriptions-item label="快递" v-if="current.expressCompany">{{ current.expressCompany }} {{ current.expressNo }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getTransferList, reviewTransfer, organizeTransfer, shipTransfer, confirmReceive } from '@/api/transfer'
import { useUserStore } from '@/stores/userStore'

const userStore = useUserStore()
const list = ref([])
const loading = ref(false)
const current = ref(null)
const drawer = ref(false)
const shipDialog = ref(false)
const shipRow = ref(null)
const shipCompany = ref('')
const shipNo = ref('')

const steps = computed(() => {
  if (!current.value) return []
  const all = ['待审核', '审核通过', '整理中', '已寄出', '已签收']
  const idx = all.indexOf(current.value.status)
  return all.map((s, i) => ({ label: s, done: i <= idx, time: i === 0 ? current.value.applyTime : '' }))
})

function tag(s) {
  return { '待审核': 'info', '审核通过': 'primary', '整理中': 'warning', '已寄出': '', '已签收': 'success', '已退回': 'danger' }[s] || ''
}

async function load() {
  loading.value = true
  try {
    const res = await getTransferList({ page: 1, size: 50 })
    if (res.code === 200) list.value = res.data.records
  } catch (e) {
    console.error(e)
    ElMessage.error('加载失败: ' + e.message)
  }
  loading.value = false
}

async function doReview(r) { await reviewTransfer(r.id, 'approve'); ElMessage.success('已通过'); load() }
async function doOrganize(r) { await organizeTransfer(r.id); ElMessage.success('已开始整理'); load() }
async function doShip() { await shipTransfer(shipRow.value.id, shipCompany.value, shipNo.value); shipDialog.value = false; ElMessage.success('已寄出'); load() }
async function doReceive(r) { await confirmReceive(r.id); ElMessage.success('已签收'); load() }

onMounted(() => load())
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
</style>
