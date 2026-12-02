<template>
  <div class="uploads-page ty-page ty-container flow-page">
    <PageFlowBackground variant="review" />
    <TyPageHeader
      kicker="My contribution"
      :title="localeStore.ll('Uploads & Review', '上传与审批')"
      :description="localeStore.ll('Review the assets you uploaded, their approval state and every submission version. Returned assets can be edited and resubmitted.', '查看你上传的素材、审核状态和每一次提交版本。退回后可直接修改并重新提交。')"
      :aside="localeStore.ll('Total ', '当前共 ') + total + localeStore.ll(' assets', ' 件素材')"
    >
      <template #aside><router-link class="new-upload-link" to="/add_picture">{{ localeStore.ll('Upload asset', '上传新素材') }} <span>↗</span></router-link></template>
    </TyPageHeader>

    <div class="flow-content">
      <AccountNav links-only />
      <TyMetricGrid class="upload-metrics" :items="metrics" />

    <div class="upload-toolbar">
      <div class="status-filters">
        <button v-for="filter in filters" :key="filter.value" :class="{ active: activeFilter === filter.value }" @click="changeFilter(filter.value)">
          {{ localeStore.entity(filter.label) }}<span v-if="filter.count !== undefined">{{ filter.count }}</span>
        </button>
      </div>
      <div class="toolbar-meta"><span>{{ loading ? localeStore.ll('LOADING', '加载中') : localeStore.ll('UPDATED NOW', '刚刚更新') }}</span><span>{{ localeStore.ll('Page', '第') }} {{ searchParams.current }}</span></div>
    </div>

    <PictureList
      :data-list="dataList"
      :loading="loading"
      :show-status="true"
      :show-review-actions="true"
      @view-review="viewReview"
      @edit-picture="editPicture"
    />

      <div v-if="total > pageSize" class="upload-pagination"><a-pagination :current="searchParams.current" :page-size="searchParams.pageSize" :total="total" :show-size-changer="false" @change="onPageChange" /></div>
    </div>

    <a-drawer v-model:open="reviewDrawerOpen" :title="localeStore.ll('Review progress', '审批进度')" :width="drawerWidth" :body-style="{ padding: 0 }" class="workflow-user-drawer">
      <div class="workflow-drawer">
        <div class="workflow-drawer-head">
          <div><span class="ty-kicker">Review journey</span><h2>{{ selectedPictureName }}</h2></div>
          <button @click="reviewDrawerOpen = false">{{ localeStore.ll('Close', '关闭') }} ×</button>
        </div>
        <a-spin :spinning="reviewLoading">
          <ReviewWorkflowTimeline :workflow="reviewWorkflow" :loading="reviewLoading" />
          <button v-if="reviewWorkflow?.syncStatus === 'FAILED'" class="sync-workflow" :disabled="syncingWorkflow" @click="syncWorkflow">{{ syncingWorkflow ? localeStore.ll('Syncing…', '同步中…') : localeStore.ll('Resync workflow', '重新同步流程') }}</button>
          <div class="version-section">
            <div class="version-head"><span class="ty-kicker">Submission versions</span><span>{{ reviewHistory.length }} VERSIONS</span></div>
            <div v-for="item in reviewHistory" :key="item.id" class="version-row">
              <span>V{{ item.version }}</span>
              <div><strong>{{ localeStore.entity(PICTURE_SUBMISSION_STATUS_MAP[item.status ?? -1]) || localeStore.ll('Unknown status', '未知状态') }}</strong><small>{{ item.reviewMessage || localeStore.ll('No review note', '暂无审核意见') }}</small></div>
              <small>{{ item.submittedAt ? dayjs(item.submittedAt).format('MM-DD HH:mm') : '—' }}</small>
            </div>
          </div>
        </a-spin>
        <div v-if="reviewWorkflow?.status === 'WAITING_RESUBMIT'" class="resubmit-strip">
          <span>{{ localeStore.ll('This version was returned. Revise it and submit again.', '当前版本已被退回，请根据意见修改后重新提交。') }}</span>
          <button @click="editSelectedPicture">{{ localeStore.ll('Edit and resubmit', '修改并重提') }} ↗</button>
        </div>
      </div>
    </a-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import AccountNav from '@/components/layout/AccountNav.vue'
import PageFlowBackground from '@/components/common/PageFlowBackground.vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import TyMetricGrid from '@/components/common/TyMetricGrid.vue'
import PictureList from '@/components/PictureList.vue'
import ReviewWorkflowTimeline from '@/components/review/ReviewWorkflowTimeline.vue'
import { listMyPictureVoByPageUsingPost, listPictureSubmissionsUsingGet } from '@/api/pictureController'
import { getPictureReviewWorkflowUsingGet, syncPictureReviewWorkflowUsingPost } from '@/api/reviewWorkflowController'
import { PICTURE_SUBMISSION_STATUS_MAP } from '@/constants/picyure'
import { useLoginUserStore } from '@/stores/useLoginUserStore'

type FilterValue = 'all' | 'draft' | 'reviewing' | 'returned' | 'rejected' | 'published'
const router = useRouter()
const loginUserStore = useLoginUserStore()
const localeStore = useLocaleStore()
const dataList = ref<API.PictureVO[]>([])
const total = ref(0)
const loading = ref(true)
const activeFilter = ref<FilterValue>('all')
const counts = reactive<Record<FilterValue, number>>({ all: 0, draft: 0, reviewing: 0, returned: 0, rejected: 0, published: 0 })
const reviewDrawerOpen = ref(false)
const reviewLoading = ref(false)
const reviewHistory = ref<API.PictureSubmissionVO[]>([])
const reviewWorkflow = ref<API.PictureReviewWorkflowVO>()
const selectedPictureId = ref<string | number>()
const selectedPictureName = ref('')
const syncingWorkflow = ref(false)
const searchParams = reactive<API.PictureQueryRequest>({ current: 1, pageSize: 9, sortField: 'createTime', sortOrder: 'descend' })
const pageSize = 9
const drawerWidth = computed(() => (window.innerWidth < 720 ? '100%' : '820px'))
const filters = computed(() => [
  { label: localeStore.ll('All', '全部'), value: 'all' as const, count: counts.all },
  { label: localeStore.ll('Draft', '草稿'), value: 'draft' as const, count: counts.draft },
  { label: localeStore.ll('In review', '审核中'), value: 'reviewing' as const, count: counts.reviewing },
  { label: localeStore.ll('Needs changes', '需修改'), value: 'returned' as const, count: counts.returned },
  { label: localeStore.ll('Rejected', '已拒绝'), value: 'rejected' as const, count: counts.rejected },
  { label: localeStore.ll('Published', '已发布'), value: 'published' as const, count: counts.published },
])
const metrics = computed(() => [
  { label: localeStore.ll('Total assets', '总素材'), value: counts.all, note: localeStore.ll('All personal uploads', '个人全部上传') },
  { label: localeStore.ll('In review', '审核中'), value: counts.reviewing, note: localeStore.ll('Waiting for a human decision', '等待人工复核') },
  { label: localeStore.ll('Needs attention', '需处理'), value: counts.returned, note: localeStore.ll('Returned or rejected', '退回或拒绝') },
  { label: localeStore.ll('Published', '已发布'), value: counts.published, note: localeStore.ll('In the public archive', '进入公共图库') },
])

const applyFilter = (params: API.PictureQueryRequest) => {
  if (activeFilter.value === 'draft') { params.isDraft = 1; params.reviewStatus = undefined }
  else if (activeFilter.value === 'reviewing') { params.isDraft = 0; params.reviewStatus = 0 }
  else if (activeFilter.value === 'returned') { params.isDraft = 0; params.reviewStatus = 3 }
  else if (activeFilter.value === 'rejected') { params.isDraft = 0; params.reviewStatus = 2 }
  else if (activeFilter.value === 'published') { params.isDraft = 0; params.reviewStatus = 1 }
  else { params.isDraft = undefined; params.reviewStatus = undefined }
}

const fetchData = async () => {
  if (!loginUserStore.loginUser.id) return
  loading.value = true
  try {
    const params: API.PictureQueryRequest = { ...searchParams }
    applyFilter(params)
    const res = await listMyPictureVoByPageUsingPost(params)
    if (res.data.code === 0 && res.data.data) {
      dataList.value = res.data.data.records ?? []
      total.value = Number(res.data.data.total ?? 0)
    } else {
      throw new Error(res.data.message || localeStore.ll('Unable to load uploads', '上传记录加载失败'))
    }
  } catch (error: any) {
    dataList.value = []
    total.value = 0
    message.error(error?.message || localeStore.ll('Unable to load uploads', '上传记录加载失败'))
  } finally { loading.value = false }
}

const loadCounts = async () => {
  const configs: Array<[FilterValue, API.PictureQueryRequest]> = [
    ['all', {}],
    ['draft', { isDraft: 1 }],
    ['reviewing', { isDraft: 0, reviewStatus: 0 }],
    ['returned', { isDraft: 0, reviewStatus: 3 }],
    ['rejected', { isDraft: 0, reviewStatus: 2 }],
    ['published', { isDraft: 0, reviewStatus: 1 }],
  ]
  const results = await Promise.allSettled(configs.map(([key, params]) => listMyPictureVoByPageUsingPost({ ...params, current: 1, pageSize: 1 })))
  results.forEach((result, index) => {
    if (result.status === 'fulfilled' && result.value.data.code === 0) counts[configs[index][0]] = Number(result.value.data.data?.total ?? 0)
  })
}

const changeFilter = (value: FilterValue) => { activeFilter.value = value; searchParams.current = 1; fetchData() }
const onPageChange = (page: number) => { searchParams.current = page; fetchData() }
const editPicture = (picture: API.PictureVO) => router.push({ path: '/add_picture', query: { id: picture.id, spaceId: picture.spaceId } })

const viewReview = async (picture: API.PictureVO) => {
  selectedPictureId.value = picture.id
  selectedPictureName.value = localeStore.entity(picture.name) || localeStore.ll('Untitled asset', '未命名素材')
  reviewDrawerOpen.value = true
  reviewLoading.value = true
  reviewHistory.value = []
  reviewWorkflow.value = undefined
  try {
    const [historyRes, workflowRes] = await Promise.all([
      listPictureSubmissionsUsingGet({ pictureId: picture.id as string }),
      getPictureReviewWorkflowUsingGet({ pictureId: picture.id as string }),
    ])
    if (historyRes.data.code !== 0) {
      throw new Error(historyRes.data.message || localeStore.ll('Unable to load submission history', '提交记录加载失败'))
    }
    reviewHistory.value = historyRes.data.data ?? []
    if (workflowRes.data.code !== 0) {
      throw new Error(workflowRes.data.message || localeStore.ll('Unable to load approval workflow', '审批流程加载失败'))
    }
    reviewWorkflow.value = workflowRes.data.data
  } catch (error: any) {
    message.error(error?.message || localeStore.ll('Unable to load review details', '审批详情加载失败'))
  } finally { reviewLoading.value = false }
}
const syncWorkflow = async () => {
  if (!selectedPictureId.value) return
  syncingWorkflow.value = true
  try {
    const res = await syncPictureReviewWorkflowUsingPost({ pictureId: selectedPictureId.value })
    if (res.data.code === 0) { reviewWorkflow.value = res.data.data; message.success(localeStore.ll('Workflow synced', '审批流程已同步')) }
    else message.error(res.data.message || localeStore.ll('Unable to sync workflow', '审批流程同步失败'))
  } catch { message.error(localeStore.ll('Unable to sync workflow right now', '暂时无法同步审批流程')) }
  finally { syncingWorkflow.value = false }
}
const editSelectedPicture = () => { if (selectedPictureId.value) router.push({ path: '/add_picture', query: { id: selectedPictureId.value } }) }

const initializePage = async () => {
  if (!loginUserStore.loginUser.id) {
    try {
      await loginUserStore.fetchLoginUser()
    } catch {
      // The router guard handles the final redirect when the session is absent.
    }
  }
  if (!loginUserStore.loginUser.id) {
    loading.value = false
    await router.replace({ path: '/user/login', query: { redirect: '/my_uploads' } })
    return
  }
  await Promise.allSettled([fetchData(), loadCounts()])
}

onMounted(initializePage)
</script>

<style scoped>
.upload-metrics{margin-top:26px}.new-upload-link{display:inline-flex;gap:8px;padding-bottom:5px;color:var(--ty-ink);font-size:11px;font-weight:700;border-bottom:1px solid var(--ty-ink)}.upload-toolbar{display:flex;justify-content:space-between;gap:30px;margin-top:46px;padding-bottom:16px;border-bottom:1px solid var(--ty-line-strong)}.status-filters{display:flex;flex-wrap:wrap;gap:22px}.status-filters button{padding:0 0 5px;color:var(--ty-muted);font-size:10px;font-weight:600;border:0;border-bottom:1px solid transparent;background:transparent;cursor:pointer}.status-filters button.active{color:var(--ty-ink);border-color:var(--ty-ink)}.status-filters span{margin-left:4px;color:var(--ty-muted-light);font-size:8px}.toolbar-meta{display:flex;gap:18px;color:var(--ty-muted);font-size:8px;letter-spacing:.1em}.uploads-page :deep(.gallery-grid){margin-top:28px}.upload-pagination{display:flex;justify-content:flex-end;margin-top:38px}.workflow-drawer{padding:28px 32px 40px}.workflow-drawer-head{display:flex;justify-content:space-between;gap:20px;padding-bottom:24px;border-bottom:1px solid var(--ty-line-strong)}.workflow-drawer-head h2{margin:12px 0 0;font-size:32px;font-weight:500;letter-spacing:-.05em}.workflow-drawer-head button{padding:0;color:var(--ty-muted);font-size:10px;border:0;background:transparent;cursor:pointer}.sync-workflow{margin-top:10px;padding:0 0 5px;color:var(--ty-danger);font-size:10px;font-weight:700;border:0;border-bottom:1px solid rgba(127,63,56,.35);background:transparent;cursor:pointer}.version-section{margin-top:26px;padding-top:20px;border-top:1px solid var(--ty-line)}.version-head{display:flex;justify-content:space-between;gap:20px;color:var(--ty-muted);font-size:9px}.version-row{display:grid;grid-template-columns:42px minmax(0,1fr) auto;gap:12px;align-items:start;padding:15px 0;border-bottom:1px solid var(--ty-line)}.version-row>span,.version-row>small{color:var(--ty-muted);font-family:var(--ty-font-serif);font-size:9px}.version-row div{display:flex;flex-direction:column}.version-row strong{font-size:11px;font-weight:600}.version-row small{margin-top:3px;color:var(--ty-muted);font-size:9px}.resubmit-strip{display:flex;align-items:center;justify-content:space-between;gap:18px;margin-top:24px;padding:14px 0;border-top:1px solid var(--ty-line-strong);border-bottom:1px solid var(--ty-line)}.resubmit-strip span{color:var(--ty-muted);font-size:10px}.resubmit-strip button{padding:0 0 4px;color:var(--ty-ink);font-size:10px;font-weight:700;border:0;border-bottom:1px solid var(--ty-ink);background:transparent;cursor:pointer}@media(max-width:700px){.upload-toolbar{align-items:flex-start;flex-direction:column}.toolbar-meta{display:none}.workflow-drawer{padding:22px 18px}.resubmit-strip{align-items:flex-start;flex-direction:column}.version-row{grid-template-columns:34px minmax(0,1fr)}.version-row>small:last-child{display:none}}
</style>
