import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { msw } from 'msw/vite'
import { configDefaults, defineConfig } from 'vitest/config'

// changeOrigin makes the API build the OAuth redirect_uri with its own port (docs/08, section 9)
const api = { target: 'http://localhost:8080', changeOrigin: true }

export default defineConfig(({ mode }) => ({
  plugins: [react(), tailwindcss(), mode === 'mock' && msw({ mode: 'worker-only' })],
  // The content policy of vercel.json does not allow data: URLs, which inlined assets would be
  build: { assetsInlineLimit: 0 },
  server: {
    port: 5173,
    strictPort: true,
    proxy: { '/api': api, '/oauth2': api, '/login': api },
  },
  test: {
    environment: 'jsdom',
    setupFiles: ['./src/test/setup.ts'],
    // Playwright runs those (npm run test:e2e)
    exclude: [...configDefaults.exclude, 'e2e/**'],
  },
}))
