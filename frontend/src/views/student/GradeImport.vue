<template>
  <div>
    <div class="page-header">
      <h2>批量导入成绩</h2>
    </div>

    <el-card shadow="never">
      <el-steps :active="step" align-center style="margin-bottom: 32px;">
        <el-step title="选择学期" />
        <el-step title="上传成绩" />
        <el-step title="数据预览" />
        <el-step title="确认导入" />
      </el-steps>

      <!-- Step 0 -->
      <div v-if="step === 0" class="step-content">
        <el-form :model="importParams" label-width="100px" style="max-width: 500px; margin: 0 auto;">
          <el-form-item label="学期">
            <el-select v-model="importParams.semester" placeholder="请选择" style="width: 100%;">
              <el-option label="2025-2026-1" value="2025-2026-1" />
              <el-option label="2025-2026-2" value="2025-2026-2" />
              <el-option label="2024-2025-1" value="2024-2025-1" />
              <el-option label="2024-2025-2" value="2024-2025-2" />
            </el-select>
          </el-form-item>
          <el-form-item label="学院">
            <el-select v-model="importParams.college" placeholder="请选择" style="width: 100%;">
              <el-option v-for="c in collegeOptions" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :disabled="!importParams.semester || !importParams.college" @click="step = 1">下一步</el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- Step 1 -->
      <div v-if="step === 1" class="step-content">
        <el-upload drag :auto-upload="false" :on-change="handleFileChange" accept=".xlsx,.xls" :limit="1"
          style="width: 100%; max-width: 500px; margin: 0 auto;">
          <el-icon :size="48" color="#1677FF"><UploadFilled /></el-icon>
          <div style="margin-top: 12px; color: #666;">拖拽 Excel 文件到此处，或点击选择</div>
          <template #tip><div style="color: #999; font-size: 12px; margin-top: 8px;">模板含 10 列：学号、课程名称、课程代码、课程性质、成绩、学分、考试类型、学年、学期、备注</div></template>
        </el-upload>
        <div style="text-align: center; margin-top: 16px;">
          <el-button link>下载成绩导入模板</el-button>
        </div>
        <div style="text-align: center; margin-top: 8px;">
          <el-button type="primary" :disabled="!fileReady" @click="step = 2">开始校验</el-button>
        </div>
      </div>

      <!-- Step 2 -->
      <div v-if="step === 2">
        <el-alert :title="`校验完成：成功 ${successCount} 条，失败 ${failCount} 条，重复 ${dupCount} 条`"
          :type="(failCount + dupCount) > 0 ? 'warning' : 'success'" show-icon :closable="false" style="margin-bottom: 16px;" />
        <el-table :data="previewData" stripe max-height="400">
          <el-table-column type="index" label="#" width="50" />
          <el-table-column prop="studentNo" label="学号" width="120" />
          <el-table-column prop="courseName" label="课程名称" />
          <el-table-column prop="score" label="成绩" width="80" />
          <el-table-column prop="credit" label="学分" width="80" />
          <el-table-column prop="semester" label="学期" width="140" />
          <el-table-column label="状态" width="100">
            <template #default="{ row }">
              <el-tag :type="row.status === '通过' ? 'success' : row.status === '重复' ? 'warning' : 'danger'" size="small">{{ row.status }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="msg" label="说明" min-width="150" />
        </el-table>
        <div style="text-align: center; margin-top: 24px;">
          <el-button @click="step = 1">返回重传</el-button>
          <el-button type="primary" @click="step = 3">确认导入 ({{ successCount }}条)</el-button>
        </div>
      </div>

      <!-- Step 3 -->
      <div v-if="step === 3">
        <el-result icon="success" title="导入完成" :sub-title="`成功导入 ${successCount} 条成绩`">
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
import { reactive, ref } from 'vue'
import { UploadFilled } from '@element-plus/icons-vue'

const step = ref(0)
const fileReady = ref(false)
const previewData = ref([])
const successCount = ref(0)
const failCount = ref(0)
const dupCount = ref(0)
const collegeOptions = ['计算机学院', '数学学院', '物理学院', '化学学院', '文学院']

const importParams = reactive({
  semester: '',
  college: ''
})

function handleFileChange() {
  fileReady.value = true
  previewData.value = [
    { studentNo: '20210001', courseName: '数据结构', score: '92', credit: 4, semester: '2025-2026-1', status: '通过', msg: '' },
    { studentNo: '20210002', courseName: '数据结构', score: '85', credit: 4, semester: '2025-2026-1', status: '通过', msg: '' },
    { studentNo: '20210001', courseName: '操作系统', score: '78', credit: 3.5, semester: '2025-2026-1', status: '通过', msg: '' },
    { studentNo: '99990001', courseName: '数据结构', score: '88', credit: 4, semester: '2025-2026-1', status: '失败', msg: '学号不存在' },
    { studentNo: '20210001', courseName: '数据结构', score: '92', credit: 4, semester: '2025-2026-1', status: '重复', msg: '该学期此课程已存在' }
  ]
  successCount.value = previewData.value.filter(r => r.status === '通过').length
  failCount.value = previewData.value.filter(r => r.status === '失败').length
  dupCount.value = previewData.value.filter(r => r.status === '重复').length
}

function resetForm() {
  step.value = 0
  fileReady.value = false
  previewData.value = []
  successCount.value = 0
  failCount.value = 0
  dupCount.value = 0
  importParams.semester = ''
  importParams.college = ''
}
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
.step-content { padding: 20px 0; }
</style>
