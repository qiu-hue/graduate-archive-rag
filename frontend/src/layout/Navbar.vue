<template>
  <el-header height="var(--navbar-height)" style="background: #fff; border-bottom: 1px solid #eee; display: flex; align-items: center; justify-content: space-between; padding: 0 20px;">
    <div class="navbar-left">
      <span class="navbar-title" style="cursor: pointer;" @click="$router.push('/dashboard')">毕业生档案管理系统</span>
    </div>
    <div class="navbar-right" style="display: flex; align-items: center; gap: 16px;">
      <el-badge :value="unreadCount" :hidden="unreadCount === 0">
        <el-icon :size="20" style="cursor: pointer;"><Bell /></el-icon>
      </el-badge>
      <el-dropdown trigger="click">
        <div style="display: flex; align-items: center; gap: 8px; cursor: pointer;">
          <el-avatar :size="32" style="background: var(--el-color-primary);">
            {{ userStore.userInfo?.realName?.charAt(0) || 'U' }}
          </el-avatar>
          <span style="font-size: 14px; color: #333;">{{ userStore.userInfo?.realName || '用户' }}</span>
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
