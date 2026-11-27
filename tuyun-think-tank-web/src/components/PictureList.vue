<template>
  <a-list
    :grid="{ gutter: 18, xs: 1, sm: 2, md: 3, lg: 3, xl: 4, xxl: 4 }"
    :data-source="dataList"
    :loading="loading"
  >
    <template #renderItem="{ item: picture }">
      <a-list-item class="picture-list-item">
        <a-card hoverable class="picture-card" @click="doPicture(picture)">
          <template #cover>
            <div class="image-container">
              <img :src="picture.thumbnailUrl ?? picture.url" :alt="picture.name" loading="lazy" />
              <span class="category-pill">{{ picture.category ?? '精选' }}</span>
              <span v-if="showStatus && picture.isDraft === 1" class="status-pill status-draft"
                >草稿</span
              >
              <span
                v-else-if="showStatus && picture.reviewStatus === 0"
                class="status-pill status-review"
                >待审核</span
              >
              <span
                v-else-if="showStatus && picture.reviewStatus === 2"
                class="status-pill status-reject"
                >已拒绝</span
              >
              <span
                v-else-if="showStatus && picture.reviewStatus === 3"
                class="status-pill status-return"
                >退回修改</span
              >
            </div>
          </template>

          <div class="picture-copy">
            <div class="picture-meta-row">
              <span class="author-name">{{ picture.user?.userName ?? '图云创作者' }}</span>
              <span class="picture-format">{{ picture.picFormat?.toUpperCase() ?? 'IMAGE' }}</span>
            </div>
            <h3 class="picture-title" :title="picture.name">{{ picture.name }}</h3>
            <p class="picture-introduction" :title="picture.introduction ?? ''">
              {{ picture.introduction ?? '一张值得被收藏与分享的视觉灵感。' }}
            </p>
            <div v-if="getMatch(picture.id)" class="match-info">
              <span v-if="getMatchScore(picture.id) !== undefined" class="match-score">
                {{ formatMatchScore(getMatchScore(picture.id)) }}
              </span>
              <span class="match-reason">{{ getMatchReason(picture.id) }}</span>
            </div>
            <div class="picture-tags">
              <a-tag v-for="tag in (picture.tags ?? []).slice(0, 3)" :key="tag" class="tag-item">
                {{ tag }}
              </a-tag>
            </div>
            <div v-if="showReviewActions" class="review-actions" @click.stop>
              <a-button type="link" size="small" @click="emit('viewReview', picture)">
                审批进度
              </a-button>
              <a-button
                v-if="picture.reviewStatus === 2 || picture.reviewStatus === 3"
                type="link"
                size="small"
                @click="emit('editPicture', picture)"
              >
                修改并重提
              </a-button>
            </div>
          </div>
        </a-card>
      </a-list-item>
    </template>
  </a-list>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router'

interface Props {
  dataList: API.PictureVO[]
  loading: boolean
  showStatus?: boolean
  showReviewActions?: boolean
  matchMap?: Record<string, API.PictureMatchVO>
}

const props = defineProps<Props>()
const emit = defineEmits<{
  viewReview: [picture: API.PictureVO]
  editPicture: [picture: API.PictureVO]
}>()

const router = useRouter()

const getMatch = (id?: string) => {
  const match = id ? props.matchMap?.[String(id)] : undefined
  if (!match) return undefined
  // 首页浏览模式返回的是“图库精选”，不展示无意义的 0% 匹配分。
  if (
    String(match.matchReason ?? match.reason ?? '').includes('图库精选') &&
    (match.score === undefined || Number(match.score) === 0)
  ) {
    return undefined
  }
  return match
}

const getMatchScore = (id?: string) => {
  const match = getMatch(id)
  return match?.score ?? match?.similarity
}

const formatMatchScore = (score?: number) => {
  if (score === undefined || score === null || Number.isNaN(Number(score))) {
    return ''
  }
  const value = Number(score)
  return value <= 1 ? `相似度 ${Math.round(value * 100)}%` : `匹配分 ${Math.round(value)}`
}

const getMatchReason = (id?: string) => {
  const match = getMatch(id)
  if (!match) return ''
  return (
    match.matchReason ||
    match.reason ||
    match.highlight ||
    (match.sharedTags?.length ? `共同标签：${match.sharedTags.join('、')}` : '命中图库内容')
  )
}

const doPicture = (picture: API.PictureVO) => {
  router.push(`/picture/${picture.id}`)
}
</script>

<style scoped>
.picture-list-item {
  padding: 0 !important;
}

.picture-card {
  overflow: hidden;
  height: 100%;
  border: 1px solid rgba(69, 102, 155, 0.1);
  border-radius: 18px;
  background: #fff;
  box-shadow: 0 8px 26px rgba(44, 73, 119, 0.08);
  transition:
    transform 0.28s ease,
    box-shadow 0.28s ease;
}

.picture-card:hover {
  transform: translateY(-5px);
  box-shadow: 0 18px 38px rgba(44, 73, 119, 0.15);
}

.image-container {
  position: relative;
  overflow: hidden;
  aspect-ratio: 4 / 3;
  background: #edf2f8;
}

.image-container img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.5s ease;
}

.picture-card:hover .image-container img {
  transform: scale(1.04);
}

.category-pill {
  position: absolute;
  top: 12px;
  left: 12px;
  padding: 5px 10px;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.5px;
  border-radius: 999px;
  background: rgba(17, 30, 52, 0.65);
  backdrop-filter: blur(8px);
}

.status-pill {
  position: absolute;
  top: 12px;
  right: 12px;
  padding: 5px 10px;
  color: #fff;
  font-size: 11px;
  font-weight: 700;
  border-radius: 999px;
}

.status-draft {
  background: rgba(245, 158, 11, 0.9);
}

.status-review {
  background: rgba(59, 130, 246, 0.9);
}

.status-reject {
  background: rgba(239, 68, 68, 0.9);
}

.status-return {
  background: rgba(249, 115, 22, 0.9);
}

.picture-copy {
  display: flex;
  flex-direction: column;
  min-height: 150px;
  padding: 16px 17px 15px;
}

.picture-meta-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 7px;
  color: #94a0b2;
  font-size: 11px;
}

.author-name {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.picture-format {
  flex: none;
  letter-spacing: 0.8px;
}

.picture-title {
  overflow: hidden;
  margin: 0 0 7px;
  color: #24334b;
  font-size: 16px;
  font-weight: 700;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.picture-introduction {
  display: -webkit-box;
  overflow: hidden;
  min-height: 38px;
  margin: 0;
  color: #7d899c;
  font-size: 12px;
  line-height: 1.65;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.match-info {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
  margin-top: 9px;
  font-size: 11px;
}

.match-score {
  flex: none;
  padding: 3px 7px;
  color: #1677ff;
  font-weight: 700;
  border-radius: 999px;
  background: #edf4ff;
}

.match-reason {
  overflow: hidden;
  color: #73829a;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.picture-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
  margin-top: auto;
  padding-top: 12px;
}

.tag-item {
  margin-inline-end: 0;
  color: #50617a;
  font-size: 10px;
  border: 0;
  border-radius: 999px;
  background: #f2f6fb;
}

.review-actions {
  display: flex;
  justify-content: flex-end;
  gap: 4px;
  margin-top: 10px;
  padding-top: 8px;
  border-top: 1px solid #eef2f7;
}

@media (max-width: 768px) {
  .picture-copy {
    min-height: 142px;
  }
}
</style>
