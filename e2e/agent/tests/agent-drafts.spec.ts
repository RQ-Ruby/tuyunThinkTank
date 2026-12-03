import { test, expect } from '@playwright/test'
import {
  deleteActiveConversation,
  expectNoConsoleErrors,
  hasUserCredentials,
  liveEnabled,
  login,
  mutationEnabled,
  sendAgentPrompt,
  startNewChat,
  waitForAgentIdle,
  waitForRunningAgent,
  watchConsole,
} from '../fixtures/agent'

const hasDrafts = process.env.AGENT_E2E_HAS_DRAFTS === '1'

test('@agent @live 最近一张草稿只展示一张并返回名称和链接', async ({ page }) => {
  test.skip(!liveEnabled || !hasUserCredentials || !hasDrafts,
    '设置 AGENT_E2E_LIVE=1、AGENT_E2E_HAS_DRAFTS=1 并提供有草稿的测试账号后运行')
  const errors = watchConsole(page)
  await login(page)
  await startNewChat(page)
  try {
    await sendAgentPrompt(page, '检查我的最近一张草稿，告诉我名称、草稿状态和详情链接；只返回一张。')
    await waitForRunningAgent(page)
    await waitForAgentIdle(page)
    await expect(page.locator('.candidate-grid .candidate-card')).toHaveCount(1)
    await expect(page.locator('.assistant-text')).toContainText(/草稿|draft/i)
    await expect(page.locator('.assistant-text')).toContainText(/\/picture\/\d+/)
    await expect(page.locator('.assistant-error')).toHaveCount(0)
    await expectNoConsoleErrors(errors)
  } finally {
    if (mutationEnabled) await deleteActiveConversation(page)
  }
})