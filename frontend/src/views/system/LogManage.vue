<template>
  <div>
    <div class="page-header">
      <div>
        <h2>系统日志</h2>
        <p class="page-subtitle">追踪用户登录、业务操作和关键流程状态变更</p>
      </div>
      <div class="header-actions">
        <el-button @click="exportLogs">导出日志</el-button>
      </div>
    </div>

    <el-card shadow="never" class="filter-card table-card">
      <div class="table-toolbar">
        <div>
          <div class="table-title">操作日志</div>
          <div class="table-meta">共 {{ total }} 条记录，可按用户、模块和类型筛选</div>
        </div>
      </div>
      <el-form :model="query" inline class="filter-form">
        <el-form-item label="用户名">
          <el-input v-model="query.username" placeholder="输入用户名" clearable />
        </el-form-item>
        <el-form-item label="模块">
          <el-select v-model="query.operationModule" placeholder="全部模块" clearable class="filter-select">
            <el-option label="学生" value="STUDENT" />
            <el-option label="材料" value="MATERIAL" />
            <el-option label="转递" value="TRANSFER" />
            <el-option label="用户" value="USER" />
            <el-option label="系统" value="SYSTEM" />
          </el-select>
        </el-form-item>
        <el-form-item label="类型">
          <el-select v-model="query.operationType" placeholder="全部类型" clearable class="filter-select">
            <el-option label="新增" value="CREATE" />
            <el-option label="修改" value="UPDATE" />
            <el-option label="删除" value="DELETE" />
            <el-option label="审核" value="REVIEW" />
            <el-option label="导入" value="IMPORT" />
            <el-option label="登录" value="LOGIN" />
            <el-option label="转递状态变更" value="TRANSFER_STATUS_CHANGE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadLogs">查询</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="logs" v-loading="loading" stripe>
        <el-table-column prop="createdAt" label="时间" width="180" />
        <el-table-column prop="username" label="用户" width="120" />
        <el-table-column prop="operationModule" label="模块" width="120">
          <template #default="{ row }">{{ moduleLabel(row.operationModule) }}</template>
        </el-table-column>
        <el-table-column prop="operationType" label="类型" width="140">
          <template #default="{ row }">
            <el-tag size="small">{{ typeLabel(row.operationType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="operationDetail" label="详情" min-width="260" show-overflow-tooltip />
        <el-table-column prop="ipAddress" label="IP" width="140" />
      </el-table>

      <div class="pager table-footer">
        <el-pagination
          v-model:current-page="query.page"
          v-model:page-size="query.size"
          layout="total, prev, pager, next, sizes"
          :total="total"
          @current-change="loadLogs"
          @size-change="loadLogs"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getLogs } from '@/api/system'
import { exportRowsToExcel, todayText } from '@/utils/exportExcel'

const loading = ref(false)
const logs = ref([])
const total = ref(0)

const query = reactive({
  page: 1,
  size: 20,
  username: '',
  operationType: '',
  operationModule: ''
})

onMounted(loadLogs)

async function loadLogs() {
  loading.value = true
  try {
    const res = await getLogs(query)
    if (res.code === 200) {
      logs.value = res.data.records
      total.value = res.data.total
    } else {
      ElMessage.error(res.message || '加载日志失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '加载日志失败')
  } finally {
    loading.value = false
  }
}

async function exportLogs() {
  const res = await getLogs({ ...query, page: 1, size: Math.max(total.value, 1000) })
  const rows = res.code === 200 ? res.data.records : logs.value
  exportRowsToExcel(rows, [
    { title: '时间', value: 'createdAt' },
    { title: '用户', value: 'username' },
    { title: '模块', value: row => moduleLabel(row.operationModule) },
    { title: '类型', value: row => typeLabel(row.operationType) },
    { title: '详情', value: 'operationDetail' },
    { title: 'IP', value: 'ipAddress' }
  ], `系统日志-${todayText()}.xlsx`, '系统日志')
}

function resetQuery() {
  query.page = 1
  query.username = ''
  query.operationType = ''
  query.operationModule = ''
  loadLogs()
}

function moduleLabel(value) {
  return {
    STUDENT: '学生',
    MATERIAL: '材料',
    TRANSFER: '转递',
    USER: '用户',
    ROLE: '角色',
    SYSTEM: '系统'
  }[value] || value || '-'
}

function typeLabel(value) {
  return {
    CREATE: '新增',
    UPDATE: '修改',
    DELETE: '删除',
    REVIEW: '审核',
    IMPORT: '导入',
    EXPORT: '导出',
    LOGIN: '登录',
    TRANSFER_STATUS_CHANGE: '转递状态变更'
  }[value] || value || '-'
}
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

.filter-form {
  margin-bottom: 12px;
}

.filter-select {
  width: 160px;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
