<template>
  <div class="not-found-page ty-page ty-container">
    <section class="not-found-shell">
      <div class="not-found-index" aria-hidden="true">404</div>
      <div class="not-found-copy">
        <span class="ty-kicker">Archive navigation</span>
        <h1>{{ localeStore.ll('This page is not in the archive.', '这个页面不在图库中。') }}</h1>
        <p>{{ localeStore.ll('The address may have changed, or the item may now live inside a workspace. Return to the public archive or start again from the home page.', '地址可能已经变化，或者内容现在位于某个工作空间。你可以返回公共图库，或者从首页重新开始。') }}</p>
        <div class="not-found-actions">
          <router-link class="primary-action" to="/">{{ localeStore.ll('Return home', '返回首页') }} <span>↗</span></router-link>
          <router-link to="/explore">{{ localeStore.ll('Browse the archive', '浏览公共图库') }} <span>→</span></router-link>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()
</script>

<style scoped>
.not-found-page{display:flex;align-items:center;min-height:calc(100vh - var(--ty-header-height) - 290px);padding-top:clamp(56px,8vw,110px);padding-bottom:clamp(72px,10vw,140px)}.not-found-shell{display:grid;grid-template-columns:minmax(120px,.32fr) minmax(0,1fr);gap:clamp(42px,9vw,140px);align-items:start;width:100%;padding-top:30px;border-top:1px solid var(--ty-line-strong)}.not-found-index{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:clamp(34px,4vw,48px);font-style:italic;letter-spacing:-.04em;line-height:1}.not-found-copy{max-width:720px}.not-found-copy h1{max-width:620px;margin:16px 0 20px;font-size:clamp(28px,3.2vw,42px);font-weight:450;letter-spacing:-.04em;line-height:1.14}.not-found-copy p{max-width:600px;margin:0;color:var(--ty-muted);font-size:13px;line-height:1.85}.not-found-actions{display:flex;flex-wrap:wrap;gap:14px 26px;margin-top:36px;padding-top:22px;border-top:1px solid var(--ty-line)}.not-found-actions a{display:inline-flex;align-items:center;gap:10px;padding-bottom:4px;color:var(--ty-ink);font-size:11px;font-weight:700;border-bottom:1px solid var(--ty-line-strong)}.not-found-actions a:hover{border-color:var(--ty-ink)}.not-found-actions span{font-size:14px;font-weight:400}.not-found-actions .primary-action{padding:10px 14px;color:var(--ty-surface);border:1px solid var(--ty-ink);background:var(--ty-ink);transition:color .2s ease,background .2s ease}.not-found-actions .primary-action:hover{color:var(--ty-ink);background:var(--ty-surface)}@media(max-width:700px){.not-found-page{align-items:flex-start;min-height:0}.not-found-shell{grid-template-columns:1fr;gap:28px;padding-top:24px}.not-found-copy h1{font-size:clamp(28px,8vw,36px)}}
</style>