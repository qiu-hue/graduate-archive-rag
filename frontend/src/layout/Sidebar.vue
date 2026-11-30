<template>
  <el-aside :width="'var(--sidebar-width)'" class="sidebar">
    <div class="logo-area" @click="$router.push('/dashboard')">
      <div class="logo-mark">档</div>
      <div>
        <div class="logo-text">档案管理系统</div>
        <div class="logo-sub">Archive Platform</div>
      </div>
    </div>
    <el-menu :default-active="$route.path" :collapse="false" background-color="transparent" text-color="#b8c7dc" active-text-color="#fff" router @select="emit('navigate')">
      <el-menu-item index="/dashboard">
        <el-icon><Monitor /></el-icon>
        <span>仪表盘</span>
      </el-menu-item>

      <el-sub-menu v-if="showStudentMenu" index="student">
        <template #title>
          <el-icon><User /></el-icon>
          <span>学生管理</span>
        </template>
        <el-menu-item v-if="canViewStudents" index="/students">学生列表</el-menu-item>
        <el-menu-item v-if="userStore.isAdmin" index="/students/import">学生导入</el-menu-item>
        <el-menu-item v-if="userStore.isAdmin || userStore.isCounselor" index="/grades/import">成绩导入</el-menu-item>
        <el-menu-item v-if="userStore.isAdmin || userStore.isCounselor" index="/rewards/entry">奖惩录入</el-menu-item>
      </el-sub-menu>

      <el-sub-menu v-if="showMaterialMenu" index="material">
        <template #title>
          <el-icon><Folder /></el-icon>
          <span>材料管理</span>
        </template>
        <el-menu-item index="/materials">材料列表</el-menu-item>
        <el-menu-item v-if="userStore.isAdmin || userStore.isCounselor" index="/materials/upload">上传材料</el-menu-item>
        <el-menu-item v-if="userStore.isAdmin || userStore.isCounselor" index="/materials/batch-upload">批量上传</el-menu-item>
        <el-menu-item v-if="userStore.isAdmin || userStore.isReviewer || userStore.isArchivist" index="/materials/review">材料审核</el-menu-item>
      </el-sub-menu>

      <el-sub-menu v-if="showTransferMenu" index="transfer">
        <template #title>
          <el-icon><Promotion /></el-icon>
          <span>转递管理</span>
        </template>
        <el-menu-item v-if="userStore.isAdmin || userStore.isStudent" index="/transfer/apply">调档申请</el-menu-item>
        <el-menu-item index="/transfer">转递记录</el-menu-item>
      </el-sub-menu>

      <el-menu-item v-if="userStore.isStudent" index="/resume">
        <el-icon><Document /></el-icon>
        <span>我的简历</span>
      </el-menu-item>

      <el-menu-item index="/search">
        <el-icon><Search /></el-icon>
        <span>查询服务</span>
      </el-menu-item>

      <el-sub-menu v-if="userStore.isAdmin" index="system">
        <template #title>
          <el-icon><Setting /></el-icon>
          <span>系统管理</span>
        </template>
        <el-menu-item index="/system/users">用户管理</el-menu-item>
        <el-menu-item index="/system/logs">系统日志</el-menu-item>
        <el-menu-item index="/system/knowledge">知识库管理</el-menu-item>
      </el-sub-menu>
    </el-menu>
  </el-aside>
</template>

<script setup>
import { computed } from 'vue'
import { Document, Folder, Monitor, Promotion, Search, Setting, User } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/userStore'
import { ROLES } from '@/utils/constants'

const emit = defineEmits(['navigate'])
const userStore = useUserStore()

const canViewStudents = computed(() => userStore.hasAnyRole([ROLES.ADMIN, ROLES.COUNSELOR, ROLES.REVIEWER, ROLES.ARCHIVIST]))
const showStudentMenu = computed(() => canViewStudents.value)
const showMaterialMenu = computed(() => userStore.hasAnyRole([ROLES.ADMIN, ROLES.COUNSELOR, ROLES.REVIEWER, ROLES.ARCHIVIST]))
const showTransferMenu = computed(() => userStore.hasAnyRole([ROLES.ADMIN, ROLES.ARCHIVIST, ROLES.STUDENT]))
</script>

<style scoped>
.sidebar {
  background:
    linear-gradient(180deg, rgba(17, 104, 159, 0.45), transparent 260px),
    linear-gradient(180deg, #0d4168, #08283f);
  border-right: 1px solid rgba(255, 255, 255, 0.08);
  box-shadow: 8px 0 28px rgba(13, 35, 58, 0.28);
}

.logo-area {
  height: 76px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 20px;
  cursor: pointer;
  border-bottom: 1px solid rgba(255, 255, 255, 0.1);
  background: rgba(255, 255, 255, 0.06);
}

.logo-mark {
  flex: 0 0 38px;
  width: 38px;
  height: 38px;
  border-radius: 8px;
  background: linear-gradient(135deg, #f0c36b, #d19e4b);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  line-height: 1;
  font-size: 20px;
  font-weight: 800;
  box-shadow: 0 8px 18px rgba(0, 0, 0, 0.18);
}

.logo-text {
  font-size: 16px;
  line-height: 20px;
  font-weight: 800;
  color: #fff;
  white-space: nowrap;
}

.logo-sub {
  margin-top: 3px;
  font-size: 12px;
  color: rgba(255, 255, 255, 0.65);
  white-space: nowrap;
}

:deep(.el-menu) {
  border-right: 0;
  padding: 12px 10px;
}

:deep(.el-menu-item),
:deep(.el-sub-menu__title) {
  height: 44px;
  line-height: 44px;
  border-radius: 7px;
  margin-bottom: 4px;
  color: rgba(232, 241, 250, 0.78) !important;
  font-weight: 600;
}

:deep(.el-menu-item .el-icon),
:deep(.el-sub-menu__title .el-icon) {
  color: rgba(232, 241, 250, 0.72);
}

:deep(.el-menu-item.is-active) {
  color: #fff !important;
  background: linear-gradient(90deg, rgba(209, 158, 75, 0.9), rgba(209, 158, 75, 0.22));
  box-shadow: inset 3px 0 0 #f3c66f;
}

:deep(.el-menu-item.is-active .el-icon) {
  color: #fff;
}

:deep(.el-menu-item:hover),
:deep(.el-sub-menu__title:hover) {
  color: #fff !important;
  background: rgba(255, 255, 255, 0.08);
}

:deep(.el-menu-item:hover .el-icon),
:deep(.el-sub-menu__title:hover .el-icon) {
  color: #fff;
}

:deep(.el-sub-menu .el-menu-item) {
  padding-left: 46px !important;
  color: rgba(232, 241, 250, 0.68) !important;
}

:deep(.el-sub-menu .el-menu-item.is-active) {
  color: #fff !important;
}
</style>
