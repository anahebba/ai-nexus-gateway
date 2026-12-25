import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig(({ command }) => ({
  // Online, Nexus serves the page at /console/
  base: command === 'build' ? '/console/' : '/',
  plugins: [react()],
  server: {
    port: 5174,
    strictPort: true,
    proxy: { '/v1': 'http://localhost:8090' },
  },
}))
