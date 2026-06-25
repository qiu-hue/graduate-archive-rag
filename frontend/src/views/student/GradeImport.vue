<template>
  <div>
    <div class="page-header">
      <div>
        <h2>批量导入成绩</h2>
        <p class="page-subtitle">上传 Excel 文件自动解析，学期从数据中自动提取</p>
      </div>
    </div>

    <el-card shadow="never">
      <el-steps :active="step" align-center style="margin-bottom:32px;">
        <el-step title="上传文件" />
        <el-step title="数据预览" />
        <el-step title="确认导入" />
      </el-steps>

      <div v-if="step === 0" style="text-align:center; padding:20px 0;">
        <el-upload drag :auto-upload="false" :on-change="handleFile" accept=".xlsx,.xls" :limit="1" style="max-width:500px; margin:0 auto;">
          <el-icon :size="48" color="#1677FF"><UploadFilled /></el-icon>
          <div style="margin-top:12px; color:#666;">拖拽 Excel 或点击选择</div>
          <template #tip><div style="color:#999; font-size:12px; margin-top:8px;">列名：学号、课程名称、课程代码、课程性质、成绩、学分、考试类型、学年、学期</div></template>
        </el-upload>
        <div style="margin-top:12px;">
          <el-button link @click="downloadTemplate">下载成绩导入模板</el-button>
        </div>
        <el-button type="primary" :disabled="!fileReady" @click="step = 1" style="margin-top:16px;">开始校验</el-button>
      </div>

      <div v-if="step === 1">
        <el-alert :title="`校验完成：通过 ${okCount} 条，失败 ${failCount} 条，重复 ${dupCount} 条`"
          :type="failCount + dupCount ? 'warning' : 'success'" show-icon :closable="false" style="margin-bottom:16px;" />
        <el-table :data="preview" stripe max-height="400">
          <el-table-column type="index" label="#" width="50" />
          <el-table-column prop="studentNo" label="学号" width="120" />
          <el-table-column prop="courseName" label="课程" />
          <el-table-column prop="score" label="成绩" width="80" />
          <el-table-column prop="credit" label="学分" width="80" />
          <el-table-column prop="semester" label="学期" width="130" />
          <el-table-column label="状态" width="90">
            <template #default="{ row }">
              <el-tag :type="row.status === '通过' ? 'success' : row.status === '重复' ? 'warning' : 'danger'" size="small">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="msg" label="说明" min-width="140" />
        </el-table>
        <div style="text-align:center; margin-top:24px;">
          <el-button @click="step = 0">返回</el-button>
          <el-button type="primary" :loading="uploading" :disabled="!okCount" @click="doImport">确认导入 ({{ okCount }}条)</el-button>
        </div>
      </div>

      <div v-if="step === 2" style="text-align:center;">
        <el-result icon="success" title="导入完成" :sub-title="`成功 ${okCount} 条，失败 ${failCount} 条`">
          <template #extra>
            <el-button type="primary" @click="$router.push('/students')">返回列表</el-button>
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
import { batchImportGrades as importGrades } from '@/api/grade'

const step = ref(0)
const fileReady = ref(false)
const uploading = ref(false)
const okCount = ref(0)
const failCount = ref(0)
const dupCount = ref(0)
const preview = ref([])
const rawData = ref([])

function downloadTemplate() {
  const rows = [{ 学号: '20210001', 课程名称: '软件工程', 课程代码: 'SE101', 课程性质: '必修', 成绩: '92', 学分: 3, 考试类型: '期末考试', 学年: '2025-2026', 学期: '1' }]
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, XLSX.utils.json_to_sheet(rows), '成绩导入模板')
  XLSX.writeFile(wb, '成绩导入模板.xlsx')
}

function handleFile(f) {
  const reader = new FileReader()
  reader.onload = e => {
    try {
      const wb = XLSX.read(e.target.result, { type: 'array' })
      const rows = XLSX.utils.sheet_to_json(wb.Sheets[wb.SheetNames[0]])
      if (!rows.length) { ElMessage.error('文件为空'); return }
      const seen = new Set()
      okCount.value = 0; failCount.value = 0; dupCount.value = 0
      preview.value = rows.map(r => {
        const sno = String(r['学号'] || '').trim()
        const cname = String(r['课程名称'] || '').trim()
        const academicYear = String(r['学年'] || '')
        const term = String(r['学期'] || '1')
        const semester = academicYear ? `${academicYear}-${term}` : ''
        const key = `${sno}|${cname}|${academicYear}|${term}`
        if (!sno) { failCount.value++; return { ...r, status: '失败', msg: '学号为空' } }
        if (!cname) { failCount.value++; return { ...r, status: '失败', msg: '课程名为空' } }
        if (seen.has(key)) { dupCount.value++; return { studentNo: sno, courseName: cname, score: r['成绩'], credit: r['学分'], semester, status: '重复', msg: '本文件内重复' } }
        seen.add(key)
        okCount.value++
        return { studentNo: sno, courseName: cname, courseCode: String(r['课程代码'] || ''), courseNature: String(r['课程性质'] || '必修'), score: String(r['成绩'] || ''), credit: r['学分'] || '', examType: String(r['考试类型'] || '期末考试'), academicYear, term, semester, status: '通过', msg: '' }
      })
      fileReady.value = true
      rawData.value = preview.value.filter(r => r.status === '通过')
    } catch { ElMessage.error('文件解析失败') }
  }
  reader.readAsArrayBuffer(f.raw)
}

async function doImport() {
  if (!rawData.value.length) { ElMessage.warning('无有效数据'); return }
  uploading.value = true
  try {
    const res = await importGrades(rawData.value)
    if (res.code === 200) {
      okCount.value = res.data.success || 0
      failCount.value = res.data.fail || 0
      const details = res.data.failDetails?.slice(0, 3).join('；')
      if (failCount.value > 0) ElMessage.warning(details || `部分未导入：${failCount.value}条`)
      else ElMessage.success(`全部导入成功：${okCount.value}条`)
      step.value = 2
    }
  } catch (e) { ElMessage.error(e.response?.data?.message || '导入失败') }
  uploading.value = false
}

function resetForm() { step.value = 0; fileReady.value = false; preview.value = []; rawData.value = []; okCount.value = 0; failCount.value = 0; dupCount.value = 0 }
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; }
</style>
