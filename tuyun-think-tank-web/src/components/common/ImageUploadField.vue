<template>
  <div class="image-upload-field" :class="[shape, { compact }]">
    <div class="image-preview" :class="{ empty: !previewUrl || previewFailed }">
      <img v-if="previewUrl && !previewFailed" :src="previewUrl" alt="" @error="previewFailed = true" />
      <span v-else>{{ modelValue ? '图片不可用' : '暂无图片' }}</span>
    </div>
    <div class="image-upload-copy">
      <div class="image-upload-actions">
        <button type="button" class="choose-image" :disabled="uploading" @click="chooseFile">
          {{ uploading ? localeStore.ll('Uploading…', '上传中…') : localeStore.ll('Choose image', '选择图片') }}
        </button>
        <button v-if="modelValue" type="button" class="remove-image" :disabled="uploading" @click="emit('update:modelValue', '')">
          {{ localeStore.ll('Remove', '移除') }}
        </button>
      </div>
      <small>{{ localeStore.ll('JPG, PNG or WebP · up to 20 MB', '支持 JPG、PNG、WebP，文件不超过 20 MB') }}</small>
    </div>
    <input ref="fileInput" class="file-input" style="display:none" type="file" accept="image/jpeg,image/png,image/webp" @change="onFileChange" />
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { message } from 'ant-design-vue'
import { uploadImageUsingPost } from '@/api/fileController'
import { useLocaleStore } from '@/stores/useLocaleStore'

const props = withDefaults(defineProps<{
  modelValue?: string
  folder?: 'avatar' | 'space-cover'
  shape?: 'round' | 'square' | 'wide'
  compact?: boolean
}>(), {
  modelValue: '',
  folder: 'avatar',
  shape: 'round',
  compact: false,
})
const emit = defineEmits<{ (event: 'update:modelValue', value: string): void; (event: 'uploaded', value: string): void }>()
const localeStore = useLocaleStore()
const fileInput = ref<HTMLInputElement>()
const uploading = ref(false)
const previewFailed = ref(false)
const previewUrl = computed(() => props.modelValue?.trim() || '')

watch(() => props.modelValue, () => { previewFailed.value = false })

const chooseFile = () => fileInput.value?.click()

const onFileChange = async (event: Event) => {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  if (!file.type.startsWith('image/')) {
    message.warning(localeStore.ll('Please choose an image file', '请选择图片文件'))
    input.value = ''
    return
  }
  if (file.size > 20 * 1024 * 1024) {
    message.warning(localeStore.ll('Images must be 20 MB or smaller', '图片不能超过 20 MB'))
    input.value = ''
    return
  }
  uploading.value = true
  try {
    const res = await uploadImageUsingPost(file, props.folder)
    if (res.data.code === 0 && res.data.data) {
      emit('update:modelValue', res.data.data)
      emit('uploaded', res.data.data)
      message.success(localeStore.ll('Image uploaded', '图片已上传'))
    } else {
      message.error(res.data.message || localeStore.ll('Upload failed', '上传失败'))
    }
  } catch (error: any) {
    message.error(error?.message || localeStore.ll('Upload service is unavailable', '上传服务暂不可用'))
  } finally {
    uploading.value = false
    input.value = ''
  }
}
</script>

<style scoped>
.image-upload-field{display:flex;align-items:center;gap:14px;min-width:0}.image-preview{display:grid;width:58px;height:58px;flex:none;overflow:hidden;place-items:center;color:var(--ty-muted);font-size:10px;border:1px solid var(--ty-line-strong);border-radius:50%;background:var(--ty-paper-deep)}.image-preview img{width:100%;height:100%;object-fit:cover}.image-preview.empty{border-style:dashed}.image-upload-copy{display:flex;min-width:0;flex-direction:column;gap:7px}.image-upload-actions{display:flex;align-items:center;gap:10px}.choose-image,.remove-image{padding:0 0 3px;color:var(--ty-ink);font-size:11px;font-weight:600;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.choose-image:disabled,.remove-image:disabled{opacity:.5;cursor:wait}.remove-image{color:var(--ty-muted);border-bottom-color:var(--ty-line)}.image-upload-copy small{color:var(--ty-muted);font-size:9px;line-height:1.5}.file-input{display:none}.image-upload-field.wide{align-items:flex-end}.image-upload-field.wide .image-preview{width:100%;max-width:340px;height:112px;border-radius:8px}.image-upload-field.square .image-preview{border-radius:8px}.image-upload-field.compact{gap:10px}.image-upload-field.compact .image-preview{width:46px;height:46px}.image-upload-field.compact .image-upload-copy small{display:none}
</style>
