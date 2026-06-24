<template>
  <div v-loading="loading">
    <div class="page-header">
      <div>
        <h2>档案查询服务</h2>
        <p class="page-subtitle">按学生基础信息快速定位档案记录并保留最近查询</p>
      </div>
      <div class="header-actions">
        <el-button @click="exportSearchResult">导出查询结果</el-button>
      </div>
    </div>

    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="query" size="default" class="filter-form">
        <el-form-item label="姓名">
          <el-input v-model="query.name" placeholder="请输入" clearable style="width: 140px;" />
        </el-form-item>
        <el-form-item label="学号">
          <el-input v-model="query.studentNo" placeholder="请输入" clearable style="width: 140px;" />
        </el-form-item>
        <el-form-item label="专业">
          <el-input v-model="query.major" placeholder="请输入" clearable style="width: 140px;" />
        </el-form-item>
        <el-form-item label="学院">
          <el-select v-model="query.college" placeholder="全部" clearable style="width: 140px;">
            <el-option v-for="c in colleges" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <div class="split-layout">
      <el-card shadow="never" class="table-card">
        <div class="table-toolbar">
          <div>
            <div class="table-title">搜索结果</div>
            <div class="table-meta">共 {{ total }} 条结果，点击行可查看档案摘要</div>
          </div>
        </div>
        <el-table :data="tableData" stripe @row-click="showDetail">
          <el-table-column prop="studentNo" label="学号" width="120" />
          <el-table-column prop="name" label="姓名" width="100" />
          <el-table-column prop="college" label="学院" width="120" />
          <el-table-column prop="major" label="专业" width="140" />
          <el-table-column prop="archiveStatus" label="档案状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.archiveStatus === ARCHIVE_STATUS.ARCHIVED ? 'success' : 'warning'" size="small">{{ row.archiveStatus }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80">
            <template #default="{ row }">
              <el-button type="primary" link @click.stop="showDetail(row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div class="table-footer">
          <el-pagination
            v-model:current-page="query.page"
            v-model:page-size="query.size"
            :total="total"
            :page-sizes="[10, 20, 50]"
            layout="total, sizes, prev, pager, next"
            @change="fetchData"
          />
        </div>
      </el-card>

      <el-card shadow="never" class="side-card">
        <template #header><span class="table-title">查询历史</span></template>
        <el-timeline v-if="historyList.length > 0">
          <el-timeline-item v-for="h in historyList" :key="h.id" :timestamp="h.time" placement="top" size="small">
            查“{{ h.keyword }}” 结果 {{ h.count }} 条
          </el-timeline-item>
        </el-timeline>
        <el-empty v-else description="暂无查询历史" :image-size="60" />
      </el-card>
    </div>

    <el-drawer v-model="drawerVisible" title="学生档案详情" size="480px">
      <template v-if="current">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="学号">{{ current.studentNo }}</el-descriptions-item>
          <el-descriptions-item label="姓名">{{ current.name }}</el-descriptions-item>
          <el-descriptions-item label="性别">{{ current.gender }}</el-descriptions-item>
          <el-descriptions-item label="学院">{{ current.college }}</el-descriptions-item>
          <el-descriptions-item label="专业">{{ current.major }}</el-descriptions-item>
          <el-descriptions-item label="班级">{{ current.className }}</el-descriptions-item>
          <el-descriptions-item label="入学/毕业">{{ current.enrollmentYear }} / {{ current.graduationYear }}</el-descriptions-item>
          <el-descriptions-item label="档案状态">
            <el-tag :type="current.archiveStatus === ARCHIVE_STATUS.ARCHIVED ? 'success' : 'warning'" size="small">{{ current.archiveStatus }}</el-tag>
          </el-descriptions-item>
        </el-descriptions>
        <div style="margin-top: 16px; display: flex; gap: 8px;">
          <el-button type="primary" @click="$router.push(`/students/${current.id}`)">查看完整档案</el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { search as apiSearch } from '@/api/search'
import { ARCHIVE_STATUS } from '@/utils/constants'
import { exportRowsToExcel, todayText } from '@/utils/exportExcel'

const tableData = ref([])
const loading = ref(false)
const total = ref(0)
const current = ref(null)
const drawerVisible = ref(false)
const colleges = ['计算机学院', '数学学院', '物理学院', '化学学院', '文学院']

const query = reactive({ name: '', studentNo: '', major: '', college: '', page: 1, size: 20 })
const historyList = ref(JSON.parse(localStorage.getItem('archive_search_history') || '[]'))

async function fetchData(recordHistory = false) {
  loading.value = true
  try {
    const res = await apiSearch({ ...query })
    if (res.code === 200) {
      tableData.value = res.data.records
      total.value = res.data.total
      if (recordHistory) addHistory(res.data.total)
    }
  } finally {
    loading.value = false
  }
}

async function exportSearchResult() {
  const res = await apiSearch({ ...query, page: 1, size: Math.max(total.value, 1000) })
  const rows = res.code === 200 ? res.data.records : tableData.value
  exportRowsToExcel(rows, [
    { title: '学号', value: 'studentNo' },
    { title: '姓名', value: 'name' },
    { title: '性别', value: 'gender' },
    { title: '学院', value: 'college' },
    { title: '专业', value: 'major' },
    { title: '班级', value: 'className' },
    { title: '档案状态', value: 'archiveStatus' },
    { title: '学生状态', value: 'status' }
  ], `档案查询结果-${todayText()}.xlsx`, '档案查询结果')
}

function addHistory(count) {
  const keyword = [query.name, query.studentNo, query.major, query.college].filter(Boolean).join(' / ') || '全部'
  const item = {
    id: Date.now(),
    keyword,
    count,
    time: new Date().toLocaleString()
  }
  historyList.value = [item, ...historyList.value].slice(0, 5)
  localStorage.setItem('archive_search_history', JSON.stringify(historyList.value))
}

function handleSearch() {
  query.page = 1
  fetchData(true)
}

function handleReset() {
  query.name = ''
  query.studentNo = ''
  query.major = ''
  query.college = ''
  query.page = 1
  fetchData()
}

function showDetail(row) {
  current.value = row
  drawerVisible.value = true
}

onMounted(() => fetchData())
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
</style>
