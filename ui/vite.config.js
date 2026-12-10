import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  base: '/admin/',
  plugins: [vue()],
  build: {
    outDir: '../apps/uaa-server/src/main/resources/static/admin',
    emptyOutDir: true
  }
})
