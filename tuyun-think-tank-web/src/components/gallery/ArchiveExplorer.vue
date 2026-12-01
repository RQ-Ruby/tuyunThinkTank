<template>
  <section class="archive-explorer">
    <div class="explorer-summary">
      <div>
        <span class="ty-kicker">{{ localeStore.ll('Public archive search', '公共图库检索') }}</span>
        <strong>{{ activeModeLabel }}</strong>
      </div>
      <div class="result-count">{{ total }} <small>{{ localeStore.ll('ASSETS', '件素材') }}</small></div>
    </div>

    <div class="search-panel">
      <div class="search-modes" role="tablist" :aria-label="localeStore.ll('Search modes', '检索方式')">
        <button
          v-for="mode in modes"
          :key="mode.value"
          type="button"
          :class="{ active: searchMode === mode.value }"
          @click="switchMode(mode.value)"
        >
          {{ mode.label }}
        </button>
      </div>

      <div class="search-main">
        <template v-if="searchMode === 'keyword'">
          <input
            v-model="searchParams.searchText"
            type="search"
            :placeholder="localeStore.ll('Search title, tag, category or description', '搜索名称、标签、分类或简介')"
            @keyup.enter="doSearch"
          />
          <button type="button" @click="doSearch">{{ localeStore.ll('Search', '搜索') }}</button>
        </template>
        <template v-else-if="searchMode === 'semantic'">
          <input
            v-model="semanticQuery"
            type="search"
            :placeholder="localeStore.ll('Describe the image in your mind', '描述你脑海中的画面')"
            @keyup.enter="doSearch"
          />
          <button type="button" @click="doSearch">{{ localeStore.ll('Search', '搜索') }}</button>
        </template>
        <template v-else>
          <button type="button" class="similar-picker" @click="chooseReferenceFile">
            <PictureOutlined />
            {{ referenceFile?.name || localeStore.ll('Choose a reference image', '选择一张参考图') }}
          </button>
          <button type="button" :disabled="!referenceFile" @click="doSearch">{{ localeStore.ll('Compare', '开始比对') }}</button>
          <input ref="referenceFileInput" class="hidden-file" type="file" accept="image/*" @change="onReferenceFileChange" />
        </template>
      </div>

      <div class="search-note">
        <span>{{ modeHint }}</span>
        <button v-if="hasActiveFilter" type="button" @click="resetFilters">{{ localeStore.ll('Clear filters', '清除筛选') }}</button>
      </div>
    </div>

    <div class="filter-strip">
      <div v-if="searchMode === 'keyword'" class="category-filter">
        <button :class="{ active: selectedCategory === 'all' }" type="button" @click="selectCategory('all')">{{ localeStore.ll('All', '全部') }}</button>
        <button v-for="category in categoryList" :key="category" type="button" :class="{ active: selectedCategory === category }" @click="selectCategory(category)">
          {{ localeStore.entity(category) }}
        </button>
      </div>
      <router-link class="curator-link" to="/agent">
        <ThunderboltOutlined /> {{ localeStore.ll('Ask AI Curator', '把需求交给 AI 策展') }} <span>↗</span>
      </router-link>
    </div>

    <div v-if="searchMode === 'keyword'" class="tag-filter">
      <span>{{ localeStore.ll('INDEX', '索引') }}</span>
      <button v-for="tag in tagList" :key="tag" type="button" :class="{ active: selectedTags.includes(tag) }" @click="toggleTag(tag)">
        {{ localeStore.entity(tag) }}
      </button>
    </div>

    <div class="result-bar">
      <span>{{ resultNote }}</span>
      <span>{{ total }} {{ localeStore.ll('results', '条结果') }} / {{ localeStore.ll('page', '第') }} {{ searchParams.current }} {{ localeStore.ll('', '页') }}</span>
    </div>

    <PictureList :data-list="dataList" :loading="loading" :match-map="matchMap" />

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
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { PictureOutlined, ThunderboltOutlined } from '@ant-design/icons-vue'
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

interface ExplorerRouteState {
  mode: SearchMode
  q: string
  category: string
  tags: string[]
  page: number
}

const route = useRoute()
const router = useRouter()
const localeStore = useLocaleStore()
const categoryList = ref<string[]>([])
const tagList = ref<string[]>([])

const initialQuery = readExplorerQuery(route.query)
const searchMode = ref<SearchMode>(initialQuery.mode)
const semanticQuery = ref(initialQuery.mode === 'semantic' ? initialQuery.q : '')
const referenceFile = ref<File>()
const referenceFileInput = ref<HTMLInputElement>()
const selectedCategory = ref(initialQuery.mode === 'keyword' ? initialQuery.category : 'all')
const selectedTags = ref(initialQuery.mode === 'keyword' ? initialQuery.tags : [])
const dataList = ref<API.PictureVO[]>([])
const matchMap = ref<Record<string, API.PictureMatchVO>>({})
const total = ref(0)
const loading = ref(true)

const searchParams = reactive<API.PictureQueryRequest>({
  current: initialQuery.page,
  pageSize: 18,
  sortField: 'createTime',
  sortOrder: 'descend',
  searchText: initialQuery.mode === 'keyword' ? initialQuery.q : undefined,
})

const modes = computed(() => [
  { value: 'keyword' as const, label: localeStore.ll('Keyword', '关键词') },
  { value: 'semantic' as const, label: localeStore.ll('Visual Prompt', '画面描述') },
  { value: 'similar' as const, label: localeStore.ll('Image Match', '以图搜图') },
])

const activeModeLabel = computed(() => modes.value.find((mode) => mode.value === searchMode.value)?.label || modes.value[0].label)
const hasActiveFilter = computed(() => {
  if (searchMode.value === 'keyword') return selectedCategory.value !== 'all' || selectedTags.value.length > 0 || Boolean(searchParams.searchText?.trim())
  if (searchMode.value === 'semantic') return Boolean(semanticQuery.value.trim())
  return Boolean(referenceFile.value)
})
const modeHint = computed(() => {
  if (searchMode.value === 'keyword') return localeStore.ll('Search by title, tag, category or description', '按标题、标签、分类与简介联合检索')
  if (searchMode.value === 'semantic') return localeStore.ll('Describe the image you need', '用自然语言描述画面，匹配视觉语义')
  return localeStore.ll('The reference image is used for this search only', '参考图仅用于本次画面相似度检索，不会被发布')
})
const resultNote = computed(() => {
  if (searchMode.value === 'keyword') return localeStore.ll('CURATED ASSETS', '策展资产')
  if (searchMode.value === 'semantic') return localeStore.ll('VISUAL MATCH / PERMISSION FILTERED', '视觉匹配 / 权限过滤')
  return localeStore.ll('IMAGE SIMILARITY / ONE-TIME REFERENCE', '画面相似 / 一次性参考')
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
  if (next.mode === 'semantic') return next.q === semanticQuery.value.trim()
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
  if (next.mode === 'semantic') semanticQuery.value = next.q
}

function buildRouteQuery(): Record<string, string | string[]> {
  const query: Record<string, string | string[]> = {
    mode: searchMode.value,
    page: String(searchParams.current ?? 1),
  }
  const q = currentSearchText()
  if (q) query.q = q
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
      res = await searchSemanticUsingPost({ query: semanticQuery.value.trim(), current, pageSize })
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

const doSearch = () => {
  if (searchMode.value === 'semantic' && !semanticQuery.value.trim()) {
    message.warning(localeStore.ll('Describe the image you need', '请先描述想找的画面'))
    return
  }
  if (searchMode.value === 'similar' && !referenceFile.value) {
    message.warning(localeStore.ll('Choose a reference image first', '请先选择一张参考图'))
    return
  }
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
  syncRouteQuery()
  refreshForCurrentMode()
}

const selectCategory = (category: string) => {
  selectedCategory.value = category
  doSearch()
}

const toggleTag = (tag: string) => {
  selectedTags.value = selectedTags.value.includes(tag)
    ? selectedTags.value.filter((item) => item !== tag)
    : [...selectedTags.value, tag]
  doSearch()
}

const chooseReferenceFile = () => referenceFileInput.value?.click()
const onReferenceFileChange = (event: Event) => {
  const input = event.target as HTMLInputElement
  referenceFile.value = input.files?.[0]
  if (referenceFile.value) doSearch()
}

const resetFilters = () => {
  searchMode.value = 'keyword'
  selectedCategory.value = 'all'
  selectedTags.value = []
  searchParams.searchText = ''
  semanticQuery.value = ''
  referenceFile.value = undefined
  if (referenceFileInput.value) referenceFileInput.value.value = ''
  doSearch()
}

const onPageChange = (page: number) => {
  searchParams.current = page
  syncRouteQuery()
  void fetchData()
}

watch(
  () => route.fullPath,
  () => {
    const next = readExplorerQuery(route.query)
    if (routeStateMatches(next)) return
    applyRouteState(next)
    refreshForCurrentMode()
  },
)

onMounted(async () => {
  syncRouteQuery()
  await Promise.all([getTagCategoryOptions(), fetchData()])
})
</script>

<style scoped>
.archive-explorer{margin-top:26px}.explorer-summary{display:flex;align-items:flex-end;justify-content:space-between;gap:24px;padding:0 0 18px;border-bottom:1px solid var(--ty-line-strong)}.explorer-summary>div:first-child{display:flex;flex-direction:column;gap:7px}.explorer-summary strong{font-size:16px;font-weight:500}.result-count{color:var(--ty-ink);font-size:22px;font-weight:400;letter-spacing:-.04em;white-space:nowrap}.result-count small{margin-left:5px;color:var(--ty-muted);font-size:8px;font-weight:700;letter-spacing:.12em}.search-panel{padding:20px 0 13px;border-bottom:1px solid var(--ty-line-strong)}.search-modes{display:flex;gap:26px;padding-bottom:14px}.search-modes button{padding:0 0 5px;color:var(--ty-muted);font-size:11px;font-weight:600;border:0;border-bottom:1px solid transparent;background:transparent;cursor:pointer}.search-modes button.active{color:var(--ty-ink);border-color:var(--ty-ink)}.search-main{display:grid;grid-template-columns:minmax(0,1fr) auto;align-items:center;gap:12px;border-bottom:1px solid var(--ty-line-strong)}.search-main:focus-within{border-color:var(--ty-ink)}.search-main input{height:46px;min-width:0;padding:0;color:var(--ty-ink);font-size:15px;border:0;background:transparent;outline:0}.search-main>button{padding:8px 0 8px 14px;color:var(--ty-ink);font-size:11px;font-weight:700;border:0;background:transparent;cursor:pointer}.search-main>button:disabled{color:var(--ty-muted-light);cursor:not-allowed}.similar-picker{display:flex;align-items:center;min-width:0;gap:8px;overflow:hidden;text-align:left;text-overflow:ellipsis;white-space:nowrap}.search-note{display:flex;justify-content:space-between;gap:20px;padding-top:10px;color:var(--ty-muted);font-size:10px}.search-note button{padding:0;color:var(--ty-ink);font-size:10px;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.filter-strip{display:flex;align-items:center;justify-content:space-between;gap:24px;padding:15px 0;border-bottom:1px solid var(--ty-line)}.category-filter{display:flex;flex-wrap:wrap;gap:18px}.category-filter button{padding:0;color:var(--ty-muted);font-size:11px;border:0;background:transparent;cursor:pointer}.category-filter button.active{color:var(--ty-ink);font-weight:700}.curator-link{display:inline-flex;align-items:center;gap:7px;color:var(--ty-ink);font-size:10px;font-weight:700;white-space:nowrap}.curator-link span{font-size:14px;font-weight:400}.tag-filter{display:flex;flex-wrap:wrap;gap:8px;padding:15px 0}.tag-filter>span{width:50px;padding-top:4px;color:var(--ty-muted-light);font-size:8px;font-weight:700;letter-spacing:.12em}.tag-filter button{padding:4px 9px;color:var(--ty-muted);font-size:10px;border:1px solid var(--ty-line);background:transparent;cursor:pointer}.tag-filter button.active{color:var(--ty-surface);border-color:var(--ty-ink);background:var(--ty-ink)}.result-bar{display:flex;justify-content:space-between;gap:20px;padding:18px 0 24px;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}.pagination-row{display:flex;justify-content:flex-end;margin-top:38px}.hidden-file{display:none}@media(max-width:700px){.explorer-summary{align-items:flex-start;flex-direction:column;gap:10px}.search-modes{gap:18px;overflow-x:auto}.search-main input{font-size:16px}.filter-strip{align-items:flex-start;flex-direction:column;gap:12px}.tag-filter>span{width:100%}.result-bar{align-items:flex-start;flex-direction:column;gap:4px}.search-note{align-items:flex-start;flex-direction:column;gap:6px}}
</style>
