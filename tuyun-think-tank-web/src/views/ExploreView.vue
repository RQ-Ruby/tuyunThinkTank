<template>
  <div class="explore-page ty-page">
    <div class="explore-container ty-container">
      <header class="archive-intro">
        <div class="archive-intro__copy">
          <span class="archive-eyebrow">{{ localeStore.ll('TUYUN PUBLIC COLLECTION', '图云公共图库') }}</span>
          <h1>{{ localeStore.ll('Public library', '公共图库') }}</h1>
          <p>{{ localeStore.ll('Search public images by keyword, visual description, or a reference image.', '按关键词、画面描述或参考图查找公共图片。') }}</p>
        </div>

        <nav class="archive-intro__links" :aria-label="localeStore.ll('Archive shortcuts', '图库快捷入口')">
          <router-link to="/tag-explore">
            <span>{{ localeStore.ll('Browse by theme', '按主题浏览') }}</span>
            <span class="link-arrow" aria-hidden="true">↗</span>
          </router-link>
          <router-link to="/agent">
            <span>{{ localeStore.ll('Search with Curator', '通过策展助手找图') }}</span>
            <span class="link-arrow" aria-hidden="true">↗</span>
          </router-link>
        </nav>
      </header>

      <ArchiveExplorer />
    </div>
  </div>
</template>

<script setup lang="ts">
import ArchiveExplorer from '@/components/gallery/ArchiveExplorer.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()
</script>

<style scoped>
.explore-page {
  padding-bottom: clamp(64px, 7vw, 104px);
}

.explore-container {
  max-width: 1440px;
}

.archive-intro {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: end;
  gap: 48px;
  padding: 8px 2px clamp(28px, 3.2vw, 42px);
}

.archive-intro__copy {
  min-width: 0;
}

.archive-eyebrow {
  display: inline-block;
  color: var(--ty-muted);
  font-size: 10px;
  font-weight: 650;
  letter-spacing: 0.16em;
  line-height: 1.4;
}

.archive-intro h1 {
  margin: 13px 0 0;
  color: var(--ty-ink);
  font-family: var(--ty-font-display);
  font-size: clamp(28px, 2.4vw, 34px);
  font-weight: 520;
  letter-spacing: -0.045em;
  line-height: 1.08;
}

.archive-intro p {
  max-width: 620px;
  margin: 13px 0 0;
  color: var(--ty-muted);
  font-size: 13px;
  line-height: 1.7;
}

.archive-intro__links {
  display: flex;
  align-items: center;
  gap: 26px;
  padding-bottom: 3px;
}

.archive-intro__links a {
  display: inline-flex;
  align-items: center;
  gap: 7px;
  color: var(--ty-ink);
  font-size: 11px;
  font-weight: 650;
  line-height: 1.5;
  transition: opacity 0.2s ease;
}

.archive-intro__links a:hover {
  opacity: 0.55;
}

.link-arrow {
  font-size: 14px;
  font-weight: 400;
  transition: transform 0.25s ease;
}

.archive-intro__links a:hover .link-arrow {
  transform: translate(2px, -2px);
}

@media (max-width: 900px) {
  .archive-intro {
    grid-template-columns: 1fr;
    gap: 20px;
  }

  .archive-intro__links {
    padding-bottom: 0;
  }
}

@media (max-width: 560px) {
  .archive-intro {
    gap: 18px;
    padding-top: 0;
    padding-bottom: 24px;
  }

  .archive-intro h1 {
    font-size: 30px;
  }

  .archive-intro__links {
    flex-wrap: wrap;
    gap: 12px 22px;
  }
}
</style>
