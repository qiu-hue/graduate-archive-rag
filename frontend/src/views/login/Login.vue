<template>
  <div :style="s.page">
    <div :style="s.bgLineA"></div>
    <div :style="s.bgLineB"></div>

    <main :style="s.shell">
      <AuthPanel
        :system-name="text.systemName"
        :platform-name="text.platformName"
        :hero-title="text.heroTitle"
        :hero-desc="text.heroDesc"
      />

      <section :style="s.right">
        <div :style="s.formBox">
          <h2 :style="s.title">{{ text.loginTitle }}</h2>
          <p :style="s.subtitle">{{ text.loginSubtitle }}</p>

          <el-form ref="formRef" :model="form" :rules="rules" size="large" style="margin-top: 34px;">
            <label :style="s.label">{{ text.account }}</label>
            <el-form-item prop="username" style="margin-bottom: 18px;">
              <el-input v-model="form.username" :placeholder="text.accountPlaceholder" :prefix-icon="User" />
            </el-form-item>

            <label :style="s.label">{{ text.password }}</label>
            <el-form-item prop="password" style="margin-bottom: 14px;">
              <el-input
                v-model="form.password"
                type="password"
                :placeholder="text.passwordPlaceholder"
                :prefix-icon="Lock"
                show-password
                @keyup.enter="handleLogin"
              />
            </el-form-item>

            <div :style="s.options">
              <el-checkbox v-model="rememberAccount">{{ text.remember }}</el-checkbox>
              <span :style="s.envText">{{ text.localEnv }}</span>
            </div>

            <el-button type="primary" :loading="loading" :style="s.button" @click="handleLogin">
              {{ text.loginButton }}
            </el-button>
          </el-form>

          <div :style="s.registerRow">
            <span>{{ text.noAccount }}</span>
            <span :style="s.registerLink" @click="router.push('/register')">{{ text.registerNow }}</span>
          </div>

          <p :style="s.tip">{{ text.tip }}</p>
          <p :style="s.copyright">{{ text.copyright }}</p>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Lock, User } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/userStore'
import AuthPanel from './AuthPanel.vue'

const router = useRouter()
const userStore = useUserStore()
const formRef = ref()
const loading = ref(false)
const rememberAccount = ref(false)

const text = {
  systemName: '\u6bd5\u4e1a\u751f\u6863\u6848\u7ba1\u7406\u7cfb\u7edf',
  platformName: '\u6559\u52a1 \u00b7 \u6863\u6848\u4e00\u4f53\u5316\u5e73\u53f0',
  heroTitle: '\u6bd5\u4e1a\u6863\u6848\u4e1a\u52a1\u4e00\u7ad9\u5f0f\u7ba1\u7406',
  heroDesc: '\u56f4\u7ed5\u6750\u6599\u6536\u96c6\u3001\u5ba1\u6838\u6d41\u8f6c\u3001\u8c03\u6863\u8ddf\u8e2a\u548c\u6570\u636e\u5206\u6790\uff0c\u6784\u5efa\u6e05\u6670\u3001\u53ef\u8ffd\u6eaf\u7684\u6bd5\u4e1a\u751f\u6863\u6848\u5de5\u4f5c\u53f0\u3002',
  loginTitle: '\u7528\u6237\u767b\u5f55',
  loginSubtitle: '\u8bf7\u8f93\u5165\u7cfb\u7edf\u8d26\u53f7\u8fdb\u5165\u5de5\u4f5c\u53f0',
  account: '\u8d26\u53f7',
  password: '\u5bc6\u7801',
  accountPlaceholder: '\u8bf7\u8f93\u5165\u8d26\u53f7',
  passwordPlaceholder: '\u8bf7\u8f93\u5165\u5bc6\u7801',
  remember: '\u8bb0\u4f4f\u8d26\u53f7',
  localEnv: '\u672c\u5730\u5f00\u53d1\u73af\u5883',
  loginButton: '\u767b\u5f55',
  noAccount: '\u8fd8\u6ca1\u6709\u8d26\u53f7\uff1f',
  registerNow: '\u7acb\u5373\u6ce8\u518c',
  tip: '\u6e29\u99a8\u63d0\u793a\uff1a\u6559\u804c\u5de5\u8d26\u53f7\u7531\u6559\u52a1\u5904\u5206\u914d\uff0c\u6bd5\u4e1a\u751f\u53ef\u81ea\u52a9\u6ce8\u518c\u3002',
  copyright: 'Copyright (c) 2026 Graduate Archive Management System'
}

const form = reactive({
  username: '',
  password: ''
})

const rules = {
  username: [{ required: true, message: text.accountPlaceholder, trigger: 'blur' }],
  password: [{ required: true, message: text.passwordPlaceholder, trigger: 'blur' }]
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
    minHeight: '610px',
    display: 'grid',
    gridTemplateColumns: '1.05fr 0.95fr',
    overflow: 'hidden',
    borderRadius: '8px',
    background: '#ffffff',
    boxShadow: '0 24px 70px rgba(38, 56, 91, 0.18)',
    border: '1px solid rgba(74, 96, 130, 0.08)'
  },
  right: {
    minHeight: '610px',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    padding: '58px 58px 42px',
    background: '#ffffff',
    boxSizing: 'border-box'
  },
  formBox: { width: '100%', maxWidth: '360px' },
  title: { margin: 0, fontSize: '28px', lineHeight: 1.2, fontWeight: 800, color: '#1b263b' },
  subtitle: { margin: '12px 0 0', color: '#6d7c95', fontSize: '14px' },
  label: { display: 'block', margin: '0 0 8px', color: '#1f2d3d', fontWeight: 700, fontSize: '14px' },
  options: { display: 'flex', alignItems: 'center', justifyContent: 'space-between', margin: '4px 0 22px', fontSize: '13px' },
  envText: { color: '#8793a6' },
  button: { width: '100%', height: '46px', borderRadius: '2px', fontWeight: 700, background: '#2f73ff', borderColor: '#2f73ff', boxShadow: '0 12px 22px rgba(47, 115, 255, 0.22)' },
  registerRow: { margin: '18px 0 0', display: 'flex', alignItems: 'center', gap: '6px', fontSize: '13px', color: '#7787a4' },
  registerLink: { color: '#2f73ff', fontWeight: 700, cursor: 'pointer' },
  tip: { margin: '28px 0 0', color: '#ec3d3d', lineHeight: 1.75, fontSize: '12px' },
  copyright: { margin: '14px 0 0', textAlign: 'center', color: '#b3bdca', fontSize: '12px' }
}

async function handleLogin() {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    const res = await userStore.login(form.username, form.password)
    if (res.code === 200) {
      ElMessage.success('\u767b\u5f55\u6210\u529f')
      router.push('/dashboard')
    } else {
      ElMessage.error(res.message || '\u767b\u5f55\u5931\u8d25')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '\u767b\u5f55\u5931\u8d25\uff0c\u8bf7\u68c0\u67e5\u8d26\u53f7\u3001\u5bc6\u7801\u6216\u540e\u7aef\u670d\u52a1')
  } finally {
    loading.value = false
  }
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

@media (max-width: 900px) {
  main {
    grid-template-columns: minmax(0, 1fr) !important;
  }

  section {
    min-height: auto !important;
    padding-left: 26px !important;
    padding-right: 26px !important;
  }
}
</style>
