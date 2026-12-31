import { defineConfig, devices } from '@playwright/test'

// A port of its own: it never reuses a server that may be pointing at a real API
const url = 'http://localhost:5174'

export default defineConfig({
  testDir: './e2e',
  forbidOnly: !!process.env.CI,
  use: { baseURL: url, trace: 'retain-on-failure' },
  projects: [{ name: 'chromium', use: devices['Desktop Chrome'] }],
  webServer: { command: 'npm run dev -- --port 5174', url, reuseExistingServer: false },
})
