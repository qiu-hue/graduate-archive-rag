<template>
  <div>
    <div class="page-header">
      <div>
        <h2>知识库管理</h2>
        <p class="page-subtitle">维护智能客服使用的 PDF 文档、适用范围和有效期</p>
      </div>
      <div class="header-actions">
        <el-button :loading="reindexing" @click="handleReindex">
          <el-icon><Refresh /></el-icon>
          重建索引
        </el-button>
        <el-button type="primary" @click="openUploadDialog">
          <el-icon><Upload /></el-icon>
          录入 PDF
        </el-button>
      </div>
    </div>

    <el-card shadow="never" class="table-card">
      <div class="table-toolbar">
        <div>
          <div class="table-title">知识文档</div>
          <div class="table-meta">
            共 {{ total }} 份文档，仅启用且在有效期内的内容会参与智能客服检索
          </div>
        </div>
      </div>

      <el-form :model="query" inline class="filter-form knowledge-filter">
        <el-form-item label="关键词">
          <el-input
            v-model="query.keyword"
            placeholder="文档标题或文件名"
            clearable
            style="width: 220px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部状态" clearable style="width: 140px">
            <el-option label="已启用" value="ENABLED" />
            <el-option label="已禁用" value="DISABLED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="documents" v-loading="loading" stripe>
        <el-table-column label="文档" min-width="220">
          <template #default="{ row }">
            <div class="document-title">{{ row.title }}</div>
            <div class="document-file">
              {{ row.fileName }} · {{ formatFileSize(row.fileSize) }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="适用范围" min-width="150">
          <template #default="{ row }">
            <div class="role-tags">
              <el-tag
                v-for="role in row.roles"
                :key="role"
                size="small"
                effect="plain"
              >
                {{ roleLabel(role) }}
              </el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="有效期" min-width="185">
          <template #default="{ row }">
            <div class="date-line">起：{{ row.effectiveAt || '立即生效' }}</div>
            <div class="date-line">止：{{ row.expiresAt || '长期有效' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="检索状态" width="105">
          <template #default="{ row }">
            <el-tag :type="statusMeta(row).type" size="small">
              {{ statusMeta(row).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="更新时间" width="155">
          <template #default="{ row }">{{ row.updatedAt || row.createdAt || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="205" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEditDialog(row)">规则</el-button>
            <el-button link type="primary" @click="handleDownload(row)">下载</el-button>
            <el-button
              link
              :type="row.status === 'ENABLED' ? 'danger' : 'success'"
              :loading="Boolean(row._statusLoading)"
              @click="handleToggleStatus(row)"
            >
              {{ row.status === 'ENABLED' ? '禁用' : '启用' }}
            </el-button>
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
          @change="loadDocuments"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="uploadVisible"
      title="录入知识文档"
      width="min(680px, calc(100vw - 32px))"
      destroy-on-close
      @closed="resetUploadForm"
    >
      <el-form :model="uploadForm" label-position="top">
        <el-form-item label="PDF 文件" required>
          <el-upload
            ref="uploadRef"
            drag
            :auto-upload="false"
            :limit="1"
            accept=".pdf,application/pdf"
            :on-change="handleFileChange"
            :on-remove="handleFileRemove"
            :on-exceed="handleFileExceed"
          >
            <el-icon class="upload-icon"><UploadFilled /></el-icon>
            <div class="el-upload__text">拖拽 PDF 到这里，或<em>点击选择</em></div>
            <template #tip>
              <div class="el-upload__tip">
                仅支持带文字层的 PDF，最大 20MB、500 页；扫描件请先 OCR。
              </div>
            </template>
          </el-upload>
        </el-form-item>
        <el-form-item label="文档标题" required>
          <el-input
            v-model="uploadForm.title"
            maxlength="200"
            show-word-limit
            placeholder="例如：毕业生档案管理办法"
          />
        </el-form-item>
        <el-form-item label="适用范围" required>
          <el-checkbox-group v-model="uploadForm.roles" class="role-checkboxes">
            <el-checkbox
              v-for="option in roleOptions"
              :key="option.value"
              :value="option.value"
            >
              {{ option.label }}
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <div class="date-grid">
          <el-form-item label="生效时间">
            <el-date-picker
              v-model="uploadForm.effectiveAt"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="留空表示立即生效"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="失效时间">
            <el-date-picker
              v-model="uploadForm.expiresAt"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="留空表示长期有效"
              style="width: 100%"
            />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="uploadVisible = false">取消</el-button>
        <el-button type="primary" :loading="uploading" @click="submitUpload">
          上传并启用
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="editVisible"
      title="编辑文档规则"
      width="min(620px, calc(100vw - 32px))"
    >
      <el-form :model="editForm" label-position="top">
        <el-form-item label="文档标题" required>
          <el-input v-model="editForm.title" maxlength="200" show-word-limit />
        </el-form-item>
        <el-form-item label="适用范围" required>
          <el-checkbox-group v-model="editForm.roles" class="role-checkboxes">
            <el-checkbox
              v-for="option in roleOptions"
              :key="option.value"
              :value="option.value"
            >
              {{ option.label }}
            </el-checkbox>
          </el-checkbox-group>
        </el-form-item>
        <div class="date-grid">
          <el-form-item label="生效时间">
            <el-date-picker
              v-model="editForm.effectiveAt"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="立即生效"
              style="width: 100%"
            />
          </el-form-item>
          <el-form-item label="失效时间">
            <el-date-picker
              v-model="editForm.expiresAt"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="长期有效"
              style="width: 100%"
            />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="editing" @click="submitEdit">
          保存规则
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Upload, UploadFilled } from '@element-plus/icons-vue'
import {
  downloadKnowledgeDocument,
  getKnowledgeDocuments,
  reindexKnowledgeDocuments,
  updateKnowledgeDocument,
  updateKnowledgeDocumentStatus,
  uploadKnowledgeDocument
} from '@/api/knowledge'
import { ROLE_LABELS, ROLES } from '@/utils/constants'

const roleOptions = [
  { value: 'ALL', label: '所有角色' },
  ...Object.values(ROLES).map(value => ({
    value,
    label: ROLE_LABELS[value]
  }))
]

const documents = ref([])
const total = ref(0)
const loading = ref(false)
const reindexing = ref(false)
const uploading = ref(false)
const editing = ref(false)
const uploadVisible = ref(false)
const editVisible = ref(false)
const uploadRef = ref()
const selectedFile = ref(null)

const query = reactive({
  page: 1,
  size: 20,
  keyword: '',
  status: ''
})

const uploadForm = reactive({
  title: '',
  roles: ['ALL'],
  effectiveAt: '',
  expiresAt: ''
})

const editForm = reactive({
  id: null,
  title: '',
  roles: [],
  effectiveAt: '',
  expiresAt: ''
})

onMounted(loadDocuments)

async function loadDocuments() {
  loading.value = true
  try {
    const response = await getKnowledgeDocuments(query)
    if (response.code !== 200) {
      throw new Error(response.message || '加载知识文档失败')
    }
    documents.value = response.data.records
    total.value = response.data.total
  } catch (error) {
    documents.value = []
    total.value = 0
    ElMessage.error(errorMessage(error, '加载知识文档失败'))
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.page = 1
  loadDocuments()
}

function handleReset() {
  query.page = 1
  query.keyword = ''
  query.status = ''
  loadDocuments()
}

function openUploadDialog() {
  uploadVisible.value = true
}

function handleFileChange(file) {
  if (!file.name.toLowerCase().endsWith('.pdf')) {
    ElMessage.error('只允许选择 PDF 文件')
    uploadRef.value?.clearFiles()
    selectedFile.value = null
    return
  }
  if (file.size > 20 * 1024 * 1024) {
    ElMessage.error('PDF 文件不能超过 20MB')
    uploadRef.value?.clearFiles()
    selectedFile.value = null
    return
  }
  selectedFile.value = file.raw
  if (!uploadForm.title.trim()) {
    uploadForm.title = file.name.replace(/\.pdf$/i, '')
  }
}

function handleFileRemove() {
  selectedFile.value = null
}

function handleFileExceed(files) {
  uploadRef.value?.clearFiles()
  const file = files[0]
  if (!file) return
  uploadRef.value?.handleStart(file)
  handleFileChange(file)
}

async function submitUpload() {
  if (!selectedFile.value) {
    ElMessage.warning('请选择 PDF 文件')
    return
  }
  if (!uploadForm.title.trim()) {
    ElMessage.warning('请填写文档标题')
    return
  }
  if (!uploadForm.roles.length) {
    ElMessage.warning('请选择适用范围')
    return
  }
  if (!validDateRange(uploadForm.effectiveAt, uploadForm.expiresAt)) {
    return
  }

  const formData = new FormData()
  formData.append('file', selectedFile.value)
  formData.append('title', uploadForm.title.trim())
  formData.append('roles', uploadForm.roles.join(','))
  if (uploadForm.effectiveAt) formData.append('effectiveAt', uploadForm.effectiveAt)
  if (uploadForm.expiresAt) formData.append('expiresAt', uploadForm.expiresAt)

  uploading.value = true
  try {
    const response = await uploadKnowledgeDocument(formData)
    if (response.code !== 200) {
      throw new Error(response.message || '上传失败')
    }
    notifySyncResult(response.data?.ragSync, '知识文档已上传并启用')
    uploadVisible.value = false
    handleSearch()
  } catch (error) {
    ElMessage.error(errorMessage(error, '知识文档上传失败'))
  } finally {
    uploading.value = false
  }
}

function resetUploadForm() {
  selectedFile.value = null
  uploadRef.value?.clearFiles()
  Object.assign(uploadForm, {
    title: '',
    roles: ['ALL'],
    effectiveAt: '',
    expiresAt: ''
  })
}

function openEditDialog(row) {
  Object.assign(editForm, {
    id: row.id,
    title: row.title,
    roles: [...row.roles],
    effectiveAt: row.effectiveAt || '',
    expiresAt: row.expiresAt || ''
  })
  editVisible.value = true
}

async function submitEdit() {
  if (!editForm.title.trim() || !editForm.roles.length) {
    ElMessage.warning('请填写标题并选择适用范围')
    return
  }
  if (!validDateRange(editForm.effectiveAt, editForm.expiresAt)) {
    return
  }

  editing.value = true
  try {
    const response = await updateKnowledgeDocument(editForm.id, {
      title: editForm.title.trim(),
      roles: editForm.roles,
      effectiveAt: editForm.effectiveAt || null,
      expiresAt: editForm.expiresAt || null
    })
    if (response.code !== 200) {
      throw new Error(response.message || '保存失败')
    }
    ElMessage.success('文档规则已保存')
    editVisible.value = false
    loadDocuments()
  } catch (error) {
    ElMessage.error(errorMessage(error, '保存文档规则失败'))
  } finally {
    editing.value = false
  }
}

async function handleToggleStatus(row) {
  const enabled = row.status !== 'ENABLED'
  const action = enabled ? '启用' : '禁用'
  try {
    await ElMessageBox.confirm(
      enabled
        ? `启用后，“${row.title}”将在有效期内参与智能客服检索。`
        : `禁用后，“${row.title}”将立即停止参与智能客服检索。`,
      `${action}知识文档`,
      { type: enabled ? 'info' : 'warning' }
    )
  } catch {
    return
  }

  row._statusLoading = true
  try {
    const response = await updateKnowledgeDocumentStatus(row.id, enabled)
    if (response.code !== 200) {
      throw new Error(response.message || `${action}失败`)
    }
    notifySyncResult(response.data?.ragSync, `文档已${action}`)
    await loadDocuments()
  } catch (error) {
    ElMessage.error(errorMessage(error, `${action}知识文档失败`))
  } finally {
    row._statusLoading = false
  }
}

async function handleReindex() {
  reindexing.value = true
  try {
    const response = await reindexKnowledgeDocuments()
    if (response.code !== 200) {
      throw new Error(response.message || '重建索引失败')
    }
    ElMessage.success(`索引已重建，共 ${response.data?.knowledgeCount || 0} 个知识片段`)
  } catch (error) {
    ElMessage.error(errorMessage(error, '重建索引失败'))
  } finally {
    reindexing.value = false
  }
}

async function handleDownload(row) {
  try {
    const blob = await downloadKnowledgeDocument(row.id)
    const url = URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = row.fileName
    document.body.appendChild(link)
    link.click()
    link.remove()
    URL.revokeObjectURL(url)
  } catch (error) {
    ElMessage.error(errorMessage(error, '下载 PDF 失败'))
  }
}

function validDateRange(effectiveAt, expiresAt) {
  if (effectiveAt && expiresAt && effectiveAt >= expiresAt) {
    ElMessage.warning('生效时间必须早于失效时间')
    return false
  }
  return true
}

function notifySyncResult(result, successMessage) {
  if (result?.synced === false) {
    ElMessage.warning(result.message || '文档已保存，但索引同步失败，请手动重建')
    return
  }
  ElMessage.success(successMessage)
}

function statusMeta(row) {
  if (row.status === 'DISABLED') return { label: '已禁用', type: 'info' }
  if (row.activeNow) return { label: '当前生效', type: 'success' }
  const now = new Date()
  const effectiveAt = parseDate(row.effectiveAt)
  if (effectiveAt && effectiveAt > now) return { label: '未生效', type: 'warning' }
  return { label: '已过期', type: 'danger' }
}

function parseDate(value) {
  return value ? new Date(value.replace(' ', 'T')) : null
}

function roleLabel(role) {
  return role === 'ALL' ? '所有角色' : ROLE_LABELS[role] || role
}

function formatFileSize(size) {
  if (!size) return '0 KB'
  if (size < 1024 * 1024) return `${(size / 1024).toFixed(1)} KB`
  return `${(size / 1024 / 1024).toFixed(1)} MB`
}

function errorMessage(error, fallback) {
  return error.response?.data?.message || error.message || fallback
}
</script>

<style scoped>
.knowledge-filter {
  padding: 16px 18px 4px;
  border-bottom: 1px solid var(--border-soft);
}

.document-title {
  color: #173a5a;
  font-weight: 700;
  line-height: 1.45;
}

.document-file {
  margin-top: 4px;
  color: var(--text-secondary);
  font-size: 12px;
  line-height: 1.4;
  word-break: break-all;
}

.role-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}

.date-line {
  color: #52677c;
  font-size: 12px;
  line-height: 1.7;
  white-space: nowrap;
}

.date-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.role-checkboxes {
  display: flex;
  flex-wrap: wrap;
  gap: 2px 18px;
}

.upload-icon {
  margin-bottom: 8px;
  color: var(--brand-blue);
  font-size: 36px;
}

:deep(.el-upload),
:deep(.el-upload-dragger) {
  width: 100%;
}

:deep(.el-upload__tip) {
  color: var(--text-secondary);
  line-height: 1.5;
}

</style>
