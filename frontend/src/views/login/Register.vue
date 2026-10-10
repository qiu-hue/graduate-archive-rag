<template>
  <div :style="s.page">
    <div :style="s.bgLineA"></div>
    <div :style="s.bgLineB"></div>

    <main :style="s.shell">
      <AuthPanel
        hero-title="毕业生档案业务一站式管理"
        hero-desc="使用本人学号注册账号，绑定档案后即可上传材料、查看审核进度、提交调档申请。"
      />

      <section :style="s.right">
        <div :style="s.formBox">
          <h2 :style="s.title">注册毕业生账号</h2>
          <p :style="s.subtitle">学号与姓名需与学籍信息一致，用于绑定本人档案</p>

          <el-form ref="formRef" :model="form" :rules="rules" size="large" style="margin-top: 26px;">
            <div :style="s.row" class="form-row">
              <div :style="s.col" class="form-col">
                <label :style="s.label">学号</label>
                <el-form-item prop="studentNo" style="margin-bottom: 14px;">
                  <el-input v-model="form.studentNo" placeholder="请输入学号" :prefix-icon="Postcard" />
                </el-form-item>
              </div>
              <div :style="s.col" class="form-col">
                <label :style="s.label">姓名</label>
                <el-form-item prop="realName" style="margin-bottom: 14px;">
                  <el-input v-model="form.realName" placeholder="请输入姓名" :prefix-icon="User" />
                </el-form-item>
              </div>
            </div>

            <label :style="s.label">学院</label>
            <el-form-item prop="college" style="margin-bottom: 14px;">
              <el-input v-model="form.college" placeholder="选填，学籍库已有记录时自动匹配" :prefix-icon="School" />
            </el-form-item>

            <label :style="s.label">用户名</label>
            <el-form-item prop="username" style="margin-bottom: 14px;">
              <el-input v-model="form.username" placeholder="4-20 位字母、数字或下划线" :prefix-icon="UserFilled" />
            </el-form-item>

            <div :style="s.row" class="form-row">
              <div :style="s.col" class="form-col">
                <label :style="s.label">密码</label>
                <el-form-item prop="password" style="margin-bottom: 14px;">
                  <el-input v-model="form.password" type="password" placeholder="6-20 位" :prefix-icon="Lock" show-password />
                </el-form-item>
              </div>
              <div :style="s.col" class="form-col">
                <label :style="s.label">确认密码</label>
                <el-form-item prop="confirmPassword" style="margin-bottom: 14px;">
                  <el-input
                    v-model="form.confirmPassword"
                    type="password"
                    placeholder="再次输入密码"
                    :prefix-icon="Lock"
                    show-password
                    @keyup.enter="handleRegister"
                  />
                </el-form-item>
              </div>
            </div>

            <el-button type="primary" :loading="loading" :style="s.button" @click="handleRegister">
              注册并登录
            </el-button>
          </el-form>

          <div :style="s.registerRow">
            <span>已有账号？</span>
            <span :style="s.registerLink" @click="router.push('/login')">返回登录</span>
          </div>

          <p :style="s.tip">温馨提示：一个学号仅能绑定一个账号，如需变更请联系教务处。</p>
          <p :style="s.copyright">Copyright (c) 2026 Graduate Archive Management System</p>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup>
import { reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, Postcard, School, User, UserFilled } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/userStore'
import AuthPanel from './AuthPanel.vue'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)

const form = reactive({
  studentNo: '',
  realName: '',
  college: '',
  username: '',
  password: '',
  confirmPassword: ''
})

function validateConfirm(rule, value, callback) {
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
    return
  }
  callback()
}

const rules = {
  studentNo: [
    { required: true, message: '请输入学号', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9]{4,20}$/, message: '学号为 4-20 位字母或数字', trigger: 'blur' }
  ],
  realName: [
    { required: true, message: '请输入姓名', trigger: 'blur' },
    { max: 50, message: '姓名长度不能超过 50 个字符', trigger: 'blur' }
  ],
  college: [{ max: 50, message: '学院名称不能超过 50 个字符', trigger: 'blur' }],
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]{4,20}$/, message: '用户名为 4-20 位字母、数字或下划线', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 20, message: '密码长度为 6-20 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ]
}

watch(() => form.password, () => {
  if (form.confirmPassword) {
    formRef.value?.validateField('confirmPassword').catch(() => {})
  }
})

async function handleRegister() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const res = await userStore.register({
      studentNo: form.studentNo,
      realName: form.realName,
      college: form.college,
      username: form.username,
      password: form.password,
      confirmPassword: form.confirmPassword
    })
    if (res.code === 200) {
      ElMessage.success('注册成功')
      router.push('/dashboard')
    } else {
      ElMessage.error(res.message || '注册失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '注册失败，请检查填写的信息或后端服务')
  } finally {
    loading.value = false
  }
}

const s = {
  page: {
    position: 'relative',
    minHeight: '100vh',
    overflow: 'hidden',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    padding: '36px 20px',
    background: 'linear-gradient(180deg, #f5f8fc 0%, #edf3f9 100%)',
    color: '#17233d',
    boxSizing: 'border-box'
  },
  bgLineA: {
    position: 'absolute',
    left: '-8%',
    bottom: '-18%',
    width: '118%',
    height: '42%',
    background: 'repeating-linear-gradient(166deg, rgba(55, 111, 190, 0.08) 0 1px, transparent 1px 18px)',
    transform: 'rotate(-1deg)',
    pointerEvents: 'none'
  },
  bgLineB: {
    position: 'absolute',
    right: '-120px',
    top: '-120px',
    width: '360px',
    height: '360px',
    borderRadius: '50%',
    background: 'radial-gradient(circle, rgba(58, 125, 255, 0.12), transparent 68%)',
    pointerEvents: 'none'
  },
  shell: {
    position: 'relative',
    zIndex: 1,
    width: '1080px',
    maxWidth: '100%',
    minHeight: '660px',
    display: 'grid',
    gridTemplateColumns: '1.05fr 0.95fr',
    overflow: 'hidden',
    borderRadius: '8px',
    background: '#ffffff',
    boxShadow: '0 24px 70px rgba(38, 56, 91, 0.18)',
    border: '1px solid rgba(74, 96, 130, 0.08)'
  },
  right: {
    minHeight: '660px',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    padding: '42px 54px',
    background: '#ffffff',
    boxSizing: 'border-box'
  },
  formBox: { width: '100%', maxWidth: '420px' },
  title: { margin: 0, fontSize: '26px', lineHeight: 1.2, fontWeight: 800, color: '#1b263b' },
  subtitle: { margin: '12px 0 0', color: '#6d7c95', fontSize: '14px' },
  row: { display: 'flex', gap: '14px' },
  col: { flex: 1, minWidth: 0 },
  label: { display: 'block', margin: '0 0 8px', color: '#1f2d3d', fontWeight: 700, fontSize: '14px' },
  button: { width: '100%', height: '46px', marginTop: '8px', borderRadius: '2px', fontWeight: 700, background: '#2f73ff', borderColor: '#2f73ff', boxShadow: '0 12px 22px rgba(47, 115, 255, 0.22)' },
  registerRow: { margin: '18px 0 0', display: 'flex', alignItems: 'center', gap: '6px', fontSize: '13px', color: '#7787a4' },
  registerLink: { color: '#2f73ff', fontWeight: 700, cursor: 'pointer' },
  tip: { margin: '24px 0 0', color: '#ec3d3d', lineHeight: 1.75, fontSize: '12px' },
  copyright: { margin: '14px 0 0', textAlign: 'center', color: '#b3bdca', fontSize: '12px' }
}
</script>

<style scoped>
:deep(.el-input__wrapper) {
  height: 44px;
  border-radius: 2px;
  background: #fff;
  box-shadow: 0 0 0 1px #dde4ef inset;
}

:deep(.el-input__wrapper:hover) {
  box-shadow: 0 0 0 1px #a9bfe4 inset;
}

:deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px #2f73ff inset, 0 8px 20px rgba(47, 115, 255, 0.1);
}

@media (max-width: 1100px) {
  main {
    grid-template-columns: minmax(0, 1fr) !important;
  }

  section {
    min-height: auto !important;
    padding-left: 26px !important;
    padding-right: 26px !important;
  }
}

@media (max-width: 700px) {
  .form-row {
    flex-direction: column !important;
    gap: 0 !important;
  }

  .form-col {
    width: 100% !important;
  }
}
</style>
