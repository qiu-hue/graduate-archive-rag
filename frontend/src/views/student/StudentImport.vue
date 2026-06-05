<template>
  <div>
    <div class="page-header">
      <h2>批量导入学生信息</h2>
    </div>

    <el-card shadow="never">
      <el-steps :active="step" align-center style="margin-bottom: 32px;">
        <el-step title="下载模板" />
        <el-step title="上传文件" />
        <el-step title="数据预览" />
        <el-step title="确认导入" />
      </el-steps>

      <!-- Step 0: Download template -->
      <div v-if="step === 0" class="step-content">
        <el-result icon="info" title="请先下载导入模板" sub-title="按模板格式填写学生信息后上传">
          <template #extra>
            <el-button type="primary" @click="step = 1">已下载，下一步</el-button>
            <el-button @click="downloadTemplate">下载导入模板</el-button>
          </template>
        </el-result>
      </div>

      <!-- Step 1: Upload -->
      <div v-if="step === 1" class="step-content">
        <el-upload drag :auto-upload="false" :on-change="handleFileChange" accept=".xlsx,.xls" :limit="1"
          style="width: 100%; max-width: 500px; margin: 0 auto;">
          <el-icon :size="48" color="#1677FF"><UploadFilled /></el-icon>
          <div style="margin-top: 12px; color: #666;">拖拽 Excel 文件到此处，或点击选择</div>
          <template #tip><div style="color: #999; font-size: 12px; margin-top: 8px;">支持 .xlsx / .xls 格式</div></template>
        </el-upload>
        <div style="text-align: center; margin-top: 24px;">
          <el-button type="primary" :disabled="!fileReady" @click="step = 2">开始校验</el-button>
        </div>
      </div>

      <!-- Step 2: Preview -->
      <div v-if="step === 2">
        <el-alert :title="`校验完成：成功 ${successCount} 条，失败 ${failCount} 条`" :type="failCount > 0 ? 'warning' : 'success'" show-icon
          :closable="false" style="margin-bottom: 16px;" />
        <el-table :data="previewData" stripe max-height="400">
          <el-table-column type="index" label="#" width="50" />
          <el-table-column prop="studentNo" label="学号" width="120" />
          <el-table-column prop="name" label="姓名" width="100" />
          <el-table-column prop="gender" label="性别" width="70" />
          <el-table-column prop="college" label="学院" width="140" />
          <el-table-column prop="major" label="专业" width="150" />
          <el-table-column prop="className" label="班级" width="140" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.valid ? 'success' : 'danger'" size="small">{{ row.valid ? '通过' : '失败' }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="errorMsg" label="失败原因" min-width="150" />
        </el-table>
        <div style="text-align: center; margin-top: 24px;">
          <el-button @click="step = 1">返回重传</el-button>
          <el-button type="primary" @click="doImport">确认导入</el-button>
        </div>
      </div>

      <!-- Step 3: Done -->
      <div v-if="step === 3">
        <el-result icon="success" title="导入完成" :sub-title="`成功导入 ${successCount} 条学生信息`">
          <template #extra>
            <el-button type="primary" @click="$router.push('/students')">返回学生列表</el-button>
            <el-button @click="step = 0; fileReady = false; previewData = []; successCount = 0; failCount = 0;">继续导入</el-button>
          </template>
        </el-result>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { UploadFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as XLSX from 'xlsx'
import { importStudents } from '@/api/student'

const router = useRouter()
const step = ref(0)
const fileReady = ref(false)
const previewData = ref([])
const successCount = ref(0)
const failCount = ref(0)
const rawStudents = ref([])
const uploading = ref(false)

function downloadTemplate() {
  const link = document.createElement('a')
  link.href = '/template_student_import.xlsx'
  link.download = '学生信息导入模板.xlsx'
  link.click()
  ElMessage.success('模板下载中')
}

function handleFileChange(uploadFile) {
  const reader = new FileReader()
  reader.onload = (e) => {
    const wb = XLSX.read(e.target.result, { type: 'array' })
    const ws = wb.Sheets[wb.SheetNames[0]]
    const rows = XLSX.utils.sheet_to_json(ws)
    if (rows.length === 0) { ElMessage.error('文件为空'); return }

    const headers = Object.keys(rows[0])
    const fieldMap = { '学号': 'studentNo', '姓名': 'name', '性别': 'gender', '学院': 'college', '专业': 'major', '班级': 'className', '入学年份': 'enrollmentYear', '毕业年份': 'graduationYear', '电话': 'phone', '邮箱': 'email' }

    previewData.value = rows.map(r => {
      const s = { valid: true, errorMsg: '' }
      for (const [cn, en] of Object.entries(fieldMap)) {
        s[en] = cn in r ? String(r[cn] || '') : ''
      }
      if (!s.studentNo) { s.valid = false; s.errorMsg = '学号为空' }
      if (!s.name) { s.valid = false; s.errorMsg = '姓名为空' }
      if (!s.college) { s.valid = false; s.errorMsg = '学院为空' }
      return s
    })
    fileReady.value = true
    successCount.value = previewData.value.filter(r => r.valid).length
    failCount.value = previewData.value.filter(r => !r.valid).length
    rawStudents.value = previewData.value.filter(r => r.valid)
  }
  reader.readAsArrayBuffer(uploadFile.raw)
}

async function doImport() {
  if (rawStudents.value.length === 0) { ElMessage.warning('没有可导入的有效数据'); return }
  uploading.value = true
  const list = rawStudents.value.map(s => ({
    studentNo: s.studentNo, name: s.name, gender: s.gender,
    college: s.college, major: s.major, className: s.className,
    enrollmentYear: parseInt(s.enrollmentYear) || 2021,
    graduationYear: parseInt(s.graduationYear) || 2025,
    phone: s.phone, email: s.email
  }))
  try {
    const res = await importStudents(list)
    if (res.code === 200) {
      successCount.value = parseInt(res.data.success) || rawStudents.value.length
      failCount.value = parseInt(res.data.fail) || 0
      step.value = 3
    }
  } catch (e) {
    ElMessage.error('导入失败: ' + (e.message || '服务器错误'))
  }
  uploading.value = false
}
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
.step-content { padding: 20px 0; }
</style>
