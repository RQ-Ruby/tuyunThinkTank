<template>
  <section class="archive-explorer">
    <div class="mode-bar">
      <div class="search-modes" role="tablist" :aria-label="localeStore.ll('Search modes', '检索方式')">
        <button
          v-for="mode in modes"
          :key="mode.value"
          type="button"
          role="tab"
          class="search-mode"
          :class="{ active: searchMode === mode.value }"
          :aria-selected="searchMode === mode.value"
          @click="switchMode(mode.value)"
        >
          <span class="mode-number">{{ mode.number }}</span>
          <span>{{ mode.label }}</span>
        </button>
      </div>
      <span class="archive-total" aria-live="polite">{{ total }} {{ localeStore.ll('images', '张图片') }}</span>
    </div>

    <div class="search-field" :class="{ 'is-reference': searchMode === 'similar', 'has-ai-toggle': searchMode === 'semantic' }">
      <SearchOutlined class="search-leading" aria-hidden="true" />
      <template v-if="searchMode === 'keyword'">
        <input
          v-model="searchParams.searchText"
          type="search"
          :aria-label="localeStore.ll('Search the public image library', '搜索公共图片图库')"
          :placeholder="localeStore.ll('Search titles, categories, tags or descriptions', '搜索标题、分类、标签或简介')"
          @keyup.enter="doSearch"
        />
      </template>
      <template v-else-if="searchMode === 'semantic'">
        <input
          v-model="semanticQuery"
          type="search"
          :aria-label="localeStore.ll('Describe the image you need', '描述需要的画面')"
          :placeholder="localeStore.ll('Describe the subject, setting, light or composition', '描述主体、场景、光线或构图')"
          @keyup.enter="doSearch"
        />
      </template>
      <template v-else>
        <div class="reference-control">
          <button v-if="referencePreviewUrl" type="button" class="reference-preview" :aria-label="localeStore.ll('Preview reference image', '预览参考图')" @click="openReferencePreview">
            <img :src="referencePreviewUrl" :alt="referenceFile?.name || ''" />
          </button>
          <button type="button" class="reference-picker" @click="chooseReferenceFile">
            <PictureOutlined v-if="!referencePreviewUrl" aria-hidden="true" />
            <span class="reference-name">{{ referenceFile?.name || localeStore.ll('Choose a reference image', '选择一张参考图片') }}</span>
            <span class="reference-action">{{ referenceFile ? localeStore.ll('Change', '更换') : localeStore.ll('Browse', '浏览') }}</span>
          </button>
        </div>
        <input ref="referenceFileInput" class="hidden-file" type="file" accept="image/*" @change="onReferenceFileChange" />
      </template>

      <label
        v-if="searchMode === 'semantic'"
        class="ai-search-toggle"
        :class="{ active: aiEnabled }"
      >
        <input v-model="aiEnabled" type="checkbox" :aria-label="localeStore.ll('Enable AI search', '启用 AI 检索')" />
        <span class="ai-check" aria-hidden="true">✓</span>
        <span>{{ localeStore.ll('AI search', 'AI 检索') }}</span>
      </label>
      <button
        type="button"
        class="search-submit"
        :disabled="loading || (searchMode === 'semantic' && !semanticQuery.trim()) || (searchMode === 'similar' && !referenceFile)"
        @click="doSearch"
      >
        <span v-if="isAiSearching">{{ localeStore.ll('AI searching', 'AI 检索中') }}</span>
        <span v-else>{{ aiEnabled && searchMode === 'semantic' ? localeStore.ll('AI search', 'AI 检索') : localeStore.ll('Search', '检索') }}</span>
        <span v-if="isAiSearching" class="ai-search-spinner" aria-hidden="true"></span>
        <span v-else class="submit-arrow" aria-hidden="true">→</span>
      </button>
    </div>

    <div v-if="isAiSearching" class="ai-search-status" role="status" aria-live="polite">
      <span class="ai-status-mark" aria-hidden="true"></span>
      <span>
        <strong>{{ localeStore.ll('AI search in progress', 'AI 检索中') }}</strong>
        <small>{{ localeStore.ll('Understanding the request, merging candidates and reviewing the images.', '正在理解画面、合并多路候选并进行视觉复核。') }}</small>
      </span>
    </div>

    <div class="search-foot">
      <span>{{ modeHint }}</span>
      <button v-if="hasActiveFilter" type="button" @click="resetFilters">{{ localeStore.ll('Clear search', '清除检索条件') }}</button>
    </div>

    <div v-if="searchMode === 'keyword'" class="filter-bar">
      <div class="filter-actions">
        <button
          type="button"
          class="filter-trigger"
          :class="{ active: activeFilterPanel === 'category' }"
          :aria-expanded="activeFilterPanel === 'category'"
          @click="toggleFilterPanel('category')"
        >
          <span class="filter-label">{{ localeStore.ll('Category', '分类') }}</span>
          <strong>{{ activeCategoryLabel }}</strong>
          <DownOutlined class="filter-chevron" :class="{ open: activeFilterPanel === 'category' }" aria-hidden="true" />
        </button>
        <button
          type="button"
          class="filter-trigger"
          :class="{ active: activeFilterPanel === 'tags' }"
          :aria-expanded="activeFilterPanel === 'tags'"
          @click="toggleFilterPanel('tags')"
        >
          <span class="filter-label">{{ localeStore.ll('Tags', '标签') }}</span>
          <strong>{{ tagSummary }}</strong>
          <DownOutlined class="filter-chevron" :class="{ open: activeFilterPanel === 'tags' }" aria-hidden="true" />
        </button>
        <span v-if="filterCount" class="filter-count">{{ filterCount }} {{ localeStore.ll('active', '项已选') }}</span>
      </div>


    </div>

    <Transition name="filter-reveal">
      <div v-if="searchMode === 'keyword' && activeFilterPanel" class="filter-panel">
        <div class="filter-panel__head">
          <div>
            <span class="filter-panel__eyebrow">{{ localeStore.ll('Refine collection', '筛选图库') }}</span>
            <strong>{{ filterPanelTitle }}</strong>
          </div>
          <button type="button" class="panel-close" :aria-label="localeStore.ll('Close filters', '关闭筛选')" @click="closeFilterPanel">
            <CloseOutlined aria-hidden="true" />
          </button>
        </div>

        <div v-if="activeFilterPanel === 'category'" class="category-options">
          <button type="button" :class="{ selected: selectedCategory === 'all' }" :aria-pressed="selectedCategory === 'all'" @click="selectCategory('all')">
            <span>{{ localeStore.ll('All categories', '全部分类') }}</span>
            <span class="option-mark" aria-hidden="true">✓</span>
          </button>
          <button
            v-for="category in categoryList"
            :key="category"
            type="button"
            :class="{ selected: selectedCategory === category }"
            :aria-pressed="selectedCategory === category"
            @click="selectCategory(category)"
          >
            <span>{{ localeStore.entity(category) }}</span>
            <span class="option-mark" aria-hidden="true">✓</span>
          </button>
        </div>

        <div v-else class="tag-options">
          <button
            v-for="tag in tagList"
            :key="tag"
            type="button"
            :class="{ selected: selectedTags.includes(tag) }"
            :aria-pressed="selectedTags.includes(tag)"
            @click="toggleTag(tag)"
          >
            <span class="tag-check" aria-hidden="true">{{ selectedTags.includes(tag) ? '✓' : '' }}</span>
            <span>{{ localeStore.entity(tag) }}</span>
          </button>
        </div>
      </div>
    </Transition>

    <div class="result-bar">
      <div class="result-heading">
        <span class="result-kicker">{{ localeStore.ll('RESULTS', '检索结果') }}</span>
        <strong>{{ loading ? localeStore.ll('Updating selection', '正在更新图片') : resultHeading }}</strong>
      </div>
      <span class="result-meta">{{ resultPageLabel }}</span>
    </div>

    <PictureList :data-list="dataList" :loading="loading" :match-map="visibleMatchMap" />

    <div v-if="total > (searchParams.pageSize ?? 18)" class="pagination-row">
      <a-pagination
        :current="searchParams.current"
        :page-size="searchParams.pageSize"
        :total="total"
        :show-size-changer="false"
        @change="onPageChange"
      />
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { CloseOutlined, DownOutlined, PictureOutlined, SearchOutlined } from '@ant-design/icons-vue'
import { useRoute, useRouter } from 'vue-router'
import {
  listPictureTagCategoryUsingGet,
  searchKeywordUsingPost,
  searchSemanticUsingPost,
  searchSimilarUsingPost,
} from '@/api/pictureController'
import PictureList from '@/components/PictureList.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'

type SearchMode = 'keyword' | 'semantic' | 'similar'
type FilterPanel = 'category' | 'tags'

interface ExplorerRouteState {
  mode: SearchMode
  q: string
  category: string
  tags: string[]
  page: number
  ai: boolean
}

const EMPTY_MATCH_MAP: Record<string, API.PictureMatchVO> = {}
const route = useRoute()
const router = useRouter()
const localeStore = useLocaleStore()
const categoryList = ref<string[]>([])
const tagList = ref<string[]>([])

const initialQuery = readExplorerQuery(route.query)
const searchMode = ref<SearchMode>(initialQuery.mode)
const semanticQuery = ref(initialQuery.mode === 'semantic' ? initialQuery.q : '')
const aiEnabled = ref(initialQuery.ai)
const referenceFile = ref<File>()
const referencePreviewUrl = ref('')
const referenceFileInput = ref<HTMLInputElement>()
const selectedCategory = ref(initialQuery.mode === 'keyword' ? initialQuery.category : 'all')
const selectedTags = ref(initialQuery.mode === 'keyword' ? initialQuery.tags : [])
const activeFilterPanel = ref<FilterPanel | null>(null)
const dataList = ref<API.PictureVO[]>([])
const matchMap = ref<Record<string, API.PictureMatchVO>>({})
const total = ref(0)
const loading = ref(true)

const searchParams = reactive<API.PictureQueryRequest>({
  current: initialQuery.page,
  pageSize: 20,
  sortField: 'createTime',
  sortOrder: 'descend',
  searchText: initialQuery.mode === 'keyword' ? initialQuery.q : undefined,
})

const modes = computed(() => [
  { value: 'keyword' as const, number: '01', label: localeStore.ll('Keyword search', '关键词检索') },
  { value: 'semantic' as const, number: '02', label: localeStore.ll('Scene search', '画面描述检索') },
  { value: 'similar' as const, number: '03', label: localeStore.ll('Image search', '相似图检索') },
])

const hasActiveFilter = computed(() => {
  if (searchMode.value === 'keyword') return selectedCategory.value !== 'all' || selectedTags.value.length > 0 || Boolean(searchParams.searchText?.trim())
  if (searchMode.value === 'semantic') return Boolean(semanticQuery.value.trim())
  return Boolean(referenceFile.value)
})

const modeHint = computed(() => {
  if (searchMode.value === 'keyword') return localeStore.ll('Press Enter to search. Filters update the results immediately.', '按回车搜索；选择筛选条件后，结果会立即更新。')
  if (searchMode.value === 'semantic') return aiEnabled.value ? localeStore.ll('The model merges visual, tag and graph candidates, then reviews the images.', '大模型会合并画面向量、标签和图谱候选，再进行视觉复核，耗时约十几秒。') : localeStore.ll('Describe the image in natural language to find a close visual match.', '用自然语言描述画面，查找视觉内容接近的图片。')
  return localeStore.ll('Upload one reference image. It is used for this search only.', '上传一张参考图，仅用于本次相似图片检索。')
})

const filterCount = computed(() => (selectedCategory.value === 'all' ? 0 : 1) + selectedTags.value.length)
const activeCategoryLabel = computed(() => selectedCategory.value === 'all' ? localeStore.ll('All categories', '全部分类') : localeStore.entity(selectedCategory.value))
const tagSummary = computed(() => {
  if (!selectedTags.value.length) return localeStore.ll('Any tag', '全部标签')
  if (selectedTags.value.length === 1) return localeStore.entity(selectedTags.value[0])
  return localeStore.ll(`${selectedTags.value.length} selected`, `已选 ${selectedTags.value.length} 项`)
})
const filterPanelTitle = computed(() => activeFilterPanel.value === 'tags'
  ? localeStore.ll('Choose one or more tags', '选择一个或多个标签')
  : localeStore.ll('Choose a category', '选择一个分类'))
const visibleMatchMap = computed(() => searchMode.value === 'keyword' ? EMPTY_MATCH_MAP : matchMap.value)
const isAiSearching = computed(() => loading.value && searchMode.value === 'semantic' && aiEnabled.value)
const resultHeading = computed(() => {
  if (searchMode.value === 'semantic') return aiEnabled.value ? localeStore.ll('AI matches', 'AI 综合匹配') : localeStore.ll('Visual matches', '视觉匹配结果')
  if (searchMode.value === 'similar') return localeStore.ll('Similar images', '相似图片')
  return hasActiveFilter.value ? localeStore.ll('Filtered images', '筛选后的图片') : localeStore.ll('All public images', '全部公共图片')
})
const resultPageLabel = computed(() => {
  if (!total.value) return localeStore.ll('No matching images', '没有匹配的图片')
  const current = searchParams.current ?? 1
  const pageSize = searchParams.pageSize ?? 18
  const start = (current - 1) * pageSize + 1
  const end = Math.min(current * pageSize, total.value)
  return localeStore.ll(`Showing ${start}–${end} of ${total.value}`, `当前显示 ${start}–${end}，共 ${total.value} 张`)
})

function readQueryString(value: unknown): string {
  const raw = Array.isArray(value) ? value.find((item) => typeof item === 'string') : value
  return typeof raw === 'string' ? raw.trim() : ''
}

function readQueryTags(value: unknown): string[] {
  const values = Array.isArray(value) ? value : value == null ? [] : [value]
  const tags = values.flatMap((item) => typeof item === 'string' ? item.split(',') : [])
  return Array.from(new Set(tags.map((tag) => tag.trim()).filter(Boolean)))
}

function normaliseMode(value: unknown): SearchMode {
  return value === 'semantic' || value === 'similar' ? value : 'keyword'
}

function normalisePage(value: unknown): number {
  const parsed = Number.parseInt(readQueryString(value), 10)
  return Number.isFinite(parsed) && parsed > 0 ? parsed : 1
}

function readExplorerQuery(query: typeof route.query): ExplorerRouteState {
  return {
    mode: normaliseMode(query.mode),
    q: readQueryString(query.q),
    category: readQueryString(query.category) || 'all',
    tags: readQueryTags(query.tags),
    page: normalisePage(query.page),
    ai: readQueryString(query.ai) === '1',
  }
}

function currentSearchText(): string {
  if (searchMode.value === 'keyword') return searchParams.searchText?.trim() ?? ''
  if (searchMode.value === 'semantic') return semanticQuery.value.trim()
  return ''
}

function sameTags(left: string[], right: string[]): boolean {
  return left.length === right.length && left.every((tag, index) => tag === right[index])
}

function routeStateMatches(next: ExplorerRouteState): boolean {
  if (next.mode !== searchMode.value || next.page !== (searchParams.current ?? 1)) return false
  if (next.mode === 'keyword') {
    return next.q === currentSearchText()
      && next.category === selectedCategory.value
      && sameTags(next.tags, selectedTags.value)
  }
  if (next.mode === 'semantic') return next.q === semanticQuery.value.trim() && next.ai === aiEnabled.value
  return true
}

function applyRouteState(next: ExplorerRouteState) {
  searchMode.value = next.mode
  searchParams.current = next.page
  if (next.mode === 'keyword') {
    searchParams.searchText = next.q
    selectedCategory.value = next.category
    selectedTags.value = next.tags
    return
  }
  selectedCategory.value = 'all'
  selectedTags.value = []
  if (next.mode === 'semantic') {
    semanticQuery.value = next.q
    aiEnabled.value = next.ai
  }
}

function buildRouteQuery(): Record<string, string | string[]> {
  const query: Record<string, string | string[]> = {
    mode: searchMode.value,
    page: String(searchParams.current ?? 1),
  }
  const q = currentSearchText()
  if (q) query.q = q
  if (searchMode.value === 'semantic' && aiEnabled.value) query.ai = '1'
  if (searchMode.value === 'keyword') {
    if (selectedCategory.value !== 'all') query.category = selectedCategory.value
    if (selectedTags.value.length) query.tags = [...selectedTags.value]
  }
  return query
}

function syncRouteQuery() {
  void router.replace({ query: buildRouteQuery() })
}

function clearResults() {
  dataList.value = []
  matchMap.value = {}
  total.value = 0
  loading.value = false
}

const normaliseMatchRecords = (payload: any) => {
  const container = payload?.data ?? payload
  const records = Array.isArray(container) ? container : container?.records ?? container?.list ?? []
  return {
    records: (Array.isArray(records) ? records : []).map((item: any) => {
      if (item?.picture) return item as API.PictureMatchVO
      if (item?.id) return { ...item, picture: item } as API.PictureMatchVO
      return item as API.PictureMatchVO
    }),
    total: Number(container?.total ?? (Array.isArray(records) ? records.length : 0)),
  }
}

const applySearchResult = (payload: any) => {
  const normalized = normaliseMatchRecords(payload)
  const nextData: API.PictureVO[] = []
  const nextMap: Record<string, API.PictureMatchVO> = {}
  normalized.records.forEach((item) => {
    if (!item.picture?.id) return
    nextData.push(item.picture)
    nextMap[String(item.picture.id)] = item
  })
  dataList.value = nextData
  matchMap.value = nextMap
  total.value = normalized.total
}

const getTagCategoryOptions = async () => {
  try {
    const res = await listPictureTagCategoryUsingGet()
    if (res.data.code === 0 && res.data.data) {
      tagList.value = res.data.data.tagList ?? []
      categoryList.value = res.data.data.categoryList ?? []
    }
  } catch {
    tagList.value = ['自然', '建筑', '海岸', '极简', '森林', '人文', '城市', '山谷', '桥梁', '河流']
    categoryList.value = ['自然', '建筑', '人文', '城市', '极简', '静物']
  }
}

const fetchData = async () => {
  loading.value = true
  try {
    const current = searchParams.current ?? 1
    const pageSize = searchParams.pageSize ?? 18
    let res: any
    if (searchMode.value === 'semantic') {
      if (!semanticQuery.value.trim()) {
        clearResults()
        return
      }
      res = await searchSemanticUsingPost({ query: semanticQuery.value.trim(), aiEnabled: aiEnabled.value, current, pageSize })
    } else if (searchMode.value === 'similar') {
      if (!referenceFile.value) {
        clearResults()
        return
      }
      res = await searchSimilarUsingPost(referenceFile.value, { current, pageSize, limit: pageSize })
    } else {
      res = await searchKeywordUsingPost({
        searchText: searchParams.searchText?.trim() || undefined,
        category: selectedCategory.value === 'all' ? undefined : selectedCategory.value,
        tags: selectedTags.value.length ? [...selectedTags.value] : undefined,
        current,
        pageSize,
      })
    }
    if (res.data.code === 0) applySearchResult(res.data.data)
    else throw new Error(res.data.message || localeStore.ll('Search failed', '搜索失败'))
  } catch (error: any) {
    dataList.value = []
    matchMap.value = {}
    total.value = 0
    message.error(localeStore.ll('Unable to load the archive: ', '图库加载失败：') + (error?.response?.data?.message || error?.message || localeStore.ll('Please try again later', '请稍后重试')))
  } finally {
    loading.value = false
  }
}

const refreshForCurrentMode = () => {
  if (searchMode.value === 'keyword') {
    void fetchData()
    return
  }
  if (searchMode.value === 'semantic' && semanticQuery.value.trim()) {
    void fetchData()
    return
  }
  if (searchMode.value === 'similar' && referenceFile.value) {
    void fetchData()
    return
  }
  clearResults()
}

const toggleFilterPanel = (panel: FilterPanel) => {
  activeFilterPanel.value = activeFilterPanel.value === panel ? null : panel
}

const closeFilterPanel = () => {
  activeFilterPanel.value = null
}

const doSearch = () => {
  if (searchMode.value === 'semantic' && !semanticQuery.value.trim()) {
    message.warning(localeStore.ll('Describe the image you need', '请先描述想找的画面'))
    return
  }
  if (searchMode.value === 'similar' && !referenceFile.value) {
    message.warning(localeStore.ll('Choose a reference image first', '请先选择一张参考图'))
    return
  }
  activeFilterPanel.value = null
  searchParams.current = 1
  syncRouteQuery()
  void fetchData()
}

const switchMode = (mode: SearchMode) => {
  if (searchMode.value === mode) return
  searchMode.value = mode
  searchParams.current = 1
  selectedCategory.value = 'all'
  selectedTags.value = []
  activeFilterPanel.value = null
  syncRouteQuery()
  refreshForCurrentMode()
}

const selectCategory = (category: string) => {
  selectedCategory.value = category
  activeFilterPanel.value = null
  doSearch()
}

const toggleTag = (tag: string) => {
  selectedTags.value = selectedTags.value.includes(tag)
    ? selectedTags.value.filter((item) => item !== tag)
    : [...selectedTags.value, tag]
  doSearch()
  activeFilterPanel.value = 'tags'
}

const chooseReferenceFile = () => referenceFileInput.value?.click()
const clearReferencePreview = () => {
  if (referencePreviewUrl.value) URL.revokeObjectURL(referencePreviewUrl.value)
  referencePreviewUrl.value = ''
}
const openReferencePreview = () => {
  if (referencePreviewUrl.value) window.open(referencePreviewUrl.value, '_blank', 'noopener,noreferrer')
}
const onReferenceFileChange = (event: Event) => {
  const input = event.target as HTMLInputElement
  clearReferencePreview()
  referenceFile.value = input.files?.[0]
  if (referenceFile.value) {
    referencePreviewUrl.value = URL.createObjectURL(referenceFile.value)
    doSearch()
  }
}
onBeforeUnmount(clearReferencePreview)

const resetFilters = () => {
  searchMode.value = 'keyword'
  selectedCategory.value = 'all'
  selectedTags.value = []
  searchParams.searchText = ''
  semanticQuery.value = ''
  aiEnabled.value = false
  referenceFile.value = undefined
  clearReferencePreview()
  activeFilterPanel.value = null
  if (referenceFileInput.value) referenceFileInput.value.value = ''
  doSearch()
}

const onPageChange = (page: number) => {
  searchParams.current = page
  activeFilterPanel.value = null
  syncRouteQuery()
  void fetchData()
}

watch(
  () => route.fullPath,
  () => {
    const next = readExplorerQuery(route.query)
    if (routeStateMatches(next)) return
    applyRouteState(next)
    activeFilterPanel.value = null
    refreshForCurrentMode()
  },
)

onMounted(async () => {
  syncRouteQuery()
  await Promise.all([getTagCategoryOptions(), fetchData()])
})
</script>

<style scoped>
.archive-explorer {
  min-width: 0;
  color: var(--ty-ink);
}

.mode-bar {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 24px;
  margin-bottom: 18px;
}

.search-modes {
  display: grid;
  width: min(720px, 100%);
  min-width: 0;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 4px;
  padding: 4px;
  border: 1px solid var(--ty-line);
  border-radius: 11px;
  background: rgba(255, 255, 255, 0.56);
}

.search-mode {
  display: inline-flex;
  min-height: 48px;
  align-items: center;
  justify-content: center;
  gap: 9px;
  padding: 9px 14px;
  color: var(--ty-muted);
  border: 0;
  border-radius: 7px;
  background: transparent;
  font-size: 12px;
  font-weight: 650;
  line-height: 1.4;
  cursor: pointer;
  transition: color 0.2s ease, background 0.2s ease, transform 0.2s ease, box-shadow 0.2s ease;
}

.search-mode:hover {
  color: var(--ty-ink);
  background: rgba(17, 17, 15, 0.055);
}

.search-mode.active {
  color: #fff;
  background: var(--ty-ink);
  box-shadow: inset 0 0 0 1px rgba(255, 255, 255, 0.08);
}

.search-mode.active:hover {
  color: #fff;
  background: var(--ty-ink);
  transform: translateY(-1px);
}

.mode-number {
  color: var(--ty-muted-light);
  font-size: 8px;
  font-weight: 650;
  letter-spacing: 0.08em;
}

.search-mode.active .mode-number {
  color: rgba(255, 255, 255, 0.5);
}

.archive-total {
  position: absolute;
  top: 50%;
  right: 0;
  flex: none;
  padding-right: 2px;
  color: var(--ty-muted);
  font-size: 10px;
  line-height: 1.5;
  transform: translateY(-50%);
  white-space: nowrap;
}

.search-field {
  display: grid;
  width: min(720px, 100%);
  min-height: 50px;
  grid-template-columns: auto minmax(0, 1fr) auto;
  align-items: center;
  gap: 11px;
  margin-right: auto;
  margin-left: 0;
  padding: 0 5px 0 13px;
  border: 1px solid rgba(17, 17, 15, 0.09);
  border-radius: 12px;
  background: rgba(255, 255, 255, 0.82);
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.035);
  transition: border-color 0.2s ease, background 0.2s ease, box-shadow 0.2s ease;
}

.search-field:hover {
  border-color: rgba(17, 17, 15, 0.14);
}

.search-field:focus-within {
  border-color: rgba(17, 17, 15, 0.22);
  background: #ffffff;
  box-shadow: 0 14px 34px rgba(0, 0, 0, 0.06);
}

.search-leading {
  color: var(--ty-muted);
  font-size: 17px;
}

.search-field input {
  width: 100%;
  min-width: 0;
  height: 48px;
  padding: 0;
  color: var(--ty-ink);
  border: 0;
  outline: 0;
  background: transparent;
  font-size: 13px;
  font-weight: 430;
  line-height: 1.5;
}

.search-field input::placeholder {
  color: #949494;
  opacity: 1;
}

.search-field.has-ai-toggle {
  grid-template-columns: auto minmax(0, 1fr) auto auto;
}

.ai-search-toggle {
  position: relative;
  display: inline-flex;
  min-height: 32px;
  align-items: center;
  gap: 6px;
  padding: 0 4px;
  color: var(--ty-muted);
  font-size: 10px;
  font-weight: 650;
  line-height: 1;
  white-space: nowrap;
  cursor: pointer;
  user-select: none;
  transition: color 0.2s ease;
}

.ai-search-toggle:hover,
.ai-search-toggle.active {
  color: var(--ty-ink);
}

.ai-search-toggle input {
  position: absolute;
  width: 1px;
  height: 1px;
  opacity: 0;
  pointer-events: none;
}

.ai-check {
  display: grid;
  width: 14px;
  height: 14px;
  color: transparent;
  border: 1px solid rgba(17, 17, 15, 0.26);
  border-radius: 3px;
  font-size: 9px;
  line-height: 1;
  place-items: center;
  transition: color 0.18s ease, border-color 0.18s ease, background 0.18s ease, transform 0.18s ease;
}

.ai-search-toggle.active .ai-check {
  color: #fff;
  border-color: var(--ty-ink);
  background: var(--ty-ink);
  transform: scale(1.04);
}

.ai-search-spinner {
  width: 12px;
  height: 12px;
  border: 1px solid rgba(255, 255, 255, 0.35);
  border-top-color: #fff;
  border-radius: 50%;
  animation: ai-spin 0.8s linear infinite;
}

.ai-search-status {
  display: flex;
  width: min(720px, 100%);
  align-items: center;
  gap: 10px;
  margin-top: 10px;
  padding: 10px 3px 0;
  color: var(--ty-muted);
  font-size: 10px;
  line-height: 1.5;
}

.ai-search-status > span:last-child {
  display: grid;
  gap: 2px;
}

.ai-search-status strong {
  color: var(--ty-ink);
  font-size: 10px;
  font-weight: 650;
  letter-spacing: 0.02em;
}

.ai-search-status small {
  font-size: 10px;
  font-weight: 400;
}

.ai-status-mark {
  width: 16px;
  height: 16px;
  flex: none;
  border: 1px solid rgba(17, 17, 15, 0.16);
  border-top-color: var(--ty-ink);
  border-radius: 50%;
  animation: ai-spin 1s linear infinite;
}

@keyframes ai-spin {
  to { transform: rotate(360deg); }
}
.search-submit {
  display: inline-flex;
  min-height: 36px;
  align-items: center;
  justify-content: center;
  gap: 14px;
  padding: 0 15px;
  color: #fff;
  border: 0;
  border-radius: 8px;
  background: var(--ty-ink);
  font-size: 10px;
  font-weight: 700;
  line-height: 1;
  cursor: pointer;
  transition: gap 0.22s ease, opacity 0.2s ease, transform 0.22s ease;
}

.search-submit:hover:not(:disabled) {
  gap: 23px;
  transform: translateY(-1px);
}

.search-submit:disabled {
  color: #8f8f8f;
  background: #e4e4e4;
  cursor: not-allowed;
}

.submit-arrow {
  font-size: 13px;
  font-weight: 400;
}

.reference-control { display: flex; min-width: 0; align-items: center; gap: 9px; }

.reference-preview {
  display: grid;
  width: 38px;
  height: 38px;
  flex: none;
  overflow: hidden;
  padding: 0;
  border: 1px solid #d9d9d9;
  border-radius: 8px;
  background: #eeeeee;
  place-items: center;
  cursor: zoom-in;
}

.reference-preview img { width: 100%; height: 100%; object-fit: cover; }
.reference-picker {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 10px;
  padding: 10px 0;
  color: var(--ty-ink);
  border: 0;
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.reference-picker:hover .reference-name {
  opacity: 0.58;
}

.reference-name {
  overflow: hidden;
  min-width: 0;
  font-size: 13px;
  line-height: 1.5;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: opacity 0.2s ease;
}

.reference-action {
  flex: none;
  margin-left: 4px;
  color: var(--ty-muted);
  font-size: 9px;
  font-weight: 650;
}

.hidden-file {
  display: none;
}

.search-foot {
  display: flex;
  width: min(720px, 100%);
  margin-right: auto;
  margin-left: 0;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
  padding: 10px 4px 0;
  color: var(--ty-muted);
  font-size: 10px;
  line-height: 1.55;
}

.search-foot button {
  flex: none;
  padding: 0;
  color: var(--ty-ink);
  border: 0;
  background: transparent;
  font-size: 10px;
  line-height: 1.55;
  cursor: pointer;
}

.search-foot button:hover {
  opacity: 0.55;
}

.filter-bar {
  display: flex;
  width: min(720px, 100%);
  margin-right: auto;
  margin-left: 0;
  align-items: flex-start;
  justify-content: space-between;
  gap: 24px;
  padding-top: 21px;
}

.filter-actions {
  display: flex;
  min-width: 0;
  flex-wrap: wrap;
  align-items: center;
  gap: 2px;
}

.filter-trigger {
  display: inline-flex;
  min-height: 36px;
  align-items: center;
  gap: 8px;
  padding: 7px 10px;
  color: var(--ty-muted);
  border: 0;
  border-radius: 8px;
  background: transparent;
  line-height: 1.4;
  cursor: pointer;
  transition: color 0.2s ease, background 0.2s ease;
}

.filter-trigger:hover,
.filter-trigger.active {
  color: var(--ty-ink);
  background: rgba(17, 17, 15, 0.05);
}

.filter-label {
  font-size: 9px;
  font-weight: 620;
  letter-spacing: 0.02em;
}

.filter-trigger strong {
  max-width: 210px;
  overflow: hidden;
  color: var(--ty-ink);
  font-size: 10px;
  font-weight: 650;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.filter-chevron {
  color: var(--ty-muted-light);
  font-size: 8px;
  transition: transform 0.22s ease;
}

.filter-chevron.open {
  transform: rotate(180deg);
}

.filter-count {
  margin-left: 4px;
  color: var(--ty-muted);
  font-size: 9px;
  line-height: 1.4;
  white-space: nowrap;
}


.filter-panel {
  margin-top: 12px;
  padding: 23px 24px 25px;
  border-radius: 16px;
  background: #f4f4f4;
}

.filter-panel__head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 18px;
}

.filter-panel__head > div {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.filter-panel__eyebrow {
  color: var(--ty-muted);
  font-size: 8px;
  font-weight: 650;
  letter-spacing: 0.12em;
  line-height: 1.4;
}

.filter-panel__head strong {
  color: var(--ty-ink);
  font-size: 13px;
  font-weight: 590;
  line-height: 1.45;
}

.panel-close {
  display: inline-flex;
  width: 30px;
  height: 30px;
  flex: none;
  align-items: center;
  justify-content: center;
  padding: 0;
  color: var(--ty-muted);
  border: 0;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.46);
  font-size: 11px;
  cursor: pointer;
  transition: color 0.2s ease, background 0.2s ease;
}

.panel-close:hover {
  color: var(--ty-ink);
  background: rgba(255, 255, 255, 0.78);
}

.category-options {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 2px 14px;
}

.category-options button {
  display: flex;
  min-height: 38px;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 8px 9px;
  color: var(--ty-muted);
  border: 0;
  border-radius: 7px;
  background: transparent;
  font-size: 11px;
  line-height: 1.5;
  text-align: left;
  cursor: pointer;
  transition: color 0.18s ease, background 0.18s ease;
}

.category-options button:hover {
  color: var(--ty-ink);
  background: rgba(255, 255, 255, 0.4);
}

.category-options button.selected {
  color: var(--ty-ink);
  background: rgba(255, 255, 255, 0.68);
  font-weight: 620;
}

.option-mark {
  color: var(--ty-ink);
  font-size: 10px;
  opacity: 0;
}

.category-options button.selected .option-mark {
  opacity: 1;
}

.tag-options {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 4px 18px;
}

.tag-options button {
  display: flex;
  min-width: 0;
  align-items: center;
  gap: 9px;
  padding: 7px 8px;
  color: var(--ty-muted);
  border: 0;
  border-radius: 7px;
  background: transparent;
  font-size: 11px;
  line-height: 1.5;
  text-align: left;
  cursor: pointer;
  transition: color 0.18s ease, background 0.18s ease;
}

.tag-options button:hover {
  color: var(--ty-ink);
  background: rgba(255, 255, 255, 0.4);
}

.tag-options button.selected {
  color: var(--ty-ink);
  background: rgba(255, 255, 255, 0.68);
  font-weight: 620;
}

.tag-check {
  display: inline-flex;
  width: 13px;
  height: 13px;
  flex: none;
  align-items: center;
  justify-content: center;
  color: #fff;
  border-radius: 3px;
  background: rgba(17, 17, 15, 0.12);
  font-size: 8px;
  line-height: 1;
}

.tag-options button.selected .tag-check {
  background: var(--ty-ink);
}

.filter-reveal-enter-active,
.filter-reveal-leave-active {
  transition: opacity 0.26s ease, transform 0.26s cubic-bezier(0.2, 0.7, 0.2, 1);
}

.filter-reveal-enter-from,
.filter-reveal-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}

.result-bar {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 24px;
  padding: 34px 2px 19px;
}

.result-heading {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.result-kicker {
  color: var(--ty-muted);
  font-size: 8px;
  font-weight: 650;
  letter-spacing: 0.12em;
  line-height: 1.4;
}

.result-heading strong {
  color: var(--ty-ink);
  font-size: 12px;
  font-weight: 590;
  line-height: 1.45;
}

.result-meta {
  color: var(--ty-muted);
  font-size: 9px;
  line-height: 1.5;
  text-align: right;
}

.pagination-row {
  display: flex;
  justify-content: center;
  margin-top: 54px;
}

.pagination-row :deep(.ant-pagination) {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 2px;
}

.pagination-row :deep(.ant-pagination-item),
.pagination-row :deep(.ant-pagination-prev),
.pagination-row :deep(.ant-pagination-next) {
  border: 0;
  background: transparent;
}

.pagination-row :deep(.ant-pagination-item a) {
  color: var(--ty-muted);
  font-size: 10px;
}

.pagination-row :deep(.ant-pagination-item-active) {
  background: var(--ty-ink);
}

.pagination-row :deep(.ant-pagination-item-active a) {
  color: #fff;
}

@media (max-width: 1100px) {
  .category-options,
  .tag-options {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 760px) {
  .mode-bar {
    align-items: center;
    flex-direction: column;
    gap: 8px;
    margin-bottom: 13px;
  }

  .search-modes {
    width: 100%;
    overflow: visible;
    padding: 4px;
  }

  .search-mode {
    min-height: 46px;
    padding: 8px 10px;
  }

  .archive-total {
    position: static;
    align-self: flex-end;
    padding-left: 0;
    transform: none;
  }

  .search-field {
    min-height: 52px;
    gap: 10px;
    padding-left: 13px;
  }

  .search-field input {
    height: 48px;
    font-size: 13px;
  }

  .search-submit {
    min-height: 36px;
    padding: 0 14px;
  }

  .search-foot {
    flex-direction: column;
    gap: 5px;
  }

  .filter-bar {
    flex-direction: column;
    gap: 8px;
    padding-top: 17px;
  }

  .filter-actions {
    width: 100%;
  }


  .category-options,
  .tag-options {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .filter-panel {
    padding: 20px 18px 22px;
  }

  .result-bar {
    align-items: flex-start;
    flex-direction: column;
    gap: 8px;
    padding-top: 29px;
  }

  .result-meta {
    text-align: left;
  }
}

@media (max-width: 520px) {
  .ai-search-toggle > span:last-child {
    display: none;
  }

  .mode-number {
    display: none;
  }

  .search-mode {
    padding: 8px 10px;
  }

  .mode-bar {
    gap: 6px;
  }

  .search-field {
    grid-template-columns: auto minmax(0, 1fr) auto;
    padding-right: 6px;
  }

  .search-leading {
    font-size: 13px;
  }

  .search-submit {
    gap: 10px;
    padding: 0 11px;
  }

  .submit-arrow {
    font-size: 13px;
  }

  .reference-picker {
    gap: 7px;
  }

  .reference-action {
    display: none;
  }

  .filter-trigger {
    max-width: 100%;
    padding-inline: 8px;
  }

  .filter-trigger strong {
    max-width: 130px;
  }

  .filter-panel {
    border-radius: 13px;
  }

  .filter-panel__head {
    margin-bottom: 14px;
  }

  .category-options,
  .tag-options {
    gap: 3px 8px;
  }

  .category-options button,
  .tag-options button {
    padding-inline: 6px;
  }

  .pagination-row {
    margin-top: 42px;
  }
}
</style>

