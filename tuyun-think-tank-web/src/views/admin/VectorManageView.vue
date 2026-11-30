<template>
  <div id="vectorManageView" class="admin-page">
    <TyPageHeader
      kicker="Control room / Vectors"
      title="向量索引"
      description="检查图片的像素多模态向量状态，按单张、勾选或失败范围触发补算与重算。"
      :aside="total + ' ' + localeStore.ll('index records', '条索引记录')"
    >
      <template #aside><a-button :loading="loading" @click="refresh">{{ localeStore.ll('Refresh status', '刷新状态') }}</a-button></template>
    </TyPageHeader>

    <a-card :bordered="false" class="filter-card">
      <a-form layout="inline" :model="searchParams" class="filter-form" @finish="doSearch">
        <a-form-item :label="localeStore.ll('Keyword', '关键词')" name="searchText">
          <a-input v-model:value="searchParams.searchText" :placeholder="localeStore.ll('Asset name or ID', '图片名称或 ID')" allow-clear />
        </a-form-item>
        <a-form-item :label="localeStore.ll('Status', '状态')" name="status">
          <a-select
            v-model:value="searchParams.status"
            :options="STATUS_OPTIONS"
            :placeholder="localeStore.ll('All statuses', '全部状态')"
            class="filter-select"
            allow-clear
          />
        </a-form-item>
        <a-form-item :label="localeStore.ll('Space ID', '空间 ID')" name="spaceId">
          <a-input v-model:value="searchParams.spaceId" :placeholder="localeStore.ll('Filter by workspace', '按空间筛选')" allow-clear />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" html-type="submit">{{ localeStore.ll('Search', '查询') }}</a-button>
        </a-form-item>
      </a-form>
    </a-card>

    <a-card :bordered="false" class="table-card">
      <div class="table-toolbar">
        <span>{{ localeStore.ll('Total', '共') }} <strong>{{ total }}</strong> {{ localeStore.ll('index records', '条索引记录') }}</span>
        <a-space wrap>
          <a-button :disabled="!selectedIds.length" :loading="busyAction === 'reindex'" @click="reindexSelected">{{ localeStore.ll('Reindex selected', '重算选中') }}</a-button>
          <a-button :disabled="!failedIds.length" :loading="busyAction === 'retry'" @click="retryFailed">{{ localeStore.ll('Retry failed', '重试失败') }}</a-button>
          <a-button type="primary" :loading="busyAction === 'all'" @click="reindexFiltered">{{ localeStore.ll('Reindex all', '全量重算') }}</a-button>
        </a-space>
      </div>

      <a-table
        :columns="columns"
        :data-source="dataList"
        :pagination="paging"
        :row-selection="rowSelection"
        :row-key="rowKey"
        :scroll="{ x: 1180 }"
        @change="doTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'picture'">
            <div class="picture-cell">
              <a-image
                :src="record.picture?.thumbnailUrl ?? record.picture?.url"
                :width="76"
                :height="56"
                fallback="data:image/gif;base64,R0lGODlhAQABAIAAAAAAAP///ywAAAAAAQABAAACAUwAOw=="
              />
              <div class="picture-copy">
                <strong>{{ localeStore.entity(record.picture?.name) || localeStore.ll('Asset ', '图片 ') + (record.pictureId ?? '-') }}</strong>
                <span>{{ localeStore.ll('Asset ID ', '图片 ID ') }}{{ record.pictureId ?? record.picture?.id ?? '-' }}</span>
              </div>
            </div>
          </template>
          <template v-else-if="column.key === 'space'">
            {{ getSpaceLabel(record) }}
          </template>
          <template v-else-if="column.key === 'revision'">
            {{ localeStore.ll('Version ', '第 ') }}{{ record.revision ?? '-' }}
          </template>
          <template v-else-if="column.key === 'model'">
            {{ record.modelVersion ?? record.model ?? '-' }}
          </template>
          <template v-else-if="column.key === 'status'">
            <a-tag :color="getStatusColor(record.status)">
              {{ getStatusLabel(record.status) }}
            </a-tag>
          </template>
          <template v-else-if="column.key === 'updatedAt'">
            {{ formatTime(record.updatedAt ?? record.updatedTime ?? record.createTime) }}
          </template>
          <template v-else-if="column.key === 'error'">
            <span class="error-text" :title="record.error || ''">{{ record.error || '-' }}</span>
          </template>
          <template v-else-if="column.key === 'action'">
            <a-button type="link" size="small" :loading="busyAction === 'reindex'" @click="reindexOne(record)">{{ localeStore.ll('Reindex', '重新计算') }}</a-button>
          </template>
        </template>
      </a-table>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import dayjs from 'dayjs'
import {
  listVectorIndexUsingPost,
  reindexVectorUsingPost,
  retryVectorIndexUsingPost,
} from '@/api/pictureController'

const localeStore = useLocaleStore()
const busyAction = ref('')
const loading = ref(false)
const STATUS_OPTIONS = computed(() => [
  { label: localeStore.ll('Pending', '待处理'), value: 'PENDING' },
  { label: localeStore.ll('Processing', '处理中'), value: 'PROCESSING' },
  { label: localeStore.ll('Synced', '已同步'), value: 'SUCCESS' },
  { label: localeStore.ll('Failed', '失败'), value: 'FAILED' },
  { label: localeStore.ll('Missing', '未建立'), value: 'MISSING' },
])

const columns = computed(() => [
  { title: localeStore.ll('Asset', '图片'), key: 'picture', width: 300 },
  { title: localeStore.ll('Space', '空间'), key: 'space', width: 150 },
  { title: localeStore.ll('Version', '版本'), key: 'revision', width: 90 },
  { title: localeStore.ll('Model', '模型'), key: 'model', width: 180 },
  { title: localeStore.ll('Status', '状态'), key: 'status', width: 100 },
  { title: localeStore.ll('Updated', '更新时间'), key: 'updatedAt', width: 150 },
  { title: localeStore.ll('Failure reason', '失败原因'), key: 'error', width: 260 },
  { title: localeStore.ll('Actions', '操作'), key: 'action', width: 110, fixed: 'right' as const },
])

const searchParams = reactive<API.VectorIndexQueryRequest>({
  current: 1,
  pageSize: 10,
})
const dataList = ref<API.VectorIndexVO[]>([])
const total = ref(0)
const selectedIds = ref<string[]>([])
const failedIds = ref<string[]>([])

const paging = computed(() => ({
  current: searchParams.current ?? 1,
  pageSize: searchParams.pageSize ?? 10,
  total: total.value,
  showSizeChanger: true,
  showTotal: (count: number) => localeStore.ll('Total ' + count + ' records', '共 ' + count + ' 条'),
}))

const rowKey = (record: API.VectorIndexVO) => String(record.pictureId ?? record.picture?.id ?? record.id ?? '')

const rowSelection = computed(() => ({
  selectedRowKeys: selectedIds.value,
  onChange: (keys: Array<string | number>) => {
    selectedIds.value = keys.map(String)
  },
}))

const getStatusLabel = (status?: string) => {
  const labels: Record<string, string> = {
    PENDING: '待处理',
    PROCESSING: '处理中',
    SUCCESS: '已同步',
    FAILED: '失败',
    DISABLED: '已停用',
    MISSING: '未建立',
  }
  return localeStore.entity(labels[status ?? '']) || status || localeStore.ll('Unknown', '未知')
}

const getStatusColor = (status?: string) => {
  if (status === 'SUCCESS') return 'green'
  if (status === 'FAILED') return 'red'
  if (status === 'PROCESSING') return 'blue'
  return 'orange'
}

const getSpaceLabel = (record: API.VectorIndexVO) =>
  record.spaceName || (record.spaceId ? localeStore.ll('Space #', '空间 #') + record.spaceId : localeStore.ll('Public archive', '公共图库'))

const formatTime = (value?: string) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-')

const fetchData = async () => {
  try {
    const res = await listVectorIndexUsingPost(searchParams)
    if (res.data.code === 0 && res.data.data) {
      dataList.value = res.data.data.records ?? []
      total.value = Number(res.data.data.total ?? 0)
      failedIds.value = dataList.value
        .filter((item) => item.status === 'FAILED')
        .map(rowKey)
        .filter(Boolean)
      selectedIds.value = selectedIds.value.filter((id) =>
        dataList.value.some((item) => rowKey(item) === id),
      )
    } else {
      dataList.value = []
      total.value = 0
      message.error(res.data.message || localeStore.ll('Unable to load vector index', '向量索引加载失败'))
    }
  } catch {
    dataList.value = []
    total.value = 0
    message.error(localeStore.ll('Vector index service is unavailable', '向量索引接口暂不可用'))
  }
}

const doSearch = () => {
  searchParams.current = 1
  selectedIds.value = []
  fetchData()
}

const refresh = async () => {
  loading.value = true
  try { await fetchData() } finally { loading.value = false }
}

const doTableChange = (pagination: any) => {
  searchParams.current = pagination.current
  searchParams.pageSize = pagination.pageSize
  fetchData()
}

const reindex = async (pictureIds: string[]) => {
  if (!pictureIds.length) {
    message.warning(localeStore.ll('There are no assets to reindex', '没有可重算的图片'))
    return
  }
  try {
    const res = await reindexVectorUsingPost({ pictureIds, force: true })
    if (res.data.code === 0) {
      message.success(localeStore.ll('Reindex submitted for ', '已提交 ') + pictureIds.length + localeStore.ll(' assets', ' 张图片的向量重算'))
      selectedIds.value = []
      await fetchData()
    } else {
      message.error(res.data.message || localeStore.ll('Vector reindex failed', '向量重算失败'))
    }
  } catch {
    message.error(localeStore.ll('Vector reindex service is unavailable', '向量重算接口暂不可用'))
  }
}

const reindexOne = (record: API.VectorIndexVO) => reindex([rowKey(record)].filter(Boolean))
const reindexSelected = () => reindex(selectedIds.value)
const retryFailed = async () => {
  if (!failedIds.value.length) {
    message.warning(localeStore.ll('There are no failed jobs on this page', '当前页面没有失败任务'))
    return
  }
  try {
    const res = await retryVectorIndexUsingPost({ pictureIds: failedIds.value })
    if (res.data.code === 0) {
      message.success(localeStore.ll('Retry submitted for ', '已提交 ') + failedIds.value.length + localeStore.ll(' assets', ' 张图片的向量重试'))
      await fetchData()
    } else {
      message.error(res.data.message || localeStore.ll('Vector retry failed', '向量重试失败'))
    }
  } catch {
    message.error(localeStore.ll('Vector retry service is unavailable', '向量重试接口暂不可用'))
  }
}
const reindexFiltered = async () => {
  try {
    const res = await reindexVectorUsingPost({ force: true })
    if (res.data.code === 0) {
      message.success(localeStore.ll('Full vector reindex submitted', '已提交全量向量重算'))
      await fetchData()
    } else {
      message.error(res.data.message || localeStore.ll('Vector reindex failed', '向量重算失败'))
    }
  } catch {
    message.error(localeStore.ll('Vector reindex service is unavailable', '向量重算接口暂不可用'))
  }
}

onMounted(fetchData)
</script>

<style scoped>
.admin-page{min-height:0}.filter-card,.table-card{margin:24px 0 0;border:1px solid var(--ty-line);border-radius:var(--ty-radius-xs);background:var(--ty-surface);box-shadow:none}.filter-form{display:grid;grid-template-columns:minmax(240px,1.35fr) minmax(150px,.7fr) minmax(160px,.75fr) auto;align-items:end;gap:18px}.filter-form :deep(.ant-form-item){margin-bottom:0}.filter-select{min-width:150px}.table-card :deep(.ant-card-body){padding:0}.table-toolbar{display:flex;align-items:center;justify-content:space-between;gap:18px;padding:18px 20px;color:var(--ty-muted);font-size:10px;border-bottom:1px solid var(--ty-line)}.table-toolbar strong{color:var(--ty-ink);font-size:16px;font-weight:500}.picture-cell{display:flex;min-width:240px;align-items:center;gap:12px}.picture-cell :deep(.ant-image){flex:none;overflow:hidden;background:var(--ty-paper-deep)}.picture-copy{display:flex;min-width:0;flex-direction:column;gap:4px}.picture-copy strong{overflow:hidden;color:var(--ty-ink-soft);font-size:12px;font-weight:600;text-overflow:ellipsis;white-space:nowrap}.picture-copy span{color:var(--ty-muted);font-size:9px}.error-text{display:block;overflow:hidden;color:var(--ty-danger);font-size:10px;text-overflow:ellipsis;white-space:nowrap}@media(max-width:1000px){.filter-form{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:640px){.filter-form{grid-template-columns:1fr}.table-toolbar{align-items:flex-start;flex-direction:column}}
</style>
