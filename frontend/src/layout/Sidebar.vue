<template>
  <el-aside :width="'var(--sidebar-width)'" style="background: var(--sidebar-bg); border-right: 1px solid #eee;">
    <div class="logo-area" @click="$router.push('/dashboard')" style="cursor: pointer;">
      <span class="logo-text">档案管理系统</span>
    </div>
    <el-menu :default-active="$route.path" :collapse="false" background-color="transparent" router>
      <el-menu-item index="/dashboard">
        <el-icon><Monitor /></el-icon>
        <span>仪表盘</span>
      </el-menu-item>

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

      <el-sub-menu v-if="showMaterialMenu" index="material">
        <template #title>
          <el-icon><Folder /></el-icon>
          <span>材料管理</span>
        </template>
        <el-menu-item index="/materials">材料列表</el-menu-item>
        <el-menu-item v-if="userStore.isAdmin || userStore.isCounselor" index="/materials/upload">上传材料</el-menu-item>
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

      <el-menu-item index="/search">
        <el-icon><Search /></el-icon>
        <span>查询服务</span>
      </el-menu-item>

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
.logo-area {
  height: var(--navbar-height);
  display: flex;
  align-items: center;
  padding: 0 20px;
  border-bottom: 1px solid #eee;
}
.logo-text {
  font-size: 16px;
  font-weight: 600;
  color: #333;
}
</style>
