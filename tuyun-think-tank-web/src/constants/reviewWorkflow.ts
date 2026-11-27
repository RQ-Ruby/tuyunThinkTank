export const REVIEW_WORKFLOW_STATUS_MAP: Record<string, string> = {
  NOT_STARTED: '尚未进入审批流程',
  STARTING: '流程启动中',
  WAITING_REVIEW: '等待人工复核',
  WAITING_RESUBMIT: '等待作者补交',
  SYNC_FAILED: '流程同步失败',
  AUTO_APPROVED: 'AI 初审自动通过',
  APPROVED: '审核通过',
  REJECTED: '审核拒绝',
  RETURN_LIMIT: '补交次数用尽',
}

export const REVIEW_WORKFLOW_STATUS_COLOR: Record<string, string> = {
  NOT_STARTED: 'default',
  STARTING: 'blue',
  WAITING_REVIEW: 'orange',
  WAITING_RESUBMIT: 'volcano',
  SYNC_FAILED: 'red',
  AUTO_APPROVED: 'green',
  APPROVED: 'green',
  REJECTED: 'red',
  RETURN_LIMIT: 'default',
}

export const REVIEW_EVENT_COLOR: Record<string, string> = {
  SUBMISSION: 'blue',
  AI_REVIEW: 'cyan',
  MANUAL_REVIEW: 'orange',
  DECISION: 'green',
  RESUBMIT: 'volcano',
  END: 'gray',
}

export const REVIEW_WORKFLOW_STEPS = [
  { key: 'SUBMITTED', title: '提交申请', caption: '作者提交图片版本' },
  { key: 'AI_REVIEW', title: 'AI 初审', caption: '检测风险并自动分流' },
  { key: 'MANUAL_REVIEW', title: '人工复核', caption: '审核员处理待办' },
  { key: 'RESUBMIT', title: '作者补交', caption: '按意见修改后重提' },
  { key: 'FINISHED', title: '流程完成', caption: '结果写入图库' },
]

export const reviewWorkflowStepIndex = (status?: string) => {
  if (status === 'WAITING_REVIEW' || status === 'STARTING') return 2
  if (status === 'WAITING_RESUBMIT' || status === 'SYNC_FAILED') return 3
  if (
    status === 'AUTO_APPROVED' ||
    status === 'APPROVED' ||
    status === 'REJECTED' ||
    status === 'RETURN_LIMIT'
  ) {
    return 4
  }
  return 0
}
