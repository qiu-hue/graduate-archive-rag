<template>
  <div>
    <div class="page-header">
      <div>
        <h2>批量导入成绩</h2>
        <p class="page-subtitle">按学期和学院导入课程成绩，支持预览重复和异常数据</p>
      </div>
    </div>

    <el-card shadow="never" class="content-card">
      <el-steps :active="step" align-center style="margin-bottom: 32px;">
        <el-step title="选择学期" />
        <el-step title="上传成绩" />
        <el-step title="数据预览" />
        <el-step title="确认导入" />
      </el-steps>

      <div v-if="step === 0" class="step-content">
        <el-form :model="params" label-width="100px" style="max-width: 400px; margin: 0 auto;">
          <el-form-item label="学期">
            <el-select v-model="params.semester" style="width: 100%;">
              <el-option v-for="s in semesters" :key="s" :label="s" :value="s" />
            </el-select>
          </el-form-item>
          <el-form-item label="学院">
            <el-select v-model="params.college" style="width: 100%;">
              <el-option v-for="c in colleges" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :disabled="!params.semester || !params.college" @click="step = 1">下一步</el-button>
          </el-form-item>
        </el-form>
      </div>

      <div v-if="step === 1" class="step-content">
        <el-upload
          drag
          :auto-upload="false"
          :on-change="handleFileChange"
          accept=".xlsx,.xls"
          :limit="1"
          style="max-width: 500px; margin: 0 auto;"
        >
          <el-icon :size="48" color="#1677FF"><UploadFilled /></el-icon>
          <div style="margin-top: 12px; color: #666;">拖拽 Excel 文件到此处，或点击选择</div>
          <template #tip><div style="color: #999; font-size: 12px; margin-top: 8px;">请使用成绩导入模板填写</div></template>
        </el-upload>
        <div style="text-align: center; margin-top: 8px;">
          <el-button link @click="downloadGradeTemplate">下载成绩导入模板</el-button>
        </div>
        <div style="text-align: center; margin-top: 8px;">
          <el-button type="primary" :disabled="!fileReady" @click="step = 2">开始校验</el-button>
        </div>
      </div>

      <div v-if="step === 2">
        <el-alert :title="msgText" :type="failCount + dupCount > 0 ? 'warning' : 'success'" show-icon :closable="false" style="margin-bottom: 16px;" />
        <el-table :data="previewData" stripe max-height="400">
          <el-table-column type="index" label="#" width="50" />
          <el-table-column prop="studentNo" label="学号" width="120" />
          <el-table-column prop="courseName" label="课程" />
          <el-table-column prop="score" label="成绩" width="80" />
          <el-table-column prop="credit" label="学分" width="80" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.status === '通过' ? 'success' : row.status === '重复' ? 'warning' : 'danger'" size="small">
                {{ row.status }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="msg" label="说明" min-width="140" />
        </el-table>
        <div style="text-align: center; margin-top: 24px;">
          <el-button @click="step = 1">返回</el-button>
          <el-button type="primary" :loading="uploading" :disabled="successCount === 0" @click="doImport">
            确认导入({{ successCount }} 条)
          </el-button>
        </div>
      </div>

      <div v-if="step === 3">
        <el-result icon="success" title="导入完成" :sub-title="msgText">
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
import { computed, reactive, ref } from 'vue'
import { UploadFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as XLSX from 'xlsx'
import { batchImportGrades as importGrades } from '@/api/grade'

const step = ref(0)
const fileReady = ref(false)
const previewData = ref([])
const successCount = ref(0)
const failCount = ref(0)
const dupCount = ref(0)
const rawGrades = ref([])
const uploading = ref(false)
const colleges = ['计算机学院', '数学学院', '物理学院', '化学学院', '文学院']
const semesters = ['2025-2026-1', '2025-2026-2', '2024-2025-1', '2024-2025-2', '2023-2024-1', '2023-2024-2']
const params = reactive({ semester: '', college: '' })
const msgText = computed(() => `校验完成：通过 ${successCount.value} 条，失败 ${failCount.value} 条，重复 ${dupCount.value} 条`)

function downloadGradeTemplate() {
  const rows = [
    {
      学号: '20210001',
      课程名称: '软件工程',
      课程代码: 'SE101',
      课程性质: '必修',
      成绩: '92',
      学分: 3,
      考试类型: '期末考试',
      学年: '2025-2026',
      学期: '1'
    }
  ]
  const sheet = XLSX.utils.json_to_sheet(rows)
  const book = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(book, sheet, '成绩导入模板')
  XLSX.writeFile(book, '成绩导入模板.xlsx')
}

function handleFileChange(uploadFile) {
  const reader = new FileReader()
  reader.onload = e => {
    try {
      const workbook = XLSX.read(e.target.result, { type: 'array' })
      const rows = XLSX.utils.sheet_to_json(workbook.Sheets[workbook.SheetNames[0]])
      if (rows.length === 0) {
        ElMessage.error('文件为空')
        return
      }

      const seen = new Set()
      previewData.value = rows.map(row => {
        const studentNo = String(row['学号'] || '').trim()
        const courseName = String(row['课程名称'] || '').trim()
        const key = `${studentNo}|${courseName}|${params.semester}`
        const duplicated = seen.has(key)
        seen.add(key)

        if (!studentNo) return { studentNo: '', status: '失败', msg: '学号为空' }
        if (!courseName) return { studentNo, status: '失败', msg: '课程名称为空' }
        if (duplicated) {
          return {
            studentNo,
            courseName,
            score: String(row['成绩'] || ''),
            credit: row['学分'] || '',
            semester: params.semester,
            status: '重复',
            msg: '本次文件内重复'
          }
        }
        return {
          studentNo,
          courseName,
          courseCode: String(row['课程代码'] || ''),
          courseNature: String(row['课程性质'] || '必修'),
          score: String(row['成绩'] || ''),
          credit: row['学分'] || '',
          examType: String(row['考试类型'] || '期末考试'),
          academicYear: String(row['学年'] || params.semester.slice(0, 9)),
          term: String(row['学期'] || '1'),
          semester: params.semester,
          status: '通过',
          msg: ''
        }
      })

      fileReady.value = true
      successCount.value = previewData.value.filter(row => row.status === '通过').length
      failCount.value = previewData.value.filter(row => row.status === '失败').length
      dupCount.value = previewData.value.filter(row => row.status === '重复').length
      rawGrades.value = previewData.value.filter(row => row.status === '通过')
    } catch (error) {
      ElMessage.error('文件解析失败，请检查模板格式')
    }
  }
  reader.readAsArrayBuffer(uploadFile.raw)
}

async function doImport() {
  if (rawGrades.value.length === 0) {
    ElMessage.warning('无有效数据')
    return
  }
  uploading.value = true
  try {
    const res = await importGrades(rawGrades.value)
    if (res.code === 200) {
      successCount.value = Number(res.data.success) || rawGrades.value.length
      failCount.value = Number(res.data.fail) || 0
      if (failCount.value > 0) {
        const details = res.data.failDetails?.slice(0, 3).join('；')
        ElMessage.warning(details ? `部分成绩未导入：${details}` : `部分成绩未导入，失败 ${failCount.value} 条`)
      } else {
        ElMessage.success(`成绩导入成功：${successCount.value} 条`)
      }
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
  rawGrades.value = []
  successCount.value = 0
  failCount.value = 0
  dupCount.value = 0
  params.semester = ''
  params.college = ''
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
