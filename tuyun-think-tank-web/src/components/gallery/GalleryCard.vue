<template>
  <article class="asset-card" :class="'asset-card--' + variant" role="link" :tabindex="picture.id ? 0 : -1" :aria-label="localeStore.entity(picture.name) || localeStore.ll('Open asset', '查看素材')" @click="open" @keydown.enter="open" @keydown.space.prevent="open">
    <div class="asset-media" :style="{ aspectRatio: mediaRatio }">
      <img :src="picture.thumbnailUrl ?? picture.url" :alt="localeStore.entity(picture.name)" loading="lazy" />
      <div class="asset-wash"></div>
      <div class="asset-topline"><span>{{ String(index + 1).padStart(2, '0') }}</span><span>{{ localeStore.entity(picture.category) || localeStore.ll('Uncategorised', '未分类') }}</span></div>
      <div v-if="statusLabel" class="status-label" :class="statusClass">{{ statusLabel }}</div>
      <div class="asset-hover">
        <div class="asset-hover__title">{{ localeStore.entity(picture.name) }}</div>
        <div class="asset-hover__meta"><span>{{ picture.user?.userName || localeStore.ll('TUYUN contributor', '图云创作者') }}</span><span>{{ picture.picFormat?.toUpperCase() || 'IMAGE' }}</span></div>
      </div>
    </div>
    <div class="asset-copy">
      <div class="asset-meta"><span>{{ localeStore.entity(picture.category) || localeStore.ll('Visual asset', '视觉素材') }}</span><span>{{ picture.picFormat?.toUpperCase() || 'IMAGE' }}</span></div>
      <h3>{{ localeStore.entity(picture.name) }}</h3>
      <p v-if="!localeStore.isEnglish">{{ picture.introduction }}</p>
      <div v-if="matchInfo" class="match-line"><strong v-if="matchInfo.score">{{ matchInfo.score }}</strong><span>{{ matchInfo.reason }}</span></div>
      <div class="asset-footer">
        <div class="tags"><span v-for="tag in (picture.tags ?? []).slice(0, 3)" :key="tag">{{ localeStore.entity(tag) }}</span></div>
        <div v-if="showReviewActions" class="card-actions" @click.stop>
          <button type="button" @click="emit('viewReview', picture)">{{ localeStore.ll('Review', '审批进度') }}</button>
          <button v-if="picture.reviewStatus === 2 || picture.reviewStatus === 3" type="button" @click="emit('editPicture', picture)">{{ localeStore.ll('Edit', '修改') }}</button>
        </div>
        <span v-else class="asset-arrow" aria-hidden="true">↗</span>
      </div>
    </div>
  </article>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { useRouter } from 'vue-router'

const props = withDefaults(defineProps<{
  picture: API.PictureVO
  index?: number
  match?: API.PictureMatchVO
  showStatus?: boolean
  showReviewActions?: boolean
  variant?: 'grid' | 'editorial' | 'compact'
}>(), { index: 0, match: undefined, showStatus: false, showReviewActions: false, variant: 'grid' })

const emit = defineEmits<{ viewReview: [picture: API.PictureVO]; editPicture: [picture: API.PictureVO] }>()
const router = useRouter()
const localeStore = useLocaleStore()

const mediaRatio = computed(() => {
  const width = Number(props.picture.picWidth)
  const height = Number(props.picture.picHeight)
  if (!width || !height) return '4 / 3'
  const ratio = Math.min(1.5, Math.max(0.72, width / height))
  return String(ratio)
})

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

const matchInfo = computed(() => {
  const match = props.match
  if (!match) return null
  const reason = match.matchReason || match.reason || match.highlight || ''
  if (!reason && !match.score && !match.similarity) return null
  const raw = match.score ?? match.similarity
  const score = raw === undefined || raw === null || Number(raw) === 0 ? '' : Number(raw) <= 1 ? localeStore.ll('Similarity ', '相似度 ') + Math.round(Number(raw) * 100) + '%' : localeStore.ll('Match ', '匹配分 ') + Math.round(Number(raw))
  return { score, reason: localeStore.entity(reason) || (match.sharedTags?.length ? localeStore.ll('Shared tags: ', '共同标签：') + match.sharedTags.map((tag) => localeStore.entity(tag)).join(localeStore.ll(', ', '、')) : localeStore.ll('Close to the current search', '与当前检索条件相近')) }
})

const open = () => { if (props.picture.id) router.push('/picture/' + props.picture.id) }
</script>

<style scoped>
.asset-card{position:relative;min-width:0;cursor:pointer;border-radius:1px;transition:transform .35s cubic-bezier(.2,.7,.2,1)}.asset-card:focus-visible{outline:1px solid var(--ty-ink);outline-offset:6px}.asset-card:focus-visible .asset-hover,.asset-card:focus-within .asset-hover{opacity:1;transform:translateY(0)}.asset-media{position:relative;overflow:hidden;background:#d8d8d8}.asset-media img{width:100%;height:100%;object-fit:cover;filter:grayscale(.34) saturate(.56) contrast(.96);transition:transform .8s cubic-bezier(.2,.7,.2,1),filter .45s ease}.asset-card:hover .asset-media img{transform:scale(1.025);filter:grayscale(.08) saturate(.78)}.asset-wash{position:absolute;inset:0;background:linear-gradient(180deg,rgba(17,17,15,.22),transparent 28%,transparent 65%,rgba(17,17,15,.34));opacity:.3;transition:opacity .35s ease}.asset-card:hover .asset-wash{opacity:.68}.asset-topline{position:absolute;top:15px;right:15px;left:15px;display:flex;justify-content:space-between;color:rgba(255,255,255,.88);font-size:9px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}.status-label{position:absolute;top:36px;left:15px;padding:3px 7px;color:#fff;font-size:9px;font-weight:700;letter-spacing:.08em;border:1px solid rgba(255,255,255,.45);background:rgba(17,17,15,.56);backdrop-filter:blur(6px)}.status-label.is-rejected{background:rgba(127,63,56,.7)}.asset-hover{position:absolute;right:18px;bottom:18px;left:18px;color:#fff;opacity:0;transform:translateY(10px);transition:opacity .35s ease,transform .35s ease}.asset-card:hover .asset-hover{opacity:1;transform:translateY(0)}.asset-hover__title{font-size:16px;font-weight:600;letter-spacing:-.02em}.asset-hover__meta{display:flex;justify-content:space-between;gap:10px;margin-top:5px;color:rgba(255,255,255,.65);font-size:9px;letter-spacing:.07em;text-transform:uppercase}.asset-copy{padding:15px 0 20px}.asset-meta{display:flex;justify-content:space-between;gap:12px;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}.asset-copy h3{overflow:hidden;margin:10px 0 7px;color:var(--ty-ink);font-size:17px;font-weight:500;letter-spacing:-.03em;line-height:1.3;text-overflow:ellipsis;white-space:nowrap}.asset-copy p{display:-webkit-box;overflow:hidden;margin:0;color:var(--ty-muted);font-size:12px;line-height:1.7;-webkit-box-orient:vertical;-webkit-line-clamp:2}.match-line{display:flex;align-items:flex-start;gap:8px;margin-top:10px;color:var(--ty-muted);font-size:10px;line-height:1.5}.match-line strong{flex:none;padding:2px 6px;color:var(--ty-ink);font-size:9px;border:1px solid var(--ty-line);font-weight:700}.asset-footer{display:flex;align-items:center;justify-content:space-between;gap:14px;margin-top:13px;padding-top:11px;border-top:1px solid var(--ty-line)}.tags{display:flex;flex-wrap:wrap;gap:5px}.tags span{padding:2px 7px;color:var(--ty-muted);font-size:9px;border:1px solid var(--ty-line)}.asset-arrow{color:var(--ty-muted);font-size:16px;transition:transform .25s ease}.asset-card:hover .asset-arrow{transform:translate(2px,-2px)}.card-actions{display:flex;gap:10px}.card-actions button{padding:0;color:var(--ty-ink);font-size:10px;font-weight:700;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.card-actions button:hover{border-color:var(--ty-ink)}.asset-card--editorial .asset-copy{padding-top:20px}.asset-card--editorial .asset-copy h3{font-size:clamp(20px,2vw,28px)}.asset-card--compact .asset-copy p{display:none}.asset-card--compact .asset-copy{padding-top:11px}@media(max-width:700px){.asset-hover{display:none}.asset-copy{padding-top:11px}.asset-copy h3{font-size:15px}}
</style>
