<template>
  <div class="theme-page ty-page ty-container">
    <TyPageHeader
      kicker="Theme index"
      title="主题索引"
      description="从标签关系进入视觉主题。连续选择标签会逐步收窄范围，所有结果都会重新校验当前账号的可见权限。"
      aside="Graph-guided exploration"
    >
      <template #aside><span class="header-note">{{ total }} {{ localeStore.ll('visible assets', '件可见资产') }}</span></template>
    </TyPageHeader>

    <div class="theme-layout">
      <aside class="theme-filter">
        <div class="filter-head"><span class="ty-kicker">Selected</span><button v-if="selectedTags.length" @click="clearTags">{{ localeStore.ll('Clear', '清空') }}</button></div>
        <div class="selected-tags">
          <button v-for="tag in selectedTags" :key="tag" @click="removeTag(tag)">#{{ localeStore.entity(tag) }} <span>×</span></button>
          <span v-if="!selectedTags.length" class="filter-empty">{{ localeStore.ll('No tags selected', '未选择标签') }}</span>
        </div>
        <div class="filter-head tag-head"><span class="ty-kicker">Related tags</span><span>{{ availableTags.length }}</span></div>
        <div class="tag-cloud">
          <button v-for="tag in availableTags" :key="tag.name" :class="{ active: selectedTags.includes(tag.name) }" @click="toggleTag(tag.name)">
            <span>#{{ localeStore.entity(tag.name) }}</span><small v-if="tag.count !== undefined">{{ tag.count }}</small>
          </button>
        </div>
      </aside>

      <main class="theme-results">
        <div class="result-head">
          <div><strong>{{ total }}</strong><span>{{ localeStore.ll('visual assets', '件视觉资产') }}</span></div>
          <span>{{ selectedTags.length ? 'INDEX / ' + selectedTags.map((tag) => localeStore.entity(tag)).join(' + ') : 'INDEX / ALL' }}</span>
        </div>
        <PictureList :data-list="dataList" :loading="loading" compact />
        <div v-if="!loading && !dataList.length" class="empty-actions"><TyEmptyState :title="localeStore.ll('No assets match these tags', '没有同时符合这些标签的作品')" :description="localeStore.ll('Remove one tag or return to all themes.', '减少一个标签，或回到全部主题重新浏览。')"><button @click="clearTags">{{ localeStore.ll('View all', '查看全部') }}</button></TyEmptyState></div>
        <div v-if="total > page.pageSize" class="theme-pagination"><a-pagination :current="page.current" :page-size="page.pageSize" :total="total" :show-size-changer="false" @change="onPageChange" /></div>
      </main>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { useRoute, useRouter } from 'vue-router'
import { exploreGraphUsingPost } from '@/api/pictureController'
import PictureList from '@/components/PictureList.vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import TyEmptyState from '@/components/common/TyEmptyState.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'

type ExploreTag = { name: string; count?: number }
const route = useRoute()
const router = useRouter()
const localeStore = useLocaleStore()
const selectedTags = ref<string[]>(parseQueryTags(route.query.tags))
const availableTags = ref<ExploreTag[]>([])
const dataList = ref<API.PictureVO[]>([])
const total = ref(0)
const loading = ref(false)
const page = reactive({ current: 1, pageSize: 18 })

function parseQueryTags(value: unknown): string[] {
  if (Array.isArray(value)) return value.flatMap((item) => String(item).split(',')).map((item) => item.trim()).filter(Boolean)
  return String(value ?? '').split(',').map((item) => item.trim()).filter(Boolean)
}
const normalizeTags = (value: unknown): ExploreTag[] => {
  if (!Array.isArray(value)) return []
  return value.map((item: any) => {
    if (typeof item === 'string') return { name: item }
    const name = item?.name ?? item?.tag ?? item?.label
    return name ? { name: String(name), count: item?.count ?? item?.pictureCount } : null
  }).filter((item): item is ExploreTag => Boolean(item))
}
const normalizePictures = (payload: any): API.PictureVO[] => {
  const container = payload?.data ?? payload
  const records = Array.isArray(container) ? container : container?.pictures ?? container?.records ?? []
  return (Array.isArray(records) ? records : []).map((item: any) => item?.picture ?? item).filter((item: any) => item?.id)
}
const syncQuery = () => router.replace({ path: '/tag-explore', query: selectedTags.value.length ? { tags: selectedTags.value.join(',') } : {} })
const fetchExplore = async () => {
  loading.value = true
  try {
    const res = await exploreGraphUsingPost({
      tags: selectedTags.value.length ? [...selectedTags.value] : undefined,
      current: page.current,
      pageSize: page.pageSize,
    })
    const data = res.data.data
    if (res.data.code !== 0 || !data) {
      throw new Error(res.data.message || localeStore.ll('Unable to load themes', '主题加载失败'))
    }
    dataList.value = normalizePictures(data)
    total.value = Number((data as any).total ?? dataList.value.length)
    availableTags.value = normalizeTags((data as any).relatedTags)
  } catch (error: any) {
    dataList.value = []
    total.value = 0
    availableTags.value = []
    message.error(error?.message || localeStore.ll('Unable to load themes', '主题加载失败'))
  } finally { loading.value = false }
}
const toggleTag = async (tag: string) => {
  selectedTags.value = selectedTags.value.includes(tag) ? selectedTags.value.filter((item) => item !== tag) : [...selectedTags.value, tag]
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
const onPageChange = (current: number) => { page.current = current; fetchExplore() }
watch(() => route.query.tags, (value) => { selectedTags.value = parseQueryTags(value); fetchExplore() })
onMounted(fetchExplore)
</script>

<style scoped>
.header-note{color:var(--ty-muted);font-size:10px;letter-spacing:.12em;text-transform:uppercase}.theme-layout{display:grid;grid-template-columns:240px minmax(0,1fr);gap:60px;margin-top:54px}.theme-filter{position:sticky;top:calc(var(--ty-header-height) + 26px);align-self:start}.filter-head{display:flex;justify-content:space-between;gap:12px;padding-bottom:11px;border-bottom:1px solid var(--ty-line-strong);color:var(--ty-muted);font-size:9px}.filter-head button{padding:0;color:var(--ty-muted);font-size:9px;border:0;background:transparent;cursor:pointer}.selected-tags{display:flex;flex-wrap:wrap;gap:6px;padding:16px 0 26px}.selected-tags button{padding:3px 8px;color:var(--ty-ink);font-size:9px;border:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.selected-tags button span{color:var(--ty-muted);margin-left:3px}.filter-empty{color:var(--ty-muted-light);font-size:10px}.tag-head{margin-top:6px}.tag-cloud{display:flex;max-height:min(58vh,520px);flex-wrap:wrap;gap:7px;overflow-y:auto;padding:14px 6px 0 0;scrollbar-gutter:stable;overscroll-behavior:contain}.tag-cloud button{display:flex;align-items:center;gap:6px;padding:5px 8px;color:var(--ty-muted);font-size:10px;border:1px solid var(--ty-line);background:transparent;cursor:pointer}.tag-cloud button:hover{color:var(--ty-ink);border-color:var(--ty-line-strong)}.tag-cloud button.active{color:var(--ty-surface);background:var(--ty-ink);border-color:var(--ty-ink)}.tag-cloud small{color:inherit;opacity:.55;font-size:8px}.theme-results{min-width:0}.result-head{display:flex;align-items:baseline;justify-content:space-between;gap:20px;padding-bottom:20px;border-bottom:1px solid var(--ty-line)}.result-head div{display:flex;align-items:baseline;gap:8px}.result-head strong{font-size:32px;font-weight:400;letter-spacing:-.04em}.result-head span{color:var(--ty-muted);font-size:9px;letter-spacing:.1em;text-transform:uppercase}.theme-results :deep(.gallery-grid){margin-top:28px}.empty-actions{margin-top:26px}.empty-actions button{margin-top:16px;padding:0 0 4px;color:var(--ty-ink);font-size:10px;font-weight:700;border:0;border-bottom:1px solid var(--ty-ink);background:transparent;cursor:pointer}.theme-pagination{display:flex;justify-content:flex-end;margin-top:38px}@media(max-width:900px){.theme-layout{grid-template-columns:1fr;gap:32px}.theme-filter{position:static}.tag-cloud{max-height:220px;overflow:auto}}
</style>
