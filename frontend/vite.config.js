import { defineConfig, loadEnv } from 'vite'
import react from '@vitejs/plugin-react'
import { fileURLToPath } from 'node:url'

export default defineConfig(({ mode }) => {
  const env = loadEnv(mode, '..', '')
  const proxy = { '/api': { target: 'http://127.0.0.1:' + (env.API_GATEWAY_PORT || 8080) } }
  return {
    plugins: [react()],
    envDir: '..',
    build: {
      rollupOptions: {
        output: { manualChunks: { charts: ['recharts'], react: ['react', 'react-dom', 'react-router-dom'] } },
      },
    },
    resolve: { alias: { '@': fileURLToPath(new URL('./src', import.meta.url)) } },
    server: { proxy },
    preview: { proxy },
  }
})
