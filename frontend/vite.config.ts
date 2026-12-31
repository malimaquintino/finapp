import { fileURLToPath } from 'node:url'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vitest/config'

export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) },
  },
  server: {
    // The browser only talks to Vite, which forwards /api to the backend. This way CORS is not needed.
    proxy: { '/api': process.env.BACKEND_URL ?? 'http://127.0.0.1:8080' },
  },
  // One file with everything is fine: it is served from this same machine
  build: { chunkSizeWarningLimit: 1000 },
  test: {
    environment: 'jsdom',
    setupFiles: './src/test/setup.ts',
  },
})
