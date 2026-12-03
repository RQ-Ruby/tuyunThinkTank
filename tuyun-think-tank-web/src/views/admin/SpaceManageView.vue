<template>
  <div class="admin-page">
    <TyPageHeader
      kicker="Control room / Workspaces"
      title="空间治理"
      description="查看私有空间与团队空间的资产规模、容量上限和所有者，并在必要时代为维护。"
      :aside="total + ' ' + localeStore.ll('spaces', '个空间')"
    >
      <template #aside>
        <div class="header-actions"><a-button @click="fetchData">{{ localeStore.ll('Refresh spaces', '刷新空间') }}</a-button><a-button type="primary" @click="router.push('/add_space')">{{ localeStore.ll('Create space', '创建空间') }}</a-button></div>
      </template>
    </TyPageHeader>

    <section class="admin-filter-panel">
      <a-form layout="vertical" :model="searchParams" class="admin-filter-grid" @finish="doSearch">
        <a-form-item :label="localeStore.ll('Workspace name', '空间名称')"><a-input v-model:value="searchParams.spaceName" :placeholder="localeStore.ll('Search by workspace name', '按空间名称搜索')" allow-clear /></a-form-item>
        <a-form-item :label="localeStore.ll('Workspace level', '空间级别')"><a-select v-model:value="searchParams.spaceLevel" :placeholder="localeStore.ll('All levels', '全部级别')" :options="levelOptions" allow-clear /></a-form-item>
        <a-form-item :label="localeStore.ll('Workspace type', '空间类型')"><a-select v-model:value="searchParams.spaceType" :placeholder="localeStore.ll('All types', '全部类型')" :options="typeOptions" allow-clear /></a-form-item>
        <a-form-item :label="localeStore.ll('Owner ID', '所有者 ID')"><a-input v-model:value="searchParams.userId" :placeholder="localeStore.ll('Filter by user ID', '按用户 ID 筛选')" allow-clear /></a-form-item>
        <a-form-item class="filter-action"><a-button type="primary" html-type="submit">{{ localeStore.ll('Search spaces', '搜索空间') }}</a-button></a-form-item>
      </a-form>
    </section>

    <section class="admin-table-panel">
      <div class="table-head"><span>WORKSPACE INDEX</span><small>{{ localeStore.ll('Page', '当前页') }} {{ dataList.length }} · {{ localeStore.ll('Total', '共') }} {{ total }}</small></div>
      <a-table :columns="columns" :data-source="dataList" :pagination="pagination" :scroll="{ x: 1050 }" row-key="id" @change="doTableChange">
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'space'">
            <div class="space-cell"><span class="space-index">{{ String(record.id).slice(-4) }}</span><div><strong>{{ localeStore.entity(record.spaceName) || localeStore.ll('Untitled workspace', '未命名空间') }}</strong><small>ID {{ record.id }}</small></div></div>
          </template>
          <template v-else-if="column.key === 'kind'">
            <div class="kind-cell"><span>{{ record.spaceType === 1 ? localeStore.ll('Team space', '团队空间') : localeStore.ll('Private space', '私有空间') }}</span><small>{{ localeStore.entity(SPACE_LEVEL_MAP[record.spaceLevel]) || localeStore.ll('Common', '普通版') }}</small></div>
          </template>
          <template v-else-if="column.key === 'owner'">
            <span class="owner-text">{{ localeStore.ll('User', '用户') }} #{{ record.userId }}</span>
          </template>
          <template v-else-if="column.key === 'usage'">
            <div class="usage-cell">
              <div><span>{{ localeStore.ll('Count', '数量') }}</span><strong>{{ record.totalCount ?? 0 }} / {{ record.maxCount ?? 0 }}</strong></div>
              <i><b :style="{ width: percent(record.totalCount, record.maxCount) + '%', minWidth: hasUsage(record.totalCount) ? '2px' : '0' }"></b></i>
              <div><span>{{ localeStore.ll('Storage', '容量') }}</span><strong>{{ formatSize(record.totalSize) }} / {{ formatSize(record.maxSize) }}</strong></div>
              <i><b :style="{ width: percent(record.totalSize, record.maxSize) + '%', minWidth: hasUsage(record.totalSize) ? '2px' : '0' }"></b></i>
            </div>
          </template>
          <template v-else-if="column.key === 'createTime'">
            <span class="time-text">{{ formatTime(record.createTime) }}</span>
          </template>
          <template v-else-if="column.key === 'action'">
            <div class="row-actions"><a-button type="link" @click="router.push('/space/' + record.id)">{{ localeStore.ll('View', '查看') }}</a-button><a-button type="link" @click="router.push('/space/edit/' + record.id)">{{ localeStore.ll('Edit', '编辑') }}</a-button><a-popconfirm :title="localeStore.ll('Delete this workspace?', '确定删除该空间？')" :description="localeStore.ll('Confirm its assets have been migrated or are no longer needed.', '删除空间前请确认其中素材已迁移或不再使用。')" :ok-text="localeStore.ll('Delete', '删除')" :cancel-text="localeStore.ll('Cancel', '取消')" @confirm="doDelete(record.id)"><a-button type="link" danger :loading="deletingId === record.id">{{ localeStore.ll('Delete', '删除') }}</a-button></a-popconfirm></div>
          </template>
        </template>
      </a-table>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import { deleteSpaceUsingPost, listSpaceByPageUsingPost } from '@/api/spaceController'
import { SPACE_LEVEL_MAP, SPACE_LEVEL_OPTIONS, SPACE_TYPE_MAP, SPACE_TYPE_OPTIONS } from '@/constants/space'
import { formatSize } from '@/util'
import { useLocaleStore } from '@/stores/useLocaleStore'

const router = useRouter()
const localeStore = useLocaleStore()
const dataList = ref<API.Space[]>([])
const deletingId = ref('')
const total = ref(0)
const levelOptions = computed(() => SPACE_LEVEL_OPTIONS.map((item) => ({ ...item, label: localeStore.entity(item.label) })))
const typeOptions = computed(() => SPACE_TYPE_OPTIONS.map((item) => ({ ...item, label: localeStore.entity(item.label) })))
const columns = computed(() => [
  { title: localeStore.ll('Workspace', '空间'), key: 'space', width: 260 },
  { title: localeStore.ll('Type / level', '类型 / 级别'), key: 'kind', width: 130 },
  { title: localeStore.ll('Owner', '所有者'), key: 'owner', width: 130 },
  { title: localeStore.ll('Usage', '使用情况'), key: 'usage', width: 260 },
  { title: localeStore.ll('Created', '创建时间'), key: 'createTime', width: 150 },
  { title: localeStore.ll('Actions', '操作'), key: 'action', width: 160, fixed: 'right' as const },
])
const searchParams = reactive<API.SpaceQueryRequest>({ current: 1, pageSize: 20, sortField: 'createTime', sortOrder: 'descend' })

const fetchData = async () => {
  try {
    const res = await listSpaceByPageUsingPost({ ...searchParams })
    if (res.data.code === 0 && res.data.data) {
      dataList.value = res.data.data.records ?? []
      total.value = Number(res.data.data.total ?? 0)
    } else {
      message.error(localeStore.ll('Unable to load workspaces: ', '空间列表加载失败：') + res.data.message)
    }
  } catch {
    message.error(localeStore.ll('Workspace service is temporarily unavailable', '空间列表接口暂不可用'))
  }
}

const pagination = computed(() => ({ current: searchParams.current, pageSize: searchParams.pageSize, total: total.value, showSizeChanger: true, showTotal: (value: number) => localeStore.ll('Total ' + value + ' workspaces', '共 ' + value + ' 个') }))
const doTableChange = (page: any) => { searchParams.current = page.current; searchParams.pageSize = page.pageSize; void fetchData() }
const doSearch = () => { searchParams.current = 1; void fetchData() }
const percent = (used?: number, max?: number) => { if (!used || !max) return 0; const raw = (Number(used) / Number(max)) * 100; return Math.max(0.1, Math.min(100, Number(raw.toFixed(1)))) }
const hasUsage = (used?: number) => Number(used ?? 0) > 0
const formatTime = (value?: string) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '—')

const doDelete = async (id: string) => {
  if (!id || deletingId.value) return
  deletingId.value = id
  try {
    const res = await deleteSpaceUsingPost({ id })
    if (res.data.code === 0) { message.success(localeStore.ll('Workspace deleted', '空间已删除')); await fetchData() } else message.error(res.data.message || localeStore.ll('Delete failed', '删除失败'))
  } catch { message.error(localeStore.ll('Unable to delete workspace', '删除空间失败')) } finally { deletingId.value = '' }
}

onMounted(fetchData)
</script>

<style scoped>
.admin-page{min-height:0}.header-actions{display:flex;flex-wrap:wrap;align-items:center;justify-content:flex-end;gap:10px}.admin-filter-panel{margin-top:28px;padding:20px;border:1px solid var(--ty-line);border-radius:var(--ty-radius-xs);background:var(--ty-surface)}.admin-filter-grid{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));align-items:end;gap:16px 18px}.admin-filter-grid :deep(.ant-form-item){margin-bottom:0}.filter-action :deep(.ant-btn){width:100%}.admin-table-panel{margin-top:24px}.table-head{display:flex;align-items:center;justify-content:space-between;gap:18px;padding:0 2px 14px;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.12em}.table-head small{font-size:10px;font-weight:400;letter-spacing:0}.space-cell{display:flex;min-width:220px;align-items:center;gap:12px}.space-index{display:grid;width:38px;height:38px;flex:none;color:var(--ty-muted);font-family:var(--ty-font-serif);font-size:10px;font-style:italic;border:1px solid var(--ty-line);place-items:center}.space-cell div{display:flex;min-width:0;flex-direction:column}.space-cell strong{font-size:12px;font-weight:600}.space-cell small{margin-top:3px;color:var(--ty-muted-light);font-size:8px;letter-spacing:.05em}.kind-cell{display:flex;flex-direction:column;gap:3px}.kind-cell span{font-size:11px}.kind-cell small,.owner-text,.time-text{color:var(--ty-muted);font-size:10px}.usage-cell{display:grid;grid-template-columns:1fr;gap:5px;min-width:210px}.usage-cell div{display:flex;justify-content:space-between;gap:12px;color:var(--ty-muted);font-size:9px}.usage-cell strong{color:var(--ty-ink-soft);font-weight:500}.usage-cell i{display:block;height:6px;overflow:hidden;border-radius:999px;background:var(--ty-paper-deep)}.usage-cell b{display:block;height:6px;border-radius:999px;background:var(--ty-ink)}.row-actions{display:flex;gap:8px}.row-actions :deep(.ant-btn){font-size:10px}.admin-table-panel :deep(.ant-table-cell-fix-right){background:var(--ty-surface)!important}.admin-table-panel :deep(.ant-table-thead .ant-table-cell-fix-right){background:var(--ty-paper-deep)!important}.admin-table-panel :deep(.ant-table-tbody>tr:hover .ant-table-cell-fix-right){background:var(--ty-paper-deep)!important}@media(max-width:1100px){.admin-filter-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:640px){.header-actions{flex-direction:column}.admin-filter-grid{grid-template-columns:1fr}.table-head{align-items:flex-start;flex-direction:column;gap:4px}.admin-filter-panel{margin-top:24px}}
</style>
