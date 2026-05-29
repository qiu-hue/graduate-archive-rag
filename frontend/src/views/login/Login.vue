<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-left">
        <div class="system-name">毕业生档案管理系统</div>
        <div class="system-subtitle">高效 · 安全 · 可追溯</div>
        <div class="system-en">Graduate Archive Management System</div>
      </div>
      <div class="login-right">
        <div class="login-title">欢迎登录</div>
        <el-form ref="formRef" :model="form" :rules="rules" size="large">
          <el-form-item prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" :prefix-icon="User" />
          </el-form-item>
          <el-form-item prop="password">
            <el-input v-model="form.password" type="password" placeholder="请输入密码" :prefix-icon="Lock" show-password
              @keyup.enter="handleLogin" />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="loading" style="width: 100%; height: 40px;" @click="handleLogin">
              登 录
            </el-button>
          </el-form-item>
        </el-form>
        <div style="text-align: center; color: #ccc; font-size: 12px;">毕业生档案管理系统 v1.0</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/userStore'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  const res = await userStore.login(form.username, form.password)
  loading.value = false
  if (res.code === 200) {
    ElMessage.success('登录成功')
    router.push('/dashboard')
  } else {
    ElMessage.error(res.message)
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100vh;
  background: #f0f2f5;
}

.login-card {
  display: flex;
  width: 800px;
  border-radius: 8px;
  overflow: hidden;
  box-shadow: 0 4px 24px rgba(0, 0, 0, 0.08);
}

.login-left {
  width: 55%;
  background: linear-gradient(135deg, #1677FF, #0958D9);
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  padding: 60px 40px;
  color: #fff;
}

.system-name {
  font-size: 28px;
  font-weight: 700;
  margin-bottom: 12px;
}

.system-subtitle {
  font-size: 14px;
  opacity: 0.85;
}

.system-en {
  margin-top: 40px;
  font-size: 12px;
  opacity: 0.5;
  letter-spacing: 1px;
}

.login-right {
  width: 45%;
  background: #fff;
  display: flex;
  flex-direction: column;
  justify-content: center;
  padding: 60px 40px;
}

.login-title {
  font-size: 20px;
  font-weight: 600;
  color: #333;
  margin-bottom: 32px;
  text-align: center;
}
</style>
