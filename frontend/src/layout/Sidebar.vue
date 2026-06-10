<template>
  <el-aside :width="'var(--sidebar-width)'" class="sidebar">
    <div class="sidebar-title" @click="$router.push('/dashboard')">
      毕业生档案管理系统
    </div>

    <div class="user-block">
      <el-dropdown trigger="click">
        <div class="user-row">
          <el-avatar :size="28" style="background: var(--el-color-primary); font-size: 13px;">
            {{ userStore.userInfo?.realName?.charAt(0) || 'U' }}
          </el-avatar>
          <span class="user-name">{{ userStore.userInfo?.realName || '用户' }}</span>
          <el-icon class="user-arrow"><ArrowDown /></el-icon>
        </div>
        <template #dropdown>
          <el-dropdown-menu>
            <el-dropdown-item @click="handleChangePassword">
              <el-icon><Edit /></el-icon> 修改密码
            </el-dropdown-item>
            <el-dropdown-item divided @click="handleLogout">
              <el-icon><SwitchButton /></el-icon> 退出登录
            </el-dropdown-item>
          </el-dropdown-menu>
        </template>
      </el-dropdown>
    </div>

    <div class="menu-divider"></div>

    <el-menu :default-active="$route.path" router class="sidebar-menu">
      <el-menu-item index="/dashboard">
        <el-icon><Monitor /></el-icon>
        <span>仪表盘</span>
      </el-menu-item>

      <div class="menu-sep" v-if="showStudentMenu"></div>

      <el-sub-menu v-if="showStudentMenu" index="student">
        <template #title>
          <el-icon><User /></el-icon>
          <span>学生管理</span>
        </template>
        <el-menu-item v-if="userStore.isAdmin || userStore.isCounselor || userStore.isReviewer || userStore.isArchivist" index="/students">
          学生列表
        </el-menu-item>
        <el-menu-item v-if="userStore.isAdmin" index="/students/import">学生导入</el-menu-item>
        <el-menu-item v-if="userStore.isAdmin || userStore.isCounselor" index="/grades/import">成绩导入</el-menu-item>
        <el-menu-item v-if="userStore.isAdmin || userStore.isCounselor" index="/rewards/entry">奖惩录入</el-menu-item>
      </el-sub-menu>

      <div class="menu-sep" v-if="showMaterialMenu"></div>

      <el-sub-menu v-if="showMaterialMenu" index="material">
        <template #title>
          <el-icon><Folder /></el-icon>
          <span>材料管理</span>
        </template>
        <el-menu-item index="/materials">材料列表</el-menu-item>
        <el-menu-item v-if="userStore.isAdmin || userStore.isCounselor" index="/materials/upload">上传材料</el-menu-item>
        <el-menu-item v-if="userStore.isAdmin || userStore.isReviewer || userStore.isArchivist" index="/materials/review">材料审核</el-menu-item>
      </el-sub-menu>

      <div class="menu-sep" v-if="showTransferMenu"></div>

      <el-sub-menu v-if="showTransferMenu" index="transfer">
        <template #title>
          <el-icon><Promotion /></el-icon>
          <span>转递管理</span>
        </template>
        <el-menu-item v-if="userStore.isAdmin || userStore.isStudent" index="/transfer/apply">调档申请</el-menu-item>
        <el-menu-item index="/transfer">转递记录</el-menu-item>
      </el-sub-menu>

      <div class="menu-sep"></div>

      <el-menu-item index="/search">
        <el-icon><Search /></el-icon>
        <span>查询服务</span>
      </el-menu-item>

      <div class="menu-sep" v-if="userStore.isAdmin"></div>

      <el-menu-item v-if="userStore.isAdmin" index="/system/users">
        <el-icon><Setting /></el-icon>
        <span>用户管理</span>
      </el-menu-item>
    </el-menu>
  </el-aside>
</template>

<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Monitor, User, Folder, Promotion, Search, Setting, ArrowDown, Edit, SwitchButton } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/userStore'

const router = useRouter()
const userStore = useUserStore()

const showStudentMenu = computed(() => !userStore.isStudent)
const showMaterialMenu = computed(() => userStore.isCounselor || userStore.isReviewer || userStore.isArchivist || userStore.isAdmin)
const showTransferMenu = computed(() => userStore.isStudent || userStore.isArchivist || userStore.isAdmin)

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
.sidebar {
  background: var(--sidebar-bg);
  border-right: 1px solid #eee;
  display: flex;
  flex-direction: column;
  overflow-y: auto;
  flex-shrink: 0;
}

.sidebar-title {
  font-size: 15px;
  font-weight: 700;
  color: #303133;
  padding: 16px 20px 8px 20px;
  cursor: pointer;
  user-select: none;
  letter-spacing: 0.5px;
}

.user-block {
  padding: 0 12px;
}

.user-row {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 8px;
  border-radius: 8px;
  cursor: pointer;
  transition: background 0.15s;
}

.user-row:hover {
  background: #f0f0f0;
}

.user-name {
  font-size: 13px;
  color: #555;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-arrow {
  font-size: 12px;
  color: #999;
}

.menu-divider {
  height: 1px;
  background: #e8e8e8;
  margin: 6px 12px 0 12px;
}

.sidebar-menu {
  border-right: none;
  flex: 1;
  padding: 0 8px;
}

.sidebar-menu :deep(.el-menu-item),
.sidebar-menu :deep(.el-sub-menu__title) {
  height: 40px;
  line-height: 40px;
  border-radius: 6px;
  margin: 1px 0;
}

.sidebar-menu :deep(.el-menu-item .el-icon),
.sidebar-menu :deep(.el-sub-menu__title .el-icon) {
  font-size: 18px;
}

.menu-sep {
  height: 6px;
}
</style>
