import { test, expect } from '@playwright/test'
import { fileURLToPath } from 'node:url'
import {
  adminAccount,
  adminPassword,
  extendedEnabled,
  hasAdminCredentials,
  login,
  sendAgentPrompt,
  startNewChat,
  waitForAgentIdle,
  waitForRunningAgent,
} from '../fixtures/agent'

const galleryAsset = fileURLToPath(new URL('../../../tuyun-think-tank-web/public/gallery/19.jpg', import.meta.url))

test('@extended @live 裁切图片并保存草稿', async ({ page }) => {
  test.skip(!extendedEnabled || !hasAdminCredentials,
    '设置 AGENT_E2E_EXTENDED=1 并提供管理员 E2E 账号后运行')
  await login(page, adminAccount, adminPassword)
  await startNewChat(page)
  await sendAgentPrompt(page, '找一张公开的山景图，裁成 1:8 横向长图，自动保存为草稿并返回草稿编号和详情链接。')
  await waitForRunningAgent(page)
  await waitForAgentIdle(page)
  await expect(page.locator('.edit-preview-section')).toBeVisible()
  await expect(page.locator('.generated-image-link, .edit-preview-image-link').first()).toBeVisible()
  await expect(page.locator('.assistant-error')).toHaveCount(0)
})

test('@extended @live 生成图片并保存草稿', async ({ page }) => {
  test.skip(!extendedEnabled || !hasAdminCredentials,
    '设置 AGENT_E2E_EXTENDED=1 并提供管理员 E2E 账号后运行')
  await login(page, adminAccount, adminPassword)
  await startNewChat(page)
  await page.getByRole('button', { name: /标准创作|Standard/ }).click()
  await sendAgentPrompt(page, '生成一张黑白极简城市建筑摄影，强烈几何线条，正方形构图，并自动保存为草稿。')
  await waitForRunningAgent(page)
  await waitForAgentIdle(page)
  await expect(page.locator('.edit-preview-section')).toBeVisible()
  await expect(page.locator('.assistant-error')).toHaveCount(0)
})