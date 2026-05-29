<template>
  <div v-loading="loading">
    <div class="page-header"><h2>档案查询服务</h2></div>

    <el-card shadow="never" style="margin-bottom: 16px;">
      <el-form :inline="true" :model="query" size="default">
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

    <div style="display: flex; gap: 16px;">
      <el-card shadow="never" style="flex: 1;">
        <div style="margin-bottom: 12px; color: #999; font-size: 13px;">搜索结果（共 {{ total }} 条）</div>
        <el-table :data="tableData" stripe @row-click="showDetail">
          <el-table-column prop="studentNo" label="学号" width="120" />
          <el-table-column prop="name" label="姓名" width="100" />
          <el-table-column prop="college" label="学院" width="120" />
          <el-table-column prop="major" label="专业" width="140" />
          <el-table-column prop="archiveStatus" label="档案状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.archiveStatus === '已归档' ? 'success' : 'warning'" size="small">{{ row.archiveStatus }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="操作" width="80">
            <template #default="{ row }">
              <el-button type="primary" link @click.stop="showDetail(row)">详情</el-button>
            </template>
          </el-table-column>
        </el-table>
        <div style="margin-top: 16px; display: flex; justify-content: flex-end;">
          <el-pagination v-model:current-page="query.page" v-model:page-size="query.size"
            :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="fetchData" />
        </div>
      </el-card>

      <el-card shadow="never" style="width: 240px;">
        <template #header><span style="font-weight: 600;">查询历史</span></template>
        <el-timeline v-if="historyList.length > 0">
          <el-timeline-item v-for="h in historyList" :key="h.id" :timestamp="h.time" placement="top" size="small">
            搜"{{ h.keyword }}" 结果{{ h.count }}条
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
          <el-descriptions-item label="档案状态"><el-tag :type="current.archiveStatus === '已归档' ? 'success' : 'warning'" size="small">{{ current.archiveStatus }}</el-tag></el-descriptions-item>
        </el-descriptions>
        <div style="margin-top: 16px; display: flex; gap: 8px;">
          <el-button type="primary" @click="$router.push(`/students/${current.id}`)">查看完整档案</el-button>
        </div>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { mockStudents } from '@/mock/student'

const tableData = ref([])
const loading = ref(false)
const total = ref(0)
const current = ref(null)
const drawerVisible = ref(false)
const colleges = ['计算机学院', '数学学院', '物理学院', '化学学院', '文学院']

const query = reactive({ name: '', studentNo: '', major: '', college: '', page: 1, size: 20 })

const historyList = ref([
  { id: 1, keyword: '张', count: 5, time: '今天 14:30' },
  { id: 2, keyword: '李', count: 3, time: '今天 10:15' },
  { id: 3, keyword: '数学学院', count: 8, time: '昨天 16:40' }
])

function fetchData() {
  loading.value = true
  let list = mockStudents.filter(s => s.status !== '已删除')
  if (query.name) list = list.filter(s => s.name.includes(query.name))
  if (query.studentNo) list = list.filter(s => s.studentNo.includes(query.studentNo))
  if (query.major) list = list.filter(s => s.major.includes(query.major))
  if (query.college) list = list.filter(s => s.college === query.college)
  total.value = list.length
  tableData.value = list.slice((query.page - 1) * query.size, query.page * query.size)
  loading.value = false
}

function handleSearch() { query.page = 1; fetchData() }
function handleReset() { query.name = ''; query.studentNo = ''; query.major = ''; query.college = ''; query.page = 1; fetchData() }
function showDetail(row) { current.value = row; drawerVisible.value = true }

onMounted(() => fetchData())
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
</style>
