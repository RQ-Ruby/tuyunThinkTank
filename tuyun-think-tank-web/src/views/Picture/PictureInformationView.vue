<template>
  <div class="asset-page">
    <div class="asset-topbar ty-container">
      <router-link to="/">← 返回图库</router-link>
      <span>{{ picture.picFormat?.toUpperCase() || 'IMAGE' }} / TY-{{ String(picture.id || id).slice(-6) }}</span>
    </div>

    <section class="asset-stage ty-container">
      <div class="asset-image-panel">
        <div v-if="picture.url" class="asset-image-frame">
          <a-image :src="picture.url" :preview="true" />
          <span class="image-index">TY / ASSET / {{ String(picture.id || id).slice(-6) }}</span>
        </div>
        <div v-else class="asset-loading-block"><span>LOADING VISUAL</span></div>
      </div>

      <aside class="asset-info">
        <div class="asset-status-row"><span class="ty-kicker">Asset record</span><span class="asset-state">{{ localeStore.entity(statusText) }}</span></div>
        <h1>{{ localeStore.entity(picture.name) || localeStore.ll('Untitled asset', '未命名素材') }}</h1>
        <div class="author-row">
          <img :src="picture.user?.userAvatar" alt="" />
          <div><strong>{{ picture.user?.userName || '图云创作者' }}</strong><span>{{ picture.category || '未分类' }}</span></div>
        </div>
        <p class="asset-description">{{ picture.introduction || '这张视觉素材还没有补充简介。' }}</p>

        <div class="asset-actions">
          <button class="primary-action" @click="doDownload">{{ localeStore.ll('Download original', '下载原图') }} <span>↓</span></button>
          <button class="secondary-action" :class="{ active: isFavorite }" @click="toggleFavorite">{{ isFavorite ? localeStore.ll('Saved', '已收藏') : localeStore.ll('Save', '收藏') }} <span>{{ isFavorite ? '●' : '○' }}</span></button>
          <button class="secondary-action" @click="doShare">{{ localeStore.ll('Share', '分享') }} <span>↗</span></button>
        </div>

        <div class="asset-meta-grid">
          <div><span>{{ localeStore.ll('Dimensions', '尺寸') }}</span><strong>{{ picture.picWidth || '—' }} × {{ picture.picHeight || '—' }}</strong></div>
          <div><span>{{ localeStore.ll('Ratio', '比例') }}</span><strong>{{ formatScale(picture.picScale) }}</strong></div>
          <div><span>{{ localeStore.ll('File size', '文件大小') }}</span><strong>{{ formatSize(picture.picSize) }}</strong></div>
          <div><span>{{ localeStore.ll('Format', '格式') }}</span><strong>{{ picture.picFormat?.toUpperCase() || '—' }}</strong></div>
        </div>

        <div class="tag-block">
          <span class="meta-label">TAGS</span>
          <div class="tag-list"><button v-for="tag in picture.tags || []" :key="tag" @click="goTagExplore(tag)">#{{ localeStore.entity(tag) }}</button></div>
        </div>

        <div v-if="picture.reviewMessage || picture.reviewStatus !== undefined" class="review-note">
          <span class="meta-label">REVIEW NOTE</span>
          <p>{{ picture.reviewMessage || '当前素材状态已记录在审核链路中。' }}</p>
        </div>

        <div class="asset-secondary-actions">
          <button v-if="canEdit" @click="doEdit">{{ localeStore.ll('Edit asset', '编辑素材') }}</button>
          <button v-if="canEdit" @click="openAgentForPicture">{{ localeStore.ll('Ask the curator', '请助手分析') }}</button>
          <a-popconfirm v-if="canEdit" title="确定删除这张素材？" description="删除后将无法从当前空间恢复。" @confirm="doDelete">
            <button class="danger-text">{{ localeStore.ll('Delete asset', '删除素材') }}</button>
          </a-popconfirm>
          <router-link v-if="isAdmin" to="/admin/pictureManage">{{ localeStore.ll('Open review centre', '进入审核中心') }} ↗</router-link>
        </div>
      </aside>
    </section>

    <section v-if="relatedRecommendations.length" class="asset-related ty-container">
      <div class="related-head"><div><span class="ty-kicker">Graph recommendation</span><h2>{{ localeStore.ll('Related Themes', '同主题作品') }}</h2></div><button @click="loadRecommendations">{{ localeStore.ll('Refresh', '刷新') }} ↗</button></div>
      <div class="related-grid">
        <button v-for="item in relatedRecommendations" :key="item.picture?.id" class="related-card" @click="openRecommendation(item)">
          <img :src="item.picture?.thumbnailUrl || item.picture?.url" alt="" />
          <strong>{{ localeStore.entity(item.picture?.name) }}</strong><span>{{ getRecommendationReason(item) }}</span>
        </button>
      </div>
    </section>

    <section v-if="similarPictures.length" class="asset-related ty-container">
      <div class="related-head"><div><span class="ty-kicker">Pixel similarity</span><h2>{{ localeStore.ll('Similar Images', '画面相似') }}</h2></div><button @click="loadSimilarPictures">{{ localeStore.ll('Refresh', '刷新') }} ↗</button></div>
      <div class="related-grid">
        <button v-for="item in similarPictures" :key="item.picture?.id" class="related-card" @click="openSimilarPicture(item)">
          <img :src="item.picture?.thumbnailUrl || item.picture?.url" alt="" />
          <strong>{{ localeStore.entity(item.picture?.name) }}</strong><span>{{ getMatchReason(item) }}</span>
        </button>
      </div>
    </section>

    <ShareModal ref="shareModalRef" :link="shareLink" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { message } from 'ant-design-vue'
import { useRouter } from 'vue-router'
import { DeleteOutlined, DownloadOutlined, EditOutlined, HeartFilled, HeartOutlined } from '@ant-design/icons-vue'
import ShareModal from '@/components/ShareModal.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { addFavoriteUsingPost, checkFavoriteUsingGet, removeFavoriteUsingPost } from '@/api/pictureFavoriteController'
import { deletePictureUsingPost, getGraphRecommendationsUsingGet, getPictureVoByIdUsingGet, searchSimilarByIdUsingPost } from '@/api/pictureController'
import { useAgentStore } from '@/stores/useAgentStore'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { downloadImage, formatSize } from '@/util'

interface Props { id: string | number }
const props = defineProps<Props>()
const router = useRouter()
const localeStore = useLocaleStore()
const loginUserStore = useLoginUserStore()
const agentStore = useAgentStore()
const picture = ref<API.PictureVO>({})
const relatedRecommendations = ref<API.GraphPictureMatchVO[]>([])
const similarPictures = ref<API.PictureMatchVO[]>([])
const isFavorite = ref(false)
const shareLink = ref('')
const shareModalRef = ref<{ openModal: () => void }>()
const isAdmin = computed(() => loginUserStore.loginUser.userRole === 'admin')
const canEdit = computed(() => {
  if (!loginUserStore.loginUser.id) return false
  const permissions = picture.value.permissionList ?? []
  if (permissions.length) return permissions.includes('picture:edit')
  return loginUserStore.loginUser.id === picture.value.user?.id || isAdmin.value
})
const statusText = computed(() => {
  if (picture.value.isDraft === 1) return '草稿'
  if (picture.value.reviewStatus === 0) return '待审核'
  if (picture.value.reviewStatus === 1) return '已发布'
  if (picture.value.reviewStatus === 2) return '已拒绝'
  if (picture.value.reviewStatus === 3) return '退回修改'
  return '素材记录'
})
const formatScale = (value?: number) => (value ? Number(value).toFixed(2) : '—')

const fetchPictureDetail = async () => {
  const res = await getPictureVoByIdUsingGet({ id: props.id as any })
  if (res.data.code === 0 && res.data.data) {
    picture.value = res.data.data
    shareLink.value = window.location.protocol + '//' + window.location.host + '/picture/' + picture.value.id
  } else {
    message.error('素材不存在或没有查看权限')
    router.replace('/')
  }
}

const checkFavorite = async () => {
  if (!loginUserStore.loginUser.id) return
  const res = await checkFavoriteUsingGet(props.id)
  if (res.data.code === 0) isFavorite.value = Boolean(res.data.data)
}

const toggleFavorite = async () => {
  if (!loginUserStore.loginUser.id) {
    message.info('登录后才能收藏素材')
    await router.push({ path: '/user/login', query: { redirect: '/picture/' + props.id } })
    return
  }
  const res = isFavorite.value ? await removeFavoriteUsingPost(props.id) : await addFavoriteUsingPost(props.id)
  if (res.data.code === 0) {
    isFavorite.value = !isFavorite.value
    message.success(isFavorite.value ? '已加入收藏' : '已取消收藏')
  } else message.error(res.data.message)
}

const normalizeSimilar = (payload: any): API.PictureMatchVO[] => {
  const container = payload?.data ?? payload
  const records = Array.isArray(container) ? container : container?.records ?? []
  return (Array.isArray(records) ? records : []).map((item: any) => item?.picture ? item : { ...item, picture: item })
}
const loadRecommendations = async () => {
  if (!picture.value.id) return
  try {
    const res = await getGraphRecommendationsUsingGet({ pictureId: picture.value.id, limit: 4 })
    relatedRecommendations.value = res.data.code === 0 ? res.data.data?.records ?? [] : []
  } catch { relatedRecommendations.value = [] }
}
const loadSimilarPictures = async () => {
  if (!picture.value.id) return
  try {
    const res = await searchSimilarByIdUsingPost({ pictureId: picture.value.id, limit: 4 })
    similarPictures.value = res.data.code === 0 ? normalizeSimilar(res.data.data) : []
  } catch { similarPictures.value = [] }
}
const getRecommendationReason = (item: API.GraphPictureMatchVO) => {
  const tags = item.sharedTags ?? []
  const categories = item.sharedCategories ?? []
  return item.reason || [tags.length ? '共同标签：' + tags.join('、') : '', categories.length ? '共同分类：' + categories.join('、') : ''].filter(Boolean).join(' · ') || '主题相关'
}
const getMatchReason = (item: API.PictureMatchVO) => {
  const score = item.score ?? item.similarity
  const scoreText = score === undefined || score === null ? '' : '相似度 ' + Math.round(Number(score) <= 1 ? Number(score) * 100 : Number(score)) + '%'
  return [scoreText, item.matchReason || item.reason || item.matchReason].filter(Boolean).join(' · ') || '画面相似'
}
const doDownload = () => downloadImage(picture.value.url)
const doShare = () => shareModalRef.value?.openModal()
const doEdit = () => router.push({ path: '/add_picture', query: { id: picture.value.id, spaceId: picture.value.spaceId } })
const doDelete = async () => {
  if (!picture.value.id) return
  const res = await deletePictureUsingPost({ id: picture.value.id })
  if (res.data.code === 0) { message.success('素材已删除'); router.replace('/') }
  else message.error(res.data.message)
}
const openRecommendation = (item: API.GraphPictureMatchVO) => { if (item.picture?.id) router.push('/picture/' + item.picture.id) }
const openSimilarPicture = (item: API.PictureMatchVO) => { if (item.picture?.id) router.push('/picture/' + item.picture.id) }
const goTagExplore = (tag: string) => router.push({ path: '/tag-explore', query: { tags: tag } })
const openAgentForPicture = () => {
  agentStore.open()
  agentStore.send('分析当前图片的视觉特征，并推荐同主题或相似素材。')
}

onMounted(async () => {
  await fetchPictureDetail()
  await Promise.allSettled([checkFavorite(), loadRecommendations(), loadSimilarPictures()])
})
</script>

<style scoped>
.asset-page{padding-top:calc(var(--ty-header-height) + 22px);padding-bottom:var(--ty-section-y)}.asset-topbar{display:flex;justify-content:space-between;gap:20px;padding:14px 0;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}.asset-topbar a:hover{color:var(--ty-ink)}.asset-stage{display:grid;grid-template-columns:minmax(0,1.6fr) minmax(340px,.62fr);gap:clamp(34px,5vw,82px);align-items:start}.asset-image-panel{min-width:0}.asset-image-frame{position:relative;display:grid;min-height:62vh;background:#e5e5e5;place-items:center}.asset-image-frame :deep(.ant-image){width:100%}.asset-image-frame :deep(.ant-image-img){display:block;width:100%;max-height:78vh;object-fit:contain;background:#e5e5e5}.image-index{position:absolute;right:16px;bottom:14px;color:rgba(17,17,15,.4);font-size:8px;letter-spacing:.12em}.asset-loading-block{display:grid;min-height:62vh;background:linear-gradient(120deg,#dedad2,#f7f7f7,#dedad2);place-items:center}.asset-loading-block span{color:var(--ty-muted);font-size:9px;letter-spacing:.16em}.asset-info{position:sticky;top:calc(var(--ty-header-height) + 24px);padding-top:8px}.asset-status-row{display:flex;align-items:center;justify-content:space-between;gap:16px}.asset-state{padding:4px 8px;color:var(--ty-muted);font-size:9px;border:1px solid var(--ty-line)}.asset-info h1{margin:22px 0 24px;font-size:clamp(34px,2.8vw,52px);font-weight:500;letter-spacing:-.055em;line-height:1.02}.author-row{display:flex;align-items:center;gap:11px}.author-row img{width:30px;height:30px;border-radius:50%;object-fit:cover;filter:grayscale(.25)}.author-row div{display:flex;flex-direction:column}.author-row strong{font-size:11px;font-weight:600}.author-row span{color:var(--ty-muted);font-size:9px}.asset-description{max-width:420px;margin:22px 0 0;color:var(--ty-muted);font-size:13px;line-height:1.9}.asset-actions{display:flex;flex-wrap:wrap;gap:8px;margin-top:28px}.asset-actions button{display:inline-flex;align-items:center;justify-content:space-between;gap:12px;padding:11px 12px;font-size:10px;font-weight:700;border:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.asset-actions .primary-action{flex:1;min-width:150px;color:var(--ty-surface);border-color:var(--ty-ink);background:var(--ty-ink)}.asset-actions .secondary-action:hover{border-color:var(--ty-ink)}.asset-actions .secondary-action.active{background:rgba(17,17,15,.04)}.asset-meta-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:0;margin-top:30px;border-top:1px solid var(--ty-line);border-left:1px solid var(--ty-line)}.asset-meta-grid>div{display:flex;flex-direction:column;padding:12px;border-right:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.asset-meta-grid span,.meta-label{color:var(--ty-muted);font-size:8px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}.asset-meta-grid strong{margin-top:5px;font-size:11px;font-weight:500}.tag-block,.review-note{margin-top:24px}.tag-list{display:flex;flex-wrap:wrap;gap:6px;margin-top:10px}.tag-list button{padding:3px 8px;color:var(--ty-muted);font-size:9px;border:1px solid var(--ty-line);background:transparent;cursor:pointer}.tag-list button:hover{color:var(--ty-ink);border-color:var(--ty-line-strong)}.review-note p{margin:9px 0 0;color:var(--ty-muted);font-size:10px;line-height:1.7}.asset-secondary-actions{display:flex;flex-wrap:wrap;gap:16px;margin-top:30px;padding-top:18px;border-top:1px solid var(--ty-line)}.asset-secondary-actions button,.asset-secondary-actions a{padding:0 0 3px;color:var(--ty-muted);font-size:9px;font-weight:700;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.asset-secondary-actions button:hover,.asset-secondary-actions a:hover{color:var(--ty-ink)}.asset-secondary-actions .danger-text{color:var(--ty-danger);border-color:rgba(127,63,56,.35)}.asset-related{margin-top:96px;padding-top:28px;border-top:1px solid var(--ty-line-strong)}.related-head{display:flex;align-items:flex-end;justify-content:space-between;gap:20px}.related-head h2{margin:12px 0 0;font-size:clamp(30px,4vw,52px);font-weight:500;letter-spacing:-.05em}.related-head button{padding:0 0 4px;color:var(--ty-muted);font-size:9px;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.related-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:18px;margin-top:28px}.related-card{display:flex;min-width:0;flex-direction:column;text-align:left;border:0;background:transparent;cursor:pointer}.related-card img{width:100%;aspect-ratio:4/3;object-fit:cover;filter:grayscale(.16);transition:transform .6s ease,filter .4s ease}.related-card:hover img{transform:scale(1.015);filter:grayscale(0)}.related-card strong{overflow:hidden;margin-top:9px;font-size:12px;font-weight:600;text-overflow:ellipsis;white-space:nowrap}.related-card span{overflow:hidden;margin-top:3px;color:var(--ty-muted);font-size:9px;text-overflow:ellipsis;white-space:nowrap}@media(max-width:1000px){.asset-stage{grid-template-columns:1fr}.asset-info{position:static}.related-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:600px){.asset-image-frame{min-height:44vh}.asset-info h1{font-size:42px}.related-grid{grid-template-columns:1fr}.asset-related{margin-top:64px}}
</style>
