<template>
  <div>
    <div class="page-header">
      <h2>用户管理</h2>
      <el-button type="primary" @click="createDialog = true">创建用户</el-button>
    </div>

    <el-card shadow="never">
      <el-table :data="users" v-loading="loading" stripe>
        <el-table-column prop="username" label="用户名" width="130" />
        <el-table-column prop="realName" label="姓名" width="100" />
        <el-table-column prop="roleName" label="角色" width="140" />
        <el-table-column prop="college" label="学院" width="120" />
        <el-table-column prop="status" label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === '正常' ? '' : 'danger'" size="small">{{ row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="lastLoginTime" label="最后登录" width="160" />
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="doResetPwd(row)">重置密码</el-button>
            <el-button v-if="row.status === '正常'" type="danger" link @click="doDisable(row)">禁用</el-button>
            <el-button v-else type="success" link @click="doEnable(row)">启用</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="createDialog" title="创建用户" width="400px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="用户名"><el-input v-model="form.username" /></el-form-item>
        <el-form-item label="姓名"><el-input v-model="form.realName" /></el-form-item>
        <el-form-item label="角色"><el-select v-model="form.roleId" style="width:100%"><el-option v-for="r in roles" :key="r.id" :label="r.roleName" :value="r.id" /></el-select></el-form-item>
        <el-form-item label="学院"><el-input v-model="form.college" placeholder="辅导员/审核员需要填" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialog = false">取消</el-button>
        <el-button type="primary" @click="doCreate">确认</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getUsers, createUser, updateUserStatus, resetPassword, getRoles } from '@/api/system'

const users = ref([])
const roles = ref([])
const loading = ref(false)
const createDialog = ref(false)
const form = reactive({ username: '', realName: '', roleId: null, college: '' })

async function load() {
  loading.value = true
  const [ur, rr] = await Promise.all([getUsers({ size: 50 }), getRoles()])
  if (ur.code === 200) users.value = ur.data.records
  if (rr.code === 200) roles.value = rr.data
  loading.value = false
}

async function doResetPwd(row) {
  await ElMessageBox.confirm(`确认重置 ${row.realName} 的密码为 123456？`, '重置密码')
  await resetPassword(row.id)
  ElMessage.success('密码已重置')
}

async function doDisable(row) { await updateUserStatus(row.id, '禁用'); row.status = '禁用'; ElMessage.success('已禁用') }
async function doEnable(row) { await updateUserStatus(row.id, '正常'); row.status = '正常'; ElMessage.success('已启用') }

async function doCreate() {
  await createUser(form)
  ElMessage.success('创建成功，初始密码123456')
  createDialog.value = false
  Object.assign(form, { username: '', realName: '', roleId: null, college: '' })
  load()
}

onMounted(() => load())
</script>

<style scoped>
.page-header { margin-bottom: 16px; display: flex; align-items: center; justify-content: space-between; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
</style>
