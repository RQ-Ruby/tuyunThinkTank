<template>
  <div class="explore-page ty-page flow-page">
    <PageFlowBackground variant="gallery" />
    <div class="explore-container ty-container">
      <TyPageHeader
        kicker="TUYUN public collection"
        :title="localeStore.ll('Public library', '公共图库')"
        :description="localeStore.ll('Search public images by keyword, visual description, or a reference image.', '按关键词、画面描述或参考图查找公共图片。')"
      >
        <template #aside>
          <nav class="archive-shortcuts" :aria-label="localeStore.ll('Archive shortcuts', '图库快捷入口')">
            <router-link to="/tag-explore">
              <span>{{ localeStore.ll('Browse by theme', '按主题浏览') }}</span>
              <span class="link-arrow" aria-hidden="true">↗</span>
            </router-link>
            <router-link to="/agent">
              <span>{{ localeStore.ll('Search with Curator', '通过策展助手找图') }}</span>
              <span class="link-arrow" aria-hidden="true">↗</span>
            </router-link>
          </nav>
        </template>
      </TyPageHeader>

      <ArchiveExplorer class="flow-content" />
    </div>
  </div>
</template>

<script setup lang="ts">
import ArchiveExplorer from '@/components/gallery/ArchiveExplorer.vue'
import PageFlowBackground from '@/components/common/PageFlowBackground.vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()
</script>

<style scoped>
.explore-page {
  padding-bottom: clamp(52px, 6vw, 88px);
}

.explore-container {
  max-width: 1440px;
}

.archive-shortcuts {
  display: flex;
  flex-wrap: wrap;
  justify-content: flex-end;
  gap: 12px 24px;
}

.archive-shortcuts a {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: var(--ty-ink);
  font-size: 11px;
  font-weight: 650;
  line-height: 1.5;
  transition: opacity 0.2s ease;
}

.archive-shortcuts a:hover {
  opacity: 0.55;
}

.link-arrow {
  font-size: 14px;
  font-weight: 400;
  transition: transform 0.25s ease;
}

.archive-shortcuts a:hover .link-arrow {
  transform: translate(2px, -2px);
}

@media (max-width: 900px) {
  .archive-shortcuts {
    justify-content: flex-start;
  }
}
</style>
