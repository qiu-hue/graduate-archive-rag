<template>
  <div>
    <div class="page-header">
      <div>
        <h2>批量导入学生信息</h2>
        <p class="page-subtitle">通过模板批量导入学生基础档案，导入前会进行数据校验</p>
      </div>
    </div>

    <el-card shadow="never" class="content-card">
      <el-steps :active="step" align-center style="margin-bottom: 32px;">
        <el-step title="下载模板" />
        <el-step title="上传文件" />
        <el-step title="数据预览" />
        <el-step title="确认导入" />
      </el-steps>

      <div v-if="step === 0" class="step-content">
        <el-result icon="info" title="请先下载导入模板" sub-title="按模板格式填写学生信息后上传，系统会先校验再导入">
          <template #extra>
            <el-button type="primary" @click="downloadTemplate">下载导入模板</el-button>
            <el-button @click="step = 1">已有文件，下一步</el-button>
          </template>
        </el-result>
      </div>

      <div v-if="step === 1" class="step-content">
        <el-upload
          drag
          :auto-upload="false"
          :on-change="handleFileChange"
          accept=".xlsx,.xls"
          :limit="1"
          style="width: 100%; max-width: 500px; margin: 0 auto;"
        >
          <el-icon :size="48" color="#1677FF"><UploadFilled /></el-icon>
          <div style="margin-top: 12px; color: #666;">拖拽 Excel 文件到此处，或点击选择</div>
          <template #tip><div style="color: #999; font-size: 12px; margin-top: 8px;">支持 .xlsx / .xls 格式</div></template>
        </el-upload>
        <div style="text-align: center; margin-top: 24px;">
          <el-button type="primary" :disabled="!fileReady" @click="step = 2">开始校验</el-button>
        </div>
      </div>

      <div v-if="step === 2">
        <el-alert
          :title="`校验完成：通过 ${successCount} 条，失败 ${failCount} 条`"
          :type="failCount > 0 ? 'warning' : 'success'"
          show-icon
          :closable="false"
          style="margin-bottom: 16px;"
        />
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
          <el-table-column prop="errorMsg" label="失败原因" min-width="160" />
        </el-table>
        <div style="text-align: center; margin-top: 24px;">
          <el-button @click="step = 1">返回重传</el-button>
          <el-button type="primary" :loading="uploading" :disabled="successCount === 0" @click="doImport">
            确认导入
          </el-button>
        </div>
      </div>

      <div v-if="step === 3">
        <el-result icon="success" title="导入完成" :sub-title="`成功导入 ${successCount} 条学生信息，失败 ${failCount} 条`">
          <template #extra>
            <el-button type="primary" @click="$router.push('/students')">返回学生列表</el-button>
            <el-button @click="resetForm">继续导入</el-button>
          </template>
        </el-result>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { UploadFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as XLSX from 'xlsx'
import { importStudents } from '@/api/student'

const step = ref(0)
const fileReady = ref(false)
const previewData = ref([])
const successCount = ref(0)
const failCount = ref(0)
const rawStudents = ref([])
const uploading = ref(false)

const fieldMap = {
  学号: 'studentNo',
  姓名: 'name',
  性别: 'gender',
  学院: 'college',
  专业: 'major',
  班级: 'className',
  入学年份: 'enrollmentYear',
  毕业年份: 'graduationYear',
  电话: 'phone',
  邮箱: 'email'
}

function downloadTemplate() {
  const rows = [
    {
      学号: '20260001',
      姓名: '张三',
      性别: '男',
      学院: '计算机学院',
      专业: '软件工程',
      班级: '软工2201',
      入学年份: 2022,
      毕业年份: 2026,
      电话: '13800000000',
      邮箱: 'student@example.com'
    }
  ]
  const sheet = XLSX.utils.json_to_sheet(rows)
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, '学生导入模板')
  XLSX.writeFile(book, '学生信息导入模板.xlsx')
}

function handleFileChange(uploadFile) {
  const reader = new FileReader()
  reader.onload = e => {
    try {
      const workbook = XLSX.read(e.target.result, { type: 'array' })
      const sheet = workbook.Sheets[workbook.SheetNames[0]]
      const rows = XLSX.utils.sheet_to_json(sheet)
      if (rows.length === 0) {
        ElMessage.error('文件为空')
        return
      }

      previewData.value = rows.map(row => {
        const student = { valid: true, errorMsg: '' }
        for (const [cn, en] of Object.entries(fieldMap)) {
          student[en] = cn in row ? String(row[cn] || '').trim() : ''
        }
        const errors = []
        if (!student.studentNo) errors.push('学号为空')
        if (!student.name) errors.push('姓名为空')
        if (!student.college) errors.push('学院为空')
        student.valid = errors.length === 0
        student.errorMsg = errors.join('；')
        return student
      })

      fileReady.value = true
      successCount.value = previewData.value.filter(row => row.valid).length
      failCount.value = previewData.value.filter(row => !row.valid).length
      rawStudents.value = previewData.value.filter(row => row.valid)
    } catch (error) {
      ElMessage.error('文件解析失败，请检查模板格式')
    }
  }
  reader.readAsArrayBuffer(uploadFile.raw)
}

async function doImport() {
  if (rawStudents.value.length === 0) {
    ElMessage.warning('没有可导入的有效数据')
    return
  }
  uploading.value = true
  const list = rawStudents.value.map(student => ({
    studentNo: student.studentNo,
    name: student.name,
    gender: student.gender,
    college: student.college,
    major: student.major,
    className: student.className,
    enrollmentYear: parseInt(student.enrollmentYear) || 2022,
    graduationYear: parseInt(student.graduationYear) || 2026,
    phone: student.phone,
    email: student.email
  }))
  try {
    const res = await importStudents(list)
    if (res.code === 200) {
      successCount.value = Number(res.data.success) || rawStudents.value.length
      failCount.value = Number(res.data.fail) || 0
      step.value = 3
    } else {
      ElMessage.error(res.message || '导入失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || error.message || '导入失败')
  } finally {
    uploading.value = false
  }
}

function resetForm() {
  step.value = 0
  fileReady.value = false
  previewData.value = []
  rawStudents.value = []
  successCount.value = 0
  failCount.value = 0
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

.step-content {
  padding: 20px 0;
}
</style>
