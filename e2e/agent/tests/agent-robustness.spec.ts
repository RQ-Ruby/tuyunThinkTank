import { test, expect } from '@playwright/test'
import {
  expectNoConsoleErrors,
  hasUserCredentials,
  liveEnabled,
  login,
  sendAgentPrompt,
  startNewChat,
  waitForRunningAgent,
  waitForAgentIdle,
  watchConsole,
} from '../fixtures/agent'

test('@agent @live 无结果请求不会伪造图片并给出友好说明', async ({ page }) => {
  test.skip(!liveEnabled || !hasUserCredentials, '设置 AGENT_E2E_LIVE=1 并提供 E2E 账号后运行')
  const errors = watchConsole(page)
  await login(page)
  await startNewChat(page)
  await sendAgentPrompt(page, '帮我找一张标题为“完全不存在-图云回归素材”的图片；找不到时直接告诉我。')
  await waitForRunningAgent(page)
  await expect(page.locator('.candidate-section')).toHaveCount(0)
  await waitForAgentIdle(page)
  await expect(page.locator('.assistant-error')).toHaveCount(0)
  await expect(page.locator('.assistant-text')).toContainText(/没有|未找到|找不到|不存在|no matching|not found/i)
  await expectNoConsoleErrors(errors)
})