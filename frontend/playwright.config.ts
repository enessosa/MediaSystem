import { defineConfig } from '@playwright/test'

// Layout-Tests gegen den Produktions-Build. Das Backend wird in den Tests gemockt (siehe e2e/mockApi.ts).
export default defineConfig({
  testDir: './e2e',
  use: { baseURL: 'http://localhost:4173' },
  webServer: {
    command: 'npm run build && npm run preview -- --port 4173 --strictPort',
    url: 'http://localhost:4173',
    reuseExistingServer: !process.env.CI,
  },
})
