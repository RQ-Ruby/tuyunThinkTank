// @ts-ignore
/* eslint-disable */
import request from '@/request'

/** testUploadFile POST /api/file/test/upload */
export async function testUploadFileUsingPost(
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

  return request<API.BaseResponseString_>('/api/file/test/upload', {
    method: 'POST',
    data: formData,
    requestType: 'form',
    ...(options || {}),
  })
}

/** uploadImage POST /api/file/image/upload */
export async function uploadImageUsingPost(
  file: File,
  folder: 'avatar' | 'space-cover' = 'avatar',
  options?: { [key: string]: any },
) {
  const formData = new FormData()
  formData.append('file', file)
  return request<API.BaseResponseString_>('/api/file/image/upload', {
    method: 'POST',
    params: { folder },
    data: formData,
    requestType: 'form',
    ...(options || {}),
  })
}
