<template>
  <div id="myUploadsPage">
    <a-card title="我的上传" :bordered="false">
      <PictureList
        :dataList="dataList"
        :loading="loading"
        :showStatus="true"
        :showReviewActions="true"
        @viewReview="viewReview"
        @editPicture="editPicture"
      />
      <a-pagination
        v-if="total > 0"
        style="text-align: right; margin-top: 20px"
        v-model:current="searchParams.current"
        v-model:pageSize="searchParams.pageSize"
        :total="total"
        @change="onPageChange"
      />
      <a-empty v-if="!loading && dataList.length === 0" description="暂无上传图片" />
    </a-card>

    <a-modal v-model:open="reviewModalOpen" title="审批进度" :footer="null" width="880">
      <a-spin :spinning="reviewLoading">
        <ReviewWorkflowTimeline :workflow="reviewWorkflow" :loading="reviewLoading" compact />
        <a-button
          v-if="reviewWorkflow?.syncStatus === 'FAILED'"
          style="margin: 12px 0 18px"
          :loading="syncingWorkflow"
          @click="syncWorkflow"
        >
          重新同步流程
        </a-button>
        <a-divider orientation="left">提交版本</a-divider>
        <a-empty v-if="!reviewLoading && reviewHistory.length === 0" description="暂无提交记录" />
        <a-table
          v-else
          :columns="reviewColumns"
          :data-source="reviewHistory"
          :pagination="false"
          row-key="id"
          size="small"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'version'">第 {{ record.version }} 次提交</template>
            <template v-else-if="column.key === 'status'">
              {{ PICTURE_SUBMISSION_STATUS_MAP[record.status ?? -1] ?? '未知' }}
            </template>
            <template v-else-if="column.key === 'reviewInfo'">
              <div>{{ record.reviewerName || '-' }}</div>
              <small>{{ record.reviewMessage || '-' }}</small>
            </template>
            <template v-else-if="column.key === 'riskInfo'">
              {{ PICTURE_RISK_LEVEL_MAP[record.riskLevel ?? 'UNKNOWN'] }}
              · {{ PICTURE_DETECTION_STATUS_MAP[record.detectionStatus ?? 0] }}
            </template>
          </template>
        </a-table>
      </a-spin>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  listMyPictureVoByPageUsingPost,
  listPictureSubmissionsUsingGet,
} from '@/api/pictureController'
import {
  getPictureReviewWorkflowUsingGet,
  syncPictureReviewWorkflowUsingPost,
} from '@/api/reviewWorkflowController'
import ReviewWorkflowTimeline from '@/components/review/ReviewWorkflowTimeline.vue'
import { message } from 'ant-design-vue'
import PictureList from '@/components/PictureList.vue'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import {
  PICTURE_DETECTION_STATUS_MAP,
  PICTURE_RISK_LEVEL_MAP,
  PICTURE_SUBMISSION_STATUS_MAP,
} from '@/constants/picyure'

const loginUserStore = useLoginUserStore()
const router = useRouter()
const dataList = ref<API.PictureVO[]>([])
const total = ref(0)
const loading = ref(true)
const reviewModalOpen = ref(false)
const reviewLoading = ref(false)
const reviewHistory = ref<API.PictureSubmissionVO[]>([])
const reviewWorkflow = ref<API.PictureReviewWorkflowVO>()
const selectedPictureId = ref<string | number>()
const syncingWorkflow = ref(false)

const reviewColumns = [
  { title: '提交版本', key: 'version', width: 100 },
  { title: '状态', key: 'status', width: 110 },
  { title: '审核意见', key: 'reviewInfo', width: 280 },
  { title: 'AI 检测', key: 'riskInfo', width: 150 },
]

const searchParams = reactive<API.PictureQueryRequest>({
  current: 1,
  pageSize: 12,
  sortField: 'createTime',
  sortOrder: 'descend',
})

const onPageChange = (page: number, pageSize: number) => {
  searchParams.current = page
  searchParams.pageSize = pageSize
  fetchData()
}

const fetchData = async () => {
  if (!loginUserStore.loginUser.id) {
    message.warning('请先登录')
    loading.value = false
    return
  }

  loading.value = true
  const res = await listMyPictureVoByPageUsingPost(searchParams)
  if (res.data.data) {
    dataList.value = res.data.data.records ?? []
    total.value = Number(res.data.data.total ?? 0)
  } else {
    message.error('获取数据失败，' + res.data.message)
  }
  loading.value = false
}

const viewReview = async (picture: API.PictureVO) => {
  reviewModalOpen.value = true
  reviewLoading.value = true
  reviewHistory.value = []
  reviewWorkflow.value = undefined
  selectedPictureId.value = picture.id
  try {
    const [historyRes, workflowRes] = await Promise.all([
      listPictureSubmissionsUsingGet({ pictureId: picture.id as string }),
      getPictureReviewWorkflowUsingGet({ pictureId: picture.id as string }),
    ])
    if (historyRes.data.code === 0) {
      reviewHistory.value = historyRes.data.data ?? []
    } else {
      message.error('获取审核意见失败：' + historyRes.data.message)
    }
    if (workflowRes.data.code === 0) {
      reviewWorkflow.value = workflowRes.data.data
    }
  } catch {
    message.error('获取审批进度失败')
  } finally {
    reviewLoading.value = false
  }
}

const syncWorkflow = async () => {
  if (!selectedPictureId.value) return
  syncingWorkflow.value = true
  try {
    const res = await syncPictureReviewWorkflowUsingPost({ pictureId: selectedPictureId.value })
    if (res.data.code === 0) {
      reviewWorkflow.value = res.data.data
      message.success('审批流程已同步')
    } else {
      message.error('同步失败：' + res.data.message)
    }
  } catch {
    message.error('同步失败，请确认本地 Docker Flowable 已启动')
  } finally {
    syncingWorkflow.value = false
  }
}

const editPicture = (picture: API.PictureVO) => {
  router.push(`/add_picture?id=${picture.id}`)
}

onMounted(() => {
  fetchData()
})
</script>

<style scoped>
#myUploadsPage {
  padding: 24px;
}
</style>
