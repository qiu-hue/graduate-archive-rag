<template>
  <div>
    <div class="page-header"><h2>上传档案材料</h2></div>

    <el-card shadow="never" style="max-width: 700px;">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" size="default">
        <el-form-item label="选择学生" prop="studentId">
          <el-select v-model="form.studentId" placeholder="搜索选择学生" filterable remote
            :remote-method="searchStudent" :loading="searching" style="width: 100%;">
            <el-option v-for="s in studentOptions" :key="s.id" :label="`${s.name} (${s.studentNo})`" :value="s.id" />
          </el-select>
        </el-form-item>

        <el-form-item label="材料类型" prop="materialType">
          <el-select v-model="form.materialType" placeholder="请选择" style="width: 100%;">
            <el-option v-for="(label, key) in MATERIAL_TYPES" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>

        <el-form-item label="上传文件" prop="file">
          <el-upload drag :auto-upload="false" :on-change="onFileChange" :limit="1"
            accept=".pdf,.jpg,.jpeg,.png" style="width: 100%;">
            <el-icon :size="40" color="#1677FF"><UploadFilled /></el-icon>
            <div style="margin-top: 8px; color: #666;">
              <template v-if="!form.file">拖拽文件到此处，或点击选择</template>
              <template v-else>{{ form.file.name }} ({{ formatSize(form.file.size) }})</template>
            </div>
            <template #tip><div style="color: #999; font-size: 12px; margin-top: 8px;">支持 PDF / JPG / PNG，单个不超过 20MB</div></template>
          </el-upload>
        </el-form-item>

        <el-form-item v-if="precheckResult.length > 0" label="预检结果">
          <div class="precheck-list">
            <span v-for="item in precheckResult" :key="item.key" class="precheck-item" :class="{ fail: !item.pass }">
              {{ item.pass ? '✅' : '❌' }} {{ item.label }}
            </span>
          </div>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" :loading="uploading" @click="handleUpload">确认上传</el-button>
          <el-button @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { uploadMaterial } from '@/api/material'
import { getStudentList } from '@/api/student'
import { MATERIAL_TYPES } from '@/utils/constants'

const router = useRouter()

const formRef = ref()
const searching = ref(false)
const uploading = ref(false)
const studentOptions = ref([])
const precheckResult = ref([])

const form = reactive({
  studentId: null, materialType: '', file: null
})

const rules = {
  studentId: [{ required: true, message: '请选择学生', trigger: 'change' }],
  materialType: [{ required: true, message: '请选择材料类型', trigger: 'change' }],
  file: [{ required: true, message: '请上传文件', trigger: 'change' }]
}

async function searchStudent(q) {
  if (!q) { studentOptions.value = []; return }
  searching.value = true
  const res = await getStudentList({ name: q, size: 20 })
  if (res.code === 200) studentOptions.value = res.data.records
  searching.value = false
}

function formatSize(bytes) { return bytes >= 1048576 ? (bytes / 1048576).toFixed(1) + 'MB' : (bytes / 1024).toFixed(0) + 'KB' }

function onFileChange(file) {
  form.file = file.raw
  // Mock precheck
  const sizeOK = file.size <= 20 * 1024 * 1024
  const extOK = /\.(pdf|jpg|jpeg|png)$/i.test(file.name)
  precheckResult.value = [
    { key: 'readable', label: '文件可读', pass: true },
    { key: 'format', label: '格式合规', pass: extOK },
    { key: 'size', label: '大小合规', pass: sizeOK }
  ]
}

async function handleUpload() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  uploading.value = true
  const fd = new FormData()
  fd.append('file', form.file)
  fd.append('studentId', form.studentId)
  fd.append('materialType', form.materialType)
  try {
    const res = await uploadMaterial(fd)
    if (res.code === 200) {
      ElMessage.success(`上传成功，材料编号: ${res.data.materialNo}`)
      router.push('/materials')
    }
  } catch (e) {
    ElMessage.error('上传失败')
  }
  uploading.value = false
}
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
.precheck-list { display: flex; gap: 16px; }
.precheck-item { font-size: 13px; }
.precheck-item.fail { color: #e6a23c; }
</style>
