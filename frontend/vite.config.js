import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import { fileURLToPath, URL } from 'node:url'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [vue()],
  // 部署在 war 根路径（context=/），用相对路径最稳
  base: './',
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 5173,
    proxy: {
      // 开发期把 /api 代理到本机 Tomcat，避免跨域与 Cookie 问题
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  build: {
    // 直接产出到 webapp 根目录，随 war 部署
    outDir: '../src/main/webapp',
    emptyOutDir: false,
    chunkSizeWarningLimit: 1500
  }
})