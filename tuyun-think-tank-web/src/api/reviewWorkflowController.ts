// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** getPictureReviewWorkflow GET /api/review/workflow/picture/{pictureId} */
export async function getPictureReviewWorkflowUsingGet(
  params: { pictureId: string | number },
  options?: { [key: string]: any },
) {
  return request<API.BaseResponsePictureReviewWorkflowVO_>(
    '/api/review/workflow/picture/' + params.pictureId,
    {
      method: 'GET',
      ...(options || {}),
    },
  )
}

/** getPictureReviewWorkflowById GET /api/review/workflow/id/{workflowId} */
export async function getPictureReviewWorkflowByIdUsingGet(
  params: { workflowId: string | number },
  options?: { [key: string]: any },
) {
  return request<API.BaseResponsePictureReviewWorkflowVO_>(
    '/api/review/workflow/id/' + params.workflowId,
    {
      method: 'GET',
      ...(options || {}),
    },
  )
}

/** syncPictureReviewWorkflow POST /api/review/workflow/picture/{pictureId}/sync */
export async function syncPictureReviewWorkflowUsingPost(
  params: { pictureId: string | number },
  options?: { [key: string]: any },
) {
  return request<API.BaseResponsePictureReviewWorkflowVO_>(
    '/api/review/workflow/picture/' + params.pictureId + '/sync',
    {
      method: 'POST',
      ...(options || {}),
    },
  )
}

/** getReviewWorkflowSummary GET /api/review/workflow/summary */
export async function getReviewWorkflowSummaryUsingGet(options?: { [key: string]: any }) {
  return request<API.BaseResponsePictureReviewSummaryVO_>('/api/review/workflow/summary', {
    method: 'GET',
    ...(options || {}),
  })
}

/** listReviewWorkflowTodo GET /api/review/workflow/todo */
export async function listReviewWorkflowTodoUsingGet(
  params?: { current?: number; pageSize?: number },
  options?: { [key: string]: any },
) {
  return request<API.BaseResponsePictureReviewTodoPageVO_>('/api/review/workflow/todo', {
    method: 'GET',
    params: { ...(params || {}) },
    ...(options || {}),
  })
}
