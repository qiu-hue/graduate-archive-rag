<template>
  <div>
    <div class="page-header">
      <h2>批量上传材料</h2>
      <span class="hint">选择包含 PDF 的文件夹，文件名格式：登记表_学号.pdf / 体检表_学号.pdf / 实习报告_学号.pdf</span>
    </div>

    <el-card shadow="never" class="upload-card">
      <div class="folder-area" @click="triggerInput" @dragover.prevent @drop.prevent="handleDrop">
        <input ref="folderInput" type="file" webkitdirectory multiple @change="handleFolderSelected" style="display:none" />
        <el-icon :size="48" color="#999"><FolderOpened /></el-icon>
        <p v-if="!files.length">点击此处选择文件夹，或将文件夹拖入</p>
        <p v-else>已选择 {{ files.length }} 个 PDF 文件</p>
      </div>

      <div v-if="preview.length" style="margin-top: 20px;">
        <div class="summary-bar">
          <el-tag type="success">匹配 {{ matchedCount }} 个</el-tag>
          <el-tag v-if="unmatchedCount" type="danger" style="margin-left: 8px;">未匹配 {{ unmatchedCount }} 个</el-tag>
          <el-tag v-if="skippedCount" type="info" style="margin-left: 8px;">跳过 {{ skippedCount }} 个</el-tag>
          <el-button v-if="matchedCount" type="primary" @click="handleUpload" :loading="uploading" style="margin-left: 16px;">
            上传全部匹配文件 ({{ matchedCount }})
          </el-button>
        </div>

        <el-table :data="preview" stripe size="small" max-height="480" style="margin-top: 12px;">
          <el-table-column prop="fileName" label="文件名" min-width="240" show-overflow-tooltip />
          <el-table-column prop="studentNo" label="学号" width="120" />
          <el-table-column label="学生" width="100">
            <template #default="{ row }">{{ row.studentName || '-' }}</template>
          </el-table-column>
          <el-table-column prop="materialLabel" label="材料类型" width="140" />
          <el-table-column label="状态" width="120">
            <template #default="{ row }">
              <el-tag v-if="row.status === 'ok'" type="success" size="small">匹配成功</el-tag>
              <el-tag v-else-if="row.status === 'no_student'" type="danger" size="small">学号不存在</el-tag>
              <el-tag v-else-if="row.status === 'unknown_type'" type="warning" size="small">类型未识别</el-tag>
              <el-tag v-else-if="row.status === 'duplicate'" type="info" size="small">本批次重复</el-tag>
              <el-tag v-else type="info" size="small">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-card>

    <el-card v-if="uploadResult" shadow="never" style="margin-top: 16px;">
      <template #header><span style="font-weight:600;">上传结果</span></template>
      <p>成功 <strong style="color:#67C23A;">{{ uploadResult.success }}</strong> 条，
         失败 <strong style="color:#F56C6C;">{{ uploadResult.fail }}</strong> 条</p>
      <el-table v-if="uploadResult.failResults?.length" :data="uploadResult.failResults" size="small" style="margin-top:12px;">
        <el-table-column prop="fileName" label="文件名" />
        <el-table-column prop="error" label="失败原因" />
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { FolderOpened } from '@element-plus/icons-vue'
import { lookupStudents } from '@/api/student'
import { batchUploadMaterials } from '@/api/material'

const TYPE_MAP = {
  '登记表': 'GRADUATION_FORM',
  '体检表': 'PHYSICAL_EXAM',
  '实习报告': 'INTERNSHIP_REPORT'
}
const TYPE_LABEL = {
  'GRADUATION_FORM': '毕业生登记表',
  'PHYSICAL_EXAM': '体检表',
  'INTERNSHIP_REPORT': '实习报告'
}

const folderInput = ref(null)
const files = ref([])
const preview = ref([])
const uploading = ref(false)
const uploadResult = ref(null)

const matchedCount = computed(() => preview.value.filter(p => p.status === 'ok').length)
const unmatchedCount = computed(() => preview.value.filter(p => p.status === 'no_student' || p.status === 'unknown_type').length)
const skippedCount = computed(() => preview.value.filter(p => p.status === 'duplicate').length)

function triggerInput() { folderInput.value.click() }

function parseFilename(name) {
  // expected: 登记表_20210001.pdf or 体检表_20210001.pdf or 实习报告_20210001.pdf
  const base = name.replace(/\.pdf$/i, '')
  for (const [prefix, type] of Object.entries(TYPE_MAP)) {
    if (base.startsWith(prefix + '_')) {
      const studentNo = base.substring(prefix.length + 1)
      return { materialType: type, studentNo }
    }
  }
  return null
}

async function handleFolderSelected(e) {
  await processFiles(e.target.files)
}

async function handleDrop(e) {
  const items = e.dataTransfer.items
  const allFiles = []
  for (const item of items) {
    if (item.kind === 'file' && item.webkitGetAsEntry) {
      await traverseEntry(item.webkitGetAsEntry(), allFiles)
    }
  }
  await processFiles(allFiles)
}

async function traverseEntry(entry, out) {
  if (entry.isFile && entry.name.toLowerCase().endsWith('.pdf')) {
    out.push(entry)  // we need File objects, not FileSystemFileEntry
  } else if (entry.isDirectory) {
    const reader = entry.createReader()
    let batch
    do {
      batch = await new Promise(resolve => reader.readEntries(resolve))
      for (const e of batch) await traverseEntry(e, out)
    } while (batch.length > 0)
  }
}

async function processFiles(rawFiles) {
  const pdfFiles = Array.from(rawFiles).filter(f => f.name.toLowerCase().endsWith('.pdf'))
  if (!pdfFiles.length) { ElMessage.warning('未发现 PDF 文件'); return }
  files.value = pdfFiles

  // Parse filenames
  const parsed = pdfFiles.map(f => {
    const name = f.name
    const info = parseFilename(name)
    return { file: f, name, ...info }
  })

  // Collect unique student numbers
  const studentNos = [...new Set(parsed.filter(p => p.studentNo).map(p => p.studentNo))]
  let lookupMap = {}
  if (studentNos.length) {
    const res = await lookupStudents(studentNos)
    if (res.code === 200) lookupMap = res.data
  }

  // Build preview
  const seen = new Set() // deduplicate within batch: studentId+materialType
  preview.value = parsed.map(p => {
    if (!p.materialType) return { fileName: p.name, studentNo: p.studentNo || '', materialLabel: '', studentName: '', status: 'unknown_type' }
    const studentId = lookupMap[p.studentNo]
    if (!studentId) return { fileName: p.name, studentNo: p.studentNo, materialLabel: TYPE_LABEL[p.materialType] || p.materialType, studentName: '', status: 'no_student' }
    const key = studentId + '_' + p.materialType
    if (seen.has(key)) return { fileName: p.name, studentNo: p.studentNo, materialLabel: TYPE_LABEL[p.materialType] || p.materialType, studentName: '', status: 'duplicate' }
    seen.add(key)
    return { fileName: p.name, file: p.file, studentNo: p.studentNo, materialType: p.materialType, materialLabel: TYPE_LABEL[p.materialType] || p.materialType, studentId, studentName: '', status: 'ok' }
  })
}

async function handleUpload() {
  const okItems = preview.value.filter(p => p.status === 'ok')
  if (!okItems.length) return

  uploading.value = true
  const formData = new FormData()
  for (const item of okItems) {
    formData.append('files', item.file)
    formData.append('studentIds', item.studentId)
    formData.append('materialTypes', item.materialType)
  }
  const res = await batchUploadMaterials(formData)
  if (res.code === 200) {
    uploadResult.value = {
      success: res.data.success,
      fail: res.data.fail,
      failResults: (res.data.results || []).filter(r => r.error)
    }
    ElMessage.success(`上传完成：成功 ${res.data.success}，失败 ${res.data.fail}`)
  } else {
    ElMessage.error(res.message || '上传失败')
  }
  uploading.value = false
}
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; }
.hint { font-size: 13px; color: #999; margin-left: 12px; }
.upload-card { text-align: center; }
.folder-area { padding: 48px 20px; border: 2px dashed #ddd; border-radius: 8px; cursor: pointer; transition: border-color .2s; }
.folder-area:hover { border-color: var(--el-color-primary); }
.folder-area p { margin-top: 12px; color: #999; font-size: 14px; }
.summary-bar { display: flex; align-items: center; }
</style>
