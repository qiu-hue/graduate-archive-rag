<template>
  <el-container class="app-shell">
    <Sidebar class="desktop-sidebar" />
    <el-container class="app-main">
      <Navbar :menu-open="menuOpen" @toggle-menu="menuOpen = !menuOpen" />
      <el-main class="app-content">
        <div class="content-frame">
          <router-view />
        </div>
      </el-main>
    </el-container>
    <el-drawer
      v-if="menuOpen"
      v-model="menuOpen"
      class="mobile-menu-drawer"
      title="功能菜单"
      direction="ltr"
      size="min(300px, 85vw)"
      append-to-body
    >
      <Sidebar @navigate="menuOpen = false" />
    </el-drawer>
    <AssistantWidget />
  </el-container>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import Sidebar from './Sidebar.vue'
import Navbar from './Navbar.vue'
import AssistantWidget from '@/components/assistant/AssistantWidget.vue'
const route = useRoute()
const menuOpen = ref(false)

watch(() => route.path, () => {
  menuOpen.value = false
})
</script>

<style scoped>
.app-shell {
  width: min(calc(100vw - 96px), 1680px);
  height: calc(100vh - 40px);
  margin: 20px auto;
  overflow: hidden;
  border: 1px solid rgba(13, 65, 104, 0.16);
  border-radius: 10px;
  background:
    radial-gradient(circle at 18% 12%, rgba(209, 158, 75, 0.16), transparent 28%),
    radial-gradient(circle at 78% 0%, rgba(18, 102, 214, 0.14), transparent 30%),
    var(--content-bg);
  box-shadow: 0 18px 52px rgba(20, 35, 52, 0.18);
}

.app-main {
  min-width: 0;
  flex-direction: column;
}

.app-content {
  width: 100%;
  min-width: 0;
  background:
    linear-gradient(180deg, rgba(12, 83, 138, 0.12), transparent 260px),
    radial-gradient(circle at 96% 18%, rgba(209, 158, 75, 0.12), transparent 22%),
    var(--content-bg);
  padding: 28px 30px 36px;
  overflow: auto;
}

.content-frame {
  width: min(100%, 1320px);
  margin: 0 auto;
}

@media (max-width: 1180px) {
  .app-shell {
    width: calc(100vw - 40px);
    height: calc(100vh - 24px);
    margin: 12px auto;
    border-radius: 8px;
  }

  .app-content {
    padding: 20px 18px 28px;
  }
}

@media (max-width: 768px) {
  .app-shell {
    width: 100vw;
    height: 100vh;
    height: 100dvh;
    margin: 0;
    border-radius: 0;
    border: 0;
  }

  .desktop-sidebar {
    display: none;
  }

  .app-content {
    padding: 12px 10px max(24px, env(safe-area-inset-bottom));
  }
}
</style>
