import { test, expect } from '@playwright/test'
import {
  hasUserCredentials,
  login,
  watchConsole,
  expectNoConsoleErrors,
} from '../fixtures/agent'

test('@deploy @smoke 首页首屏、图库入口和页面健康', async ({ page }) => {
  const errors = watchConsole(page)
  await page.goto('/')
  await expect(page).toHaveTitle(/TUYUN/i)
  await expect(page.getByRole('heading', { name: /每张图片|Every image/ })).toBeVisible()
  await expect(page.getByRole('link', { name: /图库|Explore/ }).first()).toBeVisible()

  await page.goto('/explore?mode=keyword&page=1')
  await expect(page.getByRole('heading', { name: /公共图库|Public library/ })).toBeVisible()
  await expect(page.getByRole('tab', { name: /关键词检索|Keyword search/ })).toBeVisible()
  await expect(page.getByRole('searchbox')).toBeVisible()
  await expectNoConsoleErrors(errors)
})

test('@deploy @smoke 未登录进入图片助手会跳转登录', async ({ page }) => {
  await page.goto('/agent')
  await expect(page).toHaveURL(/\/user\/login\?redirect=.*agent/)
  await expect(page.getByRole('heading', { name: /登录|Sign in/ })).toBeVisible()
})

test('@deploy @smoke 登录后图片助手首屏可操作', async ({ page }) => {
  test.skip(!hasUserCredentials, '未配置 Agent E2E 账号，跳过登录首屏检查')
  const errors = watchConsole(page)
  await login(page)
  await expect(page.getByRole('heading', { name: /图片助手|Image assistant/ })).toBeVisible()
  await expect(page.locator('.composer-shell textarea')).toBeVisible()
  await expect(page.locator('.mode-options').getByRole('button', { name: /智能调度|Auto/ })).toBeVisible()
  await expectNoConsoleErrors(errors)
})