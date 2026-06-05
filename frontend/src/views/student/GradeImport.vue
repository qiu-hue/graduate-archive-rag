<template>
  <div>
    <div class="page-header"><h2>批量导入成绩</h2></div>

    <el-card shadow="never">
      <el-steps :active="step" align-center style="margin-bottom: 32px;">
        <el-step title="选择学期" />
        <el-step title="上传成绩" />
        <el-step title="数据预览" />
        <el-step title="确认导入" />
      </el-steps>

      <div v-if="step === 0" class="step-content">
        <el-form :model="params" label-width="100px" style="max-width: 400px; margin: 0 auto;">
          <el-form-item label="学期"><el-select v-model="params.semester" style="width:100%"><el-option v-for="s in semesters" :key="s" :label="s" :value="s" /></el-select></el-form-item>
          <el-form-item label="学院"><el-select v-model="params.college" style="width:100%"><el-option v-for="c in colleges" :key="c" :label="c" :value="c" /></el-select></el-form-item>
          <el-form-item><el-button type="primary" :disabled="!params.semester||!params.college" @click="step=1">下一步</el-button></el-form-item>
        </el-form>
      </div>

      <div v-if="step === 1" class="step-content">
        <el-upload drag :auto-upload="false" :on-change="handleFileChange" accept=".xlsx,.xls" :limit="1" style="max-width:500px;margin:0 auto;">
          <el-icon :size="48" color="#1677FF"><UploadFilled /></el-icon>
          <div style="margin-top:12px;color:#666;">拖拽 Excel 文件到此处</div>
          <template #tip><div style="color:#999;font-size:12px;margin-top:8px;">模板含 10 列</div></template>
        </el-upload>
        <div style="text-align:center;margin-top:8px;"><el-button link @click="downloadGradeTemplate">下载成绩导入模板</el-button></div>
        <div style="text-align:center;margin-top:8px;"><el-button type="primary" :disabled="!fileReady" @click="step=2">开始校验</el-button></div>
      </div>

      <div v-if="step === 2">
        <el-alert :title="msgText" :type="failCount+dupCount>0?'warning':'success'" show-icon :closable="false" style="margin-bottom:16px;" />
        <el-table :data="previewData" stripe max-height="400">
          <el-table-column type="index" label="#" width="50" />
          <el-table-column prop="studentNo" label="学号" width="120" />
          <el-table-column prop="courseName" label="课程" />
          <el-table-column prop="score" label="成绩" width="80" />
          <el-table-column prop="credit" label="学分" width="80" />
          <el-table-column label="状态" width="100"><template #default="{row}"><el-tag :type="row.status==='通过'?'success':row.status==='重复'?'warning':'danger'" size="small">{{row.status}}</el-tag></template></el-table-column>
          <el-table-column prop="msg" label="说明" min-width="120" />
        </el-table>
        <div style="text-align:center;margin-top:24px;"><el-button @click="step=1">返回</el-button><el-button type="primary" @click="doImport">确认导入({{successCount}}条)</el-button></div>
      </div>

      <div v-if="step === 3">
        <el-result icon="success" title="导入完成" :sub-title="msgText"><template #extra><el-button type="primary" @click="$router.push('/students')">返回学生列表</el-button><el-button @click="resetForm">继续导入</el-button></template></el-result>
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref, computed } from 'vue'
import { UploadFilled } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import * as XLSX from 'xlsx'
import { batchImportGrades as importGrades } from '@/api/grade'

const step = ref(0); const fileReady = ref(false); const previewData = ref([])
const successCount = ref(0); const failCount = ref(0); const dupCount = ref(0)
const rawGrades = ref([]); const uploading = ref(false)
const colleges = ['计算机学院','数学学院','物理学院','化学学院','文学院']
const semesters = ['2025-2026-1','2025-2026-2','2024-2025-1','2024-2025-2','2023-2024-1','2023-2024-2']
const params = reactive({ semester: '', college: '' })
const msgText = computed(() => `校验完成：成功 ${successCount.value} 条，失败 ${failCount.value} 条，重复 ${dupCount.value} 条`)

function downloadGradeTemplate() {
  const link = document.createElement('a')
  link.href = '/template_student_import.xlsx'
  link.download = '成绩导入模板.xlsx'
  link.click()
}

function handleFileChange(uploadFile) {
  const reader = new FileReader()
  reader.onload = (e) => {
    const wb = XLSX.read(e.target.result, { type: 'array' })
    const rows = XLSX.utils.sheet_to_json(wb.Sheets[wb.SheetNames[0]])
    if (rows.length === 0) { ElMessage.error('文件为空'); return }
    const seen = new Set()
    previewData.value = rows.map(r => {
      const sno = String(r['学号'] || '')
      const cn = String(r['课程名称'] || '')
      const key = sno + '|' + cn + '|' + params.semester
      const dup = seen.has(key)
      seen.add(key)
      if (!sno) return { studentNo: '', status: '失败', msg: '学号为空' }
      if (!cn) return { studentNo: sno, status: '失败', msg: '课程名称为空' }
      if (dup) return { studentNo: sno, courseName: cn, score: String(r['成绩']||''), credit: r['学分']||'', semester: params.semester, status: '重复', msg: '该学期此课程已存在' }
      return { studentNo: sno, courseName: cn, courseCode: String(r['课程代码']||''), courseNature: String(r['课程性质']||'必修'), score: String(r['成绩']||''), credit: r['学分']||'', examType: String(r['考试类型']||'期末考试'), academicYear: String(r['学年']||'2023-2024'), term: String(r['学期']||'1'), semester: params.semester, status: '通过', msg: '' }
    })
    fileReady.value = true
    successCount.value = previewData.value.filter(r => r.status === '通过').length
    failCount.value = previewData.value.filter(r => r.status === '失败').length
    dupCount.value = previewData.value.filter(r => r.status === '重复').length
    rawGrades.value = previewData.value.filter(r => r.status === '通过')
  }
  reader.readAsArrayBuffer(uploadFile.raw)
}

async function doImport() {
  if (rawGrades.value.length === 0) { ElMessage.warning('无有效数据'); return }
  uploading.value = true
  try {
    const res = await importGrades(rawGrades.value)
    if (res.code === 200) { successCount.value = parseInt(res.data.success)||rawGrades.value.length; failCount.value = parseInt(res.data.fail)||0; step.value = 3 }
  } catch(e) { ElMessage.error('导入失败: ' + e.message) }
  uploading.value = false
}

function resetForm() { step.value = 0; fileReady.value = false; previewData.value = []; successCount.value = 0; failCount.value = 0; dupCount.value = 0; params.semester = ''; params.college = '' }
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
.step-content { padding: 20px 0; }
</style>
