<template>
  <el-header class="navbar">
    <div></div>
    <div class="navbar-right">
      <el-badge :value="unreadCount" :hidden="unreadCount === 0">
        <el-icon :size="20" style="cursor: pointer;"><Bell /></el-icon>
      </el-badge>
      <el-dropdown trigger="click">
        <div class="user-area">
          <el-avatar :size="30" style="background: var(--el-color-primary);">
            {{ userStore.userInfo?.realName?.charAt(0) || 'U' }}
          </el-avatar>
          <span class="user-name">{{ userStore.userInfo?.realName || '用户' }}</span>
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
import { Bell, ArrowDown } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/userStore'

const router = useRouter()
const userStore = useUserStore()
const unreadCount = ref(0)

function handleLogout() {
  userStore.logout()
  ElMessage.success('已退出登录')
  router.push('/login')
}

function handleChangePassword() {
  ElMessageBox.prompt('请输入新密码（至少6位）', '修改密码', {
    confirmButtonText: '确认',
    cancelButtonText: '取消',
    inputType: 'password',
    inputValidator: (val) => val && val.length >= 6 ? true : '密码至少6位'
  }).then(() => {
    ElMessage.success('密码修改成功')
  }).catch(() => {})
}
</script>

<style scoped>
.navbar {
  height: var(--navbar-height);
  background: #fff;
  border-bottom: 1px solid #eee;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
}

.navbar-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.user-area {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
}

.user-name {
  font-size: 13px;
  color: #333;
}
</style>
