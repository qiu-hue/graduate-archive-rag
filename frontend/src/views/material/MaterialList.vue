<template>
  <div>
    <div class="page-header">
      <h2>档案材料管理</h2>
      <el-button v-if="userStore.isCounselor" type="primary" @click="$router.push('/materials/upload')">上传材料</el-button>
    </div>

    <el-card shadow="never" style="margin-bottom: 16px;">
      <el-form :inline="true" :model="query" size="default">
        <el-form-item label="材料类型">
          <el-select v-model="query.materialType" placeholder="全部" clearable style="width: 160px;">
            <el-option v-for="(label, key) in MATERIAL_TYPES" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item label="审核状态">
          <el-select v-model="query.reviewStatus" placeholder="全部" clearable style="width: 140px;">
            <el-option v-for="(item, key) in REVIEW_STATUS" :key="key" :label="item.label" :value="key" />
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
        <el-table-column prop="materialNo" label="材料编号" width="220" />
        <el-table-column prop="studentName" label="学生" width="100" />
        <el-table-column prop="materialTypeLabel" label="材料类型" width="140" />
        <el-table-column label="审核状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.reviewStatus)" size="small">{{ row.reviewStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="uploadUserName" label="上传人" width="100" />
        <el-table-column prop="uploadTime" label="上传时间" width="170" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click.stop="showDetail(row)">详情</el-button>
            <el-button link type="primary" @click.stop="handleDownload(row)">下载</el-button>
            <el-button v-if="row.reviewStatus === '待审核' || row.reviewStatus === '已退回'" link type="danger" @click.stop="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div style="margin-top: 16px; display: flex; justify-content: flex-end;">
        <el-pagination v-model:current-page="query.page" v-model:page-size="query.size"
          :total="total" :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @change="fetchData" />
      </div>
    </el-card>

    <el-drawer v-model="drawerVisible" title="材料详情" size="500px">
      <template v-if="current">
        <el-descriptions :column="1" border>
          <el-descriptions-item label="材料编号">{{ current.materialNo }}</el-descriptions-item>
          <el-descriptions-item label="学生">{{ current.studentName }} ({{ current.studentNo }})</el-descriptions-item>
          <el-descriptions-item label="学院">{{ current.college }}</el-descriptions-item>
          <el-descriptions-item label="材料类型">{{ current.materialTypeLabel }}</el-descriptions-item>
          <el-descriptions-item label="审核状态">
            <el-tag :type="statusTagType(current.reviewStatus)" size="small">{{ current.reviewStatus }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="上传人">{{ current.uploadUserName }}</el-descriptions-item>
          <el-descriptions-item label="上传时间">{{ current.uploadTime }}</el-descriptions-item>
          <el-descriptions-item v-if="current.initialReviewComment" label="初审意见">{{ current.initialReviewComment }}</el-descriptions-item>
          <el-descriptions-item v-if="current.finalReviewComment" label="终审意见">{{ current.finalReviewComment }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-drawer>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getMaterialList, downloadMaterial, deleteMaterial } from '@/api/material'
import { REVIEW_STATUS, MATERIAL_TYPES } from '@/utils/constants'
import { useUserStore } from '@/stores/userStore'

const userStore = useUserStore()
const tableData = ref([])
const loading = ref(false)
const total = ref(0)
const drawerVisible = ref(false)
const current = ref(null)

const query = reactive({ materialType: '', reviewStatus: '', studentName: '', page: 1, size: 20 })

function statusTagType(status) {
  const map = { '待审核': 'info', '初审通过': 'primary', '终审通过': 'success', '已归档': 'success', '已退回': 'danger' }
  return map[status] || ''
}

async function fetchData() {
  loading.value = true
  const res = await getMaterialList(query)
  if (res.code === 200) { tableData.value = res.data.records; total.value = res.data.total }
  loading.value = false
}

function handleSearch() { query.page = 1; fetchData() }
function handleReset() { query.materialType = ''; query.reviewStatus = ''; query.studentName = ''; query.page = 1; fetchData() }
function showDetail(row) { current.value = row; drawerVisible.value = true }
async function handleDownload(row) {
  const res = await downloadMaterial(row.id)
  const url = window.URL.createObjectURL(res)
  const a = document.createElement('a')
  a.href = url; a.download = row.fileName; a.click()
  window.URL.revokeObjectURL(url)
}

async function handleDelete(row) {
  try {
    await ElMessageBox.confirm(`确认删除材料「${row.materialTypeLabel}」？`, '删除确认', { type: 'warning' })
  } catch { return }
  const res = await deleteMaterial(row.id)
  if (res.code === 200) { ElMessage.success('已删除'); fetchData() }
  else ElMessage.error(res.message || '删除失败')
}

onMounted(() => fetchData())
</script>

<style scoped>
.page-header { margin-bottom: 16px; display: flex; align-items: center; justify-content: space-between; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
</style>
