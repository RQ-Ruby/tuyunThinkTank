<template>
  <div id="PictureInformationView">
    <a-row :gutter="[24, 24]">
      <a-col :sm="24" :md="16" :xl="18">
        <a-card :bordered="false" class="preview-card">
          <div class="image-wrapper">
            <a-image
              :src="picture.url"
              :preview="true"
              class="preview-image"
            />
          </div>
        </a-card>
      </a-col>
      <a-col :sm="24" :md="8" :xl="6">
        <a-card title="图片信息" class="info-card">
          <a-descriptions :column="1" class="descriptions">
            <a-descriptions-item label="作者">
              <a-space>
                <a-avatar :size="24" :src="picture.user?.userAvatar" />
                <div>{{ picture.user?.userName }}</div>
              </a-space>
            </a-descriptions-item>
            <a-descriptions-item label="名称">
              {{ picture.name ?? '未命名' }}
            </a-descriptions-item>
            <a-descriptions-item label="简介">
              {{ picture.introduction ?? '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="分类">
              {{ picture.category ?? '默认' }}
            </a-descriptions-item>
            <a-descriptions-item label="标签">
              <a-tag
                v-for="tag in picture.tags"
                :key="tag"
                class="tag-link"
                @click="goTagExplore(tag)"
              >
                {{ tag }}
              </a-tag>
            </a-descriptions-item>
            <a-descriptions-item label="格式">
              {{ picture.picFormat ?? '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="宽度">
              {{ picture.picWidth ?? '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="高度">
              {{ picture.picHeight ?? '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="宽高比">
              {{ picture.picScale ?? '-' }}
            </a-descriptions-item>
            <a-descriptions-item label="大小">
              {{ formatSize(picture.picSize) }}
            </a-descriptions-item>
            <a-descriptions-item label="状态">
              <a-tag v-if="picture.isDraft === 1" color="orange">草稿</a-tag>
              <a-tag v-else-if="picture.reviewStatus === 0" color="orange">待审核</a-tag>
              <a-tag v-else-if="picture.reviewStatus === 1" color="green">已通过</a-tag>
              <a-tag v-else-if="picture.reviewStatus === 2" color="red">已拒绝</a-tag>
              <a-tag v-else-if="picture.reviewStatus === 3" color="volcano">退回修改</a-tag>
              <span v-else>-</span>
            </a-descriptions-item>
            <a-descriptions-item v-if="picture.reviewMessage" label="审核意见">
              {{ picture.reviewMessage }}
            </a-descriptions-item>
          </a-descriptions>

          <a-space wrap class="action-buttons">
            <a-button type="primary" @click="doDownload" class="action-btn">
              <template #icon><DownloadOutlined class="btn-icon" /></template>
              下载
            </a-button>
            <a-button
              :class="['action-btn', 'favorite-btn', { 'is-favorite': isFavorite }]"
              :title="isFavorite ? '取消收藏' : '收藏图片'"
              @click="toggleFavorite"
            >
              <template #icon><HeartOutlined v-if="!isFavorite" class="btn-icon" /><HeartFilled v-else class="btn-icon" /></template>
              {{ isFavorite ? '已收藏' : '收藏' }}
            </a-button>
            <a-button v-if="canEdit" @click="doEdit" class="action-btn">
              <template #icon><EditOutlined class="btn-icon" /></template>
              编辑
            </a-button>
            <a-button v-if="canEdit" danger @click="doDelete" class="action-btn">
              <template #icon><DeleteOutlined class="btn-icon" /></template>
              删除
            </a-button>
            <a-button
              v-if="isAdmin"
              href="/admin/pictureManage"
              target="_blank"
              class="action-btn">
              前往审核管理
            </a-button>
          </a-space>
        </a-card>
      </a-col>
    </a-row>

    <section class="recommend-section">
      <div class="recommend-heading">
        <div>
          <span class="recommend-kicker">主题推荐</span>
          <h3>主题相关</h3>
          <p>根据共同标签与分类发现同主题作品，点击卡片可进入详情。</p>
        </div>
        <a-button type="link" @click="loadRecommendations">刷新推荐</a-button>
      </div>
      <a-spin :spinning="relatedLoading">
        <div v-if="relatedRecommendations.length" class="recommend-rail">
          <a-card
            v-for="item in relatedRecommendations"
            :key="item.picture?.id"
            :bordered="false"
            hoverable
            class="related-card"
            @click="openRecommendation(item)"
          >
            <img
              :src="item.picture?.thumbnailUrl ?? item.picture?.url"
              :alt="item.picture?.name ?? '主题相关图片'"
              class="related-image"
              loading="lazy"
            />
            <div class="related-copy">
              <strong>{{ item.picture?.name ?? '相关作品' }}</strong>
              <span>{{ getRecommendationReason(item) }}</span>
            </div>
          </a-card>
        </div>
        <a-empty v-else-if="!relatedLoading" description="暂时没有主题相关作品" />
      </a-spin>
    </section>

    <section class="recommend-section">
      <div class="recommend-heading">
        <div>
          <span class="recommend-kicker">画面相似</span>
          <h3>画面相似</h3>
          <p>使用当前图片的画面特征查找视觉上接近的作品。</p>
        </div>
        <a-button type="link" @click="loadSimilarPictures">刷新相似图</a-button>
      </div>
      <a-spin :spinning="similarLoading">
        <div v-if="similarPictures.length" class="recommend-rail">
          <a-card
            v-for="item in similarPictures"
            :key="item.picture?.id"
            :bordered="false"
            hoverable
            class="related-card"
            @click="openSimilarPicture(item)"
          >
            <img
              :src="item.picture?.thumbnailUrl ?? item.picture?.url"
              :alt="item.picture?.name ?? '相似图片'"
              class="related-image"
              loading="lazy"
            />
            <div class="related-copy">
              <strong>{{ item.picture?.name ?? '相似作品' }}</strong>
              <span>{{ getMatchReason(item) }}</span>
            </div>
          </a-card>
        </div>
        <a-empty v-else-if="!similarLoading" description="暂时没有相似画面" />
      </a-spin>
    </section>
  </div>
</template>



<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import {
  deletePictureUsingPost,
  getGraphRecommendationsUsingGet,
  getPictureVoByIdUsingGet,
  searchSimilarByIdUsingPost,
} from '@/api/pictureController'
import { addFavoriteUsingPost, removeFavoriteUsingPost, checkFavoriteUsingGet } from '@/api/pictureFavoriteController'
import { message } from 'ant-design-vue'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { useRouter } from 'vue-router'
import { downloadImage, formatSize } from '@/util'
import { DeleteOutlined, DownloadOutlined, EditOutlined, HeartFilled, HeartOutlined } from '@ant-design/icons-vue'
/*图片下载  */
const doDownload = () => {
  downloadImage(picture.value.url)
}
//增管理员判断
const router = useRouter()

const isAdmin = computed(() => {
  return loginUserStore.loginUser.userRole === 'admin'
})

/*判断是否具有编辑权限（基于权限列表）*/
const loginUserStore = useLoginUserStore()
// 是否具有编辑权限
const canEdit = computed(() => {
  const loginUser = loginUserStore.loginUser;
  // 未登录不可编辑
  if (!loginUser.id) {
    return false
  }
  // 优先使用权限列表（团队空间 / 私有空间）
  const permissionList = picture.value.permissionList ?? []
  if (permissionList.length > 0) {
    return permissionList.includes('picture:edit')
  }
  // 公共图库：仅本人或管理员可编辑
  const user = picture.value.user || {}
  return loginUser.id === user.id || loginUser.userRole === 'admin'
})

/* 编辑  */
const doEdit = () => {
  router.push('/add_picture?id=' + picture.value.id)
}
// 删除
const doDelete = async () => {
  const id = picture.value.id
  if (!id) {
    return
  }
  const res = await deletePictureUsingPost({ id })
  if (res.data.code === 0) {
    message.success('删除成功')
  } else {
    message.error('删除失败')
  }
}


// 使用 Vue 3 的 defineProps 函数声明组件接收的属性
const props = defineProps<{
  id: string | number  // 声明一个名为 id 的 prop，支持字符串或数字类型
}>()
const picture = ref<API.PictureVO>({})
const relatedRecommendations = ref<API.GraphPictureMatchVO[]>([])
const similarPictures = ref<API.PictureMatchVO[]>([])
const relatedLoading = ref(false)
const similarLoading = ref(false)

// 收藏功能
const isFavorite = ref(false)

// 检查是否已收藏
const checkFavorite = async () => {
  if (!loginUserStore.loginUser.id) {
    isFavorite.value = false
    return
  }
  try {
    const res = await checkFavoriteUsingGet(props.id)
    if (res.data.code === 0) {
      isFavorite.value = res.data.data || false
    }
  } catch (error) {
    console.error('检查收藏状态失败', error)
  }
}

// 切换收藏状态
const toggleFavorite = async () => {
  if (!loginUserStore.loginUser.id) {
    message.warning('请先登录')
    return
  }

  const pictureId = props.id

  try {
    if (isFavorite.value) {
      // 取消收藏
      const res = await removeFavoriteUsingPost(pictureId)
      if (res.data.code === 0) {
        message.success('已取消收藏')
        isFavorite.value = false
      } else {
        message.error(res.data.message || '取消收藏失败')
      }
    } else {
      // 添加收藏
      const res = await addFavoriteUsingPost(pictureId)
      if (res.data.code === 0) {
        message.success('收藏成功')
        isFavorite.value = true
      } else {
        message.error(res.data.message || '收藏失败')
      }
    }
  } catch (error) {
    message.error('操作失败')
  }
}

// 获取图片详情
const fetchPictureDetail = async () => {
  try {
    const res = await getPictureVoByIdUsingGet({
      id: props.id as any,
    })
    if (res.data.code === 0 && res.data.data) {
      picture.value = res.data.data
      return true
    } else {
      message.error('获取图片详情失败，' + res.data.message)
      router.replace('/')
      return false
    }
  } catch (e: any) {
    message.error('获取图片详情失败：' + e.message)
    router.replace('/')
    return false
  }
}

const normalizeSimilarRecords = (payload: any): API.PictureMatchVO[] => {
  const container = payload?.data ?? payload
  const records = Array.isArray(container)
    ? container
    : container?.records ?? container?.list ?? []
  return (Array.isArray(records) ? records : []).map((item: any) => {
    if (item?.picture) return item as API.PictureMatchVO
    if (item?.id) return { ...item, picture: item } as API.PictureMatchVO
    return item as API.PictureMatchVO
  })
}

const loadRecommendations = async () => {
  const pictureId = picture.value.id
  if (!pictureId) return
  relatedLoading.value = true
  try {
    const res = await getGraphRecommendationsUsingGet({ pictureId, limit: 6 })
    if (res.data.code === 0 && res.data.data) {
      relatedRecommendations.value = res.data.data.records ?? []
    } else {
      relatedRecommendations.value = []
    }
  } catch (error) {
    console.warn('[PictureInformationView] 主题推荐加载失败', error)
    relatedRecommendations.value = []
  } finally {
    relatedLoading.value = false
  }
}

const loadSimilarPictures = async () => {
  const pictureId = picture.value.id
  if (!pictureId) return
  similarLoading.value = true
  try {
    const res = await searchSimilarByIdUsingPost({ pictureId, limit: 6 })
    if (res.data.code === 0 && res.data.data !== undefined) {
      similarPictures.value = normalizeSimilarRecords(res.data.data)
    } else {
      similarPictures.value = []
    }
  } catch (error) {
    console.warn('[PictureInformationView] 相似图片加载失败', error)
    similarPictures.value = []
  } finally {
    similarLoading.value = false
  }
}

const getRecommendationReason = (item: API.GraphPictureMatchVO) => {
  const tags = item.sharedTags ?? []
  const categories = item.sharedCategories ?? []
  const parts: string[] = []
  if (tags.length) parts.push(`共同标签：${tags.join('、')}`)
  if (categories.length) parts.push(`共同分类：${categories.join('、')}`)
  return item.reason || parts.join(' · ') || '主题相关'
}

const getMatchReason = (item: API.PictureMatchVO) => {
  const score = item.score ?? item.similarity
  const scoreText =
    score === undefined || score === null
      ? ''
      : `相似度 ${Math.round(Number(score) <= 1 ? Number(score) * 100 : Number(score))}%`
  const reason = item.matchReason || item.reason || item.highlight
  return [scoreText, reason].filter(Boolean).join(' · ') || '画面相似'
}

const openRecommendation = (item: API.GraphPictureMatchVO) => {
  const id = item.picture?.id
  if (id) router.push(`/picture/${id}`)
}

const openSimilarPicture = (item: API.PictureMatchVO) => {
  const id = item.picture?.id
  if (id) router.push(`/picture/${id}`)
}

const goTagExplore = (tag: string) => {
  router.push({ path: '/tag-explore', query: { tags: tag } })
}
onMounted(async () => {
  const visible = await fetchPictureDetail()
  if (visible) {
    await Promise.all([checkFavorite(), loadRecommendations(), loadSimilarPictures()])
  }
})

</script>

<style scoped>
#PictureInformationView {
}
 .preview-card {
   box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
   border-radius: 12px;
 }

.image-wrapper {
  padding: 8px;
  background: #fff;
  border-radius: 8px;
  box-shadow: inset 0 0 8px rgba(0, 0, 0, 0.05);
}

.preview-image {
  max-height: 70vh;
  border-radius: 4px;
  object-fit: contain;
  transition: transform 0.2s;
}

.info-card {
  border-radius: 12px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.info-card :deep(.ant-card-head-title) {
  font-size: 18px;
  font-weight: 500;
  position: relative;
  padding-left: 12px;
}

.info-card :deep(.ant-card-head-title)::before {
  content: '';
  position: absolute;
  left: 0;
  top: 50%;
  transform: translateY(-50%);
  width: 3px;
  height: 16px;
  background: #1890ff;
  border-radius: 2px;
}

.descriptions :deep(.ant-descriptions-item-label) {
  color: #666;
  min-width: 60px;
}

.descriptions :deep(.ant-descriptions-item-content) {
  color: #333;
}

#PictureInformationView .action-buttons {
  margin-top: 24px;
  gap: 16px !important;
  background: rgba(255, 255, 255, 0.8);
  backdrop-filter: blur(10px);
  border-radius: 12px;
  border: 1px solid rgba(255, 255, 255, 0.2);
  display: flex;
  padding: 10px 12px;
  font-size: 12px;
  flex-wrap: wrap;
  justify-content: center;
}

.action-btn {
  width: auto;
  min-width: 82px;
  height: 42px;
  padding: 0 16px;
  border-radius: 12px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.08);
}

.action-btn:hover {
  transform: translateY(-3px) scale(1.05);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.15);
}

.action-btn:active {
  transform: translateY(0) scale(0.95);
}

.favorite-btn {
  color: #ff4d4f;
  border-color: #d9d9d9;
  background: #fff;
}

.favorite-btn:hover {
  color: #ff4d4f;
  border-color: #ff4d4f;
  background: rgba(255, 77, 79, 0.06);
}

.favorite-btn.is-favorite {
  color: #ff4d4f;
  border-color: #ff4d4f;
  background: rgba(255, 77, 79, 0.1);
}

.favorite-btn.is-favorite:hover {
  color: #ff4d4f;
  background: rgba(255, 77, 79, 0.16);
}

.favorite-btn :deep(.anticon) {
  display: inline-flex;
}

.btn-icon {
  font-size: 20px;
  margin-right: 0;
}

a-tag {
  margin: 4px;
}


.action-btn.ant-btn-danger {
  background: rgba(255, 77, 79, 0.1);
}

.recommend-section {
  margin-top: 28px;
  padding: 24px;
  border: 1px solid rgba(65, 99, 153, 0.08);
  border-radius: 18px;
  background: #fff;
  box-shadow: 0 10px 28px rgba(53, 78, 118, 0.06);
}

.recommend-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 18px;
}

.recommend-heading h3 {
  margin: 0;
  color: #24334d;
  font-size: 23px;
}

.recommend-heading p {
  margin: 7px 0 0;
  color: #8a96a9;
  font-size: 12px;
}

.recommend-kicker {
  display: block;
  margin-bottom: 6px;
  color: #3577e8;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 1.8px;
}

.recommend-rail {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
}

.related-card {
  overflow: hidden;
  border-radius: 16px;
  background: #fbfcff;
}

.related-card :deep(.ant-card-body) {
  padding: 0;
}

.related-image {
  display: block;
  width: 100%;
  aspect-ratio: 4 / 3;
  object-fit: cover;
  background: #eef2f7;
}

.related-copy {
  display: flex;
  flex-direction: column;
  gap: 7px;
  min-height: 86px;
  padding: 13px;
}

.related-copy strong {
  overflow: hidden;
  color: #26344c;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.related-copy span {
  display: -webkit-box;
  overflow: hidden;
  color: #7a879b;
  font-size: 12px;
  line-height: 1.55;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.tag-link {
  cursor: pointer;
}

@media (max-width: 1100px) {
  .recommend-rail {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .recommend-section {
    padding: 18px;
  }

  .recommend-heading {
    align-items: flex-start;
    flex-direction: column;
  }

  .recommend-rail {
    grid-template-columns: 1fr;
  }
}
</style>
