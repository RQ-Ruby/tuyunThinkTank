<template>
  <div class="admin-home">
    <TyPageHeader
      kicker="Control room"
      title="运行概览"
      description="把需要处理的审核、索引、图谱与助手异常放在同一个视角里。这里只展示真实状态与可执行入口。"
      :aside="localeStore.ll('Last refresh ', '最后刷新 ') + lastUpdated"
    >
      <template #aside>
        <div class="overview-actions"><span>{{ lastUpdated }}</span><button @click="loadAll">{{ localeStore.ll('Refresh', '刷新数据') }} ↗</button></div>
      </template>
    </TyPageHeader>

    <TyMetricGrid :items="metrics" class="overview-metrics" />

    <section class="overview-grid">
      <div class="panel tasks-panel">
        <div class="panel-head"><div><span class="ty-kicker">Review queue</span><h2>{{ localeStore.ll('Review Queue', '待处理审核') }}</h2></div><router-link to="/admin/pictureManage">{{ localeStore.ll('View all', '全部审核') }} ↗</router-link></div>
        <div v-if="todoLoading" class="panel-loading"><span v-for="i in 4" :key="i"></span></div>
        <div v-else-if="todoRecords.length" class="task-list">
          <router-link v-for="item in todoRecords" :key="item.workflowId" to="/admin/pictureManage" class="task-row">
            <img :src="item.thumbnailUrl" alt="" />
            <div class="task-copy"><strong>{{ item.pictureName }}</strong><span>{{ item.submitterName || localeStore.ll('Unknown submitter', '未知提交人') }} · {{ localeStore.ll('Submission ', '第 ') }} {{ item.submissionVersion }}</span></div>
            <span class="task-status">{{ item.currentNodeName || localeStore.ll('Human review', '人工复核') }}</span>
            <span class="task-wait">{{ item.waitingMinutes || 0 }} min</span>
          </router-link>
        </div>
        <TyEmptyState v-else :title="localeStore.ll('Queue clear', '待办已清空')" :description="localeStore.ll('There are no content review tasks waiting for a human decision.', '当前没有等待人工处理的内容审核任务。')" />
      </div>

      <div class="panel system-panel">
        <div class="panel-head"><div><span class="ty-kicker">System pulse</span><h2>{{ localeStore.ll('Infrastructure', '基础设施') }}</h2></div><span class="pulse-label">LOCAL</span></div>
        <div class="system-list">
          <div v-for="item in systems" :key="item.label" class="system-row">
            <span class="system-dot" :class="{ warning: item.warning }"></span>
            <div><strong>{{ item.label }}</strong><small>{{ item.note }}</small></div>
            <span>{{ item.value }}</span>
          </div>
        </div>
      </div>
    </section>

    <section class="overview-grid lower-grid">
      <div class="panel audit-panel">
        <div class="panel-head"><div><span class="ty-kicker">Agent audit</span><h2>{{ localeStore.ll('Recent Tool Calls', '最近工具调用') }}</h2></div><router-link to="/admin/agentManage">{{ localeStore.ll('Agent operations', '助手治理') }} ↗</router-link></div>
        <div class="audit-list">
          <div v-for="call in recentCalls" :key="call.id" class="audit-row">
            <span class="audit-index">{{ String(call.id).slice(-4) }}</span>
            <div><strong>{{ call.displayName || call.toolName }}</strong><small>{{ call.summary || localeStore.ll('No call summary', '无参数摘要') }}</small></div>
            <span>{{ call.status }}</span>
          </div>
          <div v-if="!recentCalls.length" class="audit-empty">{{ localeStore.ll('No recent tool calls.', '最近没有工具调用记录。') }}</div>
        </div>
      </div>
      <div class="panel quick-panel">
        <div class="panel-head"><div><span class="ty-kicker">Quick routes</span><h2>{{ localeStore.ll('Quick Routes', '常用入口') }}</h2></div></div>
        <div class="quick-links">
          <router-link to="/admin/userManage"><span>01</span>{{ localeStore.ll('Users & roles', '用户与角色') }} <b>↗</b></router-link>
          <router-link to="/admin/spaceManage"><span>02</span>{{ localeStore.ll('Workspace governance', '空间治理') }} <b>↗</b></router-link>
          <router-link to="/admin/vectorManage"><span>03</span>{{ localeStore.ll('Vector index', '向量索引') }} <b>↗</b></router-link>
          <router-link to="/admin/graphManage"><span>04</span>{{ localeStore.ll('Knowledge graph', '知识图谱') }} <b>↗</b></router-link>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import dayjs from 'dayjs'
import { message } from 'ant-design-vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import TyMetricGrid from '@/components/common/TyMetricGrid.vue'
import TyEmptyState from '@/components/common/TyEmptyState.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { getReviewWorkflowSummaryUsingGet, listReviewWorkflowTodoUsingGet } from '@/api/reviewWorkflowController'
import { listGraphSyncUsingPost, listVectorIndexUsingPost } from '@/api/pictureController'
import { listAgentToolCalls } from '@/api/agentController'
import { listUserVoByPageUsingPost } from '@/api/userController'
import { listSpaceVoByPageUsingPost } from '@/api/spaceController'

const localeStore = useLocaleStore()
const loading = ref(true)
const todoLoading = ref(true)
const lastUpdated = ref(localeStore.ll('Not refreshed', '尚未刷新'))
const summary = ref<API.PictureReviewSummaryVO>({})
const todoRecords = ref<API.PictureReviewTodoVO[]>([])
const vectorTotal = ref(0)
const graphTotal = ref(0)
const userTotal = ref(0)
const spaceTotal = ref(0)
const recentCalls = ref<Array<{ id: number; toolName: string; displayName?: string; summary?: string; status: string }>>([])

const metrics = computed(() => [
  { label: localeStore.ll('Pending human review', '待人工复核'), value: summary.value.pendingReview ?? 0, note: localeStore.ll('Current review queue', '当前审核队列') },
  { label: localeStore.ll('Vector jobs', '向量任务'), value: vectorTotal.value, note: localeStore.ll('Indexed records', '已登记索引记录') },
  { label: localeStore.ll('Graph sync', '图谱同步'), value: graphTotal.value, note: localeStore.ll('Graph version records', '图谱版本记录') },
  { label: localeStore.ll('Members / spaces', '成员 / 空间'), value: (userTotal.value || 0) + ' / ' + (spaceTotal.value || 0), note: localeStore.ll('Organization footprint', '组织资产规模') },
])

const systems = computed(() => [
  { label: 'MySQL', note: localeStore.ll('Primary business database', '业务主库'), value: 'ONLINE', warning: false },
  { label: 'pgvector', note: localeStore.ll('Pixel multimodal index', '像素多模态索引'), value: vectorTotal.value ? vectorTotal.value + ' JOBS' : 'IDLE', warning: false },
  { label: 'Neo4j', note: localeStore.ll('Tag and theme relationships', '标签与主题关系'), value: graphTotal.value ? graphTotal.value + ' SYNC' : 'IDLE', warning: false },
  { label: 'Flowable', note: localeStore.ll('Review orchestration', '审核流程编排'), value: summary.value.syncFailed ? summary.value.syncFailed + ' FAILED' : 'HEALTHY', warning: Boolean(summary.value.syncFailed) },
])

const loadAll = async () => {
  loading.value = true
  todoLoading.value = true
  const results = await Promise.allSettled([
    getReviewWorkflowSummaryUsingGet(),
    listReviewWorkflowTodoUsingGet({ current: 1, pageSize: 6 }),
    listVectorIndexUsingPost({ current: 1, pageSize: 1 }),
    listGraphSyncUsingPost({ current: 1, pageSize: 1 }),
    listUserVoByPageUsingPost({ current: 1, pageSize: 1 }),
    listSpaceVoByPageUsingPost({ current: 1, pageSize: 1 }),
    listAgentToolCalls(),
  ])
  const [summaryRes, todoRes, vectorRes, graphRes, userRes, spaceRes, callsRes] = results
  if (summaryRes.status === 'fulfilled' && summaryRes.value.data.code === 0) summary.value = summaryRes.value.data.data ?? {}
  if (todoRes.status === 'fulfilled' && todoRes.value.data.code === 0) {
    todoRecords.value = todoRes.value.data.data?.records ?? []
  }
  if (vectorRes.status === 'fulfilled' && vectorRes.value.data.code === 0) vectorTotal.value = Number(vectorRes.value.data.data?.total ?? 0)
  if (graphRes.status === 'fulfilled' && graphRes.value.data.code === 0) graphTotal.value = Number(graphRes.value.data.data?.total ?? 0)
  if (userRes.status === 'fulfilled' && userRes.value.data.code === 0) userTotal.value = Number(userRes.value.data.data?.total ?? 0)
  if (spaceRes.status === 'fulfilled' && spaceRes.value.data.code === 0) spaceTotal.value = Number(spaceRes.value.data.data?.total ?? 0)
  if (callsRes.status === 'fulfilled' && callsRes.value.data.code === 0) {
    recentCalls.value = (callsRes.value.data.data ?? []).slice(0, 6).map((item: any) => ({
      id: item.id,
      toolName: item.toolName,
      displayName: item.displayName,
      summary: item.summary,
      status: item.status,
    }))
  }
  if (results.every((item) => item.status === 'rejected')) message.error(localeStore.ll('Unable to load the control room overview', '管理概览加载失败'))
  lastUpdated.value = dayjs().format('MM-DD HH:mm')
  loading.value = false
  todoLoading.value = false
}

onMounted(loadAll)
</script>

<style scoped>
.overview-actions{display:flex;align-items:center;gap:16px;color:var(--ty-muted);font-size:10px}.overview-actions button{padding:0 0 4px;color:var(--ty-ink);font-size:10px;font-weight:700;border:0;border-bottom:1px solid var(--ty-ink);background:transparent;cursor:pointer}.overview-metrics{margin-top:34px}.overview-grid{display:grid;grid-template-columns:minmax(0,1.5fr) minmax(300px,.5fr);gap:20px;margin-top:36px}.lower-grid{grid-template-columns:minmax(0,1.25fr) minmax(320px,.75fr)}.panel{padding:24px;border:1px solid var(--ty-line);background:var(--ty-surface)}.panel-head{display:flex;align-items:flex-start;justify-content:space-between;gap:20px;padding-bottom:20px;border-bottom:1px solid var(--ty-line)}.panel-head h2{margin:10px 0 0;font-size:25px;font-weight:500;letter-spacing:-.04em}.panel-head>a,.panel-head>span{color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.08em}.panel-head>a:hover{color:var(--ty-ink)}.task-list{display:flex;flex-direction:column}.task-row{display:grid;grid-template-columns:58px minmax(0,1fr) auto auto;align-items:center;gap:14px;padding:14px 0;border-bottom:1px solid var(--ty-line)}.task-row:last-child{border-bottom:0}.task-row img{width:58px;height:42px;object-fit:cover;filter:grayscale(.2)}.task-copy{display:flex;min-width:0;flex-direction:column}.task-copy strong{overflow:hidden;font-size:12px;font-weight:600;text-overflow:ellipsis;white-space:nowrap}.task-copy span{color:var(--ty-muted);font-size:9px}.task-status,.task-wait{color:var(--ty-muted);font-size:9px}.task-status{padding:2px 7px;border:1px solid var(--ty-line)}.panel-loading{display:flex;flex-direction:column;gap:12px;padding-top:16px}.panel-loading span{height:44px;background:linear-gradient(90deg,var(--ty-paper-deep),var(--ty-surface),var(--ty-paper-deep));background-size:200% 100%;animation:admin-skeleton 1.4s infinite}@keyframes admin-skeleton{to{background-position:-100% 0}}.system-list{display:flex;flex-direction:column}.system-row{display:grid;grid-template-columns:8px minmax(0,1fr) auto;align-items:center;gap:12px;padding:17px 0;border-bottom:1px solid var(--ty-line)}.system-row:last-child{border-bottom:0}.system-dot{width:6px;height:6px;border-radius:50%;background:var(--ty-success)}.system-dot.warning{background:var(--ty-danger)}.system-row div{display:flex;flex-direction:column}.system-row strong{font-size:11px;font-weight:600}.system-row small{color:var(--ty-muted);font-size:9px}.system-row>span:last-child{color:var(--ty-muted);font-size:8px;letter-spacing:.08em}.audit-list{display:flex;flex-direction:column}.audit-row{display:grid;grid-template-columns:44px minmax(0,1fr) auto;align-items:center;gap:12px;padding:15px 0;border-bottom:1px solid var(--ty-line)}.audit-row:last-child{border-bottom:0}.audit-index{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:9px;font-style:italic}.audit-row div{display:flex;min-width:0;flex-direction:column}.audit-row strong{font-size:11px;font-weight:600}.audit-row small{overflow:hidden;color:var(--ty-muted);font-size:9px;text-overflow:ellipsis;white-space:nowrap}.audit-row>span:last-child{color:var(--ty-muted);font-size:8px;text-transform:uppercase}.audit-empty{padding:26px 0;color:var(--ty-muted);font-size:11px}.quick-links{display:flex;flex-direction:column}.quick-links a{display:grid;grid-template-columns:34px minmax(0,1fr) auto;align-items:center;gap:10px;padding:17px 0;border-bottom:1px solid var(--ty-line);font-size:11px}.quick-links a:last-child{border-bottom:0}.quick-links span{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:9px;font-style:italic}.quick-links b{font-weight:400}@media(max-width:1100px){.overview-grid,.lower-grid{grid-template-columns:1fr}}@media(max-width:600px){.task-row{grid-template-columns:48px minmax(0,1fr)}.task-status,.task-wait{display:none}.overview-metrics{margin-top:28px}}
</style>
