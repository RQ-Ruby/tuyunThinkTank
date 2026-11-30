<template>
  <div class="asset-page">
    <div class="asset-topbar ty-container">
      <router-link to="/">← {{ localeStore.ll('Back to archive', '返回图库') }}</router-link>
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
          <img v-if="picture.user?.userAvatar" :src="picture.user.userAvatar" :alt="picture.user.userName || ''" /><span v-else class="author-avatar-fallback">{{ authorInitial }}</span>
          <div><strong>{{ picture.user?.userName || localeStore.ll('TUYUN contributor', '图云创作者') }}</strong><span>{{ localeStore.entity(picture.category) || localeStore.ll('Uncategorised', '未分类') }}</span></div>
        </div>
        <p class="asset-description">{{ displayDescription }}</p>

        <div class="asset-actions">
          <button class="primary-action" @click="doDownload">{{ localeStore.ll('Download original', '下载原图') }} <span>↓</span></button>
          <button class="secondary-action" :class="{ active: isFavorite }" :disabled="favoriteLoading" :aria-pressed="isFavorite" @click="toggleFavorite">{{ isFavorite ? localeStore.ll('Saved', '已收藏') : localeStore.ll('Save', '收藏') }} <span>{{ isFavorite ? '●' : '○' }}</span></button>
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
          <p>{{ displayReviewMessage }}</p>
        </div>

        <div class="asset-secondary-actions">
          <button v-if="canEdit" @click="doEdit">{{ localeStore.ll('Edit asset', '编辑素材') }}</button>
          <button v-if="canEdit" @click="openAgentForPicture">{{ localeStore.ll('Ask the curator', '请助手分析') }}</button>
          <a-popconfirm v-if="canEdit" :title="localeStore.ll('Delete this asset?', '确定删除这张素材？')" :description="localeStore.ll('This cannot be undone from the current workspace.', '删除后将无法从当前空间恢复。')" :ok-text="localeStore.ll('Delete', '删除')" :cancel-text="localeStore.ll('Cancel', '取消')" @confirm="doDelete">
            <button class="danger-text" :disabled="deleteLoading">{{ deleteLoading ? localeStore.ll('Deleting…', '删除中…') : localeStore.ll('Delete asset', '删除素材') }}</button>
          </a-popconfirm>
          <router-link v-if="isAdmin" to="/admin/pictureManage">{{ localeStore.ll('Open review centre', '进入审核中心') }} ↗</router-link>
        </div>
      </aside>
    </section>

    <section v-if="relatedRecommendations.length" class="asset-related ty-container">
      <div class="related-head"><div><span class="ty-kicker">Graph recommendation</span><h2>{{ localeStore.ll('Related Themes', '同主题作品') }}</h2></div><button :disabled="relatedLoading" @click="loadRecommendations">{{ relatedLoading ? localeStore.ll('Refreshing…', '刷新中…') : localeStore.ll('Refresh', '刷新') }} ↗</button></div>
      <div class="related-grid">
        <button v-for="item in relatedRecommendations" :key="item.picture?.id" class="related-card" :aria-label="localeStore.entity(item.picture?.name) || localeStore.ll('Open related asset', '查看相关素材')" @click="openRecommendation(item)">
          <img :src="item.picture?.thumbnailUrl || item.picture?.url" alt="" />
          <strong>{{ localeStore.entity(item.picture?.name) }}</strong><span>{{ getRecommendationReason(item) }}</span>
        </button>
      </div>
    </section>

    <section v-if="similarPictures.length" class="asset-related ty-container">
      <div class="related-head"><div><span class="ty-kicker">Pixel similarity</span><h2>{{ localeStore.ll('Similar Images', '画面相似') }}</h2></div><button :disabled="similarLoading" @click="loadSimilarPictures">{{ similarLoading ? localeStore.ll('Refreshing…', '刷新中…') : localeStore.ll('Refresh', '刷新') }} ↗</button></div>
      <div class="related-grid">
        <button v-for="item in similarPictures" :key="item.picture?.id" class="related-card" :aria-label="localeStore.entity(item.picture?.name) || localeStore.ll('Open similar asset', '查看相似素材')" @click="openSimilarPicture(item)">
          <img :src="item.picture?.thumbnailUrl || item.picture?.url" alt="" />
          <strong>{{ localeStore.entity(item.picture?.name) }}</strong><span>{{ getMatchReason(item) }}</span>
        </button>
      </div>
    </section>

    <ShareModal ref="shareModalRef" :link="shareLink" />
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { useRouter } from 'vue-router'
import { DeleteOutlined, DownloadOutlined, EditOutlined, HeartFilled, HeartOutlined } from '@ant-design/icons-vue'
import ShareModal from '@/components/ShareModal.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { addFavoriteUsingPost, checkFavoriteUsingGet, removeFavoriteUsingPost } from '@/api/pictureFavoriteController'
import { deletePictureUsingPost, getGraphRecommendationsUsingGet, getPictureVoByIdUsingGet, searchSimilarByIdUsingPost } from '@/api/pictureController'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { downloadImage, formatSize } from '@/util'

interface Props { id: string | number }
const props = defineProps<Props>()
const router = useRouter()
const localeStore = useLocaleStore()
const loginUserStore = useLoginUserStore()
const picture = ref<API.PictureVO>({})
const relatedRecommendations = ref<API.GraphPictureMatchVO[]>([])
const similarPictures = ref<API.PictureMatchVO[]>([])
const isFavorite = ref(false)
const shareLink = ref('')
const shareModalRef = ref<{ openModal: () => void }>()
const favoriteLoading = ref(false)
const deleteLoading = ref(false)
const relatedLoading = ref(false)
const similarLoading = ref(false)
const isAdmin = computed(() => loginUserStore.loginUser.userRole === 'admin')
const authorInitial = computed(() => {
  const value = picture.value.user?.userName || picture.value.user?.userAccount || 'T'
  return String(value).trim().slice(0, 1).toUpperCase()
})
const displayDescription = computed(() => {
  const introduction = picture.value.introduction?.trim()
  if (!introduction) return localeStore.ll('No description has been added to this visual asset yet.', '这张视觉素材还没有补充简介。')
  if (localeStore.isEnglish && /[\u4e00-\u9fff]/.test(introduction)) {
    const category = localeStore.entity(picture.value.category) || 'visual'
    return `A ${category.toLowerCase()} study from the TUYUN archive, kept for editorial and brand use.`
  }
  return introduction
})
const displayReviewMessage = computed(() => {
  const messageText = picture.value.reviewMessage?.trim()
  if (!messageText) return localeStore.ll('This asset is tracked in the review workflow.', '当前素材状态已记录在审核链路中。')
  if (localeStore.isEnglish && /[\u4e00-\u9fff]/.test(messageText)) return localeStore.ll('A review note is available in the approval timeline.', '当前素材状态已记录在审核链路中。')
  return messageText
})
const canEdit = computed(() => {
  if (!loginUserStore.loginUser.id) return false
  const permissions = picture.value.permissionList ?? []
  if (permissions.length) return permissions.includes('picture:edit')
  const ownerId = picture.value.user?.id ?? picture.value.userId
  return String(loginUserStore.loginUser.id) === String(ownerId) || isAdmin.value
})
const statusText = computed(() => {
  if (picture.value.isDraft === 1) return localeStore.ll('Draft', '草稿')
  if (picture.value.reviewStatus === 0) return localeStore.ll('In review', '待审核')
  if (picture.value.reviewStatus === 1) return localeStore.ll('Published', '已发布')
  if (picture.value.reviewStatus === 2) return localeStore.ll('Rejected', '已拒绝')
  if (picture.value.reviewStatus === 3) return localeStore.ll('Returned', '退回修改')
  return localeStore.ll('Asset record', '素材记录')
})
const formatScale = (value?: number) => (value ? Number(value).toFixed(2) : '—')

const fetchPictureDetail = async () => {
  try {
    const res = await getPictureVoByIdUsingGet({ id: props.id as any })
    if (res.data.code === 0 && res.data.data) {
      picture.value = res.data.data
      shareLink.value = window.location.protocol + '//' + window.location.host + '/picture/' + picture.value.id
      return true
    }
    throw new Error(res.data.message || localeStore.ll('Asset not found or access is restricted', '素材不存在或没有查看权限'))
  } catch (error: any) {
    message.error(error?.response?.data?.message || error?.message || localeStore.ll('Unable to load this asset', '素材加载失败'))
    await router.replace('/')
    return false
  }
}

const checkFavorite = async () => {
  if (!loginUserStore.loginUser.id) return
  try {
    const res = await checkFavoriteUsingGet(props.id)
    if (res.data.code === 0) isFavorite.value = Boolean(res.data.data)
  } catch {
    isFavorite.value = false
  }
}

const toggleFavorite = async () => {
  if (favoriteLoading.value) return
  if (!loginUserStore.loginUser.id) {
    message.info(localeStore.ll('Sign in to save this asset', '登录后才能收藏素材'))
    await router.push({ path: '/user/login', query: { redirect: '/picture/' + props.id } })
    return
  }
  favoriteLoading.value = true
  try {
    const res = isFavorite.value ? await removeFavoriteUsingPost(props.id) : await addFavoriteUsingPost(props.id)
    if (res.data.code === 0) {
      isFavorite.value = !isFavorite.value
      message.success(isFavorite.value ? localeStore.ll('Saved to your collection', '已加入收藏') : localeStore.ll('Removed from your collection', '已取消收藏'))
    } else {
      message.error(res.data.message || localeStore.ll('Unable to update saved state', '收藏状态更新失败'))
    }
  } catch (error: any) {
    message.error(error?.message || localeStore.ll('Unable to update saved state', '收藏状态更新失败'))
  } finally {
    favoriteLoading.value = false
  }
}

const normalizeSimilar = (payload: any): API.PictureMatchVO[] => {
  const container = payload?.data ?? payload
  const records = Array.isArray(container) ? container : container?.records ?? []
  return (Array.isArray(records) ? records : []).map((item: any) => item?.picture ? item : { ...item, picture: item })
}
const loadRecommendations = async () => {
  if (!picture.value.id || relatedLoading.value) return
  relatedLoading.value = true
  try {
    const res = await getGraphRecommendationsUsingGet({ pictureId: picture.value.id, limit: 4 })
    relatedRecommendations.value = res.data.code === 0 ? res.data.data?.records ?? [] : []
  } catch {
    relatedRecommendations.value = []
  } finally {
    relatedLoading.value = false
  }
}
const loadSimilarPictures = async () => {
  if (!picture.value.id || similarLoading.value) return
  similarLoading.value = true
  try {
    const res = await searchSimilarByIdUsingPost({ pictureId: picture.value.id, limit: 4 })
    similarPictures.value = res.data.code === 0 ? normalizeSimilar(res.data.data) : []
  } catch {
    similarPictures.value = []
  } finally {
    similarLoading.value = false
  }
}
const getRecommendationReason = (item: API.GraphPictureMatchVO) => {
  const tags = item.sharedTags ?? []
  const categories = item.sharedCategories ?? []
  const tagText = tags.length ? localeStore.ll('Shared tags: ', '共同标签：') + tags.map((tag) => localeStore.entity(tag)).join(localeStore.ll(', ', '、')) : ''
  const categoryText = categories.length ? localeStore.ll('Shared category: ', '共同分类：') + categories.map((category) => localeStore.entity(category)).join(localeStore.ll(', ', '、')) : ''
  return localeStore.entity(item.reason) || [tagText, categoryText].filter(Boolean).join(' · ') || localeStore.ll('Related theme', '主题相关')
}
const getMatchReason = (item: API.PictureMatchVO) => {
  const score = item.score ?? item.similarity
  const scoreText = score === undefined || score === null ? '' : localeStore.ll('Similarity ', '相似度 ') + Math.round(Number(score) <= 1 ? Number(score) * 100 : Number(score)) + '%'
  return [scoreText, localeStore.entity(item.matchReason || item.reason || item.matchReason)].filter(Boolean).join(' · ') || localeStore.ll('Visually similar', '画面相似')
}
const doDownload = () => downloadImage(picture.value.url)
const doShare = () => shareModalRef.value?.openModal()
const doEdit = () => {
  const query: Record<string, string> = { id: String(picture.value.id) }
  if (picture.value.spaceId) query.spaceId = String(picture.value.spaceId)
  router.push({ path: '/add_picture', query })
}
const doDelete = async () => {
  if (!picture.value.id || deleteLoading.value) return
  deleteLoading.value = true
  try {
    const res = await deletePictureUsingPost({ id: picture.value.id })
    if (res.data.code === 0) {
      message.success(localeStore.ll('Asset deleted', '素材已删除'))
      await router.replace('/')
    } else {
      message.error(res.data.message || localeStore.ll('Unable to delete this asset', '素材删除失败'))
    }
  } catch (error: any) {
    message.error(error?.message || localeStore.ll('Unable to delete this asset', '素材删除失败'))
  } finally {
    deleteLoading.value = false
  }
}
const openRecommendation = (item: API.GraphPictureMatchVO) => { if (item.picture?.id) router.push('/picture/' + item.picture.id) }
const openSimilarPicture = (item: API.PictureMatchVO) => { if (item.picture?.id) router.push('/picture/' + item.picture.id) }
const goTagExplore = (tag: string) => router.push({ path: '/tag-explore', query: { tags: tag } })
const openAgentForPicture = () => {
  router.push({ path: '/agent', query: { pictureId: String(picture.value.id) } })
}

const loadPicturePage = async () => {
  picture.value = {}
  isFavorite.value = false
  relatedRecommendations.value = []
  similarPictures.value = []
  const loaded = await fetchPictureDetail()
  if (loaded) await Promise.allSettled([checkFavorite(), loadRecommendations(), loadSimilarPictures()])
}

watch(() => props.id, () => void loadPicturePage(), { immediate: true })
</script>

<style scoped>
.asset-page{padding-top:calc(var(--ty-header-height) + 22px);padding-bottom:var(--ty-section-y)}.asset-topbar{display:flex;justify-content:space-between;gap:20px;padding:14px 0;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}.asset-topbar a:hover{color:var(--ty-ink)}.asset-stage{display:grid;grid-template-columns:minmax(0,1.6fr) minmax(340px,.62fr);gap:clamp(34px,5vw,82px);align-items:start}.asset-image-panel{min-width:0}.asset-image-frame{position:relative;display:grid;min-height:62vh;background:#e5e5e5;place-items:center}.asset-image-frame :deep(.ant-image){width:100%}.asset-image-frame :deep(.ant-image-img){display:block;width:100%;max-height:78vh;object-fit:contain;background:#e5e5e5}.image-index{position:absolute;right:16px;bottom:14px;color:rgba(17,17,15,.4);font-size:8px;letter-spacing:.12em}.asset-loading-block{display:grid;min-height:62vh;background:linear-gradient(120deg,#dedad2,#f7f7f7,#dedad2);place-items:center}.asset-loading-block span{color:var(--ty-muted);font-size:9px;letter-spacing:.16em}.asset-info{position:sticky;top:calc(var(--ty-header-height) + 24px);padding-top:8px}.asset-status-row{display:flex;align-items:center;justify-content:space-between;gap:16px}.asset-state{padding:4px 8px;color:var(--ty-muted);font-size:9px;border:1px solid var(--ty-line)}.asset-info h1{margin:22px 0 24px;font-size:clamp(34px,2.8vw,52px);font-weight:500;letter-spacing:-.055em;line-height:1.02}.author-row{display:flex;align-items:center;gap:11px}.author-row img{width:30px;height:30px;border-radius:50%;object-fit:cover;filter:grayscale(.25)}.author-row div{display:flex;flex-direction:column}.author-row strong{font-size:11px;font-weight:600}.author-row span{color:var(--ty-muted);font-size:9px}.asset-description{max-width:420px;margin:22px 0 0;color:var(--ty-muted);font-size:13px;line-height:1.9}.asset-actions{display:flex;flex-wrap:wrap;gap:8px;margin-top:28px}.asset-actions button{display:inline-flex;align-items:center;justify-content:space-between;gap:12px;padding:11px 12px;font-size:10px;font-weight:700;border:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.asset-actions .primary-action{flex:1;min-width:150px;color:var(--ty-surface);border-color:var(--ty-ink);background:var(--ty-ink)}.asset-actions .secondary-action:hover{border-color:var(--ty-ink)}.asset-actions .secondary-action.active{background:rgba(17,17,15,.04)}.asset-meta-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:0;margin-top:30px;border-top:1px solid var(--ty-line);border-left:1px solid var(--ty-line)}.asset-meta-grid>div{display:flex;flex-direction:column;padding:12px;border-right:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.asset-meta-grid span,.meta-label{color:var(--ty-muted);font-size:8px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}.asset-meta-grid strong{margin-top:5px;font-size:11px;font-weight:500}.tag-block,.review-note{margin-top:24px}.tag-list{display:flex;flex-wrap:wrap;gap:6px;margin-top:10px}.tag-list button{padding:3px 8px;color:var(--ty-muted);font-size:9px;border:1px solid var(--ty-line);background:transparent;cursor:pointer}.tag-list button:hover{color:var(--ty-ink);border-color:var(--ty-line-strong)}.review-note p{margin:9px 0 0;color:var(--ty-muted);font-size:10px;line-height:1.7}.asset-secondary-actions{display:flex;flex-wrap:wrap;gap:16px;margin-top:30px;padding-top:18px;border-top:1px solid var(--ty-line)}.asset-secondary-actions button,.asset-secondary-actions a{padding:0 0 3px;color:var(--ty-muted);font-size:9px;font-weight:700;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.asset-secondary-actions button:hover,.asset-secondary-actions a:hover{color:var(--ty-ink)}.asset-secondary-actions .danger-text{color:var(--ty-danger);border-color:rgba(127,63,56,.35)}.asset-related{margin-top:96px;padding-top:28px;border-top:1px solid var(--ty-line-strong)}.related-head{display:flex;align-items:flex-end;justify-content:space-between;gap:20px}.related-head h2{margin:12px 0 0;font-size:clamp(30px,4vw,52px);font-weight:500;letter-spacing:-.05em}.related-head button{padding:0 0 4px;color:var(--ty-muted);font-size:9px;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.related-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:18px;margin-top:28px}.related-card{display:flex;min-width:0;flex-direction:column;text-align:left;border:0;background:transparent;cursor:pointer}.related-card img{width:100%;aspect-ratio:4/3;object-fit:cover;filter:grayscale(.16);transition:transform .6s ease,filter .4s ease}.related-card:hover img{transform:scale(1.015);filter:grayscale(0)}.related-card strong{overflow:hidden;margin-top:9px;font-size:12px;font-weight:600;text-overflow:ellipsis;white-space:nowrap}.related-card span{overflow:hidden;margin-top:3px;color:var(--ty-muted);font-size:9px;text-overflow:ellipsis;white-space:nowrap}@media(max-width:1000px){.asset-stage{grid-template-columns:1fr}.asset-info{position:static}.related-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:600px){.asset-image-frame{min-height:44vh}.asset-info h1{font-size:42px}.related-grid{grid-template-columns:1fr}.asset-related{margin-top:64px}}
.asset-page{padding-top:calc(var(--ty-header-height) + 12px)}.asset-topbar{padding:9px 0}.author-avatar-fallback{display:grid;width:30px;height:30px;flex:none;color:var(--ty-surface);font-size:10px;font-weight:700;letter-spacing:.04em;border-radius:50%;background:var(--ty-ink);place-items:center}.asset-actions button:disabled,.related-head button:disabled,.asset-secondary-actions button:disabled{opacity:.45;cursor:wait}.asset-image-frame{overflow:hidden}.asset-image-frame :deep(.ant-image-img){transition:transform .8s cubic-bezier(.2,.7,.2,1),filter .5s ease}.asset-image-frame:hover :deep(.ant-image-img){transform:scale(1.008)}.tag-list button{transition:color .2s ease,border-color .2s ease,background .2s ease}.tag-list button:hover{background:rgba(17,17,15,.035)}.related-card{padding:0;border-radius:1px}.related-card:focus-visible{outline:1px solid var(--ty-ink);outline-offset:5px}.asset-related{margin-top:76px}@media(max-width:600px){.asset-topbar{padding-top:14px}.asset-related{margin-top:56px}}
</style>
