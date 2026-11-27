// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** deletePicture POST /api/picture/delete */
export async function deletePictureUsingPost(
  body: API.DeleteRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean_>('/api/picture/delete', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** editPicture POST /api/picture/edit */
export async function editPictureUsingPost(
  body: API.PictureEditRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean_>('/api/picture/edit', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** getPictureById GET /api/picture/get */
export async function getPictureByIdUsingGet(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getPictureByIdUsingGETParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePicture_>('/api/picture/get', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** getPictureVOById GET /api/picture/get/vo */
export async function getPictureVoByIdUsingGet(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getPictureVOByIdUsingGETParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePictureVO_>('/api/picture/get/vo', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** listPictureByPage POST /api/picture/list/page */
export async function listPictureByPageUsingPost(
  body: API.PictureQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePagePicture_>('/api/picture/list/page', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** listPictureVOByPage POST /api/picture/list/page/vo */
export async function listPictureVoByPageUsingPost(
  body: API.PictureQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePagePictureVO_>('/api/picture/list/page/vo', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** recognizePicture POST /api/picture/recognize */
export async function recognizePictureUsingPost(
  body: API.PictureRecognizeRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePictureRecognitionVO_>('/api/picture/recognize', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** listMyPictureByPage POST /api/picture/my/list/page */
export async function listMyPictureVoByPageUsingPost(
  body: API.PictureQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePagePictureVO_>('/api/picture/my/list/page', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** listPictureVOByPageWithCache POST /api/picture/list/page/vo/cache */
export async function listPictureVoByPageWithCacheUsingPost(
  body: API.PictureQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePagePictureVO_>('/api/picture/list/page/vo/cache', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** createPictureOutPaintingTask POST /api/picture/out_painting/create_task */
export async function createPictureOutPaintingTaskUsingPost(
  body: API.CreatePictureOutPaintingTaskRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseCreateOutPaintingTaskResponse_>(
    '/api/picture/out_painting/create_task',
    {
      method: 'POST',
      headers: {
        'Content-Type': 'application/json',
      },
      data: body,
      ...(options || {}),
    }
  )
}

/** getPictureOutPaintingTask GET /api/picture/out_painting/get_task */
export async function getPictureOutPaintingTaskUsingGet(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.getPictureOutPaintingTaskUsingGETParams,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseGetOutPaintingTaskResponse_>(
    '/api/picture/out_painting/get_task',
    {
      method: 'GET',
      params: {
        ...params,
      },
      ...(options || {}),
    }
  )
}

/** doPictureReview POST /api/picture/review */
export async function doPictureReviewUsingPost(
  body: API.PictureReviewRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean_>('/api/picture/review', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** listPictureSubmissions GET /api/picture/submission/list */
export async function listPictureSubmissionsUsingGet(
  params: { pictureId: string | number },
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseListPictureSubmissionVO_>('/api/picture/submission/list', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** submitPicture POST /api/picture/submission/submit */
export async function submitPictureUsingPost(
  body: API.PictureSubmitRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseLong_>('/api/picture/submission/submit', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** listPictureTagCategory GET /api/picture/tag_category */
export async function listPictureTagCategoryUsingGet(options?: { [key: string]: any }) {
  return request<API.BaseResponsePictureTagCategory_>('/api/picture/tag_category', {
    method: 'GET',
    ...(options || {}),
  })
}

/** updatePicture POST /api/picture/update */
export async function updatePictureUsingPost(
  body: API.PictureUpdateRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean_>('/api/picture/update', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** uploadPicture POST /api/picture/upload */
export async function uploadPictureUsingPost(
  // 叠加生成的Param类型 (非body参数swagger默认没有生成对象)
  params: API.uploadPictureUsingPOSTParams,
  body: {},
  file?: File,
  options?: { [key: string]: any }
) {
  const formData = new FormData()

  if (file) {
    formData.append('file', file)
  }

  Object.keys(body).forEach((ele) => {
    const item = (body as any)[ele]

    if (item !== undefined && item !== null) {
      if (typeof item === 'object' && !(item instanceof File)) {
        if (item instanceof Array) {
          item.forEach((f) => formData.append(ele, f || ''))
        } else {
          formData.append(ele, JSON.stringify(item))
        }
      } else {
        formData.append(ele, item)
      }
    }
  })

  return request<API.BaseResponsePictureVO_>('/api/picture/upload', {
    method: 'POST',
    params: {
      ...params,
    },
    data: formData,
    requestType: 'form',
    ...(options || {}),
  })
}

/** doPictureBatch POST /api/picture/upload/batch */
export async function doPictureBatchUsingPost(
  body: API.PictureByBatchRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseInteger_>('/api/picture/upload/batch', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** uploadPictureByUrl POST /api/picture/upload/url */
export async function uploadPictureByUrlUsingPost(
  body: API.PictureUploadRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePictureVO_>('/api/picture/upload/url', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
/** 关键词搜索 POST /api/search/keyword */
export async function searchKeywordUsingPost(
  body: API.KeywordSearchRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePagePictureMatchVO_>('/api/search/keyword', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 画面描述语义搜索 POST /api/search/semantic */
export async function searchSemanticUsingPost(
  body: API.SemanticSearchRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePagePictureMatchVO_>('/api/search/semantic', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 上传参考图搜索 POST /api/search/similar */
export async function searchSimilarUsingPost(
  file: File,
  body: API.SimilarSearchRequest,
  options?: { [key: string]: any }
) {
  const formData = new FormData()
  formData.append('file', file)
  Object.keys(body).forEach((key) => {
    const value = (body as Record<string, any>)[key]
    if (value === undefined || value === null) {
      return
    }
    if (Array.isArray(value)) {
      value.forEach((item) => formData.append(key, String(item)))
    } else {
      formData.append(key, String(value))
    }
  })

  return request<API.BaseResponsePagePictureMatchVO_>('/api/search/similar', {
    method: 'POST',
    data: formData,
    requestType: 'form',
    ...(options || {}),
  })
}

/** 按已有图片查找相似作品 POST /api/search/similar/by-id */
export async function searchSimilarByIdUsingPost(
  body: API.SimilarSearchRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePagePictureMatchVO_>('/api/search/similar/by-id', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/** 获取主题相关推荐 GET /api/graph/recommend */
export async function getGraphRecommendationsUsingGet(
  params: { pictureId: string | number; limit?: number },
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseGraphRecommendationVO_>('/api/graph/recommend', {
    method: 'GET',
    params: {
      ...params,
    },
    ...(options || {}),
  })
}

/** 标签/分类连续探索 POST /api/graph/explore */
export async function exploreGraphUsingPost(
  body: API.GraphExploreRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseGraphExploreVO_>('/api/graph/explore', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/**
 * 向量索引管理列表 POST /api/admin/vector/list
 * 依赖后端实现三期索引管理接口；当前前端已按最小分页契约预留。
 */
export async function listVectorIndexUsingPost(
  body: API.VectorIndexQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePageVectorIndexVO_>('/api/admin/vector/list', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/**
 * 重新计算向量索引 POST /api/admin/vector/reindex
 * 依赖后端实现三期索引管理接口；传入空 pictureIds 表示按筛选范围重算。
 */
export async function reindexVectorUsingPost(
  body: API.IndexBatchRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean_>('/api/admin/vector/reindex', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/**
 * 重试失败向量任务 POST /api/admin/vector/retry
 * 依赖后端实现三期索引管理接口。
 */
export async function retryVectorIndexUsingPost(
  body: API.IndexBatchRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean_>('/api/admin/vector/retry', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
/**
 * 图谱同步列表 POST /api/admin/graph/list
 * 依赖后端实现四期图谱管理接口；当前前端已按最小分页契约预留。
 */
export async function listGraphSyncUsingPost(
  body: API.GraphSyncQueryRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponsePageGraphSyncVO_>('/api/admin/graph/list', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/**
 * 重新同步图片图谱 POST /api/admin/graph/sync
 * 依赖后端实现四期图谱管理接口。
 */
export async function syncGraphUsingPost(
  body: API.IndexBatchRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean_>('/api/admin/graph/sync', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}

/**
 * 全量补齐/重建图谱 POST /api/admin/graph/rebuild
 * 依赖后端实现四期图谱管理接口。
 */
export async function rebuildGraphUsingPost(
  body: API.IndexBatchRequest,
  options?: { [key: string]: any }
) {
  return request<API.BaseResponseBoolean_>('/api/admin/graph/rebuild', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
    },
    data: body,
    ...(options || {}),
  })
}
