<template>
  <div v-if="loading" class="gallery-grid gallery-grid--loading">
    <div v-for="item in 8" :key="item" class="gallery-skeleton">
      <span></span><i></i><i></i>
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
  <TyEmptyState v-else :title="localeStore.ll('No assets here yet', '这里还没有作品')" :description="localeStore.ll('Assets appear here with their full, searchable context once they enter the archive.', '当素材进入图库后，它们会以完整、可检索的方式出现在这里。')" />
</template>

<script setup lang="ts">
import GalleryCard from '@/components/gallery/GalleryCard.vue'
import TyEmptyState from '@/components/common/TyEmptyState.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()

withDefaults(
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
</script>

<style scoped>
.gallery-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:38px 22px}.gallery-grid.is-compact{grid-template-columns:repeat(3,minmax(0,1fr));gap:28px 18px}.gallery-skeleton span,.gallery-skeleton i{display:block;background:linear-gradient(90deg,var(--ty-paper-deep),var(--ty-surface),var(--ty-paper-deep));background-size:200% 100%;animation:ty-skeleton 1.4s ease infinite}.gallery-skeleton span{aspect-ratio:4/3}.gallery-skeleton i{width:72%;height:11px;margin-top:12px}.gallery-skeleton i:last-child{width:48%;height:8px;margin-top:8px}@keyframes ty-skeleton{0%{background-position:100% 0}100%{background-position:-100% 0}}@media(max-width:1100px){.gallery-grid{grid-template-columns:repeat(3,minmax(0,1fr))}}@media(max-width:760px){.gallery-grid,.gallery-grid.is-compact{grid-template-columns:repeat(2,minmax(0,1fr));gap:26px 14px}}@media(max-width:480px){.gallery-grid,.gallery-grid.is-compact{grid-template-columns:1fr}}
</style>
