<template>
  <div>
    <div class="page-header">
      <div>
        <h2>学生信息管理</h2>
        <p class="page-subtitle">集中维护毕业生基础信息、档案状态和材料齐备情况</p>
      </div>
      <div class="header-actions">
        <el-button @click="exportStudentList">导出学生清单</el-button>
        <el-button @click="exportMissingMaterials">导出缺失材料</el-button>
        <el-button v-if="userStore.isAdmin" type="primary" @click="$router.push('/students/import')">导入学生</el-button>
      </div>
    </div>

    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="query" size="default" class="filter-form">
        <el-form-item label="姓名">
          <el-input v-model="query.name" placeholder="请输入" clearable style="width: 160px;" />
        </el-form-item>
        <el-form-item label="学号">
          <el-input v-model="query.studentNo" placeholder="请输入" clearable style="width: 160px;" />
        </el-form-item>
        <el-form-item label="学院">
          <el-select
            v-model="query.college"
            :placeholder="isCollegeScoped ? '当前学院' : '全部'"
            :clearable="!isCollegeScoped"
            :disabled="isCollegeScoped"
            style="width: 160px;"
          >
            <el-option v-for="c in collegeOptions" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="学生状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 140px;">
            <el-option v-for="(label, key) in STUDENT_STATUS" :key="key" :label="label" :value="label" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="table-card">
      <div class="table-toolbar">
        <div>
          <div class="table-title">学生档案清单</div>
          <div class="table-meta">共 {{ total }} 条记录，点击行可查看完整档案</div>
        </div>
      </div>
      <el-table :data="tableData" v-loading="loading" stripe style="width: 100%;" @row-click="row => $router.push(`/students/${row.id}`)" @sort-change="handleSort">
        <el-table-column prop="studentNo" label="学号" width="130" sortable="custom" />
        <el-table-column prop="name" label="姓名" width="100" sortable="custom" />
        <el-table-column prop="gender" label="性别" width="70" />
        <el-table-column prop="college" label="学院" width="140" sortable="custom" />
        <el-table-column prop="major" label="专业" width="150" sortable="custom" />
        <el-table-column prop="archiveStatus" label="档案状态" width="100" sortable="custom">
          <template #default="{ row }">
            <el-tag :type="row.archiveStatus === ARCHIVE_STATUS.ARCHIVED ? 'success' : 'warning'" size="small">{{ row.archiveStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="学生状态" width="100" sortable="custom">
          <template #default="{ row }">
            <el-tag :type="studentStatusTag(row.status)" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click.stop="$router.push(`/students/${row.id}`)">查看</el-button>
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
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getStudentDetail, getStudentList } from '@/api/student'
import { ARCHIVE_STATUS, STUDENT_STATUS } from '@/utils/constants'
import { exportRowsToExcel, todayText } from '@/utils/exportExcel'
import { useUserStore } from '@/stores/userStore'

const userStore = useUserStore()
const tableData = ref([])
const loading = ref(false)
const total = ref(0)

const query = reactive({
  name: '',
  studentNo: '',
  college: '',
  status: '',
  page: 1,
  size: 20,
  sortField: null,
  sortOrder: null
})

function handleSort({ prop, order }) {
  query.sortField = prop || null
  query.sortOrder = order || null
  fetchData()
}

const isCollegeScoped = computed(() => userStore.isCounselor || userStore.isReviewer)
const collegeOptions = computed(() => {
  const colleges = new Set(tableData.value.map(item => item.college).filter(Boolean))
  if (userStore.userInfo?.college) colleges.add(userStore.userInfo.college)
  return Array.from(colleges)
})

function syncScopedCollege() {
  if (isCollegeScoped.value) {
    query.college = userStore.userInfo?.college || ''
  }
}

function studentStatusTag(status) {
  if (status === STUDENT_STATUS.NORMAL) return ''
  if (status === STUDENT_STATUS.GRADUATED) return 'info'
  return 'danger'
}

async function fetchData() {
  syncScopedCollege()
  loading.value = true
  try {
    const res = await getStudentList(query)
    if (res.code === 200) {
      tableData.value = res.data.records
      total.value = res.data.total
    }
  } catch (error) {
    tableData.value = []
    total.value = 0
    ElMessage.error(error.response?.data?.message || '加载学生列表失败')
  } finally {
    loading.value = false
  }
}

async function loadAllStudents() {
  syncScopedCollege()
  const res = await getStudentList({ ...query, page: 1, size: Math.max(total.value, 1000) })
  return res.code === 200 ? res.data.records : []
}

async function exportStudentList() {
  const rows = await loadAllStudents()
  exportRowsToExcel(rows, [
    { title: '学号', value: 'studentNo' },
    { title: '姓名', value: 'name' },
    { title: '性别', value: 'gender' },
    { title: '学院', value: 'college' },
    { title: '专业', value: 'major' },
    { title: '班级', value: 'className' },
    { title: '档案状态', value: 'archiveStatus' },
    { title: '学生状态', value: 'status' }
  ], `学生档案清单-${todayText()}.xlsx`, '学生档案清单')
}

async function exportMissingMaterials() {
  const rows = await loadAllStudents()
  const details = await Promise.all(rows.map(row => getStudentDetail(row.id).catch(() => null)))
  const missingRows = details
    .filter(res => res?.code === 200 && res.data.missingMaterials?.length)
    .map(res => res.data)
  if (missingRows.length === 0) {
    ElMessage.success('当前筛选范围内无缺失材料')
    return
  }
  exportRowsToExcel(missingRows, [
    { title: '学号', value: 'studentNo' },
    { title: '姓名', value: 'name' },
    { title: '学院', value: 'college' },
    { title: '专业', value: 'major' },
    { title: '档案齐备性', value: 'archiveCompleteness' },
    { title: '缺失材料', value: row => row.missingMaterials.join('、') }
  ], `缺失材料清单-${todayText()}.xlsx`, '缺失材料清单')
}

function handleSearch() {
  query.page = 1
  fetchData()
}

function handleReset() {
  query.name = ''
  query.studentNo = ''
  query.college = isCollegeScoped.value ? userStore.userInfo?.college || '' : ''
  query.status = ''
  query.page = 1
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

</style>
