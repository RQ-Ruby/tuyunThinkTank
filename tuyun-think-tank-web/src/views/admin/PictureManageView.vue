<template>
  <div id="PictureManageView" class="admin-page">
    <TyPageHeader
      kicker="Control room / Content"
      title="内容与审核"
      description="审核公共与空间素材，维护元数据，并追踪每一次 Flowable 审批流程。"
      :aside="total + ' ' + localeStore.ll('assets awaiting review', '张图片待治理')"
    >
      <template #aside>
        <div class="header-actions">
          <a-button type="primary" @click="router.push('/add_picture')">{{ localeStore.ll('Create asset', '创建图片') }}</a-button>
          <a-button @click="router.push('/add_picture/batch')">{{ localeStore.ll('Batch ingest', '批量创建') }}</a-button>
          <a-input-search v-model:value="workflowIdInput" :placeholder="localeStore.ll('Search by workflow ID', '按申请编号查看')" :enter-button="localeStore.ll('View workflow', '查看流程')" class="workflow-id-search" @search="openWorkflowById" />
        </div>
      </template>
    </TyPageHeader>

    <ReviewWorkflowOverview
      :summary="reviewSummary"
      :loading="summaryLoading"
      @select="handleOverviewSelect"
    />

    <section class="review-launchpad">
      <div class="review-launchpad-copy">
        <span>{{ localeStore.ll('Admin approval entry', '管理员审批入口') }}</span>
        <strong>{{ reviewSummary.pendingReview ?? 0 }} {{ localeStore.ll('assets waiting for human review', '张图片等待人工复核') }}</strong>
        <p>{{ localeStore.ll('AI pre-review runs automatically when an author submits a draft. Content that passes the rules is approved automatically; items that need review enter the human approval queue.', '作者提交入库时会自动执行 AI 初审；符合规则的内容自动通过，需要复核的内容进入人工审批队列。') }}</p>
      </div>
      <div class="review-launchpad-actions">
        <a-button type="primary" @click="selectReviewStatus(PIC_REVIEW_STATUS_ENUM.REVIEWING)">{{ localeStore.ll('Open pending queue', '查看待审批') }}</a-button>
        <a-button @click="selectReviewStatus(PIC_REVIEW_STATUS_ENUM.PASS)">{{ localeStore.ll('Approved', '查看已通过') }}</a-button>
        <a-button @click="selectReviewStatus(PIC_REVIEW_STATUS_ENUM.REJECT)">{{ localeStore.ll('Rejected', '查看已拒绝') }}</a-button>
      </div>
    </section>

    <nav class="review-status-strip" :aria-label="localeStore.ll('Filter by review status', '按审核状态筛选')">
      <span>{{ localeStore.ll('Review status', '审核状态') }}</span>
      <button
        v-for="item in reviewStatusFilters"
        :key="String(item.value ?? 'all')"
        type="button"
        :class="{ active: searchParams.reviewStatus === item.value }"
        @click="selectReviewStatus(item.value)"
      >{{ item.label }}</button>
    </nav>

    <section class="admin-filter-panel">
      <a-form layout="vertical" :model="searchParams" class="admin-filter-grid admin-filter-grid--wide" @finish="doSearch">
        <a-form-item :label="localeStore.ll('Keyword', '关键词')" name="searchText">
          <a-input
            v-model:value="searchParams.searchText"
            :placeholder="localeStore.ll('Search name or description', '从名称和简介搜索')"
            allow-clear
          />
        </a-form-item>
        <a-form-item :label="localeStore.ll('Type', '类型')" name="category">
          <a-auto-complete v-model:value="searchParams.category" :options="categoryOptions" :placeholder="localeStore.ll('Choose or enter a type', '选择或输入类型')" />
        </a-form-item>
        <a-form-item :label="localeStore.ll('Tags', '标签')" name="tags">
          <a-select
            v-model:value="searchParams.tags"
            mode="tags"
            :options="tagOptions"
            :placeholder="localeStore.ll('Choose or enter tags', '选择或输入标签')"
            class="filter-select"
            allow-clear
          />
        </a-form-item>
        <a-form-item :label="localeStore.ll('Space ID', '空间 ID')" name="spaceId">
          <a-input v-model:value="searchParams.spaceId" :placeholder="localeStore.ll('Filter by workspace', '按空间筛选')" allow-clear />
        </a-form-item>
        <a-form-item :label="localeStore.ll('Risk level', '风险级别')" name="riskLevel">
          <a-select
            v-model:value="searchParams.riskLevel"
            :options="RISK_LEVEL_OPTIONS"
            :placeholder="localeStore.ll('Select a risk level', '请选择风险级别')"
            class="filter-select"
            allow-clear
          />
        </a-form-item>
        <a-form-item :label="localeStore.ll('Detection', '检测状态')" name="detectionStatus">
          <a-select
            v-model:value="searchParams.detectionStatus"
            :options="DETECTION_STATUS_OPTIONS"
            :placeholder="localeStore.ll('Select a detection state', '请选择检测状态')"
            class="filter-select"
            allow-clear
          />
        </a-form-item>
        <a-form-item :label="localeStore.ll('Review status', '审核状态')" name="reviewStatus">
          <a-select
            v-model:value="searchParams.reviewStatus"
            :options="PIC_REVIEW_STATUS_OPTIONS"
            :placeholder="localeStore.ll('Select a review status', '请选择审核状态')"
            class="filter-select"
            allow-clear
          />
        </a-form-item>
        <a-form-item class="filter-action">
          <a-button type="primary" html-type="submit">{{ localeStore.ll('Search', '搜索') }}</a-button>
        </a-form-item>
      </a-form>
    </section>

    <a-card :bordered="false" class="table-card">
      <div class="table-summary">
        <span
          >{{ localeStore.ll('Total', '共') }} <strong>{{ total }}</strong> {{ localeStore.ll('assets', '张图片') }}</span
        >
        <span>{{ localeStore.ll('Status: in review / approved / returned / rejected', '状态说明：待审核 / 通过 / 退回修改 / 拒绝') }}</span>
      </div>

      <a-table
        :columns="columns"
        :data-source="dataList"
        :pagination="paging"
        :scroll="{ x: 1280 }"
        row-key="id"
        class="picture-table"
        @change="doTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'picture'">
            <div class="picture-cell">
              <a-image :src="record.thumbnailUrl ?? record.url" :width="78" :height="58" />
              <div class="picture-copy">
                <strong :title="record.name">{{ localeStore.entity(record.name) }}</strong>
                <span :title="record.introduction">{{ displayIntroduction(record.introduction) }}</span>
                <small>ID {{ String(record.id).slice(-8) }}</small>
              </div>
            </div>
          </template>

          <template v-else-if="column.key === 'category'">
            <div class="category-cell">
              <a-tag color="blue">{{ localeStore.entity(record.category) ?? localeStore.ll('Uncategorised', '未分类') }}</a-tag>
              <div class="tag-list">
                <a-tag v-for="tag in parseTags(record.tags)" :key="tag">{{ localeStore.entity(tag) }}</a-tag>
              </div>
            </div>
          </template>

          <template v-else-if="column.key === 'picInfo'">
            <div class="compact-info">
              <strong>{{ record.picWidth }} × {{ record.picHeight }}</strong>
              <span
                >{{ formatSize(record.picSize) }} ·
                {{ record.picFormat?.toUpperCase() ?? '-' }}</span
              >
            </div>
          </template>

          <template v-else-if="column.key === 'reviewInfo'">
            <div class="review-cell">
              <a-tag :color="getReviewColor(record.reviewStatus)">
                {{ localeStore.entity(PIC_REVIEW_STATUS_MAP[record.reviewStatus ?? -1]) || localeStore.ll('Not reviewed', '未审核') }}
              </a-tag>
              <span v-if="record.reviewTime">
                {{ dayjs(record.reviewTime).format('MM-DD HH:mm') }}
              </span>
              <span v-else>{{
                record.reviewStatus === PIC_REVIEW_STATUS_ENUM.PASS ? localeStore.ll('Automatic review', '自动审核') : localeStore.ll('Waiting', '等待处理')
              }}</span>
            </div>
          </template>

          <template v-else-if="column.key === 'riskInfo'">
            <div class="risk-cell">
              <a-tag :color="getRiskColor(record.riskLevel)">
                {{ localeStore.entity(PICTURE_RISK_LEVEL_MAP[record.riskLevel ?? 'UNKNOWN']) || localeStore.ll('Not checked', '未检测') }}
              </a-tag>
              <span>{{ localeStore.entity(PICTURE_DETECTION_STATUS_MAP[record.detectionStatus ?? 0]) }}</span>
              <small v-if="record.detectionReason">{{ record.detectionReason }}</small>
            </div>
          </template>

          <template v-else-if="column.key === 'createTime'">
            <div class="time-cell">
              <strong>{{ dayjs(record.createTime).format('YYYY-MM-DD') }}</strong>
              <span>{{ dayjs(record.createTime).format('HH:mm') }}</span>
            </div>
          </template>

          <template v-else-if="column.key === 'action'">
            <a-space wrap :size="2">
              <a-button type="link" size="small" @click="openSubmissionDrawer(record)">
                {{ localeStore.ll('Workflow', '审批流程') }}
              </a-button>
              <a-button
                type="link"
                size="small"
                :href="`/add_picture?id=${record.id}`"
                target="_blank"
              >
                {{ localeStore.ll('Edit', '编辑') }}
              </a-button>
              <a-popconfirm :title="localeStore.ll('Delete this asset?', '确认删除这张素材？')" :description="localeStore.ll('This action cannot be undone.', '删除后无法恢复。')" :ok-text="localeStore.ll('Delete', '删除')" :cancel-text="localeStore.ll('Cancel', '取消')" @confirm="doDelete(record.id)"><a-button type="link" size="small" danger :loading="deletingId === record.id">{{ localeStore.ll('Delete', '删除') }}</a-button></a-popconfirm>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-drawer
      v-model:open="submissionDrawerOpen"
      :title="localeStore.ll('Approval workflow', '审批流程') + ' · ' + (selectedPicture?.name ?? '')"
      width="min(920px, 100vw)"
    >
      <a-spin :spinning="submissionLoading">
        <a-tabs v-model:activeKey="drawerTab" class="workflow-drawer-tabs">
          <a-tab-pane key="workflow" :tab="localeStore.ll('Approval workflow', '审批流程')">
            <ReviewWorkflowTimeline :workflow="reviewWorkflow" :loading="submissionLoading" />
            <a-button
              v-if="reviewWorkflow?.syncStatus === 'FAILED'"
              class="sync-workflow-button"
              :loading="syncingWorkflow"
              @click="syncWorkflow"
            >
              {{ localeStore.ll('Resync workflow', '重新同步流程') }}
            </a-button>
          </a-tab-pane>
          <a-tab-pane key="versions" :tab="localeStore.ll('Submissions', '提交版本')">
            <a-card
              v-if="pendingSubmission"
              :title="localeStore.ll('Current pending submission', '当前待审提交')"
              size="small"
              style="margin-bottom: 20px"
            >
              <a-space align="start" :size="16">
                <a-image :src="selectedPicture?.url" :width="120" :height="88" />
                <div class="current-submission-copy">
                  <strong>{{ selectedPicture?.name }}</strong>
                  <div>
                    {{ localeStore.ll('Submission', '第') }} {{ pendingSubmission.version }} ·
                    {{ pendingSubmission.submittedByName }}
                  </div>
                  <div>{{ displayIntroduction(selectedPicture?.introduction) }}</div>
                  <div>{{ localeStore.ll('Tags: ', '标签：') }}{{ parseTags(selectedPicture?.tags).map((tag: string) => localeStore.entity(tag)).join(localeStore.ll(', ', '、')) || '-' }}</div>
                  <div>
                    {{ localeStore.ll('Detection: ', '检测：') }}{{ localeStore.entity(PICTURE_RISK_LEVEL_MAP[pendingSubmission.riskLevel ?? 'UNKNOWN']) }} ·
                    {{ localeStore.entity(PICTURE_DETECTION_STATUS_MAP[pendingSubmission.detectionStatus ?? 0]) }}
                  </div>
                  <div v-if="pendingSubmission.detectionReason" class="risk-reason">
                    {{ localeStore.ll('Reason: ', '原因：') }}{{ pendingSubmission.detectionReason }}
                  </div>
                </div>
              </a-space>
            </a-card>
            <a-empty
              v-if="!submissionLoading && submissions.length === 0"
              :description="localeStore.ll('No submissions yet', '暂无提交记录')"
            />
            <a-table
              v-else
              :columns="submissionColumns"
              :data-source="submissions"
              :pagination="false"
              row-key="id"
              size="small"
            >
              <template #bodyCell="{ column, record }">
                <template v-if="column.key === 'version'">
                  {{ localeStore.ll('Submission', '第') }} {{ record.version }}
                </template>
                <template v-else-if="column.key === 'status'">
                  <a-tag :color="getSubmissionStatusColor(record.status)">
                    {{ localeStore.entity(PICTURE_SUBMISSION_STATUS_MAP[record.status ?? -1]) || localeStore.ll('Unknown', '未知') }}
                  </a-tag>
                </template>
                <template v-else-if="column.key === 'submittedAt'">
                  {{ record.submittedAt ? dayjs(record.submittedAt).format('MM-DD HH:mm') : '-' }}
                </template>
                <template v-else-if="column.key === 'reviewInfo'">
                  <div>{{ record.reviewerName || '-' }}</div>
                  <small>{{ record.reviewMessage || '-' }}</small>
                </template>
                <template v-else-if="column.key === 'riskInfo'">
                  <div>{{ localeStore.entity(PICTURE_RISK_LEVEL_MAP[record.riskLevel ?? 'UNKNOWN']) }}</div>
                  <small>
                    {{ localeStore.entity(PICTURE_DETECTION_STATUS_MAP[record.detectionStatus ?? 0]) }}
                    {{ record.detectionReason || '' }}
                  </small>
                </template>
              </template>
            </a-table>
          </a-tab-pane>
        </a-tabs>

        <a-card v-if="canReviewCurrent" :title="localeStore.ll('Review current submission', '审核当前提交')" size="small" style="margin-top: 20px">
          <a-form layout="vertical">
            <a-form-item :label="localeStore.ll('Review note', '审核意见')" required>
              <a-textarea
                v-model:value="reviewForm.reviewMessage"
                :rows="3"
                :placeholder="localeStore.ll('Explain the approval, return or rejection', '请填写通过、退回或拒绝原因')"
              />
            </a-form-item>
            <a-space>
              <a-button
                type="primary"
                :loading="reviewing"
                @click="doReview(PIC_REVIEW_STATUS_ENUM.PASS)"
              >
                {{ localeStore.ll('Approve', '通过') }}
              </a-button>
              <a-button :loading="reviewing" @click="doReview(PIC_REVIEW_STATUS_ENUM.RETURN)">
                {{ localeStore.ll('Return', '退回修改') }}
              </a-button>
              <a-button
                danger
                :loading="reviewing"
                @click="doReview(PIC_REVIEW_STATUS_ENUM.REJECT)"
              >
                {{ localeStore.ll('Reject', '拒绝') }}
              </a-button>
              <a-button
                v-if="reviewWorkflow?.syncStatus === 'FAILED'"
                :loading="syncingWorkflow"
                @click="syncWorkflow"
              >
                {{ localeStore.ll('Refresh sync status', '刷新同步状态') }}
              </a-button>
            </a-space>
          </a-form>
        </a-card>
      </a-spin>
    </a-drawer>
  </div>
</template>

<script lang="ts" setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useLocaleStore } from '@/stores/useLocaleStore'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import {
  deletePictureUsingPost,
  doPictureReviewUsingPost,
  listPictureByPageUsingPost,
  listPictureSubmissionsUsingGet,
  listPictureTagCategoryUsingGet,
} from '@/api/pictureController'
import {
  getPictureReviewWorkflowByIdUsingGet,
  getPictureReviewWorkflowUsingGet,
  getReviewWorkflowSummaryUsingGet,
  syncPictureReviewWorkflowUsingPost,
} from '@/api/reviewWorkflowController'
import ReviewWorkflowOverview from '@/components/review/ReviewWorkflowOverview.vue'
import ReviewWorkflowTimeline from '@/components/review/ReviewWorkflowTimeline.vue'
import {
  PIC_REVIEW_STATUS_ENUM,
  PIC_REVIEW_STATUS_MAP,
  PIC_REVIEW_STATUS_OPTIONS,
  PICTURE_DETECTION_STATUS_MAP,
  PICTURE_RISK_LEVEL_ENUM,
  PICTURE_RISK_LEVEL_MAP,
  PICTURE_SUBMISSION_STATUS_MAP,
} from '@/constants/picyure'
import { formatSize } from '@/util'

const router = useRouter()
const route = useRoute()
const localeStore = useLocaleStore()

const columns = computed(() => [
  { title: localeStore.ll('Asset', '图片'), key: 'picture', width: 340 },
  { title: localeStore.ll('Category / tags', '分类 / 标签'), key: 'category', width: 180 },
  { title: localeStore.ll('File information', '图片信息'), key: 'picInfo', width: 150 },
  { title: localeStore.ll('Review status', '审核状态'), key: 'reviewInfo', width: 150 },
  { title: localeStore.ll('Risk / detection', '风险 / 检测'), key: 'riskInfo', width: 210 },
  { title: localeStore.ll('Created', '创建时间'), key: 'createTime', width: 130 },
  { title: localeStore.ll('Actions', '操作'), key: 'action', width: 220, fixed: 'right' as const },
])

const dataList = ref<API.Picture[]>([])
const total = ref(0)
const submissions = ref<API.PictureSubmissionVO[]>([])
const selectedPicture = ref<API.Picture>()
const submissionDrawerOpen = ref(false)
const submissionLoading = ref(false)
const reviewWorkflow = ref<API.PictureReviewWorkflowVO>()
const reviewSummary = ref<API.PictureReviewSummaryVO>({})
const summaryLoading = ref(false)
const workflowIdInput = ref('')
const drawerTab = ref('workflow')
const syncingWorkflow = ref(false)
const reviewing = ref(false)
const deletingId = ref('')
const reviewForm = reactive({ reviewMessage: '' })

const submissionColumns = computed(() => [
  { title: localeStore.ll('Submission', '提交版本'), key: 'version', width: 120 },
  { title: localeStore.ll('Status', '状态'), key: 'status', width: 150 },
  { title: localeStore.ll('Submitted by', '提交人'), dataIndex: 'submittedByName', key: 'submittedByName', width: 120 },
  { title: localeStore.ll('Submitted at', '提交时间'), key: 'submittedAt', width: 130 },
  { title: localeStore.ll('Reviewer / note', '审核人 / 意见'), key: 'reviewInfo', width: 240 },
  { title: localeStore.ll('Risk / detection', '风险 / 检测'), key: 'riskInfo', width: 190 },
])

const RISK_LEVEL_OPTIONS = computed(() => Object.values(PICTURE_RISK_LEVEL_ENUM).map((value) => ({
  label: localeStore.entity(PICTURE_RISK_LEVEL_MAP[value]),
  value,
})))

const DETECTION_STATUS_OPTIONS = computed(() => Object.entries(PICTURE_DETECTION_STATUS_MAP).map(
  ([value, label]) => ({
    label: localeStore.entity(label),
    value: Number(value),
  }),
))

const pendingSubmission = computed(() => {
  const currentId = reviewWorkflow.value?.currentSubmissionId
  if (!currentId) return undefined
  return submissions.value.find((item) => String(item.id) === String(currentId))
})

const canReviewCurrent = computed(
  () => reviewWorkflow.value?.status === 'WAITING_REVIEW' && !!pendingSubmission.value,
)

const categoryOptions = ref<{ label: string; value: string }[]>([])
const tagOptions = ref<{ label: string; value: string }[]>([])

const loadTagCategory = async () => {
  try {
    const res = await listPictureTagCategoryUsingGet()
    categoryOptions.value = (res.data.data?.categoryList ?? []).map((value) => ({ label: value, value }))
    tagOptions.value = (res.data.data?.tagList ?? []).map((value) => ({ label: value, value }))
  } catch {
    categoryOptions.value = []
    tagOptions.value = []
  }
}

const queryReviewStatus = typeof route.query.reviewStatus === 'string' && route.query.reviewStatus !== ''
  ? Number(route.query.reviewStatus)
  : undefined
const initialReviewStatus = Number.isFinite(queryReviewStatus) ? queryReviewStatus : undefined

const searchParams = reactive<API.PictureQueryRequest>({
  current: 1,
  pageSize: 10,
  sortField: 'createTime',
  sortOrder: 'descend',
  reviewStatus: initialReviewStatus,
})

const paging = computed(() => ({
  current: searchParams.current ?? 1,
  pageSize: searchParams.pageSize ?? 10,
  total: total.value,
  showSizeChanger: true,
  showTotal: (count: number) => localeStore.ll('Total ' + count + ' records', '共 ' + count + ' 条'),
}))

const reviewStatusFilters = computed(() => [
  { value: undefined, label: localeStore.ll('All', '全部'), count: total.value },
  { value: PIC_REVIEW_STATUS_ENUM.REVIEWING, label: localeStore.ll('Pending', '待审核'), count: reviewSummary.value.pendingReview ?? 0 },
  { value: PIC_REVIEW_STATUS_ENUM.PASS, label: localeStore.ll('Approved', '已通过'), count: reviewSummary.value.completedToday ?? 0 },
  { value: PIC_REVIEW_STATUS_ENUM.REJECT, label: localeStore.ll('Rejected', '已拒绝'), count: 0 },
  { value: PIC_REVIEW_STATUS_ENUM.RETURN, label: localeStore.ll('Returned', '已退回'), count: reviewSummary.value.waitingResubmit ?? 0 },
])

const fetchData = async () => {
  try {
    const res = await listPictureByPageUsingPost(searchParams)
    if (res.data.code === 0 && res.data.data) {
      dataList.value = res.data.data.records ?? []
      total.value = Number(res.data.data.total ?? 0)
    } else {
      message.error(localeStore.ll('Unable to load assets: ', '获取数据失败：') + res.data.message)
    }
  } catch {
    message.error(localeStore.ll('Unable to load asset data', '获取图片数据失败'))
  }
}

const displayIntroduction = (value?: string) => {
  if (!value?.trim()) return localeStore.ll('No description', '暂无简介')
  if (localeStore.isEnglish && /[\u4e00-\u9fff]/.test(value)) return localeStore.ll('A visual asset from the public archive.', '公共图库中的一件视觉素材。')
  return value
}

const parseTags = (tags?: string) => {
  try {
    return JSON.parse(tags || '[]')
  } catch {
    return []
  }
}

const getReviewColor = (status?: number) => {
  if (status === PIC_REVIEW_STATUS_ENUM.PASS) return 'green'
  if (status === PIC_REVIEW_STATUS_ENUM.REJECT) return 'red'
  if (status === PIC_REVIEW_STATUS_ENUM.RETURN) return 'volcano'
  return 'orange'
}

const getRiskColor = (riskLevel?: string) => {
  if (riskLevel === PICTURE_RISK_LEVEL_ENUM.LOW) return 'green'
  if (riskLevel === PICTURE_RISK_LEVEL_ENUM.MEDIUM) return 'orange'
  if (riskLevel === PICTURE_RISK_LEVEL_ENUM.HIGH) return 'red'
  return 'default'
}

const doSearch = () => {
  searchParams.current = 1
  fetchData()
}

const doTableChange = (page: { current?: number; pageSize?: number }) => {
  searchParams.current = Number(page.current ?? 1)
  searchParams.pageSize = Number(page.pageSize ?? 10)
  fetchData()
}

const doDelete = async (id: string) => {
  if (!id || deletingId.value) return
  deletingId.value = id
  try {
    const res = await deletePictureUsingPost({ id })
    if (res.data.code === 0) {
      message.success(localeStore.ll('Asset deleted', '删除成功'))
      await fetchData()
    } else {
      message.error(res.data.message || localeStore.ll('Unable to delete asset', '删除失败'))
    }
  } catch (error: unknown) {
    message.error(error instanceof Error && error.message ? error.message : localeStore.ll('Unable to delete asset', '删除失败'))
  } finally {
    deletingId.value = ''
  }
}

const getSubmissionStatusColor = (status?: number) => {
  if (status === 1) return 'green'
  if (status === 2) return 'red'
  if (status === 3) return 'default'
  if (status === 4) return 'volcano'
  return 'orange'
}

const loadReviewSummary = async () => {
  summaryLoading.value = true
  try {
    const res = await getReviewWorkflowSummaryUsingGet()
    if (res.data.code === 0) {
      reviewSummary.value = res.data.data ?? {}
    }
  } finally {
    summaryLoading.value = false
  }
}

const selectReviewStatus = (status?: number) => {
  searchParams.reviewStatus = status
  searchParams.current = 1
  const nextQuery = { ...route.query }
  if (status === undefined) delete nextQuery.reviewStatus
  else nextQuery.reviewStatus = String(status)
  void router.replace({ query: nextQuery })
  void fetchData()
}

const handleOverviewSelect = (key: 'pending' | 'resubmit' | 'completed' | 'failed') => {
  const status = key === 'pending'
    ? PIC_REVIEW_STATUS_ENUM.REVIEWING
    : key === 'resubmit'
      ? PIC_REVIEW_STATUS_ENUM.RETURN
      : key === 'completed'
        ? PIC_REVIEW_STATUS_ENUM.PASS
        : undefined
  selectReviewStatus(status)
  if (key === 'failed') {
    message.info(localeStore.ll('Open a workflow to resync a failed item. Daily completion scope is shown in the workflow timeline.', '同步异常项可在审批流程抽屉中重新同步；今日完成范围以流程时间线为准。'))
  }
}

const openSubmissionDrawer = async (record: API.Picture) => {
  selectedPicture.value = record
  submissionDrawerOpen.value = true
  drawerTab.value = 'workflow'
  reviewForm.reviewMessage = ''
  submissionLoading.value = true
  submissions.value = []
  reviewWorkflow.value = undefined
  try {
    const [submissionRes, workflowRes] = await Promise.all([
      listPictureSubmissionsUsingGet({ pictureId: record.id as string }),
      getPictureReviewWorkflowUsingGet({ pictureId: record.id as string }),
    ])
    if (submissionRes.data.code === 0) {
      submissions.value = submissionRes.data.data ?? []
    } else {
      message.error(localeStore.ll('Unable to load submissions: ', '获取提交记录失败：') + submissionRes.data.message)
    }
    if (workflowRes.data.code === 0) {
      reviewWorkflow.value = workflowRes.data.data
    } else {
      message.error(localeStore.ll('Unable to load workflow: ', '获取审批流程失败：') + workflowRes.data.message)
    }
  } catch {
    message.error(localeStore.ll('Unable to load workflow', '获取审批流程失败'))
  } finally {
    submissionLoading.value = false
  }
}

const openWorkflowById = async () => {
  const workflowId = workflowIdInput.value.trim()
  if (!/^\d+$/.test(workflowId)) {
    message.warning(localeStore.ll('Enter a numeric workflow ID', '请输入数字申请编号'))
    return
  }
  submissionLoading.value = true
  try {
    const workflowRes = await getPictureReviewWorkflowByIdUsingGet({ workflowId })
    if (workflowRes.data.code !== 0 || !workflowRes.data.data?.pictureId) {
      message.error(localeStore.ll('Workflow not found', '未找到对应的审批流程'))
      return
    }
    const workflow = workflowRes.data.data
    const pictureId = workflow.pictureId
    if (!pictureId) return
    reviewWorkflow.value = workflow
    selectedPicture.value = {
      id: pictureId,
      name: workflow.pictureName,
      url: workflow.pictureUrl,
      thumbnailUrl: workflow.thumbnailUrl,
    } as API.Picture
    drawerTab.value = 'workflow'
    submissionDrawerOpen.value = true
    reviewForm.reviewMessage = ''
    const historyRes = await listPictureSubmissionsUsingGet({ pictureId })
    submissions.value = historyRes.data.code === 0 ? (historyRes.data.data ?? []) : []
  } catch {
    message.error(localeStore.ll('Unable to query workflow', '查询审批流程失败'))
  } finally {
    submissionLoading.value = false
  }
}

const syncWorkflow = async () => {
  if (!selectedPicture.value?.id) return
  syncingWorkflow.value = true
  try {
    const res = await syncPictureReviewWorkflowUsingPost({ pictureId: selectedPicture.value.id })
    if (res.data.code === 0) {
      reviewWorkflow.value = res.data.data
      message.success(localeStore.ll('Workflow synced', '审批流程已同步'))
      await loadReviewSummary()
      await fetchData()
    } else {
      message.error(localeStore.ll('Sync failed: ', '同步失败：') + res.data.message)
    }
  } catch {
    message.error(localeStore.ll('Approval service is unavailable. Please try again.', '审批服务暂不可用，请稍后重试'))
  } finally {
    syncingWorkflow.value = false
  }
}

const doReview = async (reviewStatus: number) => {
  if (!pendingSubmission.value) {
    message.warning(localeStore.ll('There is no pending submission to review', '当前没有待审核的提交版本'))
    return
  }
  if (!reviewForm.reviewMessage.trim()) {
    message.warning(localeStore.ll('Enter a review note', '请填写审核意见'))
    return
  }
  reviewing.value = true
  try {
    const res = await doPictureReviewUsingPost({
      id: selectedPicture.value?.id,
      submissionId: pendingSubmission.value.id,
      taskId: reviewWorkflow.value?.currentTaskId,
      reviewStatus,
      reviewMessage: reviewForm.reviewMessage.trim(),
    })
    if (res.data.code === 0) {
      const actionText =
        reviewStatus === PIC_REVIEW_STATUS_ENUM.PASS
          ? localeStore.ll('Approved', '审核通过')
          : reviewStatus === PIC_REVIEW_STATUS_ENUM.RETURN
            ? localeStore.ll('Returned for revision', '已退回修改')
            : localeStore.ll('Rejected', '已拒绝')
      message.success(actionText)
      await Promise.all([fetchData(), loadReviewSummary()])
      if (selectedPicture.value) {
        await openSubmissionDrawer(selectedPicture.value)
      }
    } else {
      message.error(localeStore.ll('Review action failed: ', '审核操作失败：') + res.data.message)
    }
  } catch {
    message.error(localeStore.ll('Review action failed', '审核操作失败'))
  } finally {
    reviewing.value = false
  }
}

onMounted(() => {
  fetchData()
  loadReviewSummary()
  loadTagCategory()
})
</script>

<style scoped>
.admin-page{min-height:0}.header-actions{display:flex;flex-wrap:wrap;align-items:center;justify-content:flex-end;gap:10px}.workflow-id-search{width:210px}.filter-card,.table-card{margin:20px 0 0;border:1px solid var(--ty-line);border-radius:var(--ty-radius-xs);background:var(--ty-surface);box-shadow:none}.filter-form{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));align-items:end;gap:16px 18px}.filter-form :deep(.ant-form-item){margin-bottom:0}.filter-select{min-width:150px}.table-card :deep(.ant-card-body){padding:0}.table-summary{display:flex;align-items:center;justify-content:space-between;gap:16px;padding:16px 20px;color:var(--ty-muted);font-size:10px;border-bottom:1px solid var(--ty-line)}.table-summary strong{color:var(--ty-ink);font-size:16px;font-weight:500}.picture-cell{display:flex;min-width:260px;align-items:center;gap:13px}.picture-cell :deep(.ant-image){flex:none;overflow:hidden;background:var(--ty-paper-deep)}.picture-cell :deep(.ant-image-img){object-fit:cover}.picture-copy{display:flex;min-width:0;flex-direction:column;gap:4px}.picture-copy strong,.picture-copy span{overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.picture-copy strong{color:var(--ty-ink-soft);font-size:12px;font-weight:600}.picture-copy span{max-width:240px;color:var(--ty-muted);font-size:10px}.picture-copy small{color:var(--ty-muted-light);font-size:8px;letter-spacing:.05em}.category-cell{display:flex;align-items:flex-start;flex-direction:column;gap:5px}.tag-list{display:flex;flex-wrap:wrap;gap:3px}.compact-info,.review-cell,.time-cell{display:flex;flex-direction:column;gap:5px}.compact-info strong,.time-cell strong{color:var(--ty-ink-soft);font-size:11px;font-weight:500;white-space:nowrap}.compact-info span,.time-cell span,.review-cell span{color:var(--ty-muted);font-size:9px;white-space:nowrap}.risk-cell{display:flex;flex-direction:column;align-items:flex-start;gap:4px;color:var(--ty-muted);font-size:10px}.risk-cell small,.risk-reason{max-width:200px;color:var(--ty-muted);line-height:1.45}.current-submission-copy{display:flex;flex:1;flex-direction:column;gap:5px;color:var(--ty-muted);font-size:10px}.current-submission-copy strong{color:var(--ty-ink-soft);font-size:12px;font-weight:600}.workflow-drawer-tabs :deep(.ant-tabs-nav){margin-bottom:18px}.sync-workflow-button{margin-top:14px}.review-cell{align-items:flex-start}@media(max-width:1200px){.filter-form{grid-template-columns:repeat(3,minmax(0,1fr))}}@media(max-width:900px){.filter-form{grid-template-columns:repeat(2,minmax(0,1fr))}.header-actions{justify-content:flex-start}}@media(max-width:640px){.filter-form{grid-template-columns:1fr}.table-summary{align-items:flex-start;flex-direction:column;gap:5px}.workflow-id-search{width:100%}}
.picture-table :deep(.ant-table-cell-fix-right){white-space:nowrap;background:var(--ty-surface)!important}.picture-table :deep(.ant-table-thead .ant-table-cell-fix-right){background:var(--ty-paper-deep)!important}.picture-table :deep(.ant-table-tbody>tr:hover .ant-table-cell-fix-right){background:var(--ty-paper-deep)!important}.picture-table :deep(.ant-btn){min-height:22px;height:22px;padding:0 7px;font-size:11px;font-weight:600;white-space:nowrap}.picture-table :deep(.ant-space){flex-wrap:nowrap!important;gap:2px!important}.picture-table :deep(.ant-table-row){height:116px}

.admin-filter-panel{margin-top:20px;padding:18px 18px 4px;border:1px solid #e5e5e1;border-radius:14px;background:#f2f2f0}
.admin-filter-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));gap:14px 16px;align-items:end}
.admin-filter-grid :deep(.ant-form-item){min-width:0;margin-bottom:0}
.admin-filter-grid :deep(.ant-form-item-label){padding-bottom:6px}
.admin-filter-grid :deep(.ant-form-item-label > label){color:#666;font-size:11px;font-weight:600}
.admin-filter-grid :deep(.ant-form-item-control),.admin-filter-grid :deep(.ant-form-item-control-input),.admin-filter-grid :deep(.ant-input),.admin-filter-grid :deep(.ant-select),.admin-filter-grid :deep(.ant-select-selector),.admin-filter-grid :deep(.ant-auto-complete){width:100%;min-height:40px}
.admin-filter-grid :deep(.ant-input),.admin-filter-grid :deep(.ant-select-selector),.admin-filter-grid :deep(.ant-auto-complete){border-radius:8px;background:#fff;box-shadow:none}
.admin-filter-grid :deep(.ant-select-selection-item),.admin-filter-grid :deep(.ant-select-selection-placeholder){line-height:38px}
.filter-action{display:flex;align-items:flex-end;justify-content:flex-start}
.filter-action :deep(.ant-btn){min-height:40px;padding:0 22px;border-radius:8px}
@media(max-width:1200px){.admin-filter-grid{grid-template-columns:repeat(3,minmax(0,1fr))}}
@media(max-width:900px){.admin-filter-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}
@media(max-width:640px){.admin-filter-grid{grid-template-columns:1fr}.admin-filter-panel{padding:14px 14px 2px}}


.admin-page :deep(.ty-page-header){grid-template-columns:minmax(0,1fr) minmax(470px,auto);gap:18px}
.header-actions{flex-wrap:nowrap;align-items:center;justify-content:flex-end;gap:8px;width:100%}
.header-actions :deep(.ant-btn){flex:none;min-height:34px;padding:0 12px;font-size:11px;white-space:nowrap}
.workflow-id-search{width:190px!important;flex:1 1 190px;min-width:145px}
.review-launchpad{display:flex;align-items:center;justify-content:space-between;gap:24px;margin-top:16px;padding:16px 18px;border:1px solid #e5e5e1;border-radius:14px;background:#f2f2f0}
.review-launchpad-copy{display:flex;min-width:0;flex-direction:column;gap:4px}
.review-launchpad-copy>span{color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}
.review-launchpad-copy>strong{color:var(--ty-ink);font-size:15px;font-weight:600}
.review-launchpad-copy>p{max-width:650px;margin:0;color:var(--ty-muted);font-size:10px;line-height:1.6}
.review-launchpad-actions{display:flex;flex:0 0 auto;gap:8px}
.review-launchpad-actions :deep(.ant-btn){min-height:34px;font-size:10px}
.review-status-strip{display:flex;align-items:center;flex-wrap:wrap;gap:6px;margin-top:12px;padding:8px 2px 12px;border-bottom:1px solid var(--ty-line)}
.review-status-strip>span{margin-right:5px;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.08em;text-transform:uppercase}
.review-status-strip button{padding:5px 9px;color:var(--ty-muted);font-size:9px;border:1px solid transparent;border-radius:7px;background:transparent;cursor:pointer}
.review-status-strip button:hover{color:var(--ty-ink);background:#fff}
.review-status-strip button.active{color:#fff;border-color:var(--ty-ink);background:var(--ty-ink)}
.review-status-strip button b{margin-left:4px;font-weight:600;opacity:.75}
@media(max-width:1200px){.admin-page :deep(.ty-page-header){grid-template-columns:1fr}.header-actions{justify-content:flex-start;flex-wrap:wrap}.review-launchpad{align-items:flex-start;flex-direction:column}.review-launchpad-actions{width:100%}}
@media(max-width:720px){.review-launchpad-actions{flex-wrap:wrap}.review-status-strip{gap:4px}.review-status-strip>span{width:100%}.workflow-id-search{flex:1 1 100%;width:100%!important}}

</style>
