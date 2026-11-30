/**
 * 全局权限校验
 * - 管理员路由权限校验
 * - 登录用户权限校验
 * - 路由拦截器
 * - 权限不足时跳转登录页并携带重定向路径
 */
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { message } from 'ant-design-vue'
import router from '@/router'

router.beforeEach(async (to) => {
  const loginUserStore = useLoginUserStore()
  const localeStore = useLocaleStore()
  const requiresAuth = to.matched.some((record) => record.meta.requiresAuth)
  const requiresAdmin =
    to.matched.some((record) => record.meta.requiresAdmin) || to.path.startsWith('/admin')

  if (requiresAuth || requiresAdmin) {
    try {
      await loginUserStore.fetchLoginUser()
    } catch {
      // The store is reset to guest state by fetchLoginUser.
    }
  }

  const loginUser = loginUserStore.loginUser

  if (requiresAuth && !loginUser.id) {
    message.warning(localeStore.ll('Sign in to continue', '请先登录'))
    return {
      path: '/user/login',
      query: { redirect: to.fullPath },
    }
  }

  if (requiresAdmin && loginUser.userRole !== 'admin') {
    message.error(localeStore.ll('You do not have access to this page', '没有权限'))
    return loginUser.id
      ? { path: '/' }
      : { path: '/user/login', query: { redirect: to.fullPath } }
  }

  return true
})
