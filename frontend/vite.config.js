import { defineConfig } from "vite"
import vue from "@vitejs/plugin-vue"
import { fileURLToPath, URL } from "node:url"

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      "@": fileURLToPath(new URL("./src", import.meta.url))
    }
  },
  server: {
    host: true,
    port: 5173,
    // Cloud Studio 预览域名白名单（允许 *.cloudstudio.club 及子域）
    allowedHosts: [".cloudstudio.club"],
    proxy: {
      "/api": {
        target: "http://localhost:8080",
        changeOrigin: true, headers: { Origin: 'http://localhost:5173' }
      }
    }
  }
})
