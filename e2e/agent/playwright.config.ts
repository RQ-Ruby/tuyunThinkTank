import 'dotenv/config'
import { defineConfig } from '@playwright/test'

const baseURL = process.env.AGENT_E2E_BASE_URL || 'http://127.0.0.1:5174'

export default defineConfig({
  testDir: './tests',
  timeout: 300_000,
  expect: { timeout: 20_000 },
  fullyParallel: false,
  workers: 1,
  retries: 0,
  reporter: [
    ['line'],
    ['html', { outputFolder: 'playwright-report', open: 'never' }],
  ],
  use: {
    baseURL,
    channel: process.env.AGENT_E2E_BROWSER_CHANNEL || 'chrome',
    headless: process.env.AGENT_E2E_HEADED !== '1',
    screenshot: 'only-on-failure',
    trace: 'retain-on-failure',
    video: 'off',
  },
})