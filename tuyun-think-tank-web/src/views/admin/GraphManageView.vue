<template>
  <div id="graphManageView" class="admin-page">
    <TyPageHeader
      kicker="Control room / Knowledge graph"
      title="知识图谱"
      description="检查图片、标签与分类关系是否已同步到 Neo4j，并按单张或范围重新补齐。"
      :aside="`${total} 条同步记录`"
    >
      <template #aside><a-button @click="refresh">刷新状态</a-button></template>
    </TyPageHeader>

    <a-card :bordered="false" class="filter-card">
      <a-form layout="inline" :model="searchParams" class="filter-form" @finish="doSearch">
        <a-form-item label="关键词" name="searchText">
          <a-input v-model:value="searchParams.searchText" placeholder="图片名称或 ID" allow-clear />
        </a-form-item>
        <a-form-item label="状态" name="status">
          <a-select
            v-model:value="searchParams.status"
            :options="STATUS_OPTIONS"
            placeholder="全部状态"
            class="filter-select"
            allow-clear
          />
        </a-form-item>
        <a-form-item label="空间 ID" name="spaceId">
          <a-input v-model:value="searchParams.spaceId" placeholder="按空间筛选" allow-clear />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" html-type="submit">查询</a-button>
        </a-form-item>
      </a-form>
    </a-card>

    <a-card :bordered="false" class="table-card">
      <div class="table-toolbar">
        <span>共 <strong>{{ total }}</strong> 条同步记录</span>
        <a-space wrap>
          <a-button :disabled="!selectedIds.length" @click="syncSelected">重新同步选中</a-button>
          <a-button :disabled="!failedIds.length" @click="retryFailed">重试失败</a-button>
          <a-button type="primary" @click="rebuildFiltered">全量补齐</a-button>
        </a-space>
      </div>

      <a-table
        :columns="columns"
        :data-source="dataList"
        :pagination="paging"
        :row-selection="rowSelection"
        :row-key="rowKey"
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
                <strong>{{ record.picture?.name ?? record.pictureName ?? `图片 ${record.pictureId ?? '-'}` }}</strong>
                <span>图片 ID {{ record.pictureId ?? record.picture?.id ?? '-' }}</span>
              </div>
            </div>
          </template>
          <template v-else-if="column.key === 'space'">
            {{ getSpaceLabel(record) }}
          </template>
          <template v-else-if="column.key === 'revision'">
            第 {{ record.revision ?? '-' }} 版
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
            <a-button type="link" size="small" @click="syncOne(record)">重新同步</a-button>
          </template>
        </template>
      </a-table>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import dayjs from 'dayjs'
import {
  rebuildGraphUsingPost,
  listGraphSyncUsingPost,
  syncGraphUsingPost,
} from '@/api/pictureController'

const STATUS_OPTIONS = [
  { label: '待同步', value: 'PENDING' },
  { label: '同步中', value: 'PROCESSING' },
  { label: '已同步', value: 'SUCCESS' },
  { label: '失败', value: 'FAILED' },
]

const columns = [
  { title: '图片', key: 'picture', width: 300 },
  { title: '空间', key: 'space', width: 150 },
  { title: '版本', key: 'revision', width: 90 },
  { title: '图谱信息', key: 'graph', width: 260 },
  { title: '状态', key: 'status', width: 100 },
  { title: '更新时间', key: 'updatedAt', width: 150 },
  { title: '失败原因', key: 'error', width: 230 },
  { title: '操作', key: 'action', width: 110, fixed: 'right' as const },
]

const searchParams = reactive<API.GraphSyncQueryRequest>({
  current: 1,
  pageSize: 10,
})
const dataList = ref<API.GraphSyncVO[]>([])
const total = ref(0)
const selectedIds = ref<string[]>([])
const failedIds = ref<string[]>([])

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
  return labels[status ?? ''] ?? status ?? '未知'
}

const getStatusColor = (status?: string) => {
  if (status === 'SUCCESS') return 'green'
  if (status === 'FAILED') return 'red'
  if (status === 'PROCESSING') return 'blue'
  return 'orange'
}

const getSpaceLabel = (record: API.GraphSyncVO) =>
  record.spaceName || (record.spaceId ? `空间 #${record.spaceId}` : '公共图库')

const formatTime = (value?: string) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '-')

const fetchData = async () => {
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
      message.error(res.data.message || '图谱同步列表加载失败')
    }
  } catch {
    dataList.value = []
    total.value = 0
    message.error('图谱管理接口暂不可用，请确认后端管理接口已实现')
  }
}

const doSearch = () => {
  searchParams.current = 1
  selectedIds.value = []
  fetchData()
}

const refresh = () => fetchData()

const doTableChange = (pagination: any) => {
  searchParams.current = pagination.current
  searchParams.pageSize = pagination.pageSize
  fetchData()
}

const sync = async (pictureIds: string[]) => {
  if (!pictureIds.length) {
    message.warning('没有可同步的图片')
    return
  }
  try {
    const res = await syncGraphUsingPost({ pictureIds, force: true })
    if (res.data.code === 0) {
      message.success(`已提交 ${pictureIds.length} 张图片的图谱同步`)
      selectedIds.value = []
      await fetchData()
    } else {
      message.error(res.data.message || '图谱同步失败')
    }
  } catch {
    message.error('图谱同步接口暂不可用')
  }
}

const syncOne = (record: API.GraphSyncVO) => sync([rowKey(record)].filter(Boolean))
const syncSelected = () => sync(selectedIds.value)
const retryFailed = () => sync(failedIds.value)
const rebuildFiltered = async () => {
  try {
    const res = await rebuildGraphUsingPost({ force: true })
    if (res.data.code === 0) {
      message.success('已提交全量图谱补齐')
      await fetchData()
    } else {
      message.error(res.data.message || '图谱补齐失败')
    }
  } catch {
    message.error('图谱补齐接口暂不可用')
  }
}

onMounted(fetchData)
</script>

<style scoped>
.admin-page{min-height:0}.filter-card,.table-card{margin:24px 0 0;border:1px solid var(--ty-line);border-radius:var(--ty-radius-xs);background:var(--ty-surface);box-shadow:none}.filter-form{display:grid;grid-template-columns:minmax(240px,1.35fr) minmax(150px,.7fr) minmax(160px,.75fr) auto;align-items:end;gap:18px}.filter-form :deep(.ant-form-item){margin-bottom:0}.filter-select{min-width:150px}.table-card :deep(.ant-card-body){padding:0}.table-toolbar{display:flex;align-items:center;justify-content:space-between;gap:18px;padding:18px 20px;color:var(--ty-muted);font-size:10px;border-bottom:1px solid var(--ty-line)}.table-toolbar strong{color:var(--ty-ink);font-size:16px;font-weight:500}.picture-cell{display:flex;min-width:240px;align-items:center;gap:12px}.picture-cell :deep(.ant-image){flex:none;overflow:hidden;background:var(--ty-paper-deep)}.picture-copy{display:flex;min-width:0;flex-direction:column;gap:4px}.picture-copy strong{overflow:hidden;color:var(--ty-ink-soft);font-size:12px;font-weight:600;text-overflow:ellipsis;white-space:nowrap}.picture-copy span{color:var(--ty-muted);font-size:9px}.graph-info{display:flex;flex-direction:column;gap:4px;color:var(--ty-muted);font-size:10px}.error-text{display:block;overflow:hidden;color:var(--ty-danger);font-size:10px;text-overflow:ellipsis;white-space:nowrap}@media(max-width:1000px){.filter-form{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:640px){.filter-form{grid-template-columns:1fr}.table-toolbar{align-items:flex-start;flex-direction:column}}
</style>