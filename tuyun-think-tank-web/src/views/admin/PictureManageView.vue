<template>
  <div id="PictureManageView" class="admin-page">
    <TyPageHeader
      kicker="Control room / Content"
      title="内容与审核"
      description="审核公共与空间素材，维护元数据，并追踪每一次 Flowable 审批流程。"
      :aside="`${total} 张图片待治理`"
    >
      <template #aside>
        <div class="header-actions">
          <a-button type="primary" @click="router.push('/add_picture')">创建图片</a-button>
          <a-button @click="router.push('/add_picture/batch')">批量创建</a-button>
          <a-input-search v-model:value="workflowIdInput" placeholder="按申请编号查看" enter-button="查看流程" class="workflow-id-search" @search="openWorkflowById" />
        </div>
      </template>
    </TyPageHeader>

    <ReviewWorkflowOverview
      :summary="reviewSummary"
      :loading="summaryLoading"
      @select="handleOverviewSelect"
    />

    <a-card :bordered="false" class="filter-card">
      <a-form layout="inline" :model="searchParams" class="filter-form" @finish="doSearch">
        <a-form-item label="关键词" name="searchText">
          <a-input
            v-model:value="searchParams.searchText"
            placeholder="从名称和简介搜索"
            allow-clear
          />
        </a-form-item>
        <a-form-item label="类型" name="category">
          <a-input v-model:value="searchParams.category" placeholder="请输入类型" allow-clear />
        </a-form-item>
        <a-form-item label="标签" name="tags">
          <a-select
            v-model:value="searchParams.tags"
            mode="tags"
            placeholder="选择或输入标签"
            class="filter-select"
            allow-clear
          />
        </a-form-item>
        <a-form-item label="空间 ID" name="spaceId">
          <a-input v-model:value="searchParams.spaceId" placeholder="按空间筛选" allow-clear />
        </a-form-item>
        <a-form-item label="风险级别" name="riskLevel">
          <a-select
            v-model:value="searchParams.riskLevel"
            :options="RISK_LEVEL_OPTIONS"
            placeholder="请选择风险级别"
            class="filter-select"
            allow-clear
          />
        </a-form-item>
        <a-form-item label="检测状态" name="detectionStatus">
          <a-select
            v-model:value="searchParams.detectionStatus"
            :options="DETECTION_STATUS_OPTIONS"
            placeholder="请选择检测状态"
            class="filter-select"
            allow-clear
          />
        </a-form-item>
        <a-form-item label="审核状态" name="reviewStatus">
          <a-select
            v-model:value="searchParams.reviewStatus"
            :options="PIC_REVIEW_STATUS_OPTIONS"
            placeholder="请选择审核状态"
            class="filter-select"
            allow-clear
          />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" html-type="submit">搜索</a-button>
        </a-form-item>
      </a-form>
    </a-card>

    <a-card :bordered="false" class="table-card">
      <div class="table-summary">
        <span
          >共 <strong>{{ total }}</strong> 张图片</span
        >
        <span>状态说明：待审核 / 通过 / 退回修改 / 拒绝</span>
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
                <strong :title="record.name">{{ record.name }}</strong>
                <span :title="record.introduction">{{ record.introduction ?? '暂无简介' }}</span>
                <small>ID {{ String(record.id).slice(-8) }}</small>
              </div>
            </div>
          </template>

          <template v-else-if="column.key === 'category'">
            <div class="category-cell">
              <a-tag color="blue">{{ record.category ?? '未分类' }}</a-tag>
              <div class="tag-list">
                <a-tag v-for="tag in parseTags(record.tags)" :key="tag">{{ tag }}</a-tag>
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
                {{ PIC_REVIEW_STATUS_MAP[record.reviewStatus ?? -1] ?? '未审核' }}
              </a-tag>
              <span v-if="record.reviewTime">
                {{ dayjs(record.reviewTime).format('MM-DD HH:mm') }}
              </span>
              <span v-else>{{
                record.reviewStatus === PIC_REVIEW_STATUS_ENUM.PASS ? '自动审核' : '等待处理'
              }}</span>
            </div>
          </template>

          <template v-else-if="column.key === 'riskInfo'">
            <div class="risk-cell">
              <a-tag :color="getRiskColor(record.riskLevel)">
                {{ PICTURE_RISK_LEVEL_MAP[record.riskLevel ?? 'UNKNOWN'] ?? '未检测' }}
              </a-tag>
              <span>{{ PICTURE_DETECTION_STATUS_MAP[record.detectionStatus ?? 0] }}</span>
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
                审批流程
              </a-button>
              <a-button
                type="link"
                size="small"
                :href="`/add_picture?id=${record.id}`"
                target="_blank"
              >
                编辑
              </a-button>
              <a-button type="link" size="small" danger @click="doDelete(record.id)">删除</a-button>
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-drawer
      v-model:open="submissionDrawerOpen"
      :title="`审批流程 · ${selectedPicture?.name ?? ''}`"
      width="920"
    >
      <a-spin :spinning="submissionLoading">
        <a-tabs v-model:activeKey="drawerTab" class="workflow-drawer-tabs">
          <a-tab-pane key="workflow" tab="审批流程">
            <ReviewWorkflowTimeline :workflow="reviewWorkflow" :loading="submissionLoading" />
            <a-button
              v-if="reviewWorkflow?.syncStatus === 'FAILED'"
              class="sync-workflow-button"
              :loading="syncingWorkflow"
              @click="syncWorkflow"
            >
              重新同步流程
            </a-button>
          </a-tab-pane>
          <a-tab-pane key="versions" tab="提交版本">
            <a-card
              v-if="pendingSubmission"
              title="当前待审提交"
              size="small"
              style="margin-bottom: 20px"
            >
              <a-space align="start" :size="16">
                <a-image :src="selectedPicture?.url" :width="120" :height="88" />
                <div class="current-submission-copy">
                  <strong>{{ selectedPicture?.name }}</strong>
                  <div>
                    第 {{ pendingSubmission.version }} 次提交 ·
                    {{ pendingSubmission.submittedByName }}
                  </div>
                  <div>{{ selectedPicture?.introduction || '暂无简介' }}</div>
                  <div>标签：{{ parseTags(selectedPicture?.tags).join('、') || '-' }}</div>
                  <div>
                    检测：{{ PICTURE_RISK_LEVEL_MAP[pendingSubmission.riskLevel ?? 'UNKNOWN'] }} ·
                    {{ PICTURE_DETECTION_STATUS_MAP[pendingSubmission.detectionStatus ?? 0] }}
                  </div>
                  <div v-if="pendingSubmission.detectionReason" class="risk-reason">
                    原因：{{ pendingSubmission.detectionReason }}
                  </div>
                </div>
              </a-space>
            </a-card>
            <a-empty
              v-if="!submissionLoading && submissions.length === 0"
              description="暂无提交记录"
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
                  第 {{ record.version }} 次提交
                </template>
                <template v-else-if="column.key === 'status'">
                  <a-tag :color="getSubmissionStatusColor(record.status)">
                    {{ PICTURE_SUBMISSION_STATUS_MAP[record.status ?? -1] ?? '未知' }}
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
                  <div>{{ PICTURE_RISK_LEVEL_MAP[record.riskLevel ?? 'UNKNOWN'] }}</div>
                  <small>
                    {{ PICTURE_DETECTION_STATUS_MAP[record.detectionStatus ?? 0] }}
                    {{ record.detectionReason || '' }}
                  </small>
                </template>
              </template>
            </a-table>
          </a-tab-pane>
        </a-tabs>

        <a-card v-if="canReviewCurrent" title="审核当前提交" size="small" style="margin-top: 20px">
          <a-form layout="vertical">
            <a-form-item label="审核意见" required>
              <a-textarea
                v-model:value="reviewForm.reviewMessage"
                :rows="3"
                placeholder="请填写通过、退回或拒绝原因"
              />
            </a-form-item>
            <a-space>
              <a-button
                type="primary"
                :loading="reviewing"
                @click="doReview(PIC_REVIEW_STATUS_ENUM.PASS)"
              >
                通过
              </a-button>
              <a-button :loading="reviewing" @click="doReview(PIC_REVIEW_STATUS_ENUM.RETURN)">
                退回修改
              </a-button>
              <a-button
                danger
                :loading="reviewing"
                @click="doReview(PIC_REVIEW_STATUS_ENUM.REJECT)"
              >
                拒绝
              </a-button>
              <a-button
                v-if="reviewWorkflow?.syncStatus === 'FAILED'"
                :loading="syncingWorkflow"
                @click="syncWorkflow"
              >
                刷新同步状态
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
import { useRouter } from 'vue-router'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import {
  deletePictureUsingPost,
  doPictureReviewUsingPost,
  listPictureByPageUsingPost,
  listPictureSubmissionsUsingGet,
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

const columns = [
  { title: '图片', key: 'picture', width: 340 },
  { title: '分类 / 标签', key: 'category', width: 180 },
  { title: '图片信息', key: 'picInfo', width: 150 },
  { title: '审核状态', key: 'reviewInfo', width: 150 },
  { title: '风险 / 检测', key: 'riskInfo', width: 210 },
  { title: '创建时间', key: 'createTime', width: 130 },
  { title: '操作', key: 'action', width: 220, fixed: 'right' as const },
]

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
const reviewForm = reactive({ reviewMessage: '' })

const submissionColumns = [
  { title: '提交版本', key: 'version', width: 120 },
  { title: '状态', key: 'status', width: 150 },
  { title: '提交人', dataIndex: 'submittedByName', key: 'submittedByName', width: 120 },
  { title: '提交时间', key: 'submittedAt', width: 130 },
  { title: '审核人 / 意见', key: 'reviewInfo', width: 240 },
  { title: '风险 / 检测', key: 'riskInfo', width: 190 },
]

const RISK_LEVEL_OPTIONS = Object.values(PICTURE_RISK_LEVEL_ENUM).map((value) => ({
  label: PICTURE_RISK_LEVEL_MAP[value],
  value,
}))

const DETECTION_STATUS_OPTIONS = Object.entries(PICTURE_DETECTION_STATUS_MAP).map(
  ([value, label]) => ({
    label,
    value: Number(value),
  }),
)

const pendingSubmission = computed(() => {
  const currentId = reviewWorkflow.value?.currentSubmissionId
  if (!currentId) return undefined
  return submissions.value.find((item) => String(item.id) === String(currentId))
})

const canReviewCurrent = computed(
  () => reviewWorkflow.value?.status === 'WAITING_REVIEW' && !!pendingSubmission.value,
)

const searchParams = reactive<API.PictureQueryRequest>({
  current: 1,
  pageSize: 10,
  sortField: 'createTime',
  sortOrder: 'descend',
})

const paging = computed(() => ({
  current: searchParams.current ?? 1,
  pageSize: searchParams.pageSize ?? 10,
  total: total.value,
  showSizeChanger: true,
  showTotal: (count: number) => `共 ${count} 条`,
}))

const fetchData = async () => {
  try {
    const res = await listPictureByPageUsingPost(searchParams)
    if (res.data.code === 0 && res.data.data) {
      dataList.value = res.data.data.records ?? []
      total.value = Number(res.data.data.total ?? 0)
    } else {
      message.error('获取数据失败：' + res.data.message)
    }
  } catch {
    message.error('获取图片数据失败')
  }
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

const doTableChange = (page: any) => {
  searchParams.current = page.current
  searchParams.pageSize = page.pageSize
  fetchData()
}

const doDelete = async (id: string) => {
  if (id == null) return
  const res = await deletePictureUsingPost({ id })
  if (res.data.data) {
    message.success('删除成功')
    await fetchData()
  } else {
    message.error('删除失败')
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

const handleOverviewSelect = (key: 'pending' | 'resubmit' | 'completed' | 'failed') => {
  if (key === 'pending') {
    searchParams.reviewStatus = PIC_REVIEW_STATUS_ENUM.REVIEWING
  } else if (key === 'resubmit') {
    searchParams.reviewStatus = PIC_REVIEW_STATUS_ENUM.RETURN
  } else {
    searchParams.reviewStatus = undefined
  }
  searchParams.current = 1
  fetchData()
  if (key === 'failed') {
    message.info('同步异常项可在审批流程抽屉中重新同步')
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
      message.error('获取提交记录失败：' + submissionRes.data.message)
    }
    if (workflowRes.data.code === 0) {
      reviewWorkflow.value = workflowRes.data.data
    } else {
      message.error('获取审批流程失败：' + workflowRes.data.message)
    }
  } catch {
    message.error('获取审批流程失败')
  } finally {
    submissionLoading.value = false
  }
}

const openWorkflowById = async () => {
  const workflowId = workflowIdInput.value.trim()
  if (!/^\d+$/.test(workflowId)) {
    message.warning('请输入数字申请编号')
    return
  }
  submissionLoading.value = true
  try {
    const workflowRes = await getPictureReviewWorkflowByIdUsingGet({ workflowId })
    if (workflowRes.data.code !== 0 || !workflowRes.data.data?.pictureId) {
      message.error('未找到对应的审批流程')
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
    message.error('查询审批流程失败')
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
      message.success('审批流程已同步')
      await loadReviewSummary()
      await fetchData()
    } else {
      message.error('同步失败：' + res.data.message)
    }
  } catch {
    message.error('同步失败，请确认本地 Docker Flowable 已启动')
  } finally {
    syncingWorkflow.value = false
  }
}

const doReview = async (reviewStatus: number) => {
  if (!pendingSubmission.value) {
    message.warning('当前没有待审核的提交版本')
    return
  }
  if (!reviewForm.reviewMessage.trim()) {
    message.warning('请填写审核意见')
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
          ? '审核通过'
          : reviewStatus === PIC_REVIEW_STATUS_ENUM.RETURN
            ? '已退回修改'
            : '已拒绝'
      message.success(actionText)
      await Promise.all([fetchData(), loadReviewSummary()])
      if (selectedPicture.value) {
        await openSubmissionDrawer(selectedPicture.value)
      }
    } else {
      message.error('审核操作失败：' + res.data.message)
    }
  } catch {
    message.error('审核操作失败')
  } finally {
    reviewing.value = false
  }
}

onMounted(() => {
  fetchData()
  loadReviewSummary()
})
</script>

<style scoped>
.admin-page{min-height:0}.header-actions{display:flex;flex-wrap:wrap;align-items:center;justify-content:flex-end;gap:10px}.workflow-id-search{width:210px}.filter-card,.table-card{margin:20px 0 0;border:1px solid var(--ty-line);border-radius:var(--ty-radius-xs);background:var(--ty-surface);box-shadow:none}.filter-form{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));align-items:end;gap:16px 18px}.filter-form :deep(.ant-form-item){margin-bottom:0}.filter-select{min-width:150px}.table-card :deep(.ant-card-body){padding:0}.table-summary{display:flex;align-items:center;justify-content:space-between;gap:16px;padding:16px 20px;color:var(--ty-muted);font-size:10px;border-bottom:1px solid var(--ty-line)}.table-summary strong{color:var(--ty-ink);font-size:16px;font-weight:500}.picture-cell{display:flex;min-width:260px;align-items:center;gap:13px}.picture-cell :deep(.ant-image){flex:none;overflow:hidden;background:var(--ty-paper-deep)}.picture-cell :deep(.ant-image-img){object-fit:cover}.picture-copy{display:flex;min-width:0;flex-direction:column;gap:4px}.picture-copy strong,.picture-copy span{overflow:hidden;text-overflow:ellipsis;white-space:nowrap}.picture-copy strong{color:var(--ty-ink-soft);font-size:12px;font-weight:600}.picture-copy span{max-width:240px;color:var(--ty-muted);font-size:10px}.picture-copy small{color:var(--ty-muted-light);font-size:8px;letter-spacing:.05em}.category-cell{display:flex;align-items:flex-start;flex-direction:column;gap:5px}.tag-list{display:flex;flex-wrap:wrap;gap:3px}.compact-info,.review-cell,.time-cell{display:flex;flex-direction:column;gap:5px}.compact-info strong,.time-cell strong{color:var(--ty-ink-soft);font-size:11px;font-weight:500;white-space:nowrap}.compact-info span,.time-cell span,.review-cell span{color:var(--ty-muted);font-size:9px;white-space:nowrap}.risk-cell{display:flex;flex-direction:column;align-items:flex-start;gap:4px;color:var(--ty-muted);font-size:10px}.risk-cell small,.risk-reason{max-width:200px;color:var(--ty-muted);line-height:1.45}.current-submission-copy{display:flex;flex:1;flex-direction:column;gap:5px;color:var(--ty-muted);font-size:10px}.current-submission-copy strong{color:var(--ty-ink-soft);font-size:12px;font-weight:600}.workflow-drawer-tabs :deep(.ant-tabs-nav){margin-bottom:18px}.sync-workflow-button{margin-top:14px}.review-cell{align-items:flex-start}@media(max-width:1200px){.filter-form{grid-template-columns:repeat(3,minmax(0,1fr))}}@media(max-width:900px){.filter-form{grid-template-columns:repeat(2,minmax(0,1fr))}.header-actions{justify-content:flex-start}}@media(max-width:640px){.filter-form{grid-template-columns:1fr}.table-summary{align-items:flex-start;flex-direction:column;gap:5px}.workflow-id-search{width:100%}}
</style>