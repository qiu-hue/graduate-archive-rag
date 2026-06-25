<template>
  <div>
    <div class="page-header">
      <div>
        <h2>提交调档申请</h2>
        <p class="page-subtitle">填写接收单位和联系人信息，提交后由档案馆审核并跟踪转递流程</p>
      </div>
    </div>

    <el-card shadow="never" class="form-card content-card">
      <el-alert
        v-if="archiveStatus === ARCHIVE_STATUS.NOT_ARCHIVED"
        title="提示：该学生档案尚未完成归档，暂时无法提交调档申请"
        type="warning" show-icon :closable="false" style="margin-bottom:16px;"
      />
      <el-alert
        v-else-if="archiveStatus"
        :title="`当前档案状态：${archiveStatus}`"
        type="success" show-icon :closable="false" style="margin-bottom:16px;"
      />

      <el-form-item v-if="userStore.isAdmin" label="选择学生" prop="studentId"
        :rules="[{ required: userStore.isAdmin, message: '请选择学生' }]">
        <el-select v-model="selectedStudentId" placeholder="输入姓名或学号" filterable remote clearable
          :remote-method="searchStudent" :loading="searchingStudent" class="full-width" @change="onStudentSelected">
          <el-option v-for="s in studentOptions" :key="s.id"
            :label="`${s.name} (${s.studentNo}) - ${s.college} [${s.archiveStatus}]`" :value="s.id" />
        </el-select>
      </el-form-item>

      <el-form
        ref="formRef"
        :model="form"
        :rules="rules"
        label-width="120px"
        size="default"
        :disabled="loadingStudent || archiveStatus === ARCHIVE_STATUS.NOT_ARCHIVED"
      >
        <el-form-item label="接收单位名称" prop="receiverUnit">
          <el-input v-model="form.receiverUnit" placeholder="请输入接收档案的单位全称" />
        </el-form-item>
        <el-form-item label="接收单位地址" prop="receiverAddress">
          <el-input v-model="form.receiverAddress" placeholder="请输入详细地址" />
        </el-form-item>
        <el-form-item label="接收联系人" prop="receiverContact">
          <el-input v-model="form.receiverContact" placeholder="请输入联系人姓名" />
        </el-form-item>
        <el-form-item label="接收电话" prop="receiverPhone">
          <el-input v-model="form.receiverPhone" placeholder="请输入联系人电话" />
        </el-form-item>
        <el-form-item label="证明文件">
          <el-upload
            drag
            :auto-upload="false"
            :limit="1"
            :on-change="file => (form.file = file.raw)"
            :on-remove="() => (form.file = null)"
            accept=".pdf,.jpg,.jpeg,.png,.doc,.docx,.ppt,.pptx,.xls,.xlsx"
            class="upload-box"
          >
            <el-icon :size="40" color="#1677ff"><UploadFilled /></el-icon>
            <div class="upload-text">
              {{ form.file ? `${form.file.name} (${(form.file.size / 1024).toFixed(0)}KB)` : '上传接收单位出具的调档证明、接收函或相关材料' }}
            </div>
            <template #tip>
              <div class="upload-tip">支持 PDF、图片、Word、PPT、Excel，单个文件不超过 30MB。</div>
            </template>
          </el-upload>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">提交申请</el-button>
          <el-button @click="$router.back()">取消</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { UploadFilled } from '@element-plus/icons-vue'
import { getStudentDetail, getStudentList } from '@/api/student'
import { applyTransfer } from '@/api/transfer'
import { useUserStore } from '@/stores/userStore'
import { ARCHIVE_STATUS } from '@/utils/constants'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const submitting = ref(false)
const loadingStudent = ref(false)
const archiveStatus = ref('')

const form = reactive({
  studentId: null,
  receiverUnit: '',
  receiverAddress: '',
  receiverContact: '',
  receiverPhone: '',
  file: null
})
const selectedStudentId = ref(null) // for admin override
const studentOptions = ref([])
const searchingStudent = ref(false)

async function searchStudent(query) {
  if (!query) { studentOptions.value = []; return }
  searchingStudent.value = true
  try {
    const params = /^\d+$/.test(query) ? { studentNo: query, size: 20 } : { name: query, size: 20 }
    const res = await getStudentList(params)
    if (res.code === 200) studentOptions.value = res.data.records
  } catch {} finally { searchingStudent.value = false }
}

function onStudentSelected(val) {
  selectedStudentId.value = val
  if (val) loadArchiveStatusForStudent(val)
}

async function loadArchiveStatusForStudent(sid) {
  try {
    const res = await getStudentDetail(sid)
    if (res.code === 200 && res.data) archiveStatus.value = res.data.archiveStatus || ARCHIVE_STATUS.NOT_ARCHIVED
  } catch { archiveStatus.value = ARCHIVE_STATUS.NOT_ARCHIVED }
}

const rules = {
  receiverUnit: [{ required: true, message: '请输入接收单位名称', trigger: 'blur' }],
  receiverAddress: [{ required: true, message: '请输入接收地址', trigger: 'blur' }],
  receiverContact: [{ required: true, message: '请输入联系人', trigger: 'blur' }],
  receiverPhone: [{ required: true, message: '请输入联系电话', trigger: 'blur' }]
}

onMounted(loadArchiveStatus)

async function loadArchiveStatus() {
  const studentId = userStore.userInfo?.studentId
  if (!studentId) {
    archiveStatus.value = ARCHIVE_STATUS.NOT_ARCHIVED
    return
  }

  loadingStudent.value = true
  try {
    const res = await getStudentDetail(studentId)
    if (res.code === 200 && res.data) {
      archiveStatus.value = res.data.archiveStatus || ARCHIVE_STATUS.NOT_ARCHIVED
    }
  } catch {
    ElMessage.error('读取档案状态失败')
  } finally {
    loadingStudent.value = false
  }
}

async function handleSubmit() {
  const studentId = userStore.isAdmin ? selectedStudentId.value : userStore.userInfo?.studentId
  if (!studentId) {
    ElMessage.warning(userStore.isAdmin ? '请先选择学生' : '当前账号未关联学生档案')
    return
  }
  if (archiveStatus.value !== ARCHIVE_STATUS.ARCHIVED) {
    ElMessage.warning('档案未归档，无法提交调档申请')
    return
  }

  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const payload = new FormData()
    payload.append('studentId', studentId)
    payload.append('receiverUnit', form.receiverUnit)
    payload.append('receiverAddress', form.receiverAddress)
    payload.append('receiverContact', form.receiverContact)
    payload.append('receiverPhone', form.receiverPhone)
    if (form.file) payload.append('proofFile', form.file)
    const res = await applyTransfer(payload)
    if (res.code === 200) {
      ElMessage.success('调档申请已提交，请等待审核')
      router.push('/search')
    } else {
      ElMessage.error(res.message || '提交失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '提交失败')
  } finally {
    submitting.value = false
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

.status-alert {
  margin-bottom: 20px;
}

.upload-box {
  width: 100%;
}

.upload-text {
  margin-top: 8px;
  color: #666;
}

.upload-tip {
  margin-top: 8px;
  color: #6b778c;
  font-size: 13px;
}
</style>
