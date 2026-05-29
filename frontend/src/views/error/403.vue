<template>
  <div class="error-page">
    <div class="error-code">403</div>
    <p class="error-desc">抱歉，您没有权限访问此页面</p>
    <el-button type="primary" @click="$router.push('/dashboard')">返回首页</el-button>
  </div>
</template>

<style scoped>
.error-page {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 100vh;
  background: #fff;
}
.error-code {
  font-size: 72px;
  font-weight: 700;
  color: var(--el-color-primary);
  line-height: 1;
}
.error-desc {
  font-size: 16px;
  color: #999;
  margin: 16px 0 32px;
}
</style>
