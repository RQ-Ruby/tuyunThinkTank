<template>
  <div class="admin-page">
    <TyPageHeader
      kicker="Control room / Workspaces"
      title="空间治理"
      description="查看私有空间与团队空间的资产规模、容量上限和所有者，并在必要时代为维护。"
      :aside="`${total} 个空间`"
    >
      <template #aside>
        <div class="header-actions"><a-button @click="fetchData">刷新空间</a-button><a-button type="primary" @click="router.push('/add_space')">创建空间</a-button></div>
      </template>
    </TyPageHeader>

    <section class="admin-filter-panel">
      <a-form layout="vertical" :model="searchParams" class="admin-filter-grid" @finish="doSearch">
        <a-form-item label="空间名称"><a-input v-model:value="searchParams.spaceName" placeholder="按空间名称搜索" allow-clear /></a-form-item>
        <a-form-item label="空间级别"><a-select v-model:value="searchParams.spaceLevel" placeholder="全部级别" :options="SPACE_LEVEL_OPTIONS" allow-clear /></a-form-item>
        <a-form-item label="空间类型"><a-select v-model:value="searchParams.spaceType" placeholder="全部类型" :options="SPACE_TYPE_OPTIONS" allow-clear /></a-form-item>
        <a-form-item label="所有者 ID"><a-input v-model:value="searchParams.userId" placeholder="按用户 ID 筛选" allow-clear /></a-form-item>
        <a-form-item class="filter-action"><a-button type="primary" html-type="submit">搜索空间</a-button></a-form-item>
      </a-form>
    </section>

    <section class="admin-table-panel">
      <div class="table-head"><span>WORKSPACE INDEX</span><small>当前页 {{ dataList.length }} 个 · 共 {{ total }} 个</small></div>
      <a-table :columns="columns" :data-source="dataList" :pagination="pagination" :scroll="{ x: 1050 }" row-key="id" @change="doTableChange">
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'space'">
            <div class="space-cell"><span class="space-index">{{ String(record.id).slice(-4) }}</span><div><strong>{{ record.spaceName || '未命名空间' }}</strong><small>ID {{ record.id }}</small></div></div>
          </template>
          <template v-else-if="column.key === 'kind'">
            <div class="kind-cell"><span>{{ record.spaceType === 1 ? '团队空间' : '私有空间' }}</span><small>{{ SPACE_LEVEL_MAP[record.spaceLevel] || '普通版' }}</small></div>
          </template>
          <template v-else-if="column.key === 'owner'">
            <span class="owner-text">用户 #{{ record.userId }}</span>
          </template>
          <template v-else-if="column.key === 'usage'">
            <div class="usage-cell">
              <div><span>数量</span><strong>{{ record.totalCount ?? 0 }} / {{ record.maxCount ?? 0 }}</strong></div>
              <i><b :style="{ width: percent(record.totalCount, record.maxCount) + '%' }"></b></i>
              <div><span>容量</span><strong>{{ formatSize(record.totalSize) }} / {{ formatSize(record.maxSize) }}</strong></div>
              <i><b :style="{ width: percent(record.totalSize, record.maxSize) + '%' }"></b></i>
            </div>
          </template>
          <template v-else-if="column.key === 'createTime'">
            <span class="time-text">{{ formatTime(record.createTime) }}</span>
          </template>
          <template v-else-if="column.key === 'action'">
            <div class="row-actions"><a-button type="link" @click="router.push('/space/' + record.id)">查看</a-button><a-button type="link" @click="router.push('/space/edit/' + record.id)">编辑</a-button><a-popconfirm title="确定删除该空间？" description="删除空间前请确认其中素材已迁移或不再使用。" @confirm="doDelete(record.id)"><a-button type="link" danger>删除</a-button></a-popconfirm></div>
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

const router = useRouter()
const dataList = ref<API.Space[]>([])
const total = ref(0)
const columns = [
  { title: '空间', key: 'space', width: 260 },
  { title: '类型 / 级别', key: 'kind', width: 130 },
  { title: '所有者', key: 'owner', width: 130 },
  { title: '使用情况', key: 'usage', width: 260 },
  { title: '创建时间', key: 'createTime', width: 150 },
  { title: '操作', key: 'action', width: 160, fixed: 'right' as const },
]
const searchParams = reactive<API.SpaceQueryRequest>({ current: 1, pageSize: 20, sortField: 'createTime', sortOrder: 'descend' })

const fetchData = async () => {
  try {
    const res = await listSpaceByPageUsingPost({ ...searchParams })
    if (res.data.code === 0 && res.data.data) {
      dataList.value = res.data.data.records ?? []
      total.value = Number(res.data.data.total ?? 0)
    } else {
      message.error('空间列表加载失败：' + res.data.message)
    }
  } catch {
    message.error('空间列表接口暂不可用')
  }
}

const pagination = computed(() => ({ current: searchParams.current, pageSize: searchParams.pageSize, total: total.value, showSizeChanger: true, showTotal: (value: number) => `共 ${value} 个` }))
const doTableChange = (page: any) => { searchParams.current = page.current; searchParams.pageSize = page.pageSize; void fetchData() }
const doSearch = () => { searchParams.current = 1; void fetchData() }
const percent = (used?: number, max?: number) => (!used || !max ? 0 : Math.min(100, Math.round((Number(used) / Number(max)) * 100)))
const formatTime = (value?: string) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '—')

const doDelete = async (id: string) => {
  if (!id) return
  try {
    const res = await deleteSpaceUsingPost({ id })
    if (res.data.code === 0) { message.success('空间已删除'); await fetchData() } else message.error(res.data.message || '删除失败')
  } catch { message.error('删除空间失败') }
}

onMounted(fetchData)
</script>

<style scoped>
.admin-page{min-height:0}.header-actions{display:flex;gap:10px}.admin-filter-panel{margin-top:34px;padding:22px 0;border-top:1px solid var(--ty-line-strong);border-bottom:1px solid var(--ty-line)}.admin-filter-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr)) minmax(130px,.55fr);align-items:end;gap:18px}.admin-filter-grid :deep(.ant-form-item){margin-bottom:0}.filter-action :deep(.ant-btn){width:100%}.admin-table-panel{margin-top:24px}.table-head{display:flex;align-items:center;justify-content:space-between;gap:18px;padding:0 2px 14px;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.12em}.table-head small{font-size:10px;font-weight:400;letter-spacing:0}.space-cell{display:flex;min-width:220px;align-items:center;gap:12px}.space-index{display:grid;width:38px;height:38px;flex:none;color:var(--ty-muted);font-family:var(--ty-font-serif);font-size:10px;font-style:italic;border:1px solid var(--ty-line);place-items:center}.space-cell div{display:flex;min-width:0;flex-direction:column}.space-cell strong{font-size:12px;font-weight:600}.space-cell small{margin-top:3px;color:var(--ty-muted-light);font-size:8px;letter-spacing:.05em}.kind-cell{display:flex;flex-direction:column;gap:3px}.kind-cell span{font-size:11px}.kind-cell small,.owner-text,.time-text{color:var(--ty-muted);font-size:10px}.usage-cell{display:grid;grid-template-columns:1fr;gap:5px;min-width:210px}.usage-cell div{display:flex;justify-content:space-between;gap:12px;color:var(--ty-muted);font-size:9px}.usage-cell strong{color:var(--ty-ink-soft);font-weight:500}.usage-cell i{display:block;height:1px;overflow:hidden;background:var(--ty-line)}.usage-cell b{display:block;height:1px;background:var(--ty-ink)}.row-actions{display:flex;gap:8px}.row-actions :deep(.ant-btn){font-size:10px}@media(max-width:1100px){.admin-filter-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:640px){.header-actions{flex-direction:column}.admin-filter-grid{grid-template-columns:1fr}.table-head{align-items:flex-start;flex-direction:column;gap:4px}.admin-filter-panel{margin-top:24px}}
</style>