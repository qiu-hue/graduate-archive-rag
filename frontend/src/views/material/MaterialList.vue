<template>
  <div>
    <div class="page-header">
      <div>
        <h2>档案材料管理</h2>
        <p class="page-subtitle">查看材料上传记录、审核状态和归档过程信息</p>
      </div>
      <div class="header-actions">
        <el-button v-if="userStore.isCounselor" type="primary" @click="$router.push('/materials/upload')">上传材料</el-button>
      </div>
    </div>

    <el-card shadow="never" class="filter-card">
      <el-form :inline="true" :model="query" size="default" class="filter-form">
        <el-form-item label="材料类型">
          <el-select v-model="query.materialType" placeholder="全部" clearable style="width: 160px;">
            <el-option v-for="(label, key) in MATERIAL_TYPES" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>
        <el-form-item label="审核状态">
          <el-select v-model="query.reviewStatus" placeholder="全部" clearable style="width: 140px;">
            <el-option v-for="item in reviewStatusOptions" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="学生姓名">
          <el-input v-model="query.studentName" placeholder="请输入" clearable style="width: 160px;" />
        </el-form-item>
        <el-form-item label="学号">
          <el-input v-model="query.studentNo" placeholder="请输入" clearable style="width: 160px;" />
        </el-form-item>
        <el-form-item label="学院" v-if="userStore.isAdmin || userStore.isArchivist">
          <el-select v-model="query.college" placeholder="全部" clearable style="width:140px;">
            <el-option v-for="c in colleges" :key="c" :label="c" :value="c" />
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
          <div class="table-title">材料记录</div>
          <div class="table-meta">共 {{ total }} 条记录，点击行可查看材料详情</div>
        </div>
      </div>
      <el-table :data="tableData" v-loading="loading" stripe @row-click="showDetail" @sort-change="handleSort">
        <el-table-column prop="materialNo" label="材料编号" width="220" sortable="custom" />
        <el-table-column prop="studentName" label="学生" width="100" />
        <el-table-column prop="materialTypeLabel" label="材料类型" width="140" />
        <el-table-column label="审核状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.reviewStatus)" size="small">{{ row.reviewStatus }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="uploadUserName" label="上传人" width="100" />
        <el-table-column prop="uploadTime" label="上传时间" width="170" sortable="custom" />
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click.stop="showDetail(row)">详情</el-button>
            <el-button link type="primary" @click.stop="quickPreview(row)">预览</el-button>
            <el-button link type="primary" @click.stop="handleDownload(row)">下载</el-button>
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

    <el-drawer v-model="drawerVisible" title="材料详情" size="600px">
      <template v-if="current">
        <el-descriptions :column="1" border size="small">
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

        <div style="margin-top:16px;">
          <el-button type="primary" size="small" @click="handleDownload(current)">下载文件</el-button>
          <el-button size="small" @click="togglePreview">预览</el-button>
        </div>

        <div v-if="previewVisible" v-loading="previewLoading" style="margin-top:12px; border:1px solid #eee; border-radius:4px; min-height:200px; display:flex; align-items:center; justify-content:center;">
          <iframe v-if="previewUrl && isPdf" :src="previewUrl" width="100%" height="500px" style="border:none; border-radius:4px;" />
          <img v-else-if="previewUrl && isImage" :src="previewUrl" style="max-width:100%; max-height:500px;" />
          <div v-else-if="previewExcelHtml" class="excel-preview" v-html="previewExcelHtml" />
          <span v-else-if="previewError" style="color:#999;">{{ previewError }}</span>
        </div>
      </template>
    </el-drawer>

    <el-dialog v-model="quickPreviewDialog" :title="quickPreviewFile?.fileName || '预览'" width="800px" top="5vh">
      <div v-loading="previewLoading" style="min-height:400px; display:flex; align-items:center; justify-content:center;">
        <iframe v-if="previewUrl && quickPreviewFile?.fileName?.toLowerCase().endsWith('.pdf')" :src="previewUrl" width="100%" height="600px" style="border:none;" />
        <img v-else-if="previewUrl && /\.(jpg|jpeg|png)$/i.test(quickPreviewFile?.fileName||'')" :src="previewUrl" style="max-width:100%; max-height:600px;" />
        <div v-else-if="previewExcelHtml" class="excel-preview" v-html="previewExcelHtml" />
        <span v-else-if="previewError" style="color:#999;">{{ previewError }}</span>
        <span v-else style="color:#999;">无法预览此格式</span>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { downloadMaterial, getMaterialList } from '@/api/material'
import { MATERIAL_TYPES, REVIEW_STATUS, REVIEW_STATUS_META } from '@/utils/constants'
import { excelBlobToHtml, isExcelFile } from '@/utils/excelPreview'
import { useUserStore } from '@/stores/userStore'

const userStore = useUserStore()
const tableData = ref([])
const loading = ref(false)
const total = ref(0)
const drawerVisible = ref(false)
const current = ref(null)

const query = reactive({ materialType: '', reviewStatus: '', studentName: '', studentNo: '', college: '', page: 1, size: 20, sortField: null, sortOrder: null })
const colleges = ['计算机学院', '数学学院', '物理学院', '文学院', '化学学院']

function handleSort({ prop, order }) { query.sortField = prop || null; query.sortOrder = order || null; fetchData() }

const reviewStatusOptions = computed(() =>
  Object.values(REVIEW_STATUS).map(status => ({
    label: REVIEW_STATUS_META[status]?.label || status,
    value: status
  }))
)

function statusTagType(status) {
  return REVIEW_STATUS_META[status]?.type || ''
}

async function fetchData() {
  loading.value = true
  try {
    const res = await getMaterialList(query)
    if (res.code === 200) {
      tableData.value = res.data.records
      total.value = res.data.total
    }
  } catch (error) {
    tableData.value = []
    total.value = 0
    ElMessage.error(error.response?.data?.message || '加载材料列表失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.page = 1
  fetchData()
}

function handleReset() {
  query.materialType = ''
  query.reviewStatus = ''
  query.studentName = ''
  query.studentNo = ''
  query.page = 1
  fetchData()
}

function showDetail(row) {
  current.value = row
  drawerVisible.value = true
}

const quickPreviewDialog = ref(false)
const quickPreviewFile = ref(null)

async function quickPreview(row) {
  quickPreviewFile.value = row
  quickPreviewDialog.value = true
  resetPreview()
  previewLoading.value = true
  try {
    const blob = await downloadMaterial(row.id, true)
    if (isExcelFile(row.fileName)) {
      previewExcelHtml.value = await excelBlobToHtml(blob)
    } else {
      previewUrl.value = URL.createObjectURL(blob)
    }
  } catch { previewError.value = '无法加载预览' } finally { previewLoading.value = false }
}

const previewVisible = ref(false)
const previewUrl = ref('')
const previewLoading = ref(false)
const previewError = ref('')
const previewExcelHtml = ref('')
const isPdf = computed(() => current.value?.fileName?.toLowerCase().endsWith('.pdf'))
const isImage = computed(() => /\.(jpg|jpeg|png)$/i.test(current.value?.fileName || ''))

async function togglePreview() {
  if (previewVisible.value) { previewVisible.value = false; resetPreview(); return }
  previewLoading.value = true
  resetPreview()
  previewVisible.value = true
  try {
    const blob = await downloadMaterial(current.value.id, true)
    if (isExcelFile(current.value.fileName)) {
      previewExcelHtml.value = await excelBlobToHtml(blob)
    } else {
      previewUrl.value = URL.createObjectURL(blob)
    }
  } catch { previewError.value = '无法加载预览' } finally { previewLoading.value = false }
}

function resetPreview() {
  if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
  previewUrl.value = ''
  previewExcelHtml.value = ''
  previewError.value = ''
}

async function handleDownload(row) {
  const res = await downloadMaterial(row.id)
  const url = window.URL.createObjectURL(res)
  const a = document.createElement('a')
  a.href = url
  a.download = row.fileName
  a.click()
  window.URL.revokeObjectURL(url)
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

.excel-preview {
  width: 100%;
  max-height: 600px;
  overflow: auto;
  align-self: stretch;
}

.excel-preview :deep(table) {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}

.excel-preview :deep(th),
.excel-preview :deep(td) {
  padding: 8px 10px;
  border: 1px solid #e4e7ed;
  text-align: left;
  white-space: nowrap;
}

.excel-preview :deep(th) {
  background: #f5f7fa;
  font-weight: 600;
}
</style>
