import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// En développement, Vite transmet /api à la Gateway ; dans Docker, c'est nginx qui le fait
export default defineConfig({
  plugins: [react()],
  server: { port: 5173, strictPort: true, proxy: { '/api': 'http://localhost:8086' } },
})
