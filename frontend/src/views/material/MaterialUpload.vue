<template>
  <div>
    <div class="page-header">
      <div>
        <h2>上传档案材料</h2>
        <p class="page-subtitle">选择学生并上传 PDF、图片等归档材料，系统会先做基础预检</p>
      </div>
    </div>

    <el-card shadow="never" class="form-card content-card">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" size="default">
        <el-form-item label="选择学生" prop="studentId">
          <el-select
            v-model="form.studentId"
            placeholder="输入姓名或学号搜索学生"
            filterable
            remote
            clearable
            :remote-method="searchStudent"
            :loading="searching"
            class="full-width"
          >
            <el-option
              v-for="student in studentOptions"
              :key="student.id"
              :label="`${student.name} (${student.studentNo}) - ${student.college}`"
              :value="student.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="材料类型" prop="materialType">
          <el-select v-model="form.materialType" placeholder="请选择材料类型" class="full-width">
            <el-option v-for="(label, key) in MATERIAL_TYPES" :key="key" :label="label" :value="key" />
          </el-select>
        </el-form-item>

        <el-form-item label="上传文件" prop="file">
          <el-upload
            drag
            :auto-upload="false"
            :on-change="onFileChange"
            :limit="1"
            accept=".pdf,.jpg,.jpeg,.png"
            class="upload-box"
          >
            <el-icon :size="40" color="#1677ff"><UploadFilled /></el-icon>
            <div class="upload-text">
              <template v-if="!form.file">拖拽文件到此处，或点击选择</template>
              <template v-else>{{ form.file.name }} ({{ formatSize(form.file.size) }})</template>
            </div>
            <template #tip>
              <div class="upload-tip">支持 PDF / JPG / PNG，单个文件不超过 20MB</div>
            </template>
          </el-upload>
        </el-form-item>

        <el-form-item v-if="precheckResult.length > 0" label="客户端预检">
          <div class="precheck-list">
            <span v-for="item in precheckResult" :key="item.key" class="precheck-item" :class="{ fail: !item.pass }">
              {{ item.pass ? '通过' : '异常' }}：{{ item.label }}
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
import { reactive, ref } from 'vue'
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
  studentId: null,
  materialType: '',
  file: null
})

const rules = {
  studentId: [{ required: true, message: '请选择学生', trigger: 'change' }],
  materialType: [{ required: true, message: '请选择材料类型', trigger: 'change' }],
  file: [{ required: true, message: '请上传文件', trigger: 'change' }]
}

async function searchStudent(query) {
  if (!query) {
    studentOptions.value = []
    return
  }

  searching.value = true
  try {
    const params = /^\d+$/.test(query) ? { studentNo: query, size: 20 } : { name: query, size: 20 }
    const res = await getStudentList(params)
    if (res.code === 200) {
      studentOptions.value = res.data.records
    }
  } catch {
    ElMessage.error('搜索学生失败')
  } finally {
    searching.value = false
  }
}

function formatSize(bytes) {
  return bytes >= 1048576 ? `${(bytes / 1048576).toFixed(1)}MB` : `${(bytes / 1024).toFixed(0)}KB`
}

function onFileChange(file) {
  form.file = file.raw
  const sizeOK = file.size <= 20 * 1024 * 1024
  const extOK = /\.(pdf|jpg|jpeg|png)$/i.test(file.name)
  precheckResult.value = [
    { key: 'readable', label: '文件已选择', pass: true },
    { key: 'format', label: '格式符合要求', pass: extOK },
    { key: 'size', label: '大小不超过 20MB', pass: sizeOK }
  ]
}

async function handleUpload() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  const hasFailedPrecheck = precheckResult.value.some(item => !item.pass)
  if (hasFailedPrecheck) {
    ElMessage.warning('文件预检未通过，请重新选择文件')
    return
  }

  uploading.value = true
  const formData = new FormData()
  formData.append('file', form.file)
  formData.append('studentId', form.studentId)
  formData.append('materialType', form.materialType)

  try {
    const res = await uploadMaterial(formData)
    if (res.code === 200) {
      ElMessage.success(`上传成功，材料编号：${res.data.materialNo}`)
      router.push('/materials')
    } else {
      ElMessage.error(res.message || '上传失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '上传失败')
  } finally {
    uploading.value = false
  }
}
</script>

<style scoped>
.page-header {
  margin-bottom: 16px;
}

.page-header h2 {
  font-size: 18px;
  font-weight: 600;
  color: #333;
}

.form-card {
  max-width: 700px;
}

.full-width,
.upload-box {
  width: 100%;
}

.upload-text {
  margin-top: 8px;
  color: #666;
}

.upload-tip {
  color: #999;
  font-size: 12px;
  margin-top: 8px;
}

.precheck-list {
  display: flex;
  gap: 16px;
  flex-wrap: wrap;
}

.precheck-item {
  font-size: 13px;
}

.precheck-item.fail {
  color: #e6a23c;
}
</style>
