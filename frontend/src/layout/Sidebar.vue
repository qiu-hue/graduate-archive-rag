<template>
  <el-aside :width="'var(--sidebar-width)'" class="sidebar">
    <div class="sidebar-title" @click="$router.push('/dashboard')">
      毕业生档案管理系统
    </div>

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
import { Monitor, User, Folder, Promotion, Search, Setting } from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/userStore'

const userStore = useUserStore()

const showStudentMenu = computed(() => !userStore.isStudent)
const showMaterialMenu = computed(() => userStore.isCounselor || userStore.isReviewer || userStore.isArchivist || userStore.isAdmin)
const showTransferMenu = computed(() => userStore.isStudent || userStore.isArchivist || userStore.isAdmin)
</script>

<style scoped>
.sidebar {
  background: var(--sidebar-bg);
  border-right: 1px solid #eee;
  display: flex;
  flex-direction: column;
  overflow-y: auto;
}

.sidebar-title {
  font-size: 15px;
  font-weight: 700;
  color: #303133;
  padding: 14px 20px 10px 20px;
  cursor: pointer;
  user-select: none;
  letter-spacing: 0.5px;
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
