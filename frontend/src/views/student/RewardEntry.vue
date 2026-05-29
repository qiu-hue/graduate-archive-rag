<template>
  <div>
    <div class="page-header">
      <h2>录入奖惩记录</h2>
    </div>

    <el-card shadow="never" style="max-width: 700px;">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px" size="default">
        <el-form-item label="类型" prop="type">
          <el-radio-group v-model="form.type">
            <el-radio value="奖励">奖励</el-radio>
            <el-radio value="处分">处分</el-radio>
          </el-radio-group>
        </el-form-item>

        <el-form-item label="学生" prop="studentId">
          <el-select v-model="form.studentId" placeholder="搜索选择学生" filterable remote
            :remote-method="searchStudent" :loading="searching" style="width: 100%;">
            <el-option v-for="s in studentOptions" :key="s.id" :label="`${s.name} (${s.studentNo})`" :value="s.id" />
          </el-select>
        </el-form-item>

        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" :placeholder="form.type === '奖励' ? '如：优秀学生奖学金' : '如：警告处分'" />
        </el-form-item>

        <el-form-item label="级别" prop="level">
          <el-select v-model="form.level" style="width: 100%;">
            <template v-if="form.type === '奖励'">
              <el-option label="校级" value="校级" />
              <el-option label="省级" value="省级" />
              <el-option label="国家级" value="国家级" />
            </template>
            <template v-else>
              <el-option label="警告" value="警告" />
              <el-option label="严重警告" value="严重警告" />
              <el-option label="记过" value="记过" />
              <el-option label="留校察看" value="留校察看" />
              <el-option label="开除学籍" value="开除学籍" />
            </template>
          </el-select>
        </el-form-item>

        <el-form-item label="颁发/决定单位">
          <el-input v-model="form.issuingUnit" placeholder="如：XX大学学工部" />
        </el-form-item>

        <el-form-item label="日期">
          <el-date-picker v-model="form.issueDate" type="date" placeholder="选择日期" style="width: 100%;" />
        </el-form-item>

        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="3" placeholder="选填" />
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleSubmit">保存</el-button>
          <el-button @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { mockStudents } from '@/mock/student'

const formRef = ref()
const searching = ref(false)
const studentOptions = ref([])

const form = reactive({
  type: '奖励',
  studentId: null,
  name: '',
  level: '',
  issuingUnit: '',
  issueDate: '',
  remark: ''
})

const rules = {
  type: [{ required: true, message: '请选择类型', trigger: 'change' }],
  studentId: [{ required: true, message: '请选择学生', trigger: 'change' }],
  name: [{ required: true, message: '请输入名称', trigger: 'blur' }],
  level: [{ required: true, message: '请选择级别', trigger: 'change' }]
}

function searchStudent(query) {
  searching.value = true
  setTimeout(() => {
    studentOptions.value = mockStudents.filter(s => s.name.includes(query) || s.studentNo.includes(query)).slice(0, 10)
    searching.value = false
  }, 300)
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  ElMessage.success('保存成功')
}
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
</style>
