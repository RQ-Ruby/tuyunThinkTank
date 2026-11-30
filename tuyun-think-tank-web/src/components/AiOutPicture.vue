<template>
  <a-modal
    class="AIOutPicture"
    v-model:open="open"
    :title="localeStore.ll('AI Expand', 'AI 扩图')"
    :footer="false"
    @cancel="closeModal"
  >
    <a-row :gutter="24">
      <!-- 原始图像 -->
      <a-col :span="12">
        <div class="image-container">
          <h4>{{ localeStore.ll('Original image', '原始图像') }}
            <span v-if="props.picture?.picWidth && props.picture?.picHeight" class="image-info">
              ({{ props.picture.picWidth }}×{{ props.picture.picHeight }}px)
            </span>
          </h4>
          <img :src="props.picture?.url" class="preview-image" />
          <div v-if="props.picture?.picWidth && props.picture?.picHeight" class="size-tips">
            <a-tag v-if="isValidSize" color="green">{{ localeStore.ll('Size supported', '尺寸符合要求') }}</a-tag>
            <a-tag v-else color="red">{{ localeStore.ll('Unsupported size', '尺寸不符合要求') }}</a-tag>
            <div class="tips-text">
              {{ localeStore.ll('Supported size: width and height between 512px and 4096px.', '支持尺寸：宽高均需在 512px-4096px 之间。') }}
            </div>
          </div>
        </div>
      </a-col>

      <!-- 生成图像 -->
      <a-col :span="12">
        <div class="image-container">
          <h4>{{ localeStore.ll('Generated result', '生成结果') }}
            <a-button
              type="link"
              @click="handleGenerate"
              :loading="loading"
              :disabled="!isValidSize"
            >
              {{ generatedImageUrl ? localeStore.ll('Generate again', '重新生成') : localeStore.ll('Generate', '开始生成') }}
            </a-button>
          </h4>
          <img
            v-if="generatedImageUrl"
            :src="generatedImageUrl"
            class="preview-image"
          />
          <div v-else class="empty-preview">
            <a-empty :description="localeStore.ll('Generate an expanded image to preview it here', '点击生成按钮获取结果')" />
          </div>
        </div>
      </a-col>
    </a-row>

    <!-- 操作按钮 -->
    <div class="action-buttons">
      <a-space :size="24">
<!--        <a-button
          type="primary"
          @click="handleGenerate"
          :loading="loading"
        >
          生成结果
        </a-button>-->
        <a-button
          type="primary"
          @click="handleApply"
          :loading="uploadLoading"
          :disabled="!generatedImageUrl || uploadLoading"
        >
          {{ uploadLoading ? localeStore.ll('Applying…', '应用中…') : localeStore.ll('Apply result', '应用结果') }}
        </a-button>
      </a-space>
    </div>

  </a-modal>
</template>

<script lang="ts" setup>
import { onUnmounted, ref, computed } from 'vue'
import {
  createPictureOutPaintingTaskUsingPost,
  getPictureOutPaintingTaskUsingGet,
  uploadPictureByUrlUsingPost
} from '@/api/pictureController'
import { message } from 'ant-design-vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
interface Props {
  picture?: API.PictureVO
  onSuccess?: (newPicture: API.PictureVO) => void
}

const props = defineProps<Props>()
const localeStore = useLocaleStore()

const loading = ref(false)
//任务id
const taskId =ref<string>()
// 生成的图片URL
const generatedImageUrl = ref<string>()

// 计算图片尺寸是否符合要求
const isValidSize = computed(() => {
  if (!props.picture?.picWidth || !props.picture?.picHeight) {
    return false
  }

  const { picWidth, picHeight } = props.picture
  const minSize = 512
  const maxSize = 4096

  // 检查尺寸范围
  if (picWidth < minSize || picHeight < minSize || picWidth > maxSize || picHeight > maxSize) {
    return false
  }

  return true
})


const handleGenerate =async ()  =>{
  if (!props.picture) {
    message.error(localeStore.ll('Upload an image first', '请先上传图片'))
    return
  }

  // 检查图片尺寸
  const { picWidth, picHeight } = props.picture

  if (!picWidth || !picHeight) {
    message.error(localeStore.ll('Unable to read the image dimensions', '无法获取图片尺寸信息'))
    console.error('图片尺寸信息缺失:', { picWidth, picHeight })
    return
  }

  // 尺寸校验（阿里云 DashScope 扩图服务强制要求宽高均在 512-4096px）
  if (picWidth < 512 || picHeight < 512 || picWidth > 4096 || picHeight > 4096) {
    message.error(localeStore.ll('Unsupported size. Width and height must be between 512px and 4096px.', '图片尺寸不符合要求，宽高均需在 512px 到 4096px 之间。') + ` ${picWidth}×${picHeight}px`)
    return
  }

  loading.value = true

  try {
    // 准备API请求参数
    const requestParams = {
      pictureId: props.picture.id,
      //需要设置的扩图参数
      parameters:{
        n: 1,
        watermark: false
      }
    }

    // 调用文件上传API
    const res = await createPictureOutPaintingTaskUsingPost(requestParams)

    // 处理API响应：状态码为0且data存在时视为成功
    if (res.data.code === 0 && res.data.data) {
      message.success(localeStore.ll('The image is being expanded. Keep this window open while it finishes.', '图片正在扩图，请耐心等待，不要退出界面'))
      taskId.value = res.data.data.output?.taskId
      //开启轮询
      startPolling()
    } else {
      message.error(localeStore.ll('Image expansion failed: ', '图片扩图失败：') + (res.data.message || localeStore.ll('Unknown error', '未知错误')))
      loading.value = false
    }
  } catch (error) {
    const errMsg = (error as any)?.response?.data?.message || (error as any)?.message || localeStore.ll('Check the network and try again.', '请检查网络连接或稍后重试')
    message.error(localeStore.ll('Unable to create the expansion task: ', '创建扩图任务失败：') + errMsg)
    loading.value = false
  }
}

// 轮询定时器
let pollingTimer: number | null = null

// 清理轮询定时器
const clearPolling = () => {
  if (pollingTimer) {
    clearInterval(pollingTimer)
    pollingTimer = null
    taskId.value = undefined
  }
}

// 开始轮询
const startPolling = () => {
  if (!taskId.value) return

  pollingTimer = setInterval(async () => {
    try {
      // 调用文件上传API
      const res = await getPictureOutPaintingTaskUsingGet({
        taskId: taskId.value,
      })

      // 处理API响应：状态码为0且data存在时视为成功
      if (res.data.code === 0 && res.data.data) {
        const taskResult = res.data.data.output

        if (taskResult?.taskStatus === 'SUCCEEDED') {
          message.success(localeStore.ll('Image expanded', '图片扩图成功'))
          generatedImageUrl.value = taskResult.outputImageUrl
          loading.value = false
          //清理轮询
          clearPolling()
        } else if (taskResult?.taskStatus === 'FAILED') {
          // 构建详细的错误信息，包含错误代码和消息
          let errorMsg = localeStore.ll('Unknown error', '未知错误')
          if (taskResult?.code && taskResult?.message) {
            errorMsg = `${taskResult.code}: ${taskResult.message}`
          } else if (taskResult?.message) {
            errorMsg = taskResult.message
          } else if (res.data.message) {
            errorMsg = res.data.message
          }

          console.error('扩图任务失败:', taskResult)
          message.error(localeStore.ll('Image expansion failed: ', '图片扩图失败：') + errorMsg)
          loading.value = false
          //清理轮询
          clearPolling()
        }
        // 如果状态是RUNNING或其他状态，继续轮询
      } else {
        message.error(localeStore.ll('Unable to read task status: ', '获取任务状态失败：') + (res.data.message || localeStore.ll('Unknown error', '未知错误')))
        loading.value = false
        clearPolling()
      }
    }
    catch (error) {
      message.error(localeStore.ll('Image expansion polling failed: ', '轮询图片扩图失败：') + (error || localeStore.ll('Unknown error', '未知错误')))
      loading.value = false
      //清理轮询
      clearPolling()
    }
}, 3000) // 每隔 3 秒轮询一次
}

// 清理定时器，避免内存泄漏
onUnmounted(() => {
  clearPolling()
})


const uploadLoading = ref<boolean>(false)

const handleApply = async () => {
  uploadLoading.value = true
  try {
    const params: API.PictureUploadRequest = {
      url: generatedImageUrl.value
    }
    if (props.picture) {
      params.id = props.picture.id
    }
    const res = await uploadPictureByUrlUsingPost(params)
    if (res.data.code === 0 && res.data.data) {
      message.success(localeStore.ll('Image applied', '图片上传成功'))
      // 将上传成功的图片信息传递给父组件
      props.onSuccess?.(res.data.data)
      // 关闭弹窗
      closeModal()
    } else {
      message.error(localeStore.ll('Unable to apply the image: ', '图片上传失败：') + res.data.message)
    }
  } catch (error) {
    message.error(localeStore.ll('Unable to apply the image', '图片上传失败'))
  } finally {
    uploadLoading.value = false
  }
}

// 是否可见
const open = ref(false)
// 打开弹窗
const openModal = () => {
  open.value = true
}

// 关闭弹窗
const closeModal = () => {
  open.value = false
}

// 暴露函数给父组件
defineExpose({
  openModal,
})
</script>

<style>
.AIOutPicture {
  text-align: center;
}

.image-container {
  text-align: center;
}

.image-info {
  font-size: 12px;
  color: #666;
  font-weight: normal;
}

.preview-image {
  max-width: 100%;
  max-height: 300px;
  border: 1px solid #d9d9d9;
  border-radius: 6px;
}

.size-tips {
  margin-top: 8px;
  padding: 8px;
  background-color: #f5f5f5;
  border-radius: 4px;
}

.tips-text {
  font-size: 12px;
  color: #666;
  margin-top: 4px;
}

.action-buttons {
  margin-top: 24px;
  text-align: center;
}

.empty-preview {
  height: 200px;
  display: flex;
  align-items: center;
  justify-content: center;
  border: 1px dashed #d9d9d9;
  border-radius: 6px;
}
</style>
