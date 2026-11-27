<template>
  <div id="tagExploreView">
    <section class="explore-hero">
      <span class="explore-kicker">知识图谱探索</span>
      <h1>沿着标签，继续发现</h1>
      <p>从当前标签出发，连续加入相关标签逐步缩小范围。结果只包含后端确认可见的作品。</p>
    </section>

    <a-card :bordered="false" class="selected-card">
      <div class="selected-heading">
        <div>
          <strong>当前探索条件</strong>
          <span v-if="selectedTags.length">已选择 {{ selectedTags.length }} 个标签</span>
          <span v-else>尚未选择标签，展示可探索的全部可见作品</span>
        </div>
        <a-button v-if="selectedTags.length" type="link" @click="clearTags">清空条件</a-button>
      </div>
      <a-space wrap :size="[8, 8]">
        <a-tag
          v-for="tag in selectedTags"
          :key="tag"
          closable
          color="blue"
          @close="removeTag(tag)"
        >
          {{ tag }}
        </a-tag>
        <span v-if="!selectedTags.length" class="selected-tip">点击下方标签开始探索</span>
      </a-space>
    </a-card>

    <a-card :bordered="false" class="tag-card">
      <div class="tag-heading">
        <div>
          <strong>可探索标签</strong>
          <span>点击标签加入条件，连续点击会进一步缩小结果</span>
        </div>
        <a-tag v-if="availableTags.length" color="green">{{ availableTags.length }} 个相关标签</a-tag>
      </div>
      <div v-if="availableTags.length" class="tag-cloud">
        <a-checkable-tag
          v-for="tag in availableTags"
          :key="tag.name"
          :checked="selectedTags.includes(tag.name)"
          class="explore-tag"
          @change="(checked: boolean) => toggleTag(tag.name, checked)"
        >
          {{ tag.name }}
          <span v-if="tag.count !== undefined" class="tag-count">{{ tag.count }}</span>
        </a-checkable-tag>
      </div>
      <a-empty v-else-if="!loading" description="暂时没有可探索标签" />
    </a-card>

    <div class="result-heading">
      <div>
        <strong>{{ total }}</strong>
        <span> 张可见作品</span>
        <span v-if="selectedTags.length" class="result-filter">· {{ selectedTags.join(' / ') }}</span>
      </div>
      <span class="result-note">图谱探索 · MySQL 权限二次校验</span>
    </div>

    <PictureList :dataList="dataList" :loading="loading" />

    <a-empty
      v-if="!loading && dataList.length === 0"
      class="explore-empty"
      description="没有找到同时满足当前标签条件的作品"
    >
      <a-button type="primary" @click="clearTags">查看全部可见作品</a-button>
    </a-empty>

    <a-pagination
      v-if="total > 0"
      v-model:current="page.current"
      v-model:pageSize="page.pageSize"
      :total="total"
      :show-size-changer="true"
      :show-total="(count: number) => `共 ${count} 张`"
      class="explore-pagination"
      @change="onPageChange"
    />
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { exploreGraphUsingPost } from '@/api/pictureController'
import PictureList from '@/components/PictureList.vue'

type ExploreTag = {
  name: string
  count?: number
}

const route = useRoute()
const router = useRouter()
const selectedTags = ref<string[]>(parseQueryTags(route.query.tags))
const availableTags = ref<ExploreTag[]>([])
const dataList = ref<API.PictureVO[]>([])
const total = ref(0)
const loading = ref(false)
const page = reactive({
  current: 1,
  pageSize: 12,
})

function parseQueryTags(value: unknown): string[] {
  if (Array.isArray(value)) {
    return value.flatMap((item) => String(item).split(','))
      .map((item) => item.trim())
      .filter(Boolean)
  }
  return String(value ?? '')
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean)
}

const normalizeTags = (value: unknown): ExploreTag[] => {
  if (!Array.isArray(value)) return []
  return value
    .map((item: any) => {
      if (typeof item === 'string') return { name: item }
      const name = item?.name ?? item?.tag ?? item?.label
      if (!name) return null
      return {
        name: String(name),
        count:
          item?.count === undefined && item?.pictureCount === undefined
            ? undefined
            : Number(item.count ?? item.pictureCount),
      }
    })
    .filter((item): item is ExploreTag => !!item)
}

const normalizePictures = (payload: any): API.PictureVO[] => {
  const container = payload?.data ?? payload
  const records = Array.isArray(container)
    ? container
    : container?.pictures ?? container?.records ?? container?.list ?? []
  return (Array.isArray(records) ? records : [])
    .map((item: any) => item?.picture ?? item)
    .filter((item: any) => !!item?.id)
}

const syncQuery = async () => {
  await router.replace({
    path: '/tag-explore',
    query: selectedTags.value.length ? { tags: selectedTags.value.join(',') } : {},
  })
}

const fetchExplore = async () => {
  loading.value = true
  try {
    const res = await exploreGraphUsingPost({
      tags: selectedTags.value.length ? [...selectedTags.value] : undefined,
      current: page.current,
      pageSize: page.pageSize,
    })
    if (res.data.code === 0 && res.data.data !== undefined) {
      const data = res.data.data
      dataList.value = normalizePictures(data)
      total.value = Number(data.total ?? dataList.value.length)
      availableTags.value = normalizeTags(data.relatedTags)
    } else {
      dataList.value = []
      total.value = 0
      availableTags.value = []
      message.error(res.data.message || '标签探索失败')
    }
  } catch {
    dataList.value = []
    total.value = 0
    availableTags.value = []
    message.error('标签探索暂时不可用')
  } finally {
    loading.value = false
  }
}

const toggleTag = async (tag: string, checked: boolean) => {
  if (checked && !selectedTags.value.includes(tag)) {
    selectedTags.value = [...selectedTags.value, tag]
  } else if (!checked) {
    selectedTags.value = selectedTags.value.filter((item) => item !== tag)
  }
  page.current = 1
  await syncQuery()
  await fetchExplore()
}

const removeTag = async (tag: string) => {
  selectedTags.value = selectedTags.value.filter((item) => item !== tag)
  page.current = 1
  await syncQuery()
  await fetchExplore()
}

const clearTags = async () => {
  selectedTags.value = []
  page.current = 1
  await syncQuery()
  await fetchExplore()
}

const onPageChange = (current: number, pageSize: number) => {
  page.current = current
  page.pageSize = pageSize
  fetchExplore()
}

onMounted(fetchExplore)
</script>

<style scoped>
#tagExploreView {
  max-width: 1280px;
  margin: 0 auto;
  padding: 28px 20px 60px;
  color: #24334d;
}

.explore-hero {
  padding: 32px 34px;
  border: 1px solid rgba(255, 255, 255, 0.7);
  border-radius: 24px;
  background:
    radial-gradient(circle at 8% 10%, rgba(84, 150, 255, 0.18), transparent 30%),
    linear-gradient(135deg, #f4f8ff, #f7fffc);
  box-shadow: 0 18px 48px rgba(61, 89, 141, 0.09);
}

.explore-kicker {
  color: #3577e8;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 2px;
}

.explore-hero h1 {
  margin: 9px 0 8px;
  color: #18243c;
  font-size: 34px;
}

.explore-hero p {
  max-width: 760px;
  margin: 0;
  color: #7a879b;
  font-size: 13px;
  line-height: 1.8;
}

.selected-card,
.tag-card {
  margin-top: 18px;
  border: 1px solid rgba(65, 99, 153, 0.08);
  border-radius: 18px;
  box-shadow: 0 10px 28px rgba(53, 78, 118, 0.05);
}

.selected-heading,
.tag-heading,
.result-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.selected-heading {
  margin-bottom: 14px;
}

.selected-heading strong,
.tag-heading strong {
  margin-right: 10px;
  color: #2c3d58;
}

.selected-heading span,
.tag-heading span,
.selected-tip {
  color: #8a96a9;
  font-size: 12px;
}

.selected-tip {
  line-height: 32px;
}

.tag-heading {
  margin-bottom: 18px;
}

.tag-cloud {
  display: flex;
  flex-wrap: wrap;
  gap: 9px;
}

.explore-tag {
  margin-inline-end: 0;
  padding: 7px 13px;
  color: #50617a;
  border: 1px solid transparent;
  border-radius: 999px;
  background: #f2f6fb;
}

.explore-tag.ant-tag-checkable-checked {
  color: #fff;
  background: linear-gradient(96deg, #3069e8, #16a58d);
}

.tag-count {
  margin-left: 5px;
  opacity: 0.72;
  font-size: 11px;
}

.result-heading {
  max-width: 1120px;
  margin: 30px auto 18px;
  color: #7d8aa1;
  font-size: 13px;
}

.result-heading strong {
  color: #24334d;
  font-size: 20px;
}

.result-filter {
  margin-left: 8px;
  color: #3577e8;
}

.result-note {
  font-size: 12px;
}

.explore-empty {
  padding: 60px 0;
}

.explore-pagination {
  margin-top: 28px;
  text-align: right;
}

@media (max-width: 640px) {
  #tagExploreView {
    padding: 18px 12px 44px;
  }

  .explore-hero {
    padding: 24px 20px;
  }

  .explore-hero h1 {
    font-size: 28px;
  }

  .selected-heading,
  .tag-heading,
  .result-heading {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>