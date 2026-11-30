<template>
  <div class="auth-page">
    <AuthAside mode="register" />
    <main class="auth-main">
      <div class="auth-main-top">
        <router-link to="/">{{ localeStore.ll('Back to home', '返回首页') }} <span>↗</span></router-link>
        <LocaleSwitch />
        <span>{{ localeStore.ll('Already have an account?', '已有账号？') }}<router-link to="/user/login">{{ localeStore.ll('Sign in', '直接登录') }}</router-link></span>
      </div>
      <div class="auth-form-shell">
        <span class="ty-kicker">{{ localeStore.ll('Create account', '创建账号') }}</span>
        <h1>{{ localeStore.ll('Create your', '建立你的') }}<br />{{ localeStore.ll('TUYUN account.', '图云账号。') }}</h1>
        <p class="auth-subtitle">{{ localeStore.ll('For personal files, team workspaces, image search and review.', '用于个人素材管理、团队空间协作，以及图像检索与审批流程。') }}</p>

        <a-form class="auth-form" :model="formState" @finish="handleSubmit" autocomplete="off">
          <a-form-item name="userAccount" :rules="[{ required: true, message: localeStore.ll('Enter an account', '请输入账号') }, { min: 4, message: localeStore.ll('Use at least 4 characters', '账号至少 4 位') }]">
            <a-input v-model:value="formState.userAccount" size="large" :placeholder="localeStore.ll('Account', '账号')">
              <template #prefix><UserOutlined /></template>
            </a-input>
          </a-form-item>
          <a-form-item name="userPassword" :rules="[{ required: true, message: localeStore.ll('Enter a password', '请输入密码') }, { min: 8, message: localeStore.ll('Use at least 8 characters', '密码至少 8 位') }]">
            <a-input-password v-model:value="formState.userPassword" size="large" :placeholder="localeStore.ll('Password (8+ characters)', '密码，至少 8 位')">
              <template #prefix><LockOutlined /></template>
            </a-input-password>
          </a-form-item>
          <a-form-item name="checkPassword" :rules="[{ required: true, message: localeStore.ll('Confirm your password', '请再次输入密码') }]">
            <a-input-password v-model:value="formState.checkPassword" size="large" :placeholder="localeStore.ll('Confirm password', '确认密码')">
              <template #prefix><SafetyOutlined /></template>
            </a-input-password>
          </a-form-item>
          <button class="submit-button" type="submit" :disabled="loading">
            {{ loading ? localeStore.ll('Creating…', '正在创建…') : localeStore.ll('Create account', '创建账号') }} <span>→</span>
          </button>
        </a-form>

        <div class="register-notes">
          <div><span>01</span><p>{{ localeStore.ll('A personal workspace is created automatically.', '创建后自动获得个人空间。') }}</p></div>
          <div><span>02</span><p>{{ localeStore.ll('Team access is granted by a workspace administrator.', '团队协作由空间管理员邀请加入。') }}</p></div>
          <div><span>03</span><p>{{ localeStore.ll('Public publishing requires review.', '发布到公共图库需要经过内容审核。') }}</p></div>
        </div>
        <p class="privacy-note">{{ localeStore.ll('This is the local test environment.', '当前为本地个人测试环境，账号仅用于本项目管理与验收。') }}</p>
      </div>
      <div class="auth-footer"><span>© 2026 TUYUN THINK TANK</span><span>VISUAL ARCHIVE STUDIO</span></div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { LockOutlined, SafetyOutlined, UserOutlined } from '@ant-design/icons-vue'
import AuthAside from '@/components/auth/AuthAside.vue'
import LocaleSwitch from '@/components/layout/LocaleSwitch.vue'
import { userRegisterUsingPost } from '@/api/userController'
import { useLocaleStore } from '@/stores/useLocaleStore'

const router = useRouter()
const localeStore = useLocaleStore()
const loading = ref(false)
const formState = reactive<API.UserRegisterRequest>({ userAccount: '', userPassword: '', checkPassword: '' })

const handleSubmit = async () => {
  if (loading.value) return
  if (formState.userPassword !== formState.checkPassword) {
    message.error(localeStore.ll('Passwords do not match', '两次输入的密码不一致'))
    return
  }
  loading.value = true
  try {
    const res = await userRegisterUsingPost(formState)
    if (res.data.code === 0 && res.data.data) {
      message.success(localeStore.ll('Account created', '账号创建成功'))
      await router.replace({ path: '/user/login', query: { account: formState.userAccount } })
    } else {
      message.error(localeStore.ll('Registration failed: ', '注册失败：') + res.data.message)
    }
  } catch (error: any) {
    message.error(localeStore.ll('Registration error: ', '注册异常：') + (error?.message || localeStore.ll('Please try again later', '请稍后重试')))
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.auth-page{display:grid;grid-template-columns:minmax(420px,.92fr) minmax(520px,1.08fr);min-height:100vh;background:var(--ty-paper)}.auth-main{display:flex;min-height:100vh;flex-direction:column;padding:32px clamp(28px,6vw,90px)}.auth-main-top{display:flex;align-items:center;justify-content:space-between;gap:20px;color:var(--ty-muted);font-size:11px}.auth-main-top a{color:var(--ty-ink);font-weight:600}.auth-main-top span a{margin-left:5px;padding-bottom:2px;border-bottom:1px solid var(--ty-ink)}.auth-form-shell{width:min(100%,500px);margin:auto}.auth-form-shell h1{margin:14px 0 9px;font-size:clamp(34px,3.5vw,46px);font-weight:500;letter-spacing:-.055em;line-height:1.04}.auth-subtitle{max-width:380px;margin:0 0 26px;color:var(--ty-muted);font-size:13px;line-height:1.8}.auth-form :deep(.ant-input-affix-wrapper){height:54px;padding-inline:2px;border:0!important;border-bottom:1px solid var(--ty-line-strong)!important;border-radius:0!important;background:transparent!important}.auth-form :deep(.ant-input-affix-wrapper-focused){border-bottom-color:var(--ty-ink)!important}.auth-form :deep(.ant-input-prefix){margin-right:12px;color:var(--ty-muted)}.auth-form :deep(.ant-input){background:transparent!important}.auth-form :deep(.ant-form-item){margin-bottom:17px}.submit-button{display:flex;align-items:center;justify-content:space-between;width:100%;height:58px;margin-top:12px;padding:0 22px;color:var(--ty-surface);font-size:13px;font-weight:700;border:1px solid var(--ty-ink);background:var(--ty-ink);cursor:pointer;transition:background .25s ease}.submit-button:hover{background:var(--ty-ink-soft)}.submit-button:disabled{cursor:wait;opacity:.65}.submit-button span{font-size:20px;font-weight:400}.register-notes{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:12px;margin-top:30px;padding-top:24px;border-top:1px solid var(--ty-line)}.register-notes>div span{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:9px;font-style:italic}.register-notes p{margin:8px 0 0;color:var(--ty-muted);font-size:10px;line-height:1.6}.privacy-note{margin-top:22px;color:var(--ty-muted-light);font-size:9px;line-height:1.6}.auth-footer{display:flex;justify-content:space-between;gap:20px;margin-top:auto;padding-top:28px;color:var(--ty-muted-light);font-size:8px;letter-spacing:.13em;text-transform:uppercase}.auth-footer span:last-child{text-align:right}@media(max-width:980px){.auth-page{grid-template-columns:1fr}.auth-main{min-height:100vh;padding:26px 24px 30px}.auth-form-shell{margin:42px auto 0}.auth-footer{margin-top:54px}}@media(max-width:600px){.auth-main-top{align-items:center;flex-wrap:wrap;gap:10px 16px}.auth-main-top>span:last-child{margin-left:auto}.auth-form-shell{margin-top:32px}.register-notes{grid-template-columns:1fr}.auth-footer{flex-direction:column;gap:4px}.auth-footer span:last-child{text-align:left}}
</style>
