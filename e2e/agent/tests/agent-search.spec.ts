import { test, expect } from '@playwright/test'
import {
  deleteActiveConversation,
  expectNoConsoleErrors,
  hasUserCredentials,
  liveEnabled,
  login,
  sendAgentPrompt,
  startNewChat,
  waitForAgentIdle,
  waitForRunningAgent,
  watchConsole,
} from '../fixtures/agent'

test('@deploy @agent @live 搜索流式输出、最终候选数量和自动标题', async ({ page }) => {
  test.skip(!liveEnabled || !hasUserCredentials, '设置 AGENT_E2E_LIVE=1 并提供 E2E 账号后运行')
  const errors = watchConsole(page)
  await login(page)
  await startNewChat(page)

  try {
    await sendAgentPrompt(page, '找三张蓝色海面横图，只返回三张，并给出详情链接。')
    await waitForRunningAgent(page)

    const candidateSection = page.locator('.candidate-section')
    await expect(candidateSection).toHaveCount(0)
    await expect(page.locator('.tool-trace')).toBeVisible()

    await waitForAgentIdle(page)
    await expect(candidateSection).toBeVisible()
    await expect(page.locator('.candidate-grid .candidate-card')).toHaveCount(3)
    await expect(page.locator('.assistant-error')).toHaveCount(0)

    await expect.poll(async () => {
      const title = await page.locator('.conversation-item.active .conversation-copy strong').innerText()
      return title.trim()
    }, { timeout: 20_000 }).not.toMatch(/新的图库对话|New archive conversation|Untitled|未命名/)

    await expectNoConsoleErrors(errors)
  } finally {
    await deleteActiveConversation(page)
  }
})