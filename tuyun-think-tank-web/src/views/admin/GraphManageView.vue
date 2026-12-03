<template>
  <div id="graphManageView" class="admin-page">
    <TyPageHeader
      kicker="Control room / Knowledge graph"
      title="知识图谱"
      description="检查图片、标签与分类关系是否已同步到 Neo4j，并按单张或范围重新补齐。"
      :aside="total + ' ' + localeStore.ll('sync records', '条同步记录')"
    >
      <template #aside><div class="header-actions"><a-button :loading="loading" @click="refresh">{{ localeStore.ll('Refresh status', '刷新状态') }}</a-button><a-button type="primary" :loading="busyAction === 'rebuild'" :disabled="isBusy" @click="rebuildFiltered">{{ localeStore.ll('Rebuild graph', '重建知识图谱') }}</a-button></div></template>
    </TyPageHeader>

    <section class="admin-filter-panel">
      <a-form layout="vertical" :model="searchParams" class="admin-filter-grid" @finish="doSearch">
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
        <a-form-item class="filter-action">
          <a-button type="primary" html-type="submit">{{ localeStore.ll('Search', '查询') }}</a-button>
        </a-form-item>
      </a-form>
    </section>

    <a-card :bordered="false" class="table-card">
      <div class="table-toolbar">
        <span>{{ localeStore.ll('Total', '共') }} <strong>{{ total }}</strong> {{ localeStore.ll('sync records', '条同步记录') }} </span>
        <a-space wrap>
          <a-button :disabled="!selectedIds.length" :loading="busyAction === 'sync'" @click="syncSelected">{{ localeStore.ll('Sync selected', '重新同步选中') }}</a-button>
          <a-button :disabled="!failedIds.length" :loading="busyAction === 'retry'" @click="retryFailed">{{ localeStore.ll('Retry failed', '重试失败') }}</a-button>
          <a-button type="primary" :loading="busyAction === 'rebuild'" :disabled="isBusy" @click="rebuildFiltered">{{ localeStore.ll('Rebuild knowledge graph', '重建知识图谱') }}</a-button>
        </a-space>
      </div>

      <a-table
        :columns="columns"
        :data-source="dataList"
        :loading="tableLoading"
        :pagination="paging"
        :row-selection="rowSelection"
        row-key="pictureId"
        :scroll="{ x: 1200 }"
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
                <strong>{{ localeStore.entity(record.picture?.name || record.pictureName) || localeStore.ll('Asset ', '图片 ') + (record.pictureId ?? '-') }}</strong>
                <span>{{ localeStore.ll('Asset ID ', '图片 ID ') }}{{ record.pictureId ?? record.picture?.id ?? '-' }}</span>
              </div>
            </div>
          </template>
          <template v-else-if="column.key === 'space'">
            {{ getSpaceLabel(record) }}
          </template>
          <template v-else-if="column.key === 'revision'">
            <span class="revision-label">{{ versionLabel(record) }}</span>
          </template>
          <template v-else-if="column.key === 'graph'">
            <div class="graph-info">
              <span>关系 {{ record.relationCount ?? 0 }} 条</span>
              <span>{{ record.category ? `分类：${record.category}` : '暂无分类' }}</span>
              <span v-if="record.tags?.length">标签：{{ record.tags.join('、') }}</span>
            </div>
          </template>
          <template v-else-if="column.key === 'status'">
            <a-tag :color="getStatusColor(record.status)">
              {{ getStatusLabel(record.status, record.statusText) }}
            </a-tag>
          </template>
          <template v-else-if="column.key === 'updatedAt'">
            {{ formatTime(record.updatedAt ?? record.updatedTime ?? record.picture?.updateTime) }}
          </template>
          <template v-else-if="column.key === 'error'">
            <span class="error-text" :title="record.error || ''">{{ record.error || record.errorMessage || '-' }}</span>
          </template>
          <template v-else-if="column.key === 'action'">
            <a-button type="link" size="small" :loading="syncingIds.includes(rowKey(record))" @click="syncOne(record)">{{ localeStore.ll('Resync', '重新同步') }}</a-button>
          </template>
        </template>
      </a-table>
    </a-card>
    <IntelligenceSyncDialog :open="syncDialog.open" mode="graph" :status="syncDialog.status" :title="syncDialog.title" :description="syncDialog.description" :detail="syncDialog.detail" @close="syncDialog.open = false" @retry="rebuildFiltered" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import IntelligenceSyncDialog from '@/components/common/IntelligenceSyncDialog.vue'
import dayjs from 'dayjs'
import {
  rebuildGraphUsingPost,
  listGraphSyncUsingPost,
  syncGraphUsingPost,
} from '@/api/pictureController'

const localeStore = useLocaleStore()
const busyAction = ref('')
const syncDialog = reactive({
  open: false,
  status: 'running' as 'running' | 'success' | 'error',
  title: '',
  description: '',
  detail: '',
})
const isBusy = computed(() => Boolean(busyAction.value))
const loading = ref(false)
const tableLoading = computed(() => loading.value)
const STATUS_OPTIONS = computed(() => [
  { label: localeStore.ll('Pending', '待同步'), value: 'PENDING' },
  { label: localeStore.ll('Syncing', '同步中'), value: 'PROCESSING' },
  { label: localeStore.ll('Synced', '已同步'), value: 'SUCCESS' },
  { label: localeStore.ll('Failed', '失败'), value: 'FAILED' },
])

const columns = computed(() => [
  { title: localeStore.ll('Asset', '图片'), key: 'picture', width: 300 },
  { title: localeStore.ll('Space', '空间'), key: 'space', width: 150 },
  { title: localeStore.ll('Version', '版本'), key: 'revision', width: 90 },
  { title: localeStore.ll('Graph information', '图谱信息'), key: 'graph', width: 260 },
  { title: localeStore.ll('Status', '状态'), key: 'status', width: 100 },
  { title: localeStore.ll('Updated', '更新时间'), key: 'updatedAt', width: 150 },
  { title: localeStore.ll('Failure reason', '失败原因'), key: 'error', width: 230 },
  { title: localeStore.ll('Actions', '操作'), key: 'action', width: 110, fixed: 'right' as const },
])

const searchParams = reactive<API.GraphSyncQueryRequest>({
  current: 1,
  pageSize: 10,
})
const dataList = ref<API.GraphSyncVO[]>([])
const total = ref(0)
const selectedIds = ref<string[]>([])
const failedIds = ref<string[]>([])
const syncingIds = ref<string[]>([])

const paging = computed(() => ({
  current: searchParams.current ?? 1,
  pageSize: searchParams.pageSize ?? 10,
  total: total.value,
  showSizeChanger: true,
  showTotal: (count: number) => `共 ${count} 条`,
}))

const rowKey = (record: API.GraphSyncVO) => String(record.pictureId ?? record.picture?.id ?? '')

const rowSelection = computed(() => ({
  selectedRowKeys: selectedIds.value,
  onChange: (keys: Array<string | number>) => {
    selectedIds.value = keys.map(String)
  },
}))

const getStatusLabel = (status?: string, statusText?: string) => {
  if (statusText) return statusText
  const labels: Record<string, string> = {
    PENDING: '待同步',
    PROCESSING: '同步中',
    SUCCESS: '已同步',
    FAILED: '失败',
    DISABLED: '已停用',
  }
  return localeStore.entity(labels[status ?? '']) || status || localeStore.ll('Unknown', '未知')
}

const getStatusColor = (status?: string) => {
  if (status === 'SUCCESS') return 'green'
  if (status === 'FAILED') return 'red'
  if (status === 'PROCESSING') return 'blue'
  return 'orange'
}

const getSpaceLabel = (record: API.GraphSyncVO) =>
  record.spaceName || (record.spaceId ? localeStore.ll('Space #', '空间 #') + record.spaceId : localeStore.ll('Public archive', '公共图库'))

const formatTime = (value?: string) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-')
const versionLabel = (record: API.GraphSyncVO) => {
  const revision = Number(record.revision ?? 0)
  return revision > 0 ? localeStore.ll('Version ' + revision, '第 ' + revision + ' 版') : localeStore.ll('Initial version', '初始版')
}

const fetchData = async () => {
  loading.value = true
  try {
    const res = await listGraphSyncUsingPost(searchParams)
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
      message.error(res.data.message || localeStore.ll('Unable to load graph sync records', '图谱同步列表加载失败'))
    }
  } catch {
    dataList.value = []
    total.value = 0
    message.error(localeStore.ll('Graph sync service is unavailable', '图谱管理接口暂不可用'))
  } finally {
    loading.value = false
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

const sync = async (pictureIds: string[], mode: 'sync' | 'retry' = 'sync') => {
  if (!pictureIds.length) {
    message.warning(localeStore.ll('There are no assets to sync', '没有可同步的图片'))
    return
  }
  busyAction.value = mode
  syncingIds.value = [...pictureIds]
  try {
    const res = await syncGraphUsingPost({ pictureIds, force: true }, { timeout: 120000 })
    if (res.data.code === 0) {
      message.success(localeStore.ll('Graph sync submitted for ', '已提交 ') + pictureIds.length + localeStore.ll(' assets', ' 张图片的图谱同步'))
      selectedIds.value = []
      await fetchData()
    } else {
      message.error(res.data.message || localeStore.ll('Graph sync failed', '图谱同步失败'))
    }
  } catch {
    message.error(localeStore.ll('Graph sync service is unavailable', '图谱同步接口暂不可用'))
  } finally {
    busyAction.value = ''
    syncingIds.value = []
  }
}

const syncOne = (record: API.GraphSyncVO) => sync([rowKey(record)].filter(Boolean), 'sync')
const syncSelected = () => sync(selectedIds.value, 'sync')
const retryFailed = () => sync(failedIds.value, 'retry')
const rebuildFiltered = async () => {
  if (isBusy.value) return
  busyAction.value = 'rebuild'
  syncDialog.open = true
  syncDialog.status = 'running'
  syncDialog.title = localeStore.ll('Rebuilding knowledge graph', '正在重建知识图谱')
  syncDialog.description = localeStore.ll('The system is rebuilding image, tag and category relationships in Neo4j.', '系统正在重建 Neo4j 中的图片、标签与分类关系。')
  syncDialog.detail = localeStore.ll('Up to 5,000 published images may be processed in this run.', '本次最多处理 5,000 张已发布图片。')
  try {
    const res = await rebuildGraphUsingPost({ force: true }, { timeout: 120000 })
    if (res.data.code === 0 && res.data.data === true) {
      syncDialog.status = 'success'
      syncDialog.title = localeStore.ll('Knowledge graph rebuilt', '知识图谱重建完成')
      syncDialog.description = localeStore.ll('Image, tag and category relationships are available again.', '图片、标签与分类关系已恢复可用。')
      syncDialog.detail = localeStore.ll('Use the table below to inspect individual sync records.', '可在下方表格逐条检查同步记录。')
      await fetchData()
    } else {
      syncDialog.status = 'error'
      syncDialog.title = localeStore.ll('Some graph nodes were not rebuilt', '部分图谱节点重建失败')
      syncDialog.description = res.data.message || localeStore.ll('The graph service reported failed items. Check the failure reason in the table.', '图谱服务返回失败项，请查看表格中的失败原因。')
      syncDialog.detail = localeStore.ll('Successful nodes remain available. Only failed relationships need a retry.', '成功节点仍然可用，仅需重试失败的关系。')
      await fetchData()
    }
  } catch (error: any) {
    syncDialog.status = 'error'
    syncDialog.title = localeStore.ll('Graph service is unavailable', '图谱服务暂不可用')
    syncDialog.description = error?.message || localeStore.ll('Check the Neo4j connection and try again.', '请检查 Neo4j 连接后重试。')
    syncDialog.detail = ''
  } finally {
    busyAction.value = ''
  }
}

onMounted(fetchData)
</script>

<style scoped>
.admin-page{min-height:0}.filter-card,.table-card{margin:24px 0 0;border:1px solid var(--ty-line);border-radius:var(--ty-radius-xs);background:var(--ty-surface);box-shadow:none}.filter-form{display:grid;grid-template-columns:minmax(240px,1.35fr) minmax(150px,.7fr) minmax(160px,.75fr) auto;align-items:end;gap:18px}.filter-form :deep(.ant-form-item){margin-bottom:0}.filter-select{min-width:150px}.table-card :deep(.ant-card-body){padding:0}.table-toolbar{display:flex;align-items:center;justify-content:space-between;gap:18px;padding:18px 20px;color:var(--ty-muted);font-size:10px;border-bottom:1px solid var(--ty-line)}.table-toolbar strong{color:var(--ty-ink);font-size:16px;font-weight:500}.picture-cell{display:flex;min-width:240px;align-items:center;gap:12px}.picture-cell :deep(.ant-image){flex:none;overflow:hidden;background:var(--ty-paper-deep)}.picture-copy{display:flex;min-width:0;flex-direction:column;gap:4px}.picture-copy strong{overflow:hidden;color:var(--ty-ink-soft);font-size:12px;font-weight:600;text-overflow:ellipsis;white-space:nowrap}.picture-copy span{color:var(--ty-muted);font-size:9px}.graph-info{display:flex;flex-direction:column;gap:4px;color:var(--ty-muted);font-size:10px}.error-text{display:block;overflow:hidden;color:var(--ty-danger);font-size:10px;text-overflow:ellipsis;white-space:nowrap}@media(max-width:1000px){.filter-form{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:640px){.filter-form{grid-template-columns:1fr}.table-toolbar{align-items:flex-start;flex-direction:column}}
.revision-label{color:var(--ty-ink-soft);font-size:11px;font-weight:600;white-space:nowrap}
.table-toolbar :deep(.ant-space),.table-toolbar :deep(.ant-space-item){display:flex;align-items:center}</style>
