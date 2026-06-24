<template>
  <div :style="s.page">
    <div :style="s.bgLineA"></div>
    <div :style="s.bgLineB"></div>

    <main :style="s.shell">
      <section :style="s.left">
        <div :style="s.brand">
          <div :style="s.logo">G</div>
          <div>
            <div :style="s.brandTitle">{{ text.systemName }}</div>
            <div :style="s.brandSub">{{ text.platformName }}</div>
          </div>
        </div>

        <div :style="s.illustration" aria-hidden="true">
          <div :style="s.floor"></div>
          <div :style="[s.circle, s.circleOne]"></div>
          <div :style="[s.circle, s.circleTwo]"></div>

          <div :style="s.board">
            <div :style="s.boardTop"></div>
            <div :style="s.boardLineA"></div>
            <div :style="s.boardLineB"></div>
            <div :style="s.boardLineC"></div>
          </div>

          <div :style="s.table">
            <div :style="s.paperA"></div>
            <div :style="s.paperB"></div>
            <div :style="s.paperC"></div>
            <div :style="s.laptop"></div>
          </div>

          <div :style="s.person">
            <div :style="s.personHead"></div>
            <div :style="s.personBody"></div>
            <div :style="s.personArm"></div>
            <div :style="s.personLegA"></div>
            <div :style="s.personLegB"></div>
          </div>

          <div :style="[s.card, s.cardA]"></div>
          <div :style="[s.card, s.cardB]"></div>
          <div :style="[s.dot, s.dotA]"></div>
          <div :style="[s.dot, s.dotB]"></div>
        </div>

        <div :style="s.leftText">
          <h1 :style="s.leftTitle">{{ text.heroTitle }}</h1>
          <p :style="s.leftDesc">{{ text.heroDesc }}</p>
        </div>
      </section>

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
  tip: '\u6e29\u99a8\u63d0\u793a\uff1a\u8bf7\u4f7f\u7528\u5df2\u5206\u914d\u7684\u7cfb\u7edf\u8d26\u53f7\uff0c\u5bc6\u7801\u4ee5\u672c\u5730\u6570\u636e\u5e93\u4e3a\u51c6\u3002',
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
  left: {
    position: 'relative',
    minHeight: '610px',
    padding: '32px 46px 42px',
    display: 'flex',
    flexDirection: 'column',
    background: 'linear-gradient(180deg, #ffffff 0%, #eef2ff 48%, #dfe4ff 100%)',
    boxSizing: 'border-box'
  },
  brand: {
    display: 'flex',
    alignItems: 'center',
    gap: '12px',
    position: 'relative',
    zIndex: 2
  },
  logo: {
    width: '38px',
    height: '38px',
    display: 'flex',
    alignItems: 'center',
    justifyContent: 'center',
    borderRadius: '4px',
    background: '#e04943',
    color: '#ffffff',
    fontWeight: 800,
    fontSize: '18px',
    boxShadow: '0 8px 18px rgba(224, 73, 67, 0.24)'
  },
  brandTitle: { fontSize: '15px', fontWeight: 800, color: '#30405f' },
  brandSub: { marginTop: '4px', fontSize: '12px', color: '#7787a4' },
  illustration: {
    position: 'relative',
    flex: 1,
    width: '470px',
    maxWidth: '100%',
    minHeight: '360px',
    margin: '22px auto 8px'
  },
  floor: {
    position: 'absolute',
    left: '50%',
    bottom: '38px',
    width: '390px',
    height: '210px',
    transform: 'translateX(-50%) rotate(-8deg)',
    borderRadius: '50%',
    background: 'linear-gradient(135deg, rgba(193, 214, 255, 0.92), rgba(236, 240, 255, 0.75))'
  },
  circle: {
    position: 'absolute',
    borderRadius: '50%',
    border: '2px solid rgba(67, 122, 239, 0.16)'
  },
  circleOne: { left: '46px', top: '80px', width: '72px', height: '72px' },
  circleTwo: { right: '58px', top: '52px', width: '46px', height: '46px' },
  board: {
    position: 'absolute',
    left: '50px',
    top: '70px',
    width: '94px',
    height: '112px',
    borderRadius: '8px',
    background: '#ffffff',
    boxShadow: '0 18px 36px rgba(61, 99, 178, 0.15)',
    transform: 'rotate(-10deg)'
  },
  boardTop: { position: 'absolute', left: '16px', top: '16px', width: '42px', height: '10px', borderRadius: '10px', background: '#2f73ff' },
  boardLineA: { position: 'absolute', left: '16px', top: '42px', width: '62px', height: '6px', borderRadius: '10px', background: '#d9e5ff' },
  boardLineB: { position: 'absolute', left: '16px', top: '60px', width: '52px', height: '6px', borderRadius: '10px', background: '#d9e5ff' },
  boardLineC: { position: 'absolute', left: '16px', top: '78px', width: '44px', height: '6px', borderRadius: '10px', background: '#d9e5ff' },
  table: {
    position: 'absolute',
    left: '120px',
    bottom: '118px',
    width: '230px',
    height: '126px',
    transform: 'rotate(-18deg) skewY(9deg)',
    borderRadius: '12px',
    background: 'linear-gradient(135deg, #2f73ff 0%, #75a2ff 100%)',
    boxShadow: '0 28px 40px rgba(53, 103, 214, 0.23)'
  },
  paperA: { position: 'absolute', left: '32px', top: '26px', width: '52px', height: '38px', borderRadius: '5px', background: '#ffffff' },
  paperB: { position: 'absolute', left: '92px', top: '42px', width: '52px', height: '38px', borderRadius: '5px', background: '#ffffff' },
  paperC: { position: 'absolute', right: '28px', bottom: '24px', width: '52px', height: '38px', borderRadius: '5px', background: '#ffffff' },
  laptop: { position: 'absolute', left: '74px', top: '-36px', width: '76px', height: '52px', borderRadius: '5px', background: 'linear-gradient(135deg, #ffffff, #c9dbff)', boxShadow: '0 10px 20px rgba(52, 91, 178, 0.16)' },
  person: { position: 'absolute', right: '58px', bottom: '120px', width: '98px', height: '210px' },
  personHead: { position: 'absolute', left: '34px', top: '2px', width: '34px', height: '34px', borderRadius: '50%', background: '#ffbd86' },
  personBody: { position: 'absolute', left: '27px', top: '40px', width: '44px', height: '84px', borderRadius: '18px 18px 8px 8px', background: 'linear-gradient(180deg, #2d6cf6, #1b55c9)' },
  personArm: { position: 'absolute', left: '12px', top: '61px', width: '64px', height: '13px', borderRadius: '99px', transform: 'rotate(-26deg)', background: '#ffbd86' },
  personLegA: { position: 'absolute', left: '32px', top: '118px', width: '14px', height: '86px', borderRadius: '99px', transform: 'rotate(12deg)', background: '#24406f' },
  personLegB: { position: 'absolute', left: '57px', top: '118px', width: '14px', height: '86px', borderRadius: '99px', transform: 'rotate(-18deg)', background: '#24406f' },
  card: {
    position: 'absolute',
    width: '54px',
    height: '42px',
    borderRadius: '6px',
    background: '#ffffff',
    boxShadow: '0 14px 28px rgba(55, 91, 172, 0.15)'
  },
  cardA: { left: '170px', top: '36px', transform: 'rotate(14deg)' },
  cardB: { right: '114px', top: '98px', transform: 'rotate(-14deg)' },
  dot: { position: 'absolute', borderRadius: '50%', background: '#2f73ff', opacity: 0.22 },
  dotA: { left: '88px', bottom: '100px', width: '18px', height: '18px' },
  dotB: { right: '112px', bottom: '82px', width: '12px', height: '12px' },
  leftText: { position: 'relative', zIndex: 2, maxWidth: '460px' },
  leftTitle: { margin: '0 0 10px', fontSize: '28px', lineHeight: 1.25, color: '#16243d', fontWeight: 800 },
  leftDesc: { margin: 0, lineHeight: 1.85, color: '#667796', fontSize: '15px' },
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
    grid-template-columns: 1fr !important;
  }

  section {
    min-height: auto !important;
  }
}
</style>
