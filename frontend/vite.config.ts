import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'
import tailwindcss from '@tailwindcss/vite'

// 開発中の API の送り先。npm run dev は Spring Boot 版、npm run dev:nablarch は Nablarch 版につなぐ
const SPRING_BOOT_URL = 'http://localhost:8080'
const NABLARCH_URL = 'http://localhost:9080'

// https://vite.dev/config/
export default defineConfig(({ mode }) => ({
  plugins: [
    react(),
    tailwindcss(),
  ],
  test: {
    environment: 'jsdom',
    setupFiles: './src/test/setup.ts',
  },
  server: {
    proxy: {
      '/api': mode === 'nablarch' ? NABLARCH_URL : SPRING_BOOT_URL,
    },
  },
}))