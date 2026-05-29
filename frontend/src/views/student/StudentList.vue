<template>
  <div>
    <div class="page-header">
      <h2>学生信息管理</h2>
    </div>

    <el-card shadow="never" style="margin-bottom: 16px;">
      <el-form :inline="true" :model="query" size="default">
        <el-form-item label="姓名">
          <el-input v-model="query.name" placeholder="请输入" clearable style="width: 160px;" />
        </el-form-item>
        <el-form-item label="学号">
          <el-input v-model="query.studentNo" placeholder="请输入" clearable style="width: 160px;" />
        </el-form-item>
        <el-form-item label="学院">
          <el-select v-model="query.college" placeholder="全部" clearable style="width: 160px;">
            <el-option v-for="c in collegeOptions" :key="c" :label="c" :value="c" />
          </el-select>
        </el-form-item>
        <el-form-item label="学生状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 140px;">
            <el-option v-for="(label, key) in STUDENT_STATUS" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">搜索</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
        <el-form-item style="float: right;">
          <el-button v-if="userStore.isAdmin" type="primary" @click="$router.push('/students/import')">导入学生</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <el-table :data="tableData" v-loading="loading" stripe style="width: 100%;" @row-click="(row) => $router.push(`/students/${row.id}`)">
        <el-table-column prop="studentNo" label="学号" width="130" />
        <el-table-column prop="name" label="姓名" width="100" />
        <el-table-column prop="gender" label="性别" width="70" />
        <el-table-column prop="college" label="学院" width="140" />
        <el-table-column prop="major" label="专业" width="150" />
        <el-table-column prop="archiveStatus" label="档案状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.archiveStatus === '已归档' ? 'success' : 'warning'" size="small">{{ row.archiveStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="status" label="学生状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === '正常' ? '' : row.status === '已离校' ? 'info' : 'danger'" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click.stop="$router.push(`/students/${row.id}`)">查看</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="margin-top: 16px; display: flex; justify-content: flex-end;">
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
import { ref, reactive, onMounted } from 'vue'
import { mockGetStudentList } from '@/mock/student'
import { STUDENT_STATUS } from '@/utils/constants'
import { useUserStore } from '@/stores/userStore'

const userStore = useUserStore()
const tableData = ref([])
const loading = ref(false)
const total = ref(0)
const collegeOptions = ['计算机学院', '数学学院', '物理学院', '化学学院', '文学院']

const query = reactive({
  name: '',
  studentNo: '',
  college: '',
  status: '',
  page: 1,
  size: 20
})

async function fetchData() {
  loading.value = true
  const res = await mockGetStudentList(query)
  if (res.code === 200) {
    tableData.value = res.data.records
    total.value = res.data.total
  }
  loading.value = false
}

function handleSearch() {
  query.page = 1
  fetchData()
}

function handleReset() {
  query.name = ''
  query.studentNo = ''
  query.college = ''
  query.status = ''
  query.page = 1
  fetchData()
}

onMounted(() => fetchData())
</script>

<style scoped>
.page-header { margin-bottom: 16px; display: flex; align-items: center; justify-content: space-between; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
</style>
