<template>
  <div>
    <div class="page-header">
      <div>
        <h2>上传档案材料</h2>
        <p class="page-subtitle">选一个学生，一键上传三种必需材料</p>
      </div>
    </div>

    <el-card shadow="never" class="form-card">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" size="default">
        <el-form-item label="选择学生" prop="studentId">
          <el-select v-model="form.studentId" placeholder="输入姓名或学号搜索" filterable remote clearable
            :remote-method="searchStudent" :loading="searching" class="full-width">
            <el-option v-for="s in studentOptions" :key="s.id"
              :label="`${s.name} (${s.studentNo}) - ${s.college}`" :value="s.id" />
          </el-select>
        </el-form-item>

        <el-divider content-position="left">必需材料（三选填）</el-divider>

        <el-form-item v-for="item in requiredItems" :key="item.type" :label="item.label" :prop="item.prop" :rules="item.rules">
          <el-upload drag :auto-upload="false" :on-change="f => item.file = f.raw"
            :limit="1" accept=".pdf,.jpg,.jpeg,.png" class="upload-box">
            <el-icon :size="36" color="#1677ff"><UploadFilled /></el-icon>
            <div class="upload-text">
              <template v-if="!item.file">拖入 {{ item.label }}</template>
              <template v-else>{{ item.file.name }} ({{ formatSize(item.file.size) }})</template>
            </div>
          </el-upload>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="uploading" :disabled="!hasAnyFile" @click="handleUpload">
            上传全部 ({{ fileCount }} 个)
          </el-button>
          <el-button @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { uploadMaterial } from '@/api/material'
import { getStudentList } from '@/api/student'

const router = useRouter()
const formRef = ref()
const searching = ref(false)
const uploading = ref(false)
const studentOptions = ref([])

const requiredItems = reactive([
  { type: 'GRADUATION_FORM', label: '毕业生登记表', prop: 'file0', file: null, rules: [] },
  { type: 'PHYSICAL_EXAM', label: '体检表', prop: 'file1', file: null, rules: [] },
  { type: 'INTERNSHIP_REPORT', label: '实习报告', prop: 'file2', file: null, rules: [] }
])

const form = reactive({ studentId: null })
const rules = { studentId: [{ required: true, message: '请选择学生', trigger: 'change' }] }

const hasAnyFile = computed(() => requiredItems.some(i => i.file))
const fileCount = computed(() => requiredItems.filter(i => i.file).length)

async function searchStudent(query) {
  if (!query) { studentOptions.value = []; return }
  searching.value = true
  try {
    const params = /^\d+$/.test(query) ? { studentNo: query, size: 20 } : { name: query, size: 20 }
    const res = await getStudentList(params)
    if (res.code === 200) studentOptions.value = res.data.records
  } catch { ElMessage.error('搜索失败') } finally { searching.value = false }
}

function formatSize(bytes) {
  return bytes >= 1048576 ? `${(bytes / 1048576).toFixed(1)}MB` : `${(bytes / 1024).toFixed(0)}KB`
}

async function handleUpload() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const toUpload = requiredItems.filter(i => i.file)
  if (!toUpload.length) { ElMessage.warning('请至少选择一个文件'); return }

  uploading.value = true
  let ok = 0, fail = 0
  for (const item of toUpload) {
    const fd = new FormData()
    fd.append('file', item.file)
    fd.append('studentId', form.studentId)
    fd.append('materialType', item.type)
    try {
      const res = await uploadMaterial(fd)
      if (res.code === 200) ok++; else fail++
    } catch { fail++ }
  }

  if (fail === 0) ElMessage.success(`${ok} 个材料全部上传成功`)
  else ElMessage.warning(`上传完成：成功 ${ok}，失败 ${fail}`)

  if (ok > 0) {
    for (const item of requiredItems) item.file = null
    router.push('/materials')
  }
  uploading.value = false
}
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
.form-card { max-width: 700px; }
.full-width, .upload-box { width: 100%; }
.upload-text { margin-top: 8px; color: #666; font-size: 13px; }
</style>
