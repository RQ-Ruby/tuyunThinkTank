<template>
  <div class="auth-page">
    <AuthAside mode="login" />
    <main class="auth-main">
      <div class="auth-main-top">
        <router-link to="/">{{ localeStore.ll('Back to home', '返回首页') }} <span>↗</span></router-link>
        <LocaleSwitch />
        <span>{{ localeStore.ll('No account?', '没有账号？') }}<router-link to="/user/register">{{ localeStore.ll('Create one', '创建账号') }}</router-link></span>
      </div>

      <div class="auth-form-shell">
        <span class="ty-kicker">Member access</span>
        <h1>{{ localeStore.ll('Sign in to TUYUN', '登录图云') }}</h1>
        <p class="auth-subtitle">{{ localeStore.ll('Continue to the archive, workspaces and review tasks.', '继续浏览、收藏、管理空间并进入你的审核工作台。') }}</p>

        <a-form class="auth-form" :model="formState" @finish="handleSubmit" autocomplete="off">
          <a-form-item name="userAccount" :rules="[{ required: true, message: localeStore.ll('Enter your account', '请输入账号') }]">
            <a-input v-model:value="formState.userAccount" :placeholder="localeStore.ll('Account', '账号')">
              <template #prefix><UserOutlined /></template>
            </a-input>
          </a-form-item>
          <a-form-item name="userPassword" :rules="[{ required: true, message: localeStore.ll('Enter your password', '请输入密码') }]">
            <a-input-password v-model:value="formState.userPassword" :placeholder="localeStore.ll('Password', '密码')">
              <template #prefix><LockOutlined /></template>
            </a-input-password>
          </a-form-item>
          <button class="submit-button" type="submit" :disabled="loading">
            {{ loading ? localeStore.ll('Signing in…', '正在进入…') : localeStore.ll('Enter TUYUN', '进入图云') }} <span>→</span>
          </button>
        </a-form>

        <p class="privacy-note">{{ localeStore.ll('You are signing in to the local test environment.', '登录即表示你正在访问本地测试环境。') }}</p>
      </div>

      <div class="auth-footer"><span>© 2026 TUYUN THINK TANK</span><span>VISUAL INTELLIGENCE STUDIO</span></div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { LockOutlined, UserOutlined } from '@ant-design/icons-vue'
import AuthAside from '@/components/auth/AuthAside.vue'
import LocaleSwitch from '@/components/layout/LocaleSwitch.vue'
import { userLoginUsingPost } from '@/api/userController'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { useLocaleStore } from '@/stores/useLocaleStore'

const route = useRoute()
const router = useRouter()
const loginUserStore = useLoginUserStore()
const localeStore = useLocaleStore()
const loading = ref(false)
const initialAccount = typeof route.query.account === 'string' ? route.query.account : ''
const formState = reactive<API.UserLoginRequest>({ userAccount: initialAccount, userPassword: '' })
const handleSubmit = async (values: API.UserLoginRequest) => {
  loading.value = true
  try {
    const res = await userLoginUsingPost(values)
    if (res.data.code === 0 && res.data.data) {
      await loginUserStore.fetchLoginUser()
      message.success(localeStore.ll('Welcome back, ', '欢迎回来，') + (res.data.data.userName || res.data.data.userAccount))
      const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
      await router.replace(redirect.startsWith('/') ? redirect : '/')
    } else {
      message.error(localeStore.ll('Sign-in failed: ', '登录失败：') + res.data.message)
    }
  } catch (error: any) {
    message.error(localeStore.ll('Sign-in error: ', '登录异常：') + (error?.message || localeStore.ll('Please try again later', '请稍后重试')))
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page{display:grid;grid-template-columns:minmax(420px,.92fr) minmax(520px,1.08fr);min-height:100vh;background:var(--ty-paper)}.auth-main{display:flex;min-height:100vh;flex-direction:column;padding:32px clamp(28px,6vw,90px)}.auth-main-top{display:flex;align-items:center;justify-content:space-between;gap:20px;color:var(--ty-muted);font-size:11px}.auth-main-top a{color:var(--ty-ink);font-weight:600}.auth-main-top span a{margin-left:5px;padding-bottom:2px;border-bottom:1px solid var(--ty-ink)}.auth-form-shell{width:min(100%,420px);margin:auto}.auth-form-shell h1{margin:14px 0 9px;font-size:clamp(30px,3vw,36px);font-weight:500;letter-spacing:-.035em;line-height:1.08}.auth-subtitle{max-width:350px;margin:0 0 30px;color:var(--ty-muted);font-size:13px;line-height:1.8}.auth-form :deep(.ant-input-affix-wrapper){height:42px;padding-inline:0;border:0!important;border-bottom:1px solid var(--ty-line-strong)!important;border-radius:0!important;background:transparent!important}.auth-form :deep(.ant-input-affix-wrapper-focused){border-bottom-color:var(--ty-ink)!important}.auth-form :deep(.ant-input-prefix){margin-right:10px;color:var(--ty-muted)}.auth-form :deep(.ant-input){font-size:13px;background:transparent!important}.auth-form :deep(.ant-form-item){margin-bottom:15px}.submit-button{display:flex;align-items:center;justify-content:space-between;width:100%;height:46px;margin-top:10px;padding:0 18px;color:var(--ty-surface);font-size:12px;font-weight:700;border:1px solid var(--ty-ink);background:var(--ty-ink);cursor:pointer;transition:background .25s ease}.submit-button:hover{background:var(--ty-ink-soft)}.submit-button:disabled{cursor:wait;opacity:.65}.submit-button span{font-size:17px;font-weight:400}.privacy-note{margin-top:20px;color:var(--ty-muted-light);font-size:9px;line-height:1.6}.auth-footer{display:flex;justify-content:space-between;gap:20px;margin-top:auto;padding-top:28px;color:var(--ty-muted-light);font-size:8px;letter-spacing:.13em;text-transform:uppercase}.auth-footer span:last-child{text-align:right}@media(max-width:980px){.auth-page{grid-template-columns:1fr}.auth-main{min-height:100vh;padding:26px 24px 30px}.auth-form-shell{margin:46px auto 0}.auth-footer{margin-top:58px}}@media(max-width:600px){.auth-main-top{align-items:center;flex-wrap:wrap;gap:10px 16px}.auth-main-top>span:last-child{margin-left:auto}.auth-form-shell{margin-top:36px}.auth-footer{flex-direction:column;gap:4px}.auth-footer span:last-child{text-align:left}}
</style>
