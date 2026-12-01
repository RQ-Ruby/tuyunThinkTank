<template>
  <div class="picture-upload">
    <a-upload :show-upload-list="false" :custom-request="handleUpload" :before-upload="beforeUpload">
      <div class="upload-trigger">
        <span class="upload-symbol"><LoadingOutlined v-if="loading" spin /><PlusOutlined v-else /></span>
        <strong>{{ loading ? localeStore.ll('Uploading asset…', '正在上传素材…') : localeStore.ll('Choose or drop an image', '选择或拖入一张图片') }}</strong>
        <small>{{ localeStore.ll('JPG / PNG / WEBP · up to 20 MB', 'JPG / PNG / WEBP · 单文件不超过 20 MB') }}</small>
      </div>
    </a-upload>
  </div>
</template>


<script lang="ts" setup>
import { ref } from 'vue';
import { PlusOutlined, LoadingOutlined } from '@ant-design/icons-vue';
import { message, type UploadProps } from 'ant-design-vue'
import { uploadPictureUsingPost } from '@/api/pictureController'
import { useLocaleStore } from '@/stores/useLocaleStore'

// 定义上传参数的类型
interface UploadParams {
  id?: string
  spaceId?: string
}

// 上传成功后返回的图片
interface Props {
  picture?: API.PictureVO
  /** 空间 id */
  spaceId?: string
  onSuccess?: (newPicture: API.PictureVO) => void
}
// 接收父组件传递的图片
const props = defineProps<Props>()
const localeStore = useLocaleStore()

type BeforeUploadFile = Parameters<NonNullable<UploadProps['beforeUpload']>>[0]

const beforeUpload = (file: BeforeUploadFile) => {
  const isSupportedImage = ['image/jpeg', 'image/png', 'image/webp'].includes(file.type)
  if (!isSupportedImage) {
    message.error(localeStore.ll('Unsupported image format. Use JPG, PNG or WEBP.', '不支持上传该格式的图片，请使用 JPG、PNG 或 WEBP'))
  }
  const isLt20M = file.size / 1024 / 1024 < 20

  if (!isLt20M) {
    message.error(localeStore.ll('Image must be smaller than 20 MB', '不能上传超过 20MB 的图片'))
  }
  return isSupportedImage && isLt20M
}

const loading = ref<boolean>(false)

// 定义上传请求的类型
interface UploadRequestOption {
  file: File
}

/**
 * 上传
 * @param file
 */
const handleUpload = async ({ file }: UploadRequestOption) => {
  loading.value = true
  try {
    // 构建上传参数，明确指定类型
    const params: UploadParams = props.picture ? { id: props.picture.id } : {}
    if (props.spaceId) {
      params.spaceId = props.spaceId
    }

    const res = await uploadPictureUsingPost(params, {}, file)
    if (res.data.code === 0 && res.data.data) {
      message.success(localeStore.ll('Image uploaded', '图片上传成功'))
      // 将上传成功的图片信息传递给父组件
      props.onSuccess?.(res.data.data)
    } else {
      message.error(localeStore.ll('Upload failed: ', '图片上传失败，') + res.data.message)
    }
  } catch (error) {
    console.error('图片上传失败:', error)
    message.error(localeStore.ll('Image upload failed', '图片上传失败'))
  } finally {
    loading.value = false
  }
}

</script>

<style scoped>
.picture-upload{width:100%;height:100%}.picture-upload :deep(.ant-upload){display:block;width:100%;height:100%;border:0!important;background:transparent!important}.upload-trigger{display:flex;align-items:center;justify-content:center;min-height:300px;height:100%;flex-direction:column;text-align:center;border:1px dashed var(--ty-line-strong);background:transparent;transition:background .25s ease,border-color .25s ease}.upload-trigger:hover{border-color:var(--ty-ink);background:rgba(17,17,15,.025)}.upload-symbol{display:grid;width:54px;height:54px;margin-bottom:20px;color:var(--ty-ink);font-size:20px;border:1px solid var(--ty-line-strong);border-radius:50%;place-items:center}.upload-trigger strong{font-size:14px;font-weight:500}.upload-trigger small{margin-top:8px;color:var(--ty-muted);font-size:9px;letter-spacing:.04em}
</style>
