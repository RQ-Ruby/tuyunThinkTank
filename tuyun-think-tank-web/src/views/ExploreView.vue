<template>
  <div class="explore-page ty-page ty-container">
    <TyPageHeader
      kicker="Public archive"
      :title="localeStore.ll('Explore the archive', '图库检索')"
      :description="localeStore.ll('Search the public visual archive by keyword, visual prompt or reference image. Private and team assets remain inside Spaces.', '按关键词、画面描述或参考图检索公共视觉资产。私有与团队素材仍然保留在空间中。')"
      :aside="localeStore.ll('Public discovery, separate from private workspaces.', '公共检索与私有空间分开管理。')"
    >
      <template #aside>
        <div class="explore-aside-links">
          <router-link to="/tag-explore">{{ localeStore.ll('Browse themes', '浏览主题') }} <span>↗</span></router-link>
          <router-link to="/agent">{{ localeStore.ll('Open AI Curator', '打开 AI 策展') }} <span>↗</span></router-link>
        </div>
      </template>
    </TyPageHeader>

    <ArchiveExplorer />
  </div>
</template>

<script setup lang="ts">
import ArchiveExplorer from '@/components/gallery/ArchiveExplorer.vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()
</script>

<style scoped>
.explore-page{padding-bottom:clamp(58px,7vw,96px)}.explore-aside-links{display:flex;flex-wrap:wrap;justify-content:flex-end;gap:16px 24px}.explore-aside-links a{display:inline-flex;align-items:center;gap:7px;padding-bottom:4px;color:var(--ty-ink);font-size:10px;font-weight:700;border-bottom:1px solid var(--ty-line-strong)}.explore-aside-links a:hover{border-color:var(--ty-ink)}.explore-aside-links span{font-size:14px;font-weight:400}@media(max-width:900px){.explore-aside-links{justify-content:flex-start}}
</style>
