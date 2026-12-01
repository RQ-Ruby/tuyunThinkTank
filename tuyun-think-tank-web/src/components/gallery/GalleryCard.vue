<template>
  <article
    class="asset-card"
    :class="'asset-card--' + variant"
    :style="{ '--reveal-order': revealOrder }"
    role="link"
    :tabindex="picture.id ? 0 : -1"
    :aria-label="ariaLabel"
    @click="open"
    @keydown.enter="open"
    @keydown.space.prevent="open"
  >
    <div class="asset-media">
      <img :src="picture.thumbnailUrl ?? picture.url" :alt="ariaLabel" loading="lazy" />
      <span v-if="statusLabel" class="status-label" :class="statusClass">{{ statusLabel }}</span>
      <span v-if="matchScore" class="match-score">{{ matchScore }}</span>
      <div class="asset-overlay" aria-hidden="true">
        <span>{{ localeStore.ll('Open image', '查看图片') }}</span>
        <span>↗</span>
      </div>
    </div>

    <div class="asset-copy">
      <div class="asset-title-row">
        <h3>{{ displayName }}</h3>
        <span class="asset-format">{{ picture.picFormat?.toUpperCase() || 'IMAGE' }}</span>
      </div>

      <div class="asset-meta">
        <span>{{ localeStore.entity(picture.category) || localeStore.ll('Uncategorised', '未分类') }}</span>
        <template v-if="authorName">
          <span class="meta-separator" aria-hidden="true">·</span>
          <span>{{ authorName }}</span>
        </template>
      </div>

      <p v-if="matchReason" class="match-reason">
        <span class="match-dot" aria-hidden="true"></span>
        <span>{{ matchReason }}</span>
      </p>

      <div class="asset-bottom">
        <span v-if="tagText" class="tag-line">{{ tagText }}</span>
        <span v-else class="tag-line">{{ localeStore.ll('Public collection', '公共图库') }}</span>

        <div v-if="showReviewActions" class="card-actions" @click.stop>
          <button type="button" @click="emit('viewReview', picture)">{{ localeStore.ll('Review', '审批进度') }}</button>
          <button v-if="picture.reviewStatus === 2 || picture.reviewStatus === 3" type="button" @click="emit('editPicture', picture)">{{ localeStore.ll('Edit', '修改') }}</button>
        </div>
        <span v-else class="view-cue" aria-hidden="true">
          <span>{{ localeStore.ll('View', '查看') }}</span>
          <span>↗</span>
        </span>
      </div>
    </div>
  </article>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { useLocaleStore } from '@/stores/useLocaleStore'

const props = withDefaults(defineProps<{
  picture: API.PictureVO
  index?: number
  match?: API.PictureMatchVO
  showStatus?: boolean
  showReviewActions?: boolean
  variant?: 'grid' | 'editorial' | 'compact'
}>(), {
  index: 0,
  match: undefined,
  showStatus: false,
  showReviewActions: false,
  variant: 'grid',
})

const emit = defineEmits<{ viewReview: [picture: API.PictureVO]; editPicture: [picture: API.PictureVO] }>()
const router = useRouter()
const localeStore = useLocaleStore()

const revealOrder = computed(() => Math.min(props.index, 11))
const displayName = computed(() => localeStore.entity(props.picture.name) || localeStore.ll('Untitled image', '未命名图片'))
const authorName = computed(() => props.picture.user?.userName || '')
const ariaLabel = computed(() => `${localeStore.ll('Open image', '查看图片')}: ${displayName.value}`)
const tagText = computed(() => (props.picture.tags ?? [])
  .slice(0, 3)
  .map((tag) => localeStore.entity(tag))
  .filter(Boolean)
  .join(' · '))

const statusLabel = computed(() => {
  if (!props.showStatus) return ''
  if (props.picture.isDraft === 1) return localeStore.ll('Draft', '草稿')
  if (props.picture.reviewStatus === 0) return localeStore.ll('In Review', '待审核')
  if (props.picture.reviewStatus === 2) return localeStore.ll('Rejected', '已拒绝')
  if (props.picture.reviewStatus === 3) return localeStore.ll('Returned', '退回修改')
  if (props.picture.reviewStatus === 1) return localeStore.ll('Published', '已发布')
  return ''
})

const statusClass = computed(() => {
  if (props.picture.reviewStatus === 2) return 'is-rejected'
  if (props.picture.reviewStatus === 3) return 'is-returned'
  if (props.picture.reviewStatus === 1) return 'is-published'
  return 'is-pending'
})

const matchScore = computed(() => {
  const raw = props.match?.score ?? props.match?.similarity
  if (raw === undefined || raw === null) return ''
  const score = Number(raw)
  if (!Number.isFinite(score) || score <= 0) return ''
  return score <= 1 ? `${Math.round(score * 100)}%` : `${Math.round(score)}`
})

const matchReason = computed(() => {
  const match = props.match
  if (!match) return ''
  const rawReason = match.matchReason || match.reason || match.highlight || ''
  const genericReasons = new Set(['Curated', '图库精选'])
  if (rawReason && !genericReasons.has(rawReason)) return localeStore.entity(rawReason)
  if (match.sharedTags?.length) {
    return localeStore.ll('Shared tags: ', '共同标签：') + match.sharedTags.map((tag) => localeStore.entity(tag)).join(localeStore.ll(', ', '、'))
  }
  return matchScore.value ? localeStore.ll('Close visual match', '视觉内容接近') : ''
})

const open = () => {
  if (props.picture.id) void router.push('/picture/' + props.picture.id)
}
</script>

<style scoped>
.asset-card {
  position: relative;
  min-width: 0;
  color: var(--ty-ink);
  cursor: pointer;
  animation: asset-enter 0.56s cubic-bezier(0.2, 0.7, 0.2, 1) both;
  animation-delay: calc(var(--reveal-order, 0) * 34ms);
}

.asset-card:focus-visible {
  outline: 1px solid var(--ty-ink);
  outline-offset: 6px;
}

.asset-media {
  position: relative;
  overflow: hidden;
  aspect-ratio: 4 / 3;
  border-radius: 3px;
  background: #ddd9d1;
}

.asset-media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: grayscale(0.2) saturate(0.72) contrast(0.98);
  transition: transform 0.75s cubic-bezier(0.2, 0.7, 0.2, 1), filter 0.4s ease;
}

.asset-card:hover .asset-media img,
.asset-card:focus-visible .asset-media img {
  transform: scale(1.025);
  filter: grayscale(0) saturate(0.82) contrast(1);
}

.asset-overlay {
  position: absolute;
  right: 15px;
  bottom: 14px;
  left: 15px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 10px 0 0;
  color: #fff;
  font-size: 10px;
  font-weight: 650;
  line-height: 1.4;
  opacity: 0;
  transform: translateY(7px);
  transition: opacity 0.28s ease, transform 0.28s ease;
  text-shadow: 0 1px 18px rgba(0, 0, 0, 0.42);
}

.asset-overlay::before {
  position: absolute;
  z-index: -1;
  right: -15px;
  bottom: -14px;
  left: -15px;
  height: 92px;
  background: linear-gradient(180deg, transparent, rgba(0, 0, 0, 0.34));
  content: '';
  pointer-events: none;
}

.asset-card:hover .asset-overlay,
.asset-card:focus-visible .asset-overlay {
  opacity: 1;
  transform: translateY(0);
}

.status-label,
.match-score {
  position: absolute;
  z-index: 1;
  top: 13px;
  padding: 5px 8px;
  color: #fff;
  border-radius: 4px;
  background: rgba(17, 17, 15, 0.7);
  font-size: 8px;
  font-weight: 650;
  letter-spacing: 0.04em;
  line-height: 1;
  backdrop-filter: blur(8px);
}

.status-label {
  left: 13px;
}

.status-label.is-rejected {
  background: rgba(105, 51, 45, 0.8);
}

.status-label.is-returned,
.status-label.is-pending {
  background: rgba(54, 50, 43, 0.72);
}

.match-score {
  right: 13px;
}

.asset-copy {
  padding: 14px 1px 0;
}

.asset-title-row {
  display: flex;
  min-width: 0;
  align-items: baseline;
  justify-content: space-between;
  gap: 14px;
}

.asset-title-row h3 {
  min-width: 0;
  margin: 0;
  overflow: hidden;
  color: var(--ty-ink);
  font-size: 15px;
  font-weight: 560;
  letter-spacing: -0.025em;
  line-height: 1.45;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.asset-format {
  flex: none;
  color: var(--ty-muted-light);
  font-size: 8px;
  font-weight: 650;
  letter-spacing: 0.06em;
  line-height: 1.4;
}

.asset-meta {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 7px;
  margin-top: 6px;
  overflow: hidden;
  color: var(--ty-muted);
  font-size: 9px;
  line-height: 1.5;
  white-space: nowrap;
}

.asset-meta span {
  overflow: hidden;
  text-overflow: ellipsis;
}

.meta-separator {
  flex: none;
  color: var(--ty-muted-light);
}

.match-reason {
  display: flex;
  min-width: 0;
  align-items: flex-start;
  gap: 7px;
  margin: 9px 0 0;
  color: var(--ty-muted);
  font-size: 9px;
  line-height: 1.55;
}

.match-reason > span:last-child {
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.match-dot {
  width: 4px;
  height: 4px;
  flex: none;
  margin-top: 5px;
  border-radius: 50%;
  background: var(--ty-ink);
}

.asset-bottom {
  display: flex;
  min-width: 0;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-top: 12px;
}

.tag-line {
  min-width: 0;
  overflow: hidden;
  color: var(--ty-muted);
  font-size: 9px;
  line-height: 1.5;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.view-cue {
  display: inline-flex;
  flex: none;
  align-items: center;
  gap: 4px;
  color: var(--ty-muted);
  font-size: 9px;
  font-weight: 600;
  line-height: 1.4;
  transition: color 0.2s ease, transform 0.2s ease;
}

.asset-card:hover .view-cue {
  color: var(--ty-ink);
  transform: translate(2px, -2px);
}

.card-actions {
  display: flex;
  flex: none;
  gap: 12px;
}

.card-actions button {
  padding: 0;
  color: var(--ty-ink);
  border: 0;
  background: transparent;
  font-size: 9px;
  font-weight: 650;
  line-height: 1.5;
  cursor: pointer;
}

.card-actions button:hover {
  opacity: 0.55;
}

.asset-card--compact .asset-copy,
.asset-card--editorial .asset-copy {
  padding-top: 11px;
}

.asset-card--compact .asset-title-row h3 {
  font-size: 13px;
}

.asset-card--compact .match-reason {
  display: none;
}

@keyframes asset-enter {
  from {
    opacity: 0;
    transform: translateY(12px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (max-width: 760px) {
  .asset-overlay {
    display: none;
  }

  .asset-media img {
    filter: grayscale(0.08) saturate(0.78);
  }

  .asset-copy {
    padding-top: 11px;
  }

  .asset-title-row h3 {
    font-size: 14px;
  }

  .asset-bottom {
    margin-top: 9px;
  }
}

@media (max-width: 520px) {
  .asset-media {
    aspect-ratio: 1.32 / 1;
  }

  .asset-title-row h3 {
    font-size: 16px;
  }
}
</style>
