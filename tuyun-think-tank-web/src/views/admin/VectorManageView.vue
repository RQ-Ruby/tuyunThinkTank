<template>
  <div id="vectorManageView">
    <div class="page-header">
      <div>
        <span class="page-kicker">向量索引运维</span>
        <h2>向量索引管理</h2>
        <p>查看图片向量状态，按单张、勾选或失败范围触发补算与重算。</p>
      </div>
      <a-button type="primary" @click="refresh">刷新状态</a-button>
    </div>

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
        <span>共 <strong>{{ total }}</strong> 条索引记录</span>
        <a-space wrap>
          <a-button :disabled="!selectedIds.length" @click="reindexSelected">重算选中</a-button>
          <a-button :disabled="!failedIds.length" @click="retryFailed">重试失败</a-button>
          <a-button type="primary" @click="reindexFiltered">全量重算</a-button>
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
                <strong>{{ record.picture?.name ?? `图片 ${record.pictureId ?? '-'}` }}</strong>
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
            <a-button type="link" size="small" @click="reindexOne(record)">重新计算</a-button>
          </template>
        </template>
      </a-table>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import {
  listVectorIndexUsingPost,
  reindexVectorUsingPost,
  retryVectorIndexUsingPost,
} from '@/api/pictureController'

const STATUS_OPTIONS = [
  { label: '待处理', value: 'PENDING' },
  { label: '处理中', value: 'PROCESSING' },
  { label: '已同步', value: 'SUCCESS' },
  { label: '失败', value: 'FAILED' },
  { label: '未建立', value: 'MISSING' },
]

const columns = [
  { title: '图片', key: 'picture', width: 300 },
  { title: '空间', key: 'space', width: 150 },
  { title: '版本', key: 'revision', width: 90 },
  { title: '模型', key: 'model', width: 180 },
  { title: '状态', key: 'status', width: 100 },
  { title: '更新时间', key: 'updatedAt', width: 150 },
  { title: '失败原因', key: 'error', width: 260 },
  { title: '操作', key: 'action', width: 110, fixed: 'right' as const },
]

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
  showTotal: (count: number) => `共 ${count} 条`,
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
  return labels[status ?? ''] ?? status ?? '未知'
}

const getStatusColor = (status?: string) => {
  if (status === 'SUCCESS') return 'green'
  if (status === 'FAILED') return 'red'
  if (status === 'PROCESSING') return 'blue'
  return 'orange'
}

const getSpaceLabel = (record: API.VectorIndexVO) =>
  record.spaceName || (record.spaceId ? `空间 #${record.spaceId}` : '公共图库')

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
      message.error(res.data.message || '向量索引加载失败')
    }
  } catch {
    dataList.value = []
    total.value = 0
    message.error('向量索引接口暂不可用，请确认后端管理接口已实现')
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

const reindex = async (pictureIds: string[]) => {
  if (!pictureIds.length) {
    message.warning('没有可重算的图片')
    return
  }
  try {
    const res = await reindexVectorUsingPost({ pictureIds, force: true })
    if (res.data.code === 0) {
      message.success(`已提交 ${pictureIds.length} 张图片的向量重算`)
      selectedIds.value = []
      await fetchData()
    } else {
      message.error(res.data.message || '向量重算失败')
    }
  } catch {
    message.error('向量重算接口暂不可用')
  }
}

const reindexOne = (record: API.VectorIndexVO) => reindex([rowKey(record)].filter(Boolean))
const reindexSelected = () => reindex(selectedIds.value)
const retryFailed = async () => {
  if (!failedIds.value.length) {
    message.warning('当前页面没有失败任务')
    return
  }
  try {
    const res = await retryVectorIndexUsingPost({ pictureIds: failedIds.value })
    if (res.data.code === 0) {
      message.success(`已提交 ${failedIds.value.length} 张图片的向量重试`)
      await fetchData()
    } else {
      message.error(res.data.message || '向量重试失败')
    }
  } catch {
    message.error('向量重试接口暂不可用')
  }
}
const reindexFiltered = async () => {
  try {
    const res = await reindexVectorUsingPost({ force: true })
    if (res.data.code === 0) {
      message.success('已提交全量向量重算')
      await fetchData()
    } else {
      message.error(res.data.message || '向量重算失败')
    }
  } catch {
    message.error('向量重算接口暂不可用')
  }
}

onMounted(fetchData)
</script>

<style scoped>
#vectorManageView {
  min-height: calc(100vh - 64px);
  padding: 28px;
  background: #f6f8fc;
}

.page-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 22px;
  max-width: 1420px;
  margin: 0 auto 20px;
}

.page-kicker {
  display: block;
  margin-bottom: 7px;
  color: #3577e8;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 2px;
}

.page-header h2 {
  margin: 0;
  color: #23324a;
  font-size: 30px;
}

.page-header p {
  margin: 7px 0 0;
  color: #8491a5;
  font-size: 13px;
}

.filter-card,
.table-card {
  max-width: 1420px;
  margin: 0 auto 16px;
  border: 1px solid rgba(65, 99, 153, 0.08);
  border-radius: 18px;
  box-shadow: 0 10px 28px rgba(53, 78, 118, 0.06);
}

.filter-form :deep(.ant-form-item) {
  margin-bottom: 10px;
}

.filter-form :deep(.ant-input),
.filter-form :deep(.ant-select-selector) {
  border-radius: 9px !important;
}

.filter-select {
  min-width: 150px;
}

.table-card :deep(.ant-card-body) {
  padding: 0;
}

.table-toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 20px;
  color: #8793a5;
  font-size: 12px;
  border-bottom: 1px solid #eef1f6;
}

.table-toolbar strong {
  color: #24334d;
}

.picture-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.picture-copy {
  display: flex;
  flex-direction: column;
  min-width: 0;
  gap: 5px;
}

.picture-copy strong {
  overflow: hidden;
  color: #2b3c56;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.picture-copy span {
  color: #95a0b1;
  font-size: 11px;
}

.error-text {
  display: block;
  overflow: hidden;
  color: #cf4a4a;
  text-overflow: ellipsis;
  white-space: nowrap;
}

@media (max-width: 768px) {
  #vectorManageView {
    padding: 18px;
  }

  .page-header,
  .table-toolbar {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>