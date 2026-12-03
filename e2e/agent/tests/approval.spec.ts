import { test, expect } from '@playwright/test'
import { hasAdminCredentials, adminAccount, adminPassword, login } from '../fixtures/agent'

test('@deploy @admin 管理员审批入口和状态筛选可操作', async ({ page }) => {
  test.skip(!hasAdminCredentials, '配置 AGENT_E2E_ADMIN_ACCOUNT 和 AGENT_E2E_ADMIN_PASSWORD 后运行')
  await login(page, adminAccount, adminPassword)
  await page.goto('/admin/pictureManage?reviewStatus=0')
  await expect(page.getByRole('heading', { name: /内容与审核|Content and review/ })).toBeVisible()
  await expect(page.locator('.review-launchpad')).toBeVisible()
  await expect(page.locator('.review-status-strip')).toBeVisible()
  await expect(page.locator('.review-status-strip button').filter({ hasText: /待审核|Pending/ }).first()).toBeVisible()

  const firstWorkflow = page.locator('.picture-table tbody tr').first().getByRole('button', { name: /审批流程|Approval workflow/ })
  if (await firstWorkflow.count()) {
    await firstWorkflow.click()
    await expect(page.locator('.ant-drawer-content')).toBeVisible()
    await expect(page.locator('.ant-drawer-content')).toContainText(/审批流程|Approval workflow/)
  }
})