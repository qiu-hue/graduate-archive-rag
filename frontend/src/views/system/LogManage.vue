<template>
  <div>
    <div class="page-header"><h2>系统日志</h2></div>
    <el-card shadow="never">
      <el-empty description="操作日志记录中，可在数据库中查看 system_logs 表" />
    </el-card>
  </div>
</template>

<style scoped>
.page-header { margin-bottom: 16px; }
.page-header h2 { font-size: 18px; font-weight: 600; color: #333; }
</style>
