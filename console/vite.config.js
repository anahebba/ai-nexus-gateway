import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

export default defineConfig({
  devtools: { apply: 'serve' },
  plugins: [react()],
  server: {
    port: 5174,
    strictPort: true,
    proxy: { '/v1': 'http://localhost:8090' },
  },
})