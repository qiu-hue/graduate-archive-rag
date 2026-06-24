<template>
  <div>
    <div class="page-header">
      <h2>批量上传材料</h2>
      <span class="hint">选择包含PDF的文件夹，支持嵌套：学院/学号/材料.pdf 或 登记表_学号.pdf</span>
    </div>

    <el-card shadow="never" class="upload-card">
      <div class="folder-area" @click="triggerInput" @dragover.prevent @drop.prevent="handleDrop">
        <input ref="folderInput" type="file" webkitdirectory multiple @change="handleFolderSelected" style="display:none" />
        <el-icon :size="48" color="#999"><FolderOpened /></el-icon>
        <p v-if="!parsing">点击选择文件夹，或将文件夹拖入</p>
        <p v-else>正在解析 {{ totalFiles }} 个文件...</p>
      </div>

      <div v-if="preview.length" style="margin-top: 20px;">
        <div class="summary-bar">
          <el-tag type="success">本学院匹配 {{ matchedCount }}</el-tag>
          <el-tag v-if="unmatchedCount" type="danger" style="margin-left:8px;">无法匹配 {{ unmatchedCount }}</el-tag>
          <el-tag v-if="skippedCount" type="warning" style="margin-left:8px;">非本学院 {{ skippedCount }}</el-tag>
          <el-tag v-if="dupCount" type="info" style="margin-left:8px;">重复跳过 {{ dupCount }}</el-tag>
          <el-button v-if="matchedCount" type="primary" @click="startUpload" :loading="uploading" style="margin-left:16px;">
            {{ uploading ? `上传中 ${uploadedCount}/${matchedCount}` : `上传 ${matchedCount} 个文件` }}
          </el-button>
        </div>
        <el-progress v-if="uploading" :percentage="Math.round(uploadedCount / matchedCount * 100)" style="margin-top:8px;" />

        <el-table :data="preview" stripe size="small" max-height="400" style="margin-top:12px;">
          <el-table-column prop="fileName" label="文件名" min-width="220" show-overflow-tooltip />
          <el-table-column prop="studentNo" label="学号" width="120" />
          <el-table-column label="学生" width="90">
            <template #default="{ row }">{{ row.studentName || '-' }}</template>
          </el-table-column>
          <el-table-column prop="college" label="学院" width="100" />
          <el-table-column prop="materialLabel" label="材料类型" width="140" />
          <el-table-column label="状态" width="110">
            <template #default="{ row }">
              <el-tag v-if="row.status === 'ok'" type="success" size="small">可上传</el-tag>
              <el-tag v-else-if="row.status === 'no_student'" type="danger" size="small">学号不存在</el-tag>
              <el-tag v-else-if="row.status === 'other_college'" type="warning" size="small">非本学院</el-tag>
              <el-tag v-else-if="row.status === 'unknown_type'" type="info" size="small">类型未识别</el-tag>
              <el-tag v-else-if="row.status === 'duplicate'" type="info" size="small">重复</el-tag>
              <el-tag v-else-if="row.status === 'done'" type="success" size="small">已上传</el-tag>
              <el-tag v-else-if="row.status === 'failed'" type="danger" size="small">失败</el-tag>
              <el-tag v-else type="info" size="small">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column v-if="uploading" label="进度" width="80">
            <template #default="{ row }">
              <el-icon v-if="row.status === 'done'" color="#67C23A"><CircleCheckFilled /></el-icon>
              <el-icon v-else-if="row.status === 'failed'" color="#F56C6C"><CircleCloseFilled /></el-icon>
              <el-icon v-else-if="row.status === 'uploading'" color="#409EFF" class="is-loading"><Loading /></el-icon>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { FolderOpened, CircleCheckFilled, CircleCloseFilled, Loading } from '@element-plus/icons-vue'
import { lookupStudents } from '@/api/student'
import { batchUploadMaterials } from '@/api/material'
import { useUserStore } from '@/stores/userStore'

const userStore = useUserStore()

const TYPE_MAP = {
  '登记表': 'GRADUATION_FORM',
  '体检表': 'PHYSICAL_EXAM',
  '实习报告': 'INTERNSHIP_REPORT',
  '成绩单': 'GRADE_REPORT'
}
const TYPE_LABEL = {
  'GRADUATION_FORM': '毕业生登记表',
  'PHYSICAL_EXAM': '体检表',
  'INTERNSHIP_REPORT': '实习报告',
  'GRADE_REPORT': '成绩单'
}
const CHUNK_SIZE = 15

const folderInput = ref(null)
const parsing = ref(false)
const totalFiles = ref(0)
const preview = ref([])
const uploading = ref(false)
const uploadedCount = ref(0)

const matchedCount = computed(() => preview.value.filter(p => p.status === 'ok').length)
const unmatchedCount = computed(() => preview.value.filter(p => p.status === 'no_student' || p.status === 'unknown_type').length)
const skippedCount = computed(() => preview.value.filter(p => p.status === 'other_college').length)
const dupCount = computed(() => preview.value.filter(p => p.status === 'duplicate').length)

function triggerInput() { folderInput.value.click() }

function parseFilename(name) {
  const base = name.replace(/\.pdf$/i, '')
  for (const [prefix, type] of Object.entries(TYPE_MAP)) {
    if (base.startsWith(prefix + '_')) {
      const studentNo = base.substring(prefix.length + 1)
      return { materialType: type, studentNo }
    }
  }
  // Try fuzzy: any pattern like XXXX_YYYYYYYY where XXXX matches a known prefix
  for (const [prefix, type] of Object.entries(TYPE_MAP)) {
    const idx = base.indexOf('_' + prefix + '_')
    if (idx >= 0) {
      const before = base.substring(0, idx)
      const after = base.substring(idx + prefix.length + 2)
      if (/^\d{6,12}$/.test(before)) return { materialType: type, studentNo: before }
    }
  }
  // Also try: any _XXXXXXXX where XXXXXXXX looks like a student number
  const parts = base.split('_')
  for (let i = 0; i < parts.length - 1; i++) {
    if (/^\d{6,12}$/.test(parts[i])) {
      const suffix = parts.slice(i + 1).join('_')
      for (const [prefix, type] of Object.entries(TYPE_MAP)) {
        if (suffix.includes(prefix)) return { materialType: type, studentNo: parts[i] }
      }
    }
  }
  return null
}

async function handleFolderSelected(e) {
  parsing.value = true
  const rawFiles = Array.from(e.target.files).filter(f => f.name.toLowerCase().endsWith('.pdf'))
  totalFiles.value = rawFiles.length
  await processFiles(rawFiles)
  parsing.value = false
}

async function handleDrop(e) {
  parsing.value = true
  const items = e.dataTransfer.items
  const files = await getAllFiles(items)
  const pdfFiles = files.filter(f => f.name.toLowerCase().endsWith('.pdf'))
  totalFiles.value = pdfFiles.length
  await processFiles(pdfFiles)
  parsing.value = false
}

async function getAllFiles(items) {
  const result = []
  for (const item of items) {
    if (item.kind === 'file') {
      const file = item.getAsFile()
      if (file) result.push(file)
    } else if (item.kind === 'directory' || item.webkitGetAsEntry) {
      const entry = item.webkitGetAsEntry ? item.webkitGetAsEntry() : null
      if (entry) await traverseDir(entry, result)
    }
  }
  return result
}

async function traverseDir(entry, result) {
  if (entry.isFile) {
    const file = await new Promise(resolve => entry.file(resolve))
    result.push(file)
  } else if (entry.isDirectory) {
    const reader = entry.createReader()
    let batch
    do {
      batch = await new Promise(resolve => reader.readEntries(resolve))
      for (const e of batch) await traverseDir(e, result)
    } while (batch.length > 0)
  }
}

async function processFiles(pdfFiles) {
  if (!pdfFiles.length) { ElMessage.warning('未发现 PDF'); return }

  // Parse filenames
  const parsed = pdfFiles.map(f => {
    const info = parseFilename(f.name)
    return { file: f, name: f.name, ...info }
  })

  // Batch lookup student numbers
  const studentNos = [...new Set(parsed.filter(p => p.studentNo).map(p => p.studentNo))]
  let lookupData = {}
  if (studentNos.length) {
    const res = await lookupStudents(studentNos)
    if (res.code === 200) lookupData = res.data.students || {}
  }

  const userCollege = userStore.userInfo?.college || ''
  const isCounselor = userStore.role === 'COUNSELOR'
  const seen = new Set()

  preview.value = parsed.map(p => {
    if (!p.materialType || !p.studentNo)
      return { ...p, fileName: p.name, college: '', studentName: '', materialLabel: '', status: 'unknown_type' }

    const info = lookupData[p.studentNo]
    if (!info)
      return { ...p, fileName: p.name, studentNo: p.studentNo, college: '', studentName: '', materialLabel: TYPE_LABEL[p.materialType] || p.materialType, status: 'no_student' }

    // College check for counselor
    if (isCounselor && userCollege && info.college !== userCollege)
      return { ...p, fileName: p.name, studentNo: p.studentNo, college: info.college, studentName: info.name, materialLabel: TYPE_LABEL[p.materialType] || p.materialType, status: 'other_college' }

    const key = info.id + '_' + p.materialType
    if (seen.has(key))
      return { ...p, fileName: p.name, studentNo: p.studentNo, college: info.college, studentName: info.name, materialLabel: TYPE_LABEL[p.materialType] || p.materialType, status: 'duplicate' }
    seen.add(key)

    return { ...p, fileName: p.name, studentNo: p.studentNo, studentId: info.id, college: info.college, studentName: info.name, materialType: p.materialType, materialLabel: TYPE_LABEL[p.materialType] || p.materialType, status: 'ok' }
  })
}

async function startUpload() {
  const okItems = preview.value.filter(p => p.status === 'ok')
  if (!okItems.length) return

  uploading.value = true
  uploadedCount.value = 0

  // Upload in chunks
  for (let i = 0; i < okItems.length; i += CHUNK_SIZE) {
    const chunk = okItems.slice(i, i + CHUNK_SIZE)
    const formData = new FormData()
    for (const item of chunk) {
      if (item.status === 'done') continue
      item.status = 'uploading'
      formData.append('files', item.file)
      formData.append('studentIds', item.studentId)
      formData.append('materialTypes', item.materialType)
    }

    try {
      const res = await batchUploadMaterials(formData)
      if (res.code === 200) {
        const results = res.data.results || []
        for (let j = 0; j < chunk.length; j++) {
          const r = results[j]
          if (r && r.status === 'success') {
            chunk[j].status = 'done'
            uploadedCount.value++
          } else {
            chunk[j].status = 'failed'
            chunk[j].errorMsg = r?.error || '未知错误'
          }
        }
      } else {
        for (const item of chunk) { item.status = 'failed'; item.errorMsg = res.message }
      }
    } catch (e) {
      for (const item of chunk) { item.status = 'failed'; item.errorMsg = e.message }
    }
  }

  uploading.value = false
  const done = preview.value.filter(p => p.status === 'done').length
  const fail = preview.value.filter(p => p.status === 'failed').length
  ElMessage.success(`上传完成：成功 ${done}，失败 ${fail}`)
}
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; }
.hint { font-size: 13px; color: #999; margin-left: 12px; }
.folder-area { padding: 40px 20px; border: 2px dashed #ddd; border-radius: 8px; cursor: pointer; transition: border-color .2s; }
.folder-area:hover { border-color: var(--el-color-primary); }
.folder-area p { margin-top: 12px; color: #999; font-size: 14px; }
.summary-bar { display: flex; align-items: center; flex-wrap: wrap; gap: 4px; }
</style>
