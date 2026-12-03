<template>
  <div v-if="loading" class="gallery-grid gallery-grid--loading" aria-label="Loading images">
    <div v-for="item in skeletonCount" :key="item" class="gallery-skeleton">
      <span class="skeleton-image"></span>
      <span class="skeleton-title"></span>
      <span class="skeleton-meta"></span>
    </div>
  </div>
  <div v-else-if="dataList.length" class="gallery-grid" :class="{ 'is-compact': compact }">
    <GalleryCard
      v-for="(picture, index) in dataList"
      :key="picture.id"
      :picture="picture"
      :index="index"
      :match="matchMap?.[String(picture.id)]"
      :show-status="showStatus"
      :show-review-actions="showReviewActions"
      :variant="compact ? 'compact' : 'grid'"
      @view-review="(item) => emit('viewReview', item)"
      @edit-picture="(item) => emit('editPicture', item)"
    />
  </div>
  <div v-else class="gallery-empty">
    <span class="empty-mark" aria-hidden="true">∅</span>
    <strong>{{ localeStore.ll('No images found', '没有找到图片') }}</strong>
    <p>{{ localeStore.ll('Try another keyword, remove a filter, or use a broader visual description.', '请尝试其他关键词、取消部分筛选，或使用更宽泛的画面描述。') }}</p>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import GalleryCard from '@/components/gallery/GalleryCard.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'

const props = withDefaults(
  defineProps<{
    dataList: API.PictureVO[]
    loading: boolean
    showStatus?: boolean
    showReviewActions?: boolean
    matchMap?: Record<string, API.PictureMatchVO>
    compact?: boolean
  }>(),
  {
    showStatus: false,
    showReviewActions: false,
    matchMap: () => ({}),
    compact: false,
  },
)

const emit = defineEmits<{
  viewReview: [picture: API.PictureVO]
  editPicture: [picture: API.PictureVO]
}>()

const localeStore = useLocaleStore()
const skeletonCount = computed(() => props.compact ? 6 : 8)
</script>

<style scoped>
.gallery-grid {
  display: grid;
  min-width: 0;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 44px 24px;
}

.gallery-grid.is-compact {
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 32px 20px;
}

.gallery-grid > * {
  min-width: 0;
}

.gallery-skeleton {
  min-width: 0;
}

.gallery-skeleton span {
  display: block;
  background: linear-gradient(100deg, #ededed 20%, #f5f5f5 43%, #ededed 66%);
  background-size: 240% 100%;
  animation: archive-skeleton 1.45s ease-in-out infinite;
}

.skeleton-image {
  aspect-ratio: 4 / 3;
  border-radius: 3px;
}

.skeleton-title {
  width: 58%;
  height: 12px;
  margin-top: 14px;
  border-radius: 3px;
}

.skeleton-meta {
  width: 36%;
  height: 8px;
  margin-top: 9px;
  border-radius: 3px;
}

.gallery-empty {
  display: flex;
  min-height: 330px;
  align-items: center;
  flex-direction: column;
  justify-content: center;
  padding: 60px 24px;
  border-radius: 16px;
  background: rgba(236, 233, 226, 0.58);
  text-align: center;
}

.empty-mark {
  display: inline-flex;
  width: 34px;
  height: 34px;
  align-items: center;
  justify-content: center;
  margin-bottom: 16px;
  color: var(--ty-muted);
  border: 1px solid rgba(17, 17, 15, 0.18);
  border-radius: 50%;
  font-family: var(--ty-font-serif);
  font-size: 16px;
  line-height: 1;
}

.gallery-empty strong {
  color: var(--ty-ink);
  font-size: 14px;
  font-weight: 600;
  line-height: 1.5;
}

.gallery-empty p {
  max-width: 390px;
  margin: 8px 0 0;
  color: var(--ty-muted);
  font-size: 11px;
  line-height: 1.7;
}

@keyframes archive-skeleton {
  0% {
    background-position: 100% 0;
  }
  100% {
    background-position: -100% 0;
  }
}

@media (max-width: 1100px) {
  .gallery-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 38px 18px;
  }
}

@media (max-width: 760px) {
  .gallery-grid,
  .gallery-grid.is-compact {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 30px 14px;
  }

  .gallery-empty {
    min-height: 280px;
    padding: 46px 20px;
  }
}

@media (max-width: 520px) {
  .gallery-grid,
  .gallery-grid.is-compact {
    grid-template-columns: minmax(0, 1fr);
    gap: 32px;
  }

  .gallery-empty {
    min-height: 250px;
  }
}
/* Keep partial result rows visually intentional instead of leaving a hard empty edge. */
.gallery-grid {
  display: flex;
  flex-wrap: wrap;
  align-items: flex-start;
  justify-content: center;
}

.gallery-grid > * {
  flex: 0 0 calc((100% - 72px) / 4);
}

.gallery-grid.is-compact > * {
  flex-basis: calc((100% - 40px) / 3);
}

@media (max-width: 1100px) {
  .gallery-grid > * {
    flex-basis: calc((100% - 36px) / 3);
  }
}

@media (max-width: 760px) {
  .gallery-grid > *,
  .gallery-grid.is-compact > * {
    flex-basis: calc((100% - 14px) / 2);
  }
}

@media (max-width: 520px) {
  .gallery-grid > *,
  .gallery-grid.is-compact > * {
    flex-basis: 100%;
  }
}
</style>
