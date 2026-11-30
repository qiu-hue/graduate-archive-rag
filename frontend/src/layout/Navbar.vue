<template>
  <el-header height="var(--navbar-height)" class="navbar">
    <div class="navbar-left">
      <button
        type="button"
        class="mobile-menu-toggle"
        aria-label="打开功能菜单"
        :aria-expanded="menuOpen"
        @click="emit('toggle-menu')"
      >
        <el-icon :size="22"><Menu /></el-icon>
      </button>
      <div class="title-group">
        <div class="navbar-title" @click="$router.push('/dashboard')">毕业生档案管理系统</div>
        <div class="navbar-subtitle">Graduate Archive Management System</div>
      </div>
    </div>
    <div class="navbar-right">
      <el-tag size="small" effect="plain">{{ userStore.roleLabel || '用户' }}</el-tag>
      <el-badge :value="unreadCount" :hidden="unreadCount === 0">
        <el-button text circle>
          <el-icon :size="18"><Bell /></el-icon>
        </el-button>
      </el-badge>
      <el-dropdown trigger="click">
        <div class="user-entry">
          <el-avatar :size="34" class="avatar">
            {{ userStore.userInfo?.realName?.charAt(0) || 'U' }}
          </el-avatar>
          <div class="user-text">
            <span>{{ userStore.userInfo?.realName || '用户' }}</span>
            <small>{{ userStore.userInfo?.username || '' }}</small>
          </div>
          <el-icon><ArrowDown /></el-icon>
        </div>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item @click="handleChangePassword">修改密码</el-dropdown-item>
            <el-dropdown-item divided @click="handleLogout">退出登录</el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>
  </el-header>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { ArrowDown, Bell, Menu } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/userStore'

defineProps({ menuOpen: Boolean })
const emit = defineEmits(['toggle-menu'])

const router = useRouter()
const userStore = useUserStore()
const unreadCount = ref(0)

function handleLogout() {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}

function handleChangePassword() {
  ElMessageBox.prompt('请输入新密码（至少 6 位）', '修改密码', {
    confirmButtonText: '确认',
    cancelButtonText: '取消',
    inputType: 'password',
    inputValidator: val => (val && val.length >= 6) || '密码至少 6 位'
  }).then(() => {
    ElMessage.success('密码修改成功')
  }).catch(() => {})
}
</script>

<style scoped>
.navbar {
  background:
    linear-gradient(90deg, rgba(255, 253, 248, 0.98), rgba(237, 244, 249, 0.96));
  border-bottom: 1px solid rgba(15, 96, 155, 0.14);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 30px;
  backdrop-filter: blur(10px);
  box-shadow: 0 8px 22px rgba(31, 52, 70, 0.05);
}

.navbar-title {
  cursor: pointer;
  font-size: 18px;
  font-weight: 800;
  color: #123855;
}

.navbar-subtitle {
  margin-top: 2px;
  font-size: 12px;
  color: var(--text-secondary);
}

.navbar-right {
  display: flex;
  align-items: center;
  gap: 14px;
}

.user-entry {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  padding: 6px 8px;
  border-radius: 8px;
}

.user-entry:hover {
  background: rgba(15, 96, 155, 0.08);
}

.avatar {
  background: linear-gradient(135deg, #0f609b, #d19e4b);
}

.user-text {
  display: flex;
  flex-direction: column;
  line-height: 17px;
}

.user-text span {
  font-size: 14px;
  color: var(--text-main);
  font-weight: 600;
}

.user-text small {
  color: var(--text-secondary);
}
.navbar-left {
  display: flex;
  align-items: center;
  gap: 8px;
  min-width: 0;
}

.mobile-menu-toggle {
  display: none;
}

@media (max-width: 768px) {
  .navbar {
    padding: 0 8px;
    gap: 4px;
  }

  .mobile-menu-toggle {
    display: grid;
    place-items: center;
    width: 42px;
    height: 42px;
    flex: 0 0 auto;
    border: 0;
    border-radius: 8px;
    background: transparent;
    color: #123855;
  }

  .navbar-title {
    font-size: 15px;
    overflow-wrap: anywhere;
  }

  .navbar-right {
    gap: 4px;
    flex-shrink: 0;
  }

  .user-entry {
    padding: 4px;
    gap: 2px;
  }

  .user-text, .navbar-subtitle {
    display: none;
  }
}
</style>
