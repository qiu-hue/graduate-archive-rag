<template>
  <div>
    <div class="page-header"><h2>提交调档申请</h2></div>

    <el-card shadow="never" style="max-width: 700px;">
      <el-alert v-if="archiveStatus === '未归档'" title="提示：您的档案尚未完成归档，暂时无法提交调档申请" type="warning"
        show-icon :closable="false" style="margin-bottom: 20px;" />

      <el-form ref="formRef" :model="form" :rules="rules" label-width="120px" size="default" :disabled="archiveStatus === '未归档'">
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
        <el-form-item label="证明文件" prop="file">
          <el-upload drag :auto-upload="false" :limit="1" :on-change="(f) => form.file = f.raw"
            accept=".pdf,.jpg,.jpeg,.png" style="width: 100%;">
            <el-icon :size="40" color="#1677FF"><UploadFilled /></el-icon>
            <div style="margin-top: 8px; color: #666;">
              {{ form.file ? form.file.name + ' (' + (form.file.size / 1024).toFixed(0) + 'KB)' : '上传接收单位出具的调档证明' }}
            </div>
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
import { ref, reactive } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { UploadFilled } from '@element-plus/icons-vue'
import { applyTransfer } from '@/api/transfer'
import { useUserStore } from '@/stores/userStore'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const submitting = ref(false)
const archiveStatus = ref('已归档') // Mock，后续从学生详情获取

const form = reactive({
  receiverUnit: '', receiverAddress: '', receiverContact: '', receiverPhone: '', file: null
})

const rules = {
  receiverUnit: [{ required: true, message: '请输入接收单位名称', trigger: 'blur' }],
  receiverAddress: [{ required: true, message: '请输入接收地址', trigger: 'blur' }],
  receiverContact: [{ required: true, message: '请输入联系人', trigger: 'blur' }],
  receiverPhone: [{ required: true, message: '请输入联系电话', trigger: 'blur' }]
}

async function handleSubmit() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  const data = {
    studentId: userStore.userInfo?.studentId || 1, // Mock: 毕业生关联的学生ID
    receiverUnit: form.receiverUnit,
    receiverAddress: form.receiverAddress,
    receiverContact: form.receiverContact,
    receiverPhone: form.receiverPhone
  }
  const res = await applyTransfer(data)
  submitting.value = false
  if (res.code === 200) {
    ElMessage.success('调档申请已提交，请等待审核')
    router.push('/transfer')
  }
}
</script>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
</style>
