<template>
  <aside class="auth-aside">
    <div class="aside-top">
      <router-link to="/" class="auth-brand"><span class="brand-glyph">TY</span><span>{{ localeStore.ll('TUYUN', '图云智库') }}</span></router-link>
      <span class="aside-code">{{ mode === 'login' ? 'ACCESS / 01' : 'JOIN / 02' }}</span>
    </div>
    <div class="aside-visual" aria-hidden="true">
      <div class="visual-word">VISUAL<br /><em>ARCHIVE</em></div>
      <div class="visual-circle circle-one"></div>
      <div class="visual-circle circle-two"></div>
      <div class="visual-square square-one"></div>
      <div class="visual-square square-two"></div>
      <svg viewBox="0 0 560 440" fill="none">
        <path d="M36 358C99 246 191 158 314 112C390 84 459 73 524 76" stroke="currentColor" />
        <path d="M50 399C116 294 205 213 323 171C396 145 459 135 519 138" stroke="currentColor" stroke-dasharray="5 8" />
        <circle cx="142" cy="162" r="54" stroke="currentColor" />
        <rect x="338" y="226" width="118" height="118" stroke="currentColor" transform="rotate(45 397 285)" />
      </svg>
    </div>
    <div class="aside-copy">
      <p class="aside-kicker">{{ mode === 'login' ? localeStore.ll('Welcome back', '欢迎回来') : localeStore.ll('Start a visual archive', '建立视觉档案') }}</p>
      <h2>{{ mode === 'login' ? localeStore.ll('Return to your archive workspace.', '回到你的视觉工作台。') : localeStore.ll('Give every asset a working order.', '让每一份素材都有秩序。') }}</h2>
      <p class="aside-text">{{ mode === 'login' ? localeStore.ll('Search, save, collaborate and review in one clear workflow.', '检索、收藏、协作、审核与策展，都在同一个清晰的工作流里。') : localeStore.ll('Create an account to upload assets, join team spaces and use image search.', '创建账号后即可上传素材、加入团队空间，并使用图像检索能力。') }}</p>
    </div>
    <div class="aside-foot"><span>TUYUN / VISUAL ARCHIVE STUDIO</span><span>LOCAL ENV · 2026</span></div>
  </aside>
</template>

<script setup lang="ts">
import { useLocaleStore } from '@/stores/useLocaleStore'

defineProps<{ mode: 'login' | 'register' }>()
const localeStore = useLocaleStore()
</script>

<style scoped>
.auth-aside{position:relative;display:flex;min-height:100vh;overflow:hidden;flex-direction:column;padding:40px clamp(28px,5vw,74px);color:var(--ty-surface);background:var(--ty-ink)}.aside-top,.aside-foot{position:relative;z-index:2;display:flex;justify-content:space-between;gap:20px}.auth-brand{display:flex;align-items:center;gap:13px;color:var(--ty-surface);font-size:17px;font-weight:600;letter-spacing:-.03em}.brand-glyph{display:grid;width:34px;height:34px;color:var(--ty-ink);font-size:10px;font-weight:800;background:var(--ty-surface);place-items:center}.aside-code,.aside-foot{color:rgba(255,255,255,.38);font-size:8px;font-weight:700;letter-spacing:.16em;text-transform:uppercase}.aside-visual{position:absolute;z-index:1;top:50%;right:-4%;width:64%;height:66%;color:rgba(255,255,255,.22);transform:translateY(-51%)}.aside-visual svg{width:100%;height:100%;stroke-width:1}.visual-word{position:absolute;z-index:1;top:47%;right:4%;color:rgba(255,255,255,.1);font-size:clamp(48px,6.3vw,104px);font-weight:700;letter-spacing:-.08em;line-height:.78;text-align:right}.visual-word em{font-family:var(--ty-font-serif);font-style:italic;font-weight:400}.visual-circle,.visual-square{position:absolute;z-index:2;border:1px solid rgba(255,255,255,.28)}.circle-one{top:18%;left:4%;width:108px;height:108px;border-radius:50%}.circle-two{right:9%;bottom:14%;width:56px;height:56px;border-radius:50%}.square-one{top:22%;right:24%;width:42px;height:42px;transform:rotate(18deg)}.square-two{right:12%;bottom:31%;width:82px;height:82px;transform:rotate(36deg)}.aside-copy{position:relative;z-index:2;margin-top:auto;padding-top:30vh}.aside-kicker{margin:0 0 18px;color:rgba(255,255,255,.46);font-size:9px;font-weight:700;letter-spacing:.16em;text-transform:uppercase}.aside-copy h2{max-width:640px;margin:0;font-size:clamp(40px,4.5vw,76px);font-weight:500;letter-spacing:-.055em;line-height:.96}.aside-text{max-width:420px;margin:24px 0 0;color:rgba(255,255,255,.48);font-size:12px;line-height:1.9}.aside-foot{padding-top:48px;border-top:1px solid rgba(255,255,255,.14)}@media(max-width:980px){.auth-aside{min-height:440px;padding:28px 24px}.aside-visual{opacity:.8;width:58%}.aside-copy{padding-top:140px}.aside-copy h2{font-size:44px}.aside-foot{padding-top:26px}}@media(max-width:620px){.auth-aside{min-height:340px}.aside-visual{width:80%;opacity:.55}.aside-copy{padding-top:100px}.aside-copy h2{font-size:34px}.aside-text,.aside-foot span:last-child{display:none}.aside-foot{padding-top:20px}}
</style>