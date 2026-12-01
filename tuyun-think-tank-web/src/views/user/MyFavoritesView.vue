<template>
  <div class="favorites-page ty-page ty-container">
    <AccountNav />
    <TyPageHeader
      kicker="Saved collection"
      :title="localeStore.ll('Saved', '我的收藏')"
      :description="localeStore.ll('Keep the assets you want to return to. Theme, contributor and similar works stay easy to find here.', '收藏用于保留值得再次使用的素材。你可以在这里重新找到主题、作者和相似作品。')"
      :aside="total + localeStore.ll(' saved', ' 件收藏')"
    />

    <div class="favorite-toolbar">
      <div class="favorite-count"><strong>{{ total }}</strong><span>{{ localeStore.ll('saved assets', '件已收藏素材') }}</span></div>
      <div class="favorite-search">
        <input v-model="searchText" :placeholder="localeStore.ll('Search saved assets', '搜索收藏中的名称、标签或简介')" @keyup.enter="doSearch" />
        <button @click="doSearch">{{ localeStore.ll('Search', '搜索') }}</button>
        <button v-if="searchText" @click="clearSearch">×</button>
      </div>
      <router-link to="/explore">{{ localeStore.ll('Continue exploring', '继续探索图库') }} ↗</router-link>
    </div>

    <PictureList :data-list="dataList" :loading="loading" compact />
    <div v-if="total > pageSize" class="favorite-pagination"><a-pagination :current="current" :page-size="pageSize" :total="total" :show-size-changer="false" @change="onPageChange" /></div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue'
import AccountNav from '@/components/layout/AccountNav.vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import PictureList from '@/components/PictureList.vue'
import { listMyFavoritePictureByPageUsingPost } from '@/api/pictureFavoriteController'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { message } from 'ant-design-vue'

const localeStore = useLocaleStore()
const dataList = ref<API.PictureVO[]>([])
const total = ref(0)
const current = ref(1)
const pageSize = ref(12)
const searchText = ref('')
const loading = ref(true)

const fetchData = async () => {
  loading.value = true
  try {
    const res = await listMyFavoritePictureByPageUsingPost({
      current: current.value,
      pageSize: pageSize.value,
      searchText: searchText.value.trim() || undefined,
      sortField: 'createTime',
      sortOrder: 'descend',
    })
    if (res.data.code === 0 && res.data.data) {
      dataList.value = res.data.data.records ?? []
      total.value = Number(res.data.data.total ?? 0)
    } else {
      throw new Error(res.data.message || localeStore.ll('Unable to load saved assets', '收藏加载失败'))
    }
  } catch (error: any) {
    dataList.value = []
    total.value = 0
    message.error(error?.message || localeStore.ll('Unable to load saved assets', '收藏加载失败'))
  } finally { loading.value = false }
}
const doSearch = () => { current.value = 1; fetchData() }
const clearSearch = () => { searchText.value = ''; doSearch() }
const onPageChange = (page: number) => { current.value = page; fetchData() }
onMounted(fetchData)
</script>

<style scoped>
.favorite-toolbar{display:grid;grid-template-columns:auto minmax(280px,1fr) auto;align-items:center;gap:38px;margin-top:42px;padding-bottom:24px;border-bottom:1px solid var(--ty-line-strong)}.favorite-count{display:flex;align-items:baseline;gap:8px}.favorite-count strong{font-size:34px;font-weight:400;letter-spacing:-.05em}.favorite-count span{color:var(--ty-muted);font-size:9px;letter-spacing:.1em}.favorite-search{position:relative;display:grid;grid-template-columns:1fr auto;border-bottom:1px solid var(--ty-line-strong)}.favorite-search input{height:40px;padding:0;font-size:12px;border:0;background:transparent;outline:0}.favorite-search button{padding:0 10px;color:var(--ty-ink);font-size:9px;font-weight:700;border:0;background:transparent;cursor:pointer}.favorite-search button:last-child{position:absolute;right:42px;color:var(--ty-muted);font-size:17px}.favorite-toolbar>a{color:var(--ty-muted);font-size:10px;font-weight:700}.favorite-toolbar>a:hover{color:var(--ty-ink)}.favorites-page :deep(.gallery-grid){margin-top:28px}.favorite-pagination{display:flex;justify-content:flex-end;margin-top:38px}@media(max-width:800px){.favorite-toolbar{grid-template-columns:1fr;gap:18px}}
</style>
