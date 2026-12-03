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

    <section v-if="picture.id && !isDraft" class="asset-discovery ty-container">
      <header class="discovery-heading">
        <span class="ty-kicker">{{ localeStore.ll('Explore further', '继续浏览') }}</span>
        <h2>{{ localeStore.ll('Related works', '相关作品') }}</h2>
      </header>

      <section class="discovery-route" aria-labelledby="visual-match-title">
        <header class="route-head">
          <span class="route-number" aria-hidden="true">01</span>
          <div class="route-intro">
            <div class="route-title-line">
              <h3 id="visual-match-title">{{ localeStore.ll('Visual matches', '画面相似') }}</h3>
              <span>{{ localeStore.ll('Composition · colour · mood', '构图 · 配色 · 氛围') }}</span>
            </div>
            <p>{{ localeStore.ll('Works with a close composition, palette and overall visual character.', '从构图、配色和整体画面感出发，为你挑选表现接近的作品。') }}</p>
          </div>
          <button class="route-refresh" type="button" :disabled="similarLoading" @click="loadSimilarPictures">
            {{ similarLoading ? localeStore.ll('Loading…', '加载中…') : localeStore.ll('Refresh', '刷新') }}
            <span aria-hidden="true">↻</span>
          </button>
        </header>

        <div v-if="similarLoading" class="related-grid" aria-busy="true" :aria-label="localeStore.ll('Loading visual matches', '正在加载画面相似作品')">
          <div v-for="index in 4" :key="index" class="related-skeleton" aria-hidden="true">
            <span class="skeleton-media"></span>
            <span class="skeleton-line skeleton-line--short"></span>
            <span class="skeleton-line"></span>
          </div>
        </div>
        <div v-else-if="similarLoadError" class="route-empty" role="status">
          <span class="empty-mark" aria-hidden="true">!</span>
          <div>
            <strong>{{ localeStore.ll('Visual matches could not be loaded.', '画面相似作品暂时没有加载出来。') }}</strong>
            <p>{{ localeStore.ll('Please try again. Your saved items and image details are unaffected.', '请重新加载。收藏和作品信息不会受到影响。') }}</p>
          </div>
          <button class="empty-action" type="button" @click="loadSimilarPictures">{{ localeStore.ll('Try again', '重新加载') }} →</button>
        </div>
        <div v-else-if="!similarPictures.length" class="route-empty" role="status">
          <span class="empty-mark" aria-hidden="true">01</span>
          <div>
            <strong>{{ localeStore.ll('No close visual matches yet.', '暂时没有画面足够接近的作品。') }}</strong>
            <p>{{ localeStore.ll('Refresh later as more work is added to the collection.', '图库持续更新后，可以再回来看看。') }}</p>
          </div>
        </div>
        <div v-else class="related-grid">
          <button v-for="item in similarPictures" :key="item.picture?.id" type="button" class="related-card" :aria-label="localeStore.entity(item.picture?.name) || localeStore.ll('View similar work', '查看相似作品')" @click="openSimilarPicture(item)">
            <span class="related-media">
              <img :src="item.picture?.thumbnailUrl || item.picture?.url" :alt="localeStore.entity(item.picture?.name) || ''" loading="lazy" />
              <span class="related-open">{{ localeStore.ll('View work', '查看作品') }} <span aria-hidden="true">↗</span></span>
            </span>
            <span class="related-copy">
              <span class="related-meta">{{ getCardMeta(item.picture) }}</span>
              <strong>{{ localeStore.entity(item.picture?.name) || localeStore.ll('Untitled work', '未命名作品') }}</strong>
              <span class="related-reason">{{ getMatchReason(item) }}</span>
            </span>
          </button>
        </div>
      </section>

      <section class="discovery-route" aria-labelledby="theme-match-title">
        <header class="route-head">
          <span class="route-number" aria-hidden="true">02</span>
          <div class="route-intro">
            <div class="route-title-line">
              <h3 id="theme-match-title">{{ localeStore.ll('Related themes', '主题相关') }}</h3>
              <span>{{ localeStore.ll('Shared subject tags', '相同主题标签') }}</span>
            </div>
            <p>{{ localeStore.ll('Works connected by the same subject tags, suitable for one brief or collection.', '按相同的主题标签，找到适合放进同一项目或系列的作品。') }}</p>
          </div>
          <button class="route-refresh" type="button" :disabled="relatedLoading" @click="loadRecommendations">
            {{ relatedLoading ? localeStore.ll('Loading…', '加载中…') : localeStore.ll('Refresh', '刷新') }}
            <span aria-hidden="true">↻</span>
          </button>
        </header>

        <div v-if="relatedLoading" class="related-grid" aria-busy="true" :aria-label="localeStore.ll('Loading related themes', '正在加载主题相关作品')">
          <div v-for="index in 4" :key="index" class="related-skeleton" aria-hidden="true">
            <span class="skeleton-media"></span>
            <span class="skeleton-line skeleton-line--short"></span>
            <span class="skeleton-line"></span>
          </div>
        </div>
        <div v-else-if="relatedLoadError" class="route-empty" role="status">
          <span class="empty-mark" aria-hidden="true">!</span>
          <div>
            <strong>{{ localeStore.ll('Related themes could not be loaded.', '主题相关作品暂时没有加载出来。') }}</strong>
            <p>{{ localeStore.ll('Please try again. Your saved items and image details are unaffected.', '请重新加载。收藏和作品信息不会受到影响。') }}</p>
          </div>
          <button class="empty-action" type="button" @click="loadRecommendations">{{ localeStore.ll('Try again', '重新加载') }} →</button>
        </div>
        <div v-else-if="!relatedRecommendations.length" class="route-empty" role="status">
          <span class="empty-mark" aria-hidden="true">02</span>
          <div>
            <strong>{{ localeStore.ll('No works share these theme tags yet.', '暂时没有具有相同主题标签的作品。') }}</strong>
            <p>{{ localeStore.ll('Try another work or refresh later.', '可以浏览其他作品，或在图库更新后再来看看。') }}</p>
          </div>
        </div>
        <div v-else class="related-grid">
          <button v-for="item in relatedRecommendations" :key="item.picture?.id" type="button" class="related-card" :aria-label="localeStore.entity(item.picture?.name) || localeStore.ll('View related work', '查看主题相关作品')" @click="openRecommendation(item)">
            <span class="related-media">
              <img :src="item.picture?.thumbnailUrl || item.picture?.url" :alt="localeStore.entity(item.picture?.name) || ''" loading="lazy" />
              <span class="related-open">{{ localeStore.ll('View work', '查看作品') }} <span aria-hidden="true">↗</span></span>
            </span>
            <span class="related-copy">
              <span class="related-meta">{{ getCardMeta(item.picture) }}</span>
              <strong>{{ localeStore.entity(item.picture?.name) || localeStore.ll('Untitled work', '未命名作品') }}</strong>
              <span class="related-reason">{{ getRecommendationReason(item) }}</span>
            </span>
          </button>
        </div>
      </section>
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
const relatedLoadError = ref(false)
const similarLoadError = ref(false)
const isAdmin = computed(() => loginUserStore.loginUser.userRole === 'admin')
const isDraft = computed(() => picture.value.isDraft === 1)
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
  relatedLoadError.value = false
  try {
    const res = await getGraphRecommendationsUsingGet({ pictureId: picture.value.id, limit: 4 })
    const records = res.data.code === 0 ? res.data.data?.records ?? [] : []
    relatedRecommendations.value = records.filter((item) => (item.sharedTags ?? []).some((tag) => String(tag).trim()))
    relatedLoadError.value = res.data.code !== 0
  } catch {
    relatedRecommendations.value = []
    relatedLoadError.value = true
  } finally {
    relatedLoading.value = false
  }
}
const loadSimilarPictures = async () => {
  if (!picture.value.id || similarLoading.value) return
  similarLoading.value = true
  similarLoadError.value = false
  try {
    const res = await searchSimilarByIdUsingPost({ pictureId: picture.value.id, current: 1, pageSize: 4 })
    similarPictures.value = res.data.code === 0 ? normalizeSimilar(res.data.data) : []
    similarLoadError.value = res.data.code !== 0
  } catch {
    similarPictures.value = []
    similarLoadError.value = true
  } finally {
    similarLoading.value = false
  }
}
const getRecommendationReason = (item: API.GraphPictureMatchVO) => {
  const tags = (item.sharedTags ?? []).map((tag) => localeStore.entity(tag)).filter(Boolean).slice(0, 3)
  return tags.length ? localeStore.ll('Shared themes: ', '共同主题：') + tags.join(localeStore.ll(', ', '、')) : ''
}
const getCardMeta = (asset?: API.PictureVO) => {
  const category = localeStore.entity(asset?.category)
  const format = asset?.picFormat?.toUpperCase()
  return [category, format].filter(Boolean).join(' · ') || localeStore.ll('Visual work', '视觉作品')
}
const getMatchReason = (item: API.PictureMatchVO) => {
  const rawScore = item.score ?? item.similarity
  const score = Number(rawScore)
  if (rawScore !== undefined && rawScore !== null && Number.isFinite(score)) {
    const percentage = score <= 1 ? score * 100 : score
    return localeStore.ll('Visual closeness ', '画面接近度 ') + Math.round(Math.min(100, Math.max(0, percentage))) + '%'
  }
  return localeStore.ll('Close composition and colour', '构图与配色接近')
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
  relatedLoadError.value = false
  similarLoadError.value = false
  const loaded = await fetchPictureDetail()
  if (loaded) {
    if (isDraft.value) {
      await checkFavorite()
    } else {
      await Promise.allSettled([checkFavorite(), loadRecommendations(), loadSimilarPictures()])
    }
  }
}

watch(() => props.id, () => void loadPicturePage(), { immediate: true })
</script>

<style scoped>
.asset-page {
  padding-top: 12px;
  padding-bottom: var(--ty-section-y);
}

.asset-topbar {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  padding: 9px 0;
  color: var(--ty-muted);
  font-size: 9px;
  font-weight: 700;
  letter-spacing: .12em;
  text-transform: uppercase;
}

.asset-topbar a:hover {
  color: var(--ty-ink);
}

.asset-stage {
  display: grid;
  grid-template-columns: minmax(0, 1.6fr) minmax(340px, .62fr);
  gap: clamp(34px, 5vw, 82px);
  align-items: start;
}

.asset-image-panel {
  min-width: 0;
}

.asset-image-frame {
  position: relative;
  display: grid;
  min-height: 62vh;
  overflow: hidden;
  background: #e5e5e5;
  place-items: center;
}

.asset-image-frame :deep(.ant-image) {
  width: 100%;
}

.asset-image-frame :deep(.ant-image-img) {
  display: block;
  width: 100%;
  max-height: 78vh;
  object-fit: contain;
  background: #e5e5e5;
  transition: transform .8s cubic-bezier(.2, .7, .2, 1), filter .5s ease;
}

.asset-image-frame:hover :deep(.ant-image-img) {
  transform: scale(1.008);
}

.image-index {
  position: absolute;
  right: 16px;
  bottom: 14px;
  color: rgba(17, 17, 15, .4);
  font-size: 8px;
  letter-spacing: .12em;
}

.asset-loading-block {
  display: grid;
  min-height: 62vh;
  background: linear-gradient(120deg, #e9e9e9, #f7f7f7, #e9e9e9);
  place-items: center;
}

.asset-loading-block span {
  color: var(--ty-muted);
  font-size: 9px;
  letter-spacing: .16em;
}

.asset-info {
  position: sticky;
  top: calc(var(--ty-header-height) + 24px);
  max-height: calc(100dvh - var(--ty-header-height) - 48px);
  overflow-y: auto;
  padding: 8px 8px 20px 0;
  scrollbar-gutter: stable;
  overscroll-behavior: contain;
}

.asset-status-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.asset-state {
  padding: 4px 8px;
  color: var(--ty-muted);
  font-size: 9px;
  border: 1px solid var(--ty-line);
}

.asset-info h1 {
  margin: 22px 0 24px;
  font-size: clamp(24px, 2vw, 32px);
  font-weight: 500;
  letter-spacing: -.03em;
  line-height: 1.16;
}

.author-row {
  display: flex;
  align-items: center;
  gap: 11px;
}

.author-row img {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  object-fit: cover;
  filter: grayscale(.25);
}

.author-avatar-fallback {
  display: grid;
  width: 30px;
  height: 30px;
  flex: none;
  color: var(--ty-surface);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: .04em;
  border-radius: 50%;
  background: var(--ty-ink);
  place-items: center;
}

.author-row div {
  display: flex;
  flex-direction: column;
}

.author-row strong {
  font-size: 11px;
  font-weight: 600;
}

.author-row span {
  color: var(--ty-muted);
  font-size: 9px;
}

.asset-description {
  max-width: 420px;
  margin: 22px 0 0;
  color: var(--ty-muted);
  font-size: 13px;
  line-height: 1.9;
}

.asset-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 28px;
}

.asset-actions button {
  display: inline-flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 11px 12px;
  font-size: 10px;
  font-weight: 700;
  border: 0;
  border-radius: 10px;
  background: #f2f2f2;
  cursor: pointer;
}

.asset-actions .primary-action {
  flex: 1;
  min-width: 150px;
  color: var(--ty-surface);
  background: var(--ty-ink);
}

.asset-actions .secondary-action:hover {
  background: #ededed;
}

.asset-actions .secondary-action.active {
  background: rgba(17, 17, 15, .08);
}

.asset-meta-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
  margin-top: 30px;
  border: 0;
}

.asset-meta-grid > div {
  display: flex;
  flex-direction: column;
  padding: 12px;
  border: 0;
  border-radius: 10px;
  background: #f4f4f4;
}

.asset-meta-grid span,
.meta-label {
  color: var(--ty-muted);
  font-size: 8px;
  font-weight: 700;
  letter-spacing: .12em;
  text-transform: uppercase;
}

.asset-meta-grid strong {
  margin-top: 5px;
  font-size: 11px;
  font-weight: 500;
}

.tag-block,
.review-note {
  margin-top: 24px;
}

.tag-list {
  display: flex;
  max-height: 156px;
  flex-wrap: wrap;
  gap: 6px;
  overflow-y: auto;
  margin-top: 10px;
  padding-right: 4px;
  scrollbar-gutter: stable;
}

.tag-list button {
  padding: 5px 9px;
  color: var(--ty-muted);
  font-size: 9px;
  border: 0;
  border-radius: 999px;
  background: #f2f2f2;
  cursor: pointer;
  transition: color .2s ease, background .2s ease;
}

.tag-list button:hover {
  color: var(--ty-ink);
  background: rgba(17, 17, 15, .08);
}

.review-note p {
  margin: 9px 0 0;
  color: var(--ty-muted);
  font-size: 10px;
  line-height: 1.7;
}

.asset-secondary-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-top: 30px;
  padding-top: 8px;
}

.asset-secondary-actions button,
.asset-secondary-actions a {
  padding: 0 0 3px;
  color: var(--ty-muted);
  font-size: 9px;
  font-weight: 700;
  border: 0;
  border-bottom: 1px solid var(--ty-line-strong);
  background: transparent;
  cursor: pointer;
}

.asset-secondary-actions button:hover,
.asset-secondary-actions a:hover {
  color: var(--ty-ink);
}

.asset-secondary-actions .danger-text {
  color: var(--ty-danger);
  border-color: rgba(127, 63, 56, .35);
}

.asset-actions button:disabled,
.route-refresh:disabled,
.asset-secondary-actions button:disabled {
  opacity: .45;
  cursor: wait;
}

.asset-discovery {
  margin-top: 88px;
  padding-top: 34px;
  border-top: 1px solid var(--ty-line);
}

.discovery-heading h2 {
  margin: 10px 0 0;
  font-size: clamp(23px, 2vw, 29px);
  font-weight: 500;
  letter-spacing: -.03em;
  line-height: 1.2;
}

.discovery-route {
  margin-top: 38px;
}

.discovery-route + .discovery-route {
  margin-top: 72px;
}

.route-head {
  display: grid;
  grid-template-columns: 38px minmax(0, 1fr) auto;
  gap: clamp(16px, 2.4vw, 32px);
  align-items: start;
}

.route-number {
  padding-top: 3px;
  color: var(--ty-muted);
  font-size: 9px;
  font-weight: 700;
  letter-spacing: .16em;
}

.route-title-line {
  display: flex;
  flex-wrap: wrap;
  align-items: baseline;
  gap: 13px;
}

.route-title-line h3 {
  margin: 0;
  font-size: clamp(19px, 1.7vw, 24px);
  font-weight: 500;
  letter-spacing: -.025em;
  line-height: 1.25;
}

.route-title-line span {
  color: var(--ty-muted);
  font-size: 8px;
  font-weight: 700;
  letter-spacing: .12em;
  text-transform: uppercase;
}

.route-intro p {
  max-width: 580px;
  margin: 8px 0 0;
  color: var(--ty-muted);
  font-size: 12px;
  line-height: 1.7;
}

.route-refresh {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  padding: 4px 0 5px 12px;
  color: var(--ty-muted);
  font-size: 9px;
  font-weight: 700;
  border: 0;
  border-bottom: 1px solid var(--ty-line-strong);
  background: transparent;
  cursor: pointer;
  transition: color .2s ease, border-color .2s ease;
}

.route-refresh span {
  color: var(--ty-ink);
  font-size: 14px;
  line-height: 1;
  transition: transform .35s ease;
}

.route-refresh:hover {
  color: var(--ty-ink);
  border-color: var(--ty-ink);
}

.route-refresh:hover span {
  transform: rotate(80deg);
}

.related-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: clamp(14px, 1.8vw, 24px);
  margin-top: 24px;
}

.related-card {
  display: flex;
  min-width: 0;
  flex-direction: column;
  align-items: stretch;
  padding: 0;
  color: var(--ty-ink);
  text-align: left;
  border: 0;
  border-radius: 2px;
  background: transparent;
  cursor: pointer;
}

.related-card:focus-visible {
  outline: 2px solid var(--ty-ink);
  outline-offset: 4px;
}

.related-media {
  position: relative;
  display: block;
  overflow: hidden;
  aspect-ratio: 4 / 3;
  background: #e8e8e8;
}

.related-media::after {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, transparent 48%, rgba(17, 17, 15, .58));
  content: "";
  opacity: .48;
  transition: opacity .35s ease;
  pointer-events: none;
}

.related-media img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: grayscale(.16) saturate(.82);
  transition: transform .7s cubic-bezier(.2, .7, .2, 1), filter .45s ease;
}

.related-card:hover .related-media img,
.related-card:focus-visible .related-media img {
  transform: scale(1.035);
  filter: grayscale(0) saturate(.95);
}

.related-card:hover .related-media::after,
.related-card:focus-visible .related-media::after {
  opacity: .82;
}

.related-open {
  position: absolute;
  right: 13px;
  bottom: 12px;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: #fff;
  font-size: 9px;
  font-weight: 700;
  letter-spacing: .04em;
}

.related-open > span {
  display: grid;
  width: 23px;
  height: 23px;
  border-radius: 50%;
  background: rgba(255, 255, 255, .18);
  backdrop-filter: blur(8px);
  place-items: center;
  transition: transform .3s ease, color .3s ease, background .3s ease;
}

.related-card:hover .related-open > span,
.related-card:focus-visible .related-open > span {
  color: var(--ty-ink);
  background: rgba(255, 255, 255, .94);
  transform: translate(2px, -2px);
}

.related-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  padding: 12px 2px 0;
}

.related-meta {
  overflow: hidden;
  color: var(--ty-muted);
  font-size: 8px;
  font-weight: 700;
  letter-spacing: .11em;
  text-overflow: ellipsis;
  text-transform: uppercase;
  white-space: nowrap;
}

.related-copy strong {
  overflow: hidden;
  margin-top: 6px;
  font-size: 13px;
  font-weight: 600;
  line-height: 1.35;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.related-reason {
  overflow: hidden;
  margin-top: 5px;
  color: var(--ty-muted);
  font-size: 10px;
  line-height: 1.5;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.related-skeleton {
  display: flex;
  min-width: 0;
  flex-direction: column;
}

.skeleton-media,
.skeleton-line {
  display: block;
  overflow: hidden;
  background: #eeeeee;
}

.skeleton-media {
  aspect-ratio: 4 / 3;
  border-radius: 2px;
  animation: discovery-pulse 1.35s ease-in-out infinite alternate;
}

.skeleton-line {
  width: 82%;
  height: 9px;
  margin-top: 11px;
  border-radius: 999px;
  animation: discovery-pulse 1.35s .08s ease-in-out infinite alternate;
}

.skeleton-line--short {
  width: 42%;
  margin-top: 14px;
}

.route-empty {
  display: flex;
  min-height: 126px;
  align-items: center;
  gap: 17px;
  margin-top: 24px;
  padding: 25px 28px;
  border-radius: 2px;
  background: #f4f4f2;
}

.empty-mark {
  display: grid;
  width: 34px;
  height: 34px;
  flex: none;
  color: var(--ty-muted);
  font-size: 9px;
  font-weight: 700;
  letter-spacing: .04em;
  border: 1px solid rgba(17, 17, 15, .16);
  border-radius: 50%;
  place-items: center;
}

.route-empty > div {
  min-width: 0;
}

.route-empty strong {
  display: block;
  font-size: 12px;
  font-weight: 600;
}

.route-empty p {
  margin: 5px 0 0;
  color: var(--ty-muted);
  font-size: 10px;
  line-height: 1.6;
}

.empty-action {
  flex: none;
  margin-left: auto;
  padding: 2px 0 4px;
  color: var(--ty-ink);
  font-size: 9px;
  font-weight: 700;
  border: 0;
  border-bottom: 1px solid currentColor;
  background: transparent;
  cursor: pointer;
}

@keyframes discovery-pulse {
  from { opacity: .5; }
  to { opacity: 1; }
}

@media (max-width: 1000px) {
  .asset-stage {
    grid-template-columns: 1fr;
  }

  .asset-info {
    position: static;
  }

  .related-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 700px) {
  .route-head {
    grid-template-columns: 28px minmax(0, 1fr);
  }

  .route-refresh {
    grid-column: 2;
    justify-self: start;
    padding-left: 0;
  }
}

@media (max-width: 600px) {
  .asset-topbar {
    padding-top: 14px;
  }

  .asset-image-frame,
  .asset-loading-block {
    min-height: 44vh;
  }

  .asset-info h1 {
    font-size: 28px;
  }

  .related-grid {
    grid-template-columns: 1fr;
  }

  .asset-discovery {
    margin-top: 58px;
    padding-top: 28px;
  }

  .discovery-route + .discovery-route {
    margin-top: 54px;
  }

  .route-empty {
    align-items: flex-start;
    flex-wrap: wrap;
    padding: 22px;
  }

  .route-empty > div {
    flex: 1 1 calc(100% - 54px);
  }

  .empty-action {
    margin-left: 51px;
  }
}

@media (prefers-reduced-motion: reduce) {
  .related-card,
  .related-media img,
  .related-media::after,
  .related-open > span,
  .route-refresh span {
    transition: none;
  }

  .skeleton-media,
  .skeleton-line {
    animation: none;
  }
}
</style>
