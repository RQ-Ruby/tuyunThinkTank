<template>
  <div class="space-page">
    <section class="space-hero" :style="{ backgroundImage: coverUrl ? 'url(' + coverUrl + ')' : undefined }">
      <div class="space-hero-wash"></div>
      <div class="space-hero-inner ty-container">
        <div class="space-hero-top">
          <router-link to="/my_space">← {{ localeStore.ll('Workspace index', '空间索引') }}</router-link>
          <span>{{ spaceTypeText }} / {{ String(id).slice(-6) }}</span>
        </div>
        <div class="space-title-block">
          <span class="space-label">WORKSPACE</span>
          <h1>{{ localeStore.entity(space.spaceName) || localeStore.ll('Workspace', '空间') }}</h1>
          <p>{{ space.user?.userName || localeStore.ll('TUYUN workspace', '图云空间') }} · {{ space.totalCount ?? 0 }} {{ localeStore.ll('total', '总素材') }} · {{ total }} {{ localeStore.ll('visible', '可见') }} · {{ formatBytes(space.totalSize) }}</p>
        </div>
        <div class="space-hero-actions">
          <router-link v-if="canUpload" :to="{ path: '/add_picture', query: { spaceId: id } }" class="hero-action primary">{{ localeStore.ll('Upload asset', '上传素材') }} ↗</router-link>
          <router-link v-if="canManageUser" :to="{ path: '/spaceUserManage/' + id }" class="hero-action">{{ localeStore.ll('Members', '成员管理') }}</router-link>
          <router-link v-if="canEditSpace" :to="{ path: '/space/edit/' + id }" class="hero-action">{{ localeStore.ll('Workspace settings', '空间设置') }}</router-link>
        </div>
      </div>
      <div class="space-capacity"><i :style="{ width: spaceUsagePercent + '%', minWidth: spaceUsagePercent > 0 ? '2px' : '0' }"></i></div>
    </section>

    <section class="space-content ty-container">
      <div class="space-toolbar">
        <div class="asset-count"><strong>{{ total }}</strong><span>{{ localeStore.ll('visible assets', '件可见资产') }}</span></div>
        <div class="space-search">
          <input v-model="keyword" :placeholder="localeStore.ll('Search this workspace by name, tag or description', '在当前空间搜索名称、标签或简介')" @keyup.enter="doSearch" />
          <button @click="doSearch">{{ localeStore.ll('Search', '搜索') }}</button>
          <button v-if="keyword" class="clear-search" @click="clearSearch">×</button>
        </div>
        <div class="capacity-panel">
          <div class="capacity-metric"><div><span>{{ localeStore.ll('Assets', '素材数量') }}</span><strong>{{ space.totalCount ?? 0 }} / {{ space.maxCount ?? 0 }}</strong></div><i><b :style="{ width: spaceCountPercent + '%', minWidth: spaceCountPercent > 0 ? '2px' : '0' }"></b></i><small>{{ formatPercent(spaceCountPercent) }}%</small></div>
          <div class="capacity-metric"><div><span>{{ localeStore.ll('Storage', '存储容量') }}</span><strong>{{ formatBytes(space.totalSize) }} / {{ formatBytes(space.maxSize) }}</strong></div><i><b :style="{ width: spaceUsagePercent + '%', minWidth: spaceUsagePercent > 0 ? '2px' : '0' }"></b></i><small>{{ formatPercent(spaceUsagePercent) }}%</small></div>
        </div>
      </div>

      <PictureList :data-list="dataList" :loading="loading" compact />

      <div v-if="total > pageSize" class="space-pagination">
        <a-pagination :current="current" :page-size="pageSize" :total="total" :show-size-changer="false" @change="onPageChange" />
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import PictureList from '@/components/PictureList.vue'
import { getSpaceVoByIdUsingGet } from '@/api/spaceController'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { listPictureVoByPageUsingPost } from '@/api/pictureController'
import { SPACE_PERMISSION_ENUM, SPACE_TYPE_MAP } from '@/constants/space'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { formatSize } from '@/util'

const props = defineProps<{ id: string | number }>()
const router = useRouter()
const loginUserStore = useLoginUserStore()
const localeStore = useLocaleStore()
const space = ref<API.SpaceVO>({})
const dataList = ref<API.PictureVO[]>([])
const loading = ref(true)
const total = ref(0)
const current = ref(1)
const pageSize = ref(12)
const keyword = ref('')
const coverUrl = ref('')

const spaceTypeText = computed(() => localeStore.entity(space.value.spaceType == null ? '空间' : SPACE_TYPE_MAP[space.value.spaceType] || '空间'))
const formatPercent = (value: number) => value > 0 && value <= 0.1 ? '<0.1' : String(value)
const spaceUsagePercent = computed(() => {
  const totalSize = Number(space.value.totalSize ?? 0)
  const maxSize = Number(space.value.maxSize ?? 0)
  if (!(maxSize > 0) || !(totalSize > 0)) return 0
  const raw = (totalSize * 100) / maxSize
  return raw > 0 ? Math.max(0.1, Math.min(100, Number(raw.toFixed(1)))) : 0
})
const spaceCountPercent = computed(() => {
  const totalCount = Number(space.value.totalCount ?? 0)
  const maxCount = Number(space.value.maxCount ?? 0)
  if (!(maxCount > 0) || !(totalCount > 0)) return 0
  const raw = (totalCount * 100) / maxCount
  return raw > 0 ? Math.max(0.1, Math.min(100, Number(raw.toFixed(1)))) : 0
})
const canUpload = computed(() => (space.value.permissionList ?? []).includes(SPACE_PERMISSION_ENUM.PICTURE_UPLOAD))
const canManageUser = computed(() => (space.value.permissionList ?? []).includes(SPACE_PERMISSION_ENUM.SPACE_USER_MANAGE))
const canEditSpace = computed(() => Boolean(loginUserStore.loginUser.id && (loginUserStore.loginUser.userRole === 'admin' || String(space.value.user?.id) === String(loginUserStore.loginUser.id))))

const formatBytes = (size?: number) => (size ? formatSize(size) : '0 B')

const loadSpace = async () => {
  const res = await getSpaceVoByIdUsingGet({ id: String(props.id) })
  if (res.data.code === 0 && res.data.data) {
    space.value = res.data.data
  } else {
    message.error(localeStore.ll('Workspace not found or access is restricted', '空间不存在或不可访问'))
    await router.replace('/my_space')
  }
}

const loadPictures = async () => {
  loading.value = true
  try {
    const res = await listPictureVoByPageUsingPost({
      spaceId: String(props.id),
      searchText: keyword.value.trim() || undefined,
      current: current.value,
      pageSize: pageSize.value,
      sortField: 'createTime',
      sortOrder: 'descend',
    })
    if (res.data.code === 0 && res.data.data) {
      dataList.value = res.data.data.records ?? []
      total.value = Number(res.data.data.total ?? 0)
      if (!coverUrl.value && dataList.value[0]) {
        coverUrl.value = dataList.value[0].thumbnailUrl || dataList.value[0].url || ''
      }
    } else {
      throw new Error(res.data.message || localeStore.ll('Unable to load workspace assets', '空间素材加载失败'))
    }
  } catch (error: any) {
    dataList.value = []
    total.value = 0
    message.error(error?.message || localeStore.ll('Unable to load workspace assets', '空间素材加载失败'))
  } finally {
    loading.value = false
  }
}

const loadAll = async () => {
  const results = await Promise.allSettled([loadSpace(), loadPictures()])
  if (results.every((item) => item.status === 'rejected')) message.error(localeStore.ll('Unable to load this workspace', '空间加载失败'))
}

const doSearch = () => { current.value = 1; void loadPictures() }
const clearSearch = () => { keyword.value = ''; doSearch() }
const onPageChange = (page: number) => { current.value = page; void loadPictures() }

onMounted(loadAll)
watch(() => props.id, () => { current.value = 1; coverUrl.value = ''; void loadAll() })
</script>

<style scoped>
.space-hero{position:relative;min-height:520px;padding-top:20px;color:#fff;background:linear-gradient(135deg,#151515,#505050);background-position:center;background-size:cover}.space-hero-wash{position:absolute;inset:0;background:linear-gradient(180deg,rgba(17,17,15,.18),rgba(17,17,15,.22) 45%,rgba(17,17,15,.78))}.space-hero-inner{position:relative;z-index:2;display:flex;min-height:460px;flex-direction:column;padding-top:26px;padding-bottom:34px}.space-hero-top{display:flex;justify-content:space-between;gap:20px;color:rgba(255,255,255,.65);font-size:9px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}.space-title-block{margin-top:auto}.space-label{color:rgba(255,255,255,.5);font-size:9px;font-weight:700;letter-spacing:.18em}.space-title-block h1{margin:14px 0 8px;font-size:clamp(32px,3.4vw,44px);font-weight:450;letter-spacing:-.03em;line-height:1.1}.space-title-block p{margin:0;color:rgba(255,255,255,.65);font-size:12px}.space-hero-actions{display:flex;gap:12px;margin-top:30px}.hero-action{display:inline-flex;align-items:center;padding:10px 14px;color:#fff;font-size:10px;font-weight:700;border:1px solid rgba(255,255,255,.45);backdrop-filter:blur(8px)}.hero-action.primary{color:var(--ty-ink);background:var(--ty-surface);border-color:var(--ty-surface)}.space-capacity{position:relative;z-index:3;width:100%;height:5px;background:rgba(255,255,255,.18)}.space-capacity i{display:block;height:5px;background:#fff}.space-content{padding-top:42px;padding-bottom:var(--ty-section-y)}.space-toolbar{display:grid;grid-template-columns:auto minmax(280px,1fr) auto;align-items:center;gap:36px;padding-bottom:28px;border-bottom:1px solid var(--ty-line-strong)}.asset-count{display:flex;align-items:baseline;gap:8px}.asset-count strong{font-size:34px;font-weight:400;letter-spacing:-.05em}.asset-count span{color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.1em}.space-search{position:relative;display:grid;grid-template-columns:1fr auto;border-bottom:1px solid var(--ty-line-strong)}.space-search input{height:42px;padding:0;font-size:13px;border:0;background:transparent;outline:0}.space-search button{padding:0 10px;color:var(--ty-ink);font-size:10px;font-weight:700;border:0;background:transparent;cursor:pointer}.space-search .clear-search{position:absolute;right:44px;top:7px;color:var(--ty-muted);font-size:17px}.capacity-panel{display:flex;width:190px;flex-direction:column;gap:8px}.capacity-metric{display:grid;grid-template-columns:1fr 32px;align-items:center;gap:5px 8px}.capacity-metric>div{display:flex;justify-content:space-between;gap:8px;grid-column:1/3;color:var(--ty-muted);font-size:8px}.capacity-metric strong{color:var(--ty-ink-soft);font-weight:600;white-space:nowrap}.capacity-metric i{height:6px;overflow:hidden;grid-column:1/2;border-radius:999px;background:var(--ty-paper-deep)}.capacity-metric i b{display:block;height:6px;border-radius:999px;background:var(--ty-ink)}.capacity-metric small{grid-column:2;text-align:right;color:var(--ty-muted);font-size:8px}.space-content :deep(.gallery-grid){margin-top:32px}.space-pagination{display:flex;justify-content:flex-end;margin-top:42px}@media(max-width:900px){.space-hero{min-height:460px}.space-hero-inner{min-height:400px}.space-toolbar{grid-template-columns:1fr;gap:18px}.capacity-panel{width:100%}}@media(max-width:560px){.space-hero{min-height:390px}.space-hero-inner{min-height:330px}.space-title-block h1{font-size:clamp(30px,8vw,40px)}.space-hero-actions{flex-wrap:wrap}.space-content{padding-top:30px}}
</style>
