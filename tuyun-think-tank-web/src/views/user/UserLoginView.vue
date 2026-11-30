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
            <a-input v-model:value="formState.userAccount" size="large" :placeholder="localeStore.ll('Account', '账号')">
              <template #prefix><UserOutlined /></template>
            </a-input>
          </a-form-item>
          <a-form-item name="userPassword" :rules="[{ required: true, message: localeStore.ll('Enter your password', '请输入密码') }]">
            <a-input-password v-model:value="formState.userPassword" size="large" :placeholder="localeStore.ll('Password', '密码')">
              <template #prefix><LockOutlined /></template>
            </a-input-password>
          </a-form-item>
          <button class="submit-button" type="submit" :disabled="loading">
            {{ loading ? localeStore.ll('Signing in…', '正在进入…') : localeStore.ll('Enter TUYUN', '进入图云') }} <span>→</span>
          </button>
        </a-form>

        <div class="demo-area">
          <div class="demo-label"><span>{{ localeStore.ll('Local demo accounts', '本地演示账号') }}</span><small>{{ localeStore.ll('Fill account and password', '选择后自动填入密码') }}</small></div>
          <div class="demo-list">
            <button type="button" @click="fillDemo('admin', demoPasswords.admin)">
              <span>01</span>{{ localeStore.ll('Administrator', '管理员') }}
            </button>
            <button type="button" @click="fillDemo('linxi', demoPasswords.creator)">
              <span>02</span>{{ localeStore.ll('Curator', '创作者') }}
            </button>
            <button type="button" @click="fillDemo('chenmo', demoPasswords.photographer)">
              <span>03</span>{{ localeStore.ll('Photographer', '摄影师') }}
            </button>
          </div>
        </div>

        <p class="privacy-note">{{ localeStore.ll('You are signing in to the local test environment.', '登录即表示你正在访问本地测试环境。演示密码只用于本项目。') }}</p>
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
const formState = reactive<API.UserLoginRequest>({ userAccount: '', userPassword: '' })
const demoPasswords = {
  admin: import.meta.env.VITE_DEMO_ADMIN_PASSWORD ?? '',
  creator: import.meta.env.VITE_DEMO_CREATOR_PASSWORD ?? '',
  photographer: import.meta.env.VITE_DEMO_PHOTOGRAPHER_PASSWORD ?? '',
}

const fillDemo = (account: string, password: string) => {
  formState.userAccount = account
  formState.userPassword = password
  if (!password) message.warning(localeStore.ll('Demo password is not configured in .env.local', '演示密码未配置，请在本地 .env.local 中设置'))
}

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
.auth-page{display:grid;grid-template-columns:minmax(420px,.92fr) minmax(520px,1.08fr);min-height:100vh;background:var(--ty-paper)}.auth-main{display:flex;min-height:100vh;flex-direction:column;padding:32px clamp(28px,6vw,90px)}.auth-main-top{display:flex;align-items:center;justify-content:space-between;gap:20px;color:var(--ty-muted);font-size:11px}.auth-main-top a{color:var(--ty-ink);font-weight:600}.auth-main-top span a{margin-left:5px;padding-bottom:2px;border-bottom:1px solid var(--ty-ink)}.auth-form-shell{width:min(100%,480px);margin:auto}.auth-form-shell h1{margin:14px 0 9px;font-size:clamp(36px,3.8vw,52px);font-weight:500;letter-spacing:-.055em;line-height:1.02}.auth-subtitle{max-width:350px;margin:0 0 30px;color:var(--ty-muted);font-size:13px;line-height:1.8}.auth-form :deep(.ant-input-affix-wrapper){height:56px;padding-inline:2px;border:0!important;border-bottom:1px solid var(--ty-line-strong)!important;border-radius:0!important;background:transparent!important}.auth-form :deep(.ant-input-affix-wrapper-focused){border-bottom-color:var(--ty-ink)!important}.auth-form :deep(.ant-input-prefix){margin-right:12px;color:var(--ty-muted)}.auth-form :deep(.ant-input){background:transparent!important}.auth-form :deep(.ant-form-item){margin-bottom:20px}.submit-button{display:flex;align-items:center;justify-content:space-between;width:100%;height:58px;margin-top:12px;padding:0 22px;color:var(--ty-surface);font-size:13px;font-weight:700;border:1px solid var(--ty-ink);background:var(--ty-ink);cursor:pointer;transition:background .25s ease}.submit-button:hover{background:var(--ty-ink-soft)}.submit-button:disabled{cursor:wait;opacity:.65}.submit-button span{font-size:20px;font-weight:400}.demo-area{margin-top:32px;padding-top:22px;border-top:1px solid var(--ty-line)}.demo-label{display:flex;justify-content:space-between;gap:12px;color:var(--ty-ink);font-size:11px;font-weight:700}.demo-label small{color:var(--ty-muted);font-size:10px;font-weight:400}.demo-list{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px;margin-top:14px}.demo-list button{display:flex;align-items:center;gap:7px;padding:10px;color:var(--ty-muted);font-size:11px;border:1px solid var(--ty-line);background:transparent;cursor:pointer}.demo-list button:hover{color:var(--ty-ink);border-color:var(--ty-line-strong);background:rgba(17,17,15,.02)}.demo-list span{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:9px;font-style:italic}.privacy-note{margin-top:20px;color:var(--ty-muted-light);font-size:9px;line-height:1.6}.auth-footer{display:flex;justify-content:space-between;gap:20px;margin-top:auto;padding-top:28px;color:var(--ty-muted-light);font-size:8px;letter-spacing:.13em;text-transform:uppercase}.auth-footer span:last-child{text-align:right}@media(max-width:980px){.auth-page{grid-template-columns:1fr}.auth-main{min-height:100vh;padding:26px 24px 30px}.auth-form-shell{margin:46px auto 0}.auth-footer{margin-top:58px}}@media(max-width:600px){.auth-main-top{align-items:center;flex-wrap:wrap;gap:10px 16px}.auth-main-top>span:last-child{margin-left:auto}.auth-form-shell{margin-top:36px}.demo-list{grid-template-columns:1fr}.demo-label{flex-direction:column;gap:3px}.auth-footer{flex-direction:column;gap:4px}.auth-footer span:last-child{text-align:left}}
</style>
