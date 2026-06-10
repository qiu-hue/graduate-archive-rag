<template>
  <div class="app-wrapper">
    <div class="app-inner">
      <Sidebar />
      <div class="main-content">
        <router-view />
      </div>
    </div>
  </div>
</template>

<script setup>
import Sidebar from './Sidebar.vue'
</script>

<style scoped>
.app-wrapper {
  height: 100vh;
  background: var(--content-bg);
}

.app-inner {
  max-width: 1400px;
  height: 100%;
  margin: 0 auto;
  display: flex;
  background: #fff;
}

.main-content {
  flex: 1;
  overflow-y: auto;
  padding: 20px;
  background: var(--content-bg);
}
</style>
