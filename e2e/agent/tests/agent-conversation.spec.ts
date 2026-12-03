import { test, expect } from '@playwright/test'
import {
  expectNoConsoleErrors,
  hasUserCredentials,
  liveEnabled,
  login,
  mutationEnabled,
  sendAgentPrompt,
  startNewChat,
  waitForAgentIdle,
  watchConsole,
} from '../fixtures/agent'

test('@agent @live @mutating 双击改名和删除当前会话', async ({ page }) => {
  test.skip(!liveEnabled || !hasUserCredentials || !mutationEnabled,
    '设置 AGENT_E2E_LIVE=1、AGENT_E2E_ALLOW_MUTATION=1 并提供专用测试账号后运行')
  const errors = watchConsole(page)
  await login(page)
  await startNewChat(page)
  await sendAgentPrompt(page, '请只回复一句话：会话管理回归通过。')
  await waitForAgentIdle(page)

  const active = page.locator('.conversation-item.active')
  const title = active.locator('.conversation-copy strong')
  await title.dblclick()
  const input = active.locator('.conversation-rename-input')
  await input.fill('E2E 会话改名')
  await input.press('Enter')
  await expect(title).toHaveText('E2E 会话改名')

  await active.locator('.conversation-delete').click()
  await page.getByRole('button', { name: /删 除|Delete/ }).last().click()
  await expect(page.getByText('E2E 会话改名', { exact: true })).toHaveCount(0)
  await expectNoConsoleErrors(errors)
})