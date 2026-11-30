<template>
  <div class="url-upload">
    <span class="url-symbol">URL</span>
    <div class="url-form">
      <input v-model="imageUrl" placeholder="https://example.com/image.jpg" @keyup.enter="handleUpload" />
      <button :disabled="loading" @click="handleUpload">{{ loading ? localeStore.ll('Loading…', '获取中…') : localeStore.ll('Create asset from URL', '从 URL 创建素材') }} <span>→</span></button>
    </div>
    <p>{{ localeStore.ll('The image is read from the URL and saved as a draft. Make sure the source is legal and publicly accessible.', '系统会读取远程图片并保存为素材草稿。请确保图片来源合法且可公开访问。') }}</p>
  </div>
</template>


<script lang="ts" setup>
import { ref } from 'vue';
import { message } from 'ant-design-vue'
import { uploadPictureByUrlUsingPost } from '@/api/pictureController'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { UploadOutlined } from '@ant-design/icons-vue';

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
// 上传图片的url
const imageUrl = ref('')
//状态
const loading = ref<boolean>(false)

/**
 * 上传
 * @param file
 */
const handleUpload = async () => {
  const url = imageUrl.value.trim()
  if (!url) {
    message.warning(localeStore.ll('Enter an image URL', '请输入图片 URL'))
    return
  }
  loading.value = true
  try {
    const params: API.PictureUploadRequest = {
      url,
      id: props.picture?.id,
    }
    if (props.spaceId) {
      params.spaceId = props.spaceId
    }
    // 调用上传API（POST请求）
    const res = await uploadPictureByUrlUsingPost(params)
    // 处理API响应：状态码为0且data存在时视为成功
    if (res.data.code === 0 && res.data.data) {
      message.success(localeStore.ll('Image uploaded', '图片上传成功'))
      // 将上传成功的图片信息传递给父组件
      props.onSuccess?.(res.data.data)
    } else {
      message.error(`上传失败: ${res.data.message}`)
    }
  } catch (error) {
    message.error(localeStore.ll('Image URL request failed', '上传请求异常'))
    console.error(error)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.url-upload{display:flex;min-height:300px;align-items:center;justify-content:center;flex-direction:column}.url-symbol{display:grid;width:54px;height:54px;margin-bottom:28px;color:var(--ty-muted);font-size:9px;font-weight:800;letter-spacing:.1em;border:1px solid var(--ty-line-strong);border-radius:50%;place-items:center}.url-form{display:grid;grid-template-columns:minmax(0,1fr) auto;width:min(100%,620px);border-bottom:1px solid var(--ty-line-strong)}.url-form input{height:50px;padding:0;font-size:14px;border:0;background:transparent;outline:0}.url-form button{padding:0 10px;color:var(--ty-ink);font-size:10px;font-weight:700;border:0;background:transparent;cursor:pointer}.url-form button:disabled{opacity:.55}.url-upload>p{width:min(100%,620px);margin:14px 0 0;color:var(--ty-muted);font-size:9px;line-height:1.7}
</style>
