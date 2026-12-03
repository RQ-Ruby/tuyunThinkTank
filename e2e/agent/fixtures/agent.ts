import { expect, type Page } from '@playwright/test'

export const liveEnabled = process.env.AGENT_E2E_LIVE === '1'
export const extendedEnabled = process.env.AGENT_E2E_EXTENDED === '1'
export const mutationEnabled = process.env.AGENT_E2E_ALLOW_MUTATION === '1'
export const account = (process.env.AGENT_E2E_ACCOUNT || '').trim()
export const password = (process.env.AGENT_E2E_PASSWORD || '').trim()
export const adminAccount = (process.env.AGENT_E2E_ADMIN_ACCOUNT || '').trim()
export const adminPassword = (process.env.AGENT_E2E_ADMIN_PASSWORD || '').trim()
export const hasUserCredentials = Boolean(account && password)
export const hasAdminCredentials = Boolean(adminAccount && adminPassword)

export function watchConsole(page: Page) {
  const errors: string[] = []
  page.on('console', (message) => {
    if (message.type() === 'error') errors.push(message.text())
  })
  page.on('pageerror', (error) => errors.push(error.message))
  return errors
}

export async function login(page: Page, userAccount = account, userPassword = password) {
  if (!userAccount || !userPassword) {
    throw new Error('缺少 Agent E2E 账号或密码')
  }
  await page.goto('/agent')
  const composer = page.locator('.composer-shell textarea')
  const accountInput = page.getByPlaceholder(/账号|Account/)
  await expect.poll(async () => {
    if (await accountInput.count()) return 'login'
    if (await composer.count()) return 'agent'
    return 'pending'
  }, { timeout: 20_000 }).not.toBe('pending')
  if (await composer.isVisible().catch(() => false)) return
  await accountInput.fill(userAccount)
  await page.getByPlaceholder(/密码|Password/).fill(userPassword)
  await page.getByRole('button', { name: /登录|Sign in/ }).click()
  await expect(page).toHaveURL(/\/agent/, { timeout: 20_000 })
  await expect(composer).toBeVisible({ timeout: 20_000 })
}

export async function startNewChat(page: Page) {
  const composer = page.getByTestId('agent-composer')
  const previousChatId = await composer.getAttribute('data-chat-id')
  const responsePromise = page.waitForResponse((response) => {
    const request = response.request()
    return request.method() === 'POST' && new URL(response.url()).pathname.endsWith('/api/agent/chat')
  }, { timeout: 20_000 })
  await page.locator('.new-chat-button').click()
  const response = await responsePromise
  expect(response.status(), `创建会话 HTTP ${response.status()}`).toBe(200)
  await expect.poll(async () => composer.getAttribute('data-chat-id'), { timeout: 10_000 }).not.toBe(previousChatId)
  await expect(composer).toBeVisible({ timeout: 10_000 })
  await expect(composer).toHaveValue('')
}

export async function sendAgentPrompt(page: Page, prompt: string) {
  const textarea = page.getByTestId('agent-composer')
  const sendButton = page.getByRole('button', { name: /发送消息|Send message/ })
  await textarea.fill(prompt)
  await expect(sendButton).toBeEnabled()
  const responsePromise = page.waitForResponse((response) => {
    const request = response.request()
    return request.method() === 'POST' && /\/api\/agent\/chat\/\d+\/turn$/.test(new URL(response.url()).pathname)
  }, { timeout: 20_000 })
  await page.getByRole('button', { name: /发送消息|Send message/ }).click()
  const response = await responsePromise
  expect(response.status(), `启动轮次 HTTP ${response.status()}`).toBe(200)
}

export async function waitForRunningAgent(page: Page) {
  await expect(page.getByRole('button', { name: /停止|Stop/ })).toBeVisible({ timeout: 20_000 })
}

export async function waitForAgentIdle(page: Page) {
  await expect(page.getByRole('button', { name: /停止|Stop/ })).toHaveCount(0, { timeout: 240_000 })
}

export async function expectNoConsoleErrors(errors: string[]) {
  expect(errors, `浏览器控制台错误：${errors.join(' | ')}`).toEqual([])
}

export async function deleteActiveConversation(page: Page) {
  if (page.isClosed()) return
  try {
    const items = page.locator('.conversation-item:not(.empty)')
    if (await items.count() === 0) return
    const active = page.locator('.conversation-item.active')
    const title = await active.locator('.conversation-copy strong').innerText()
    await active.locator('.conversation-delete').click()
    await page.getByRole('button', { name: /删 除|Delete/ }).last().click()
    await expect(page.getByText(title, { exact: true })).toHaveCount(0, { timeout: 15_000 })
  } catch {
    // 清理失败不能覆盖真正的测试失败或超时信息。
  }
}