<template>
  <div class="studio-page ty-page ty-container">
    <TyPageHeader
      kicker="Asset studio"
      :title="route.query?.id ? localeStore.ll('Edit asset', '编辑素材') : localeStore.ll('Asset studio', '素材创作台')"
      :description="route.query?.id ? localeStore.ll('Update metadata, visual revision and publishing state. Submissions enter the approval flow.', '更新素材元数据、画面版本与发布状态。提交后会进入审批流程。') : localeStore.ll('Upload a visual asset, add searchable metadata, then save a draft or submit it for review.', '上传一张视觉素材，补充可检索的元数据，再决定保存为草稿或提交审核。')"
      :aside="spaceId ? localeStore.ll('Target space ', '目标空间 ') + (space?.spaceName || spaceId) : localeStore.ll('Public archive', '公共图库')"
    >
      <template #aside><router-link v-if="spaceId" class="target-space-link" :to="{ path: '/space/' + spaceId }">{{ space?.spaceName || localeStore.ll('Back to target space', '返回目标空间') }} ↗</router-link></template>
    </TyPageHeader>

    <section v-if="!picture" class="upload-workbench">
      <div class="upload-intro">
        <span class="big-index">01</span>
        <div><span class="ty-kicker">{{ localeStore.ll('Source', '来源') }}</span><h2>{{ localeStore.ll('Choose a source', '选择素材来源') }}</h2><p>{{ localeStore.ll('Upload a local file or use a web image. Nothing is published until metadata and review are complete.', '支持本地文件与网络图片。上传后先预览和补充信息，不会直接发布到公共图库。') }}</p></div>
      </div>
      <div class="upload-method">
        <div class="method-tabs"><button :class="{ active: uploadType === 'file' }" @click="uploadType = 'file'">{{ localeStore.ll('Local file', '本地文件') }}</button><button :class="{ active: uploadType === 'url' }" @click="uploadType = 'url'">{{ localeStore.ll('Web URL', '网络 URL') }}</button></div>
        <div class="upload-stage">
          <PictureUpload v-if="uploadType === 'file'" :picture="picture" :onSuccess="onSuccess" :spaceId="spaceId" />
          <UrlPictureUpload v-else :picture="picture" :onSuccess="onSuccess" :spaceId="spaceId" />
        </div>
        <div class="upload-guidance"><span>JPG / PNG / WEBP</span><span>{{ localeStore.ll('Up to 20 MB per file', '单文件不超过 20 MB') }}</span><span>{{ localeStore.ll('Edit metadata after upload', '上传后进入元数据编辑') }}</span></div>
      </div>
      <div class="upload-side-notes">
        <div><span>02</span><strong>{{ localeStore.ll('Add searchable context', '补充内容语义') }}</strong><p>{{ localeStore.ll('Titles, descriptions, categories and tags determine whether an asset can be found.', '标题、简介、分类与标签决定素材能否被准确检索。') }}</p></div>
        <div><span>03</span><strong>{{ localeStore.ll('Choose the publishing path', '决定发布范围') }}</strong><p>{{ localeStore.ll('Save a draft or submit it for public review.', '可保存为草稿，也可以提交公共图库审核。') }}</p></div>
      </div>
    </section>

    <section v-else class="editor-workbench">
      <div class="preview-column">
        <div class="preview-topline">
          <span>{{ localeStore.entity(pictureStatus) }}</span>
          <div><button v-if="canEditPicture" @click="doEditPicture">{{ localeStore.ll('Crop & rotate', '裁剪与旋转') }}</button><button v-if="canEditPicture" @click="doImageOut">{{ localeStore.ll('AI expand', 'AI 扩图') }}</button></div>
        </div>
        <div class="preview-surface">
          <img :src="picture.url" :alt="picture.name || localeStore.ll('Asset preview', '素材预览')" />
          <span class="preview-code">{{ picture.picFormat?.toUpperCase() || 'IMAGE' }} / {{ picture.picWidth || '—' }} × {{ picture.picHeight || '—' }}</span>
        </div>
        <div class="preview-facts">
          <div><span>FILE SIZE</span><strong>{{ picture.picSize ? formatSize(picture.picSize) : '—' }}</strong></div>
          <div><span>FORMAT</span><strong>{{ picture.picFormat?.toUpperCase() || '—' }}</strong></div>
          <div><span>SPACE</span><strong>{{ space?.spaceName || localeStore.ll('Public archive', '公共图库') }}</strong></div>
        </div>
      </div>

      <aside class="metadata-panel">
        <div class="panel-heading"><div><span class="ty-kicker">Metadata & publishing</span><h2>{{ picture.isDraft === 1 ? localeStore.ll('Complete and submit', '完善并提交') : localeStore.ll('Edit asset', '编辑素材') }}</h2></div><span class="panel-index">02</span></div>
        <div class="ai-action-row">
          <button :disabled="recognizing" @click="handleRecognize"><span>{{ recognizing ? localeStore.ll('Analysing…', '识别中…') : localeStore.ll('Generate description & tags', 'AI 识别简介与标签') }}</span><b>↗</b></button>
          <small>{{ localeStore.ll('Review the result before replacing existing metadata.', '识别结果会先预览，确认后才覆盖现有内容。') }}</small>
        </div>
        <a-form layout="vertical" :model="pictureForm">
          <a-form-item :label="localeStore.ll('Asset name', '素材名称')"><a-input v-model:value="pictureForm.name" :placeholder="localeStore.ll('Give the asset a searchable name', '为素材取一个可检索的名称')" /></a-form-item>
          <a-form-item :label="localeStore.ll('Description', '内容简介')"><a-textarea v-model:value="pictureForm.introduction" :auto-size="{ minRows: 3, maxRows: 7 }" :placeholder="localeStore.ll('Describe the image, use case and visual character', '描述画面、用途和视觉特征')" allow-clear /></a-form-item>
          <div class="form-row">
            <a-form-item :label="localeStore.ll('Category', '分类')"><a-auto-complete v-model:value="pictureForm.category" :placeholder="localeStore.ll('Choose or enter a category', '选择或输入分类')" :options="categoryOptions" allow-clear /></a-form-item>
            <a-form-item :label="localeStore.ll('Tags', '标签')"><a-select v-model:value="pictureForm.tags" mode="tags" :placeholder="localeStore.ll('Press enter to add a tag', '回车添加标签')" :options="tagOptions" allow-clear /></a-form-item>
          </div>
        </a-form>
        <div v-if="picture.reviewMessage" class="review-message"><span>REVIEW NOTE</span><p>{{ picture.reviewMessage }}</p></div>
        <div class="publish-actions">
          <button class="draft-button" :disabled="saving" @click="handleSave(false)">{{ localeStore.ll('Save draft', '保存草稿') }}</button>
          <button class="submit-button" :disabled="saving" @click="handleSave(true)"><span>{{ saving ? localeStore.ll('Saving…', '处理中…') : picture.isDraft === 1 ? localeStore.ll('Submit for review', '提交审核') : localeStore.ll('Save and resubmit', '保存并重新提交') }}</span><b>→</b></button>
        </div>
        <div class="publish-note"><span>{{ localeStore.ll('After submission', '提交后') }}</span><p>{{ localeStore.ll('The system runs a content check and routes the asset to automated approval or human review.', '系统会执行内容安全检测，并根据风险结果进入自动通过或人工复核。') }}</p></div>
      </aside>
    </section>

    <CorpPicture ref="imageCropperRef" :imageUrl="picture?.url" :picture="picture" :spaceId="spaceId" :space="space" :editable="canEditPicture" :onSuccess="onCropSuccess" />
    <AiOutPicture ref="imageOutPictureRef" :picture="picture" :on-success="onImageOutSuccess" />

    <a-modal v-model:open="recognizeModalOpen" :title="localeStore.ll('AI recognition', 'AI 识别结果')" :ok-text="localeStore.ll('Use recognition', '采用识别结果')" :cancel-text="localeStore.ll('Keep current metadata', '保留原内容')" @ok="applyRecognition">
      <a-alert v-if="hasHandwrittenContent" type="warning" show-icon :message="localeStore.ll('This will replace the existing description or tags. Adjust the draft first if needed.', '采用后会覆盖已有简介或标签，你可以先在下方调整候选结果。')" style="margin-bottom:16px" />
      <a-form layout="vertical"><a-form-item :label="localeStore.ll('Description', '简介')"><a-textarea v-model:value="recognizeForm.description" :rows="4" /></a-form-item><a-form-item :label="localeStore.ll('Suggested tags', '候选标签')"><a-select v-model:value="recognizeForm.tags" mode="tags" :placeholder="localeStore.ll('Remove or add tags', '可删除或补充标签')" /></a-form-item></a-form>
    </a-modal>
  </div>
</template>


<script setup lang="ts">
import PictureUpload from '@/components/PictureUpload.vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import { computed, h, onMounted, reactive, ref } from 'vue'
// 正确导入语句应为：
import { useRoute, useRouter } from 'vue-router'
import {
  editPictureUsingPost,
  getPictureVoByIdUsingGet,
  listPictureTagCategoryUsingGet,
  recognizePictureUsingPost,
} from '@/api/pictureController'
import { getSpaceVoByIdUsingGet } from '@/api/spaceController'
import { message } from 'ant-design-vue'
import UrlPictureUpload from '@/components/UrlPictureUpload.vue'
import CorpPicture from '@/components/CorpPicture.vue'
import { EditOutlined } from '@ant-design/icons-vue'
import AiOutPicture from "@/components/AiOutPicture.vue";
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { formatSize } from '@/util'
// 上传方式
const uploadType = ref<string>('file')

// 正确初始化路由实例
const route = useRoute()
const router = useRouter()
const loginUserStore = useLoginUserStore()
const localeStore = useLocaleStore()
// 空间 id
const spaceId = computed<string | undefined>(() => {
  const querySpaceId = route.query?.spaceId
  const rawSpaceId = Array.isArray(querySpaceId) ? querySpaceId[0] : querySpaceId
  const value = String(rawSpaceId ?? picture.value?.spaceId ?? '')
  return /^\d+$/.test(value) ? value : undefined
})

/*
 * 表单数据
 */
const pictureForm = reactive<API.PictureEditRequest>({})

/*
 * 接收父组件传递的图片
 */
const picture = ref<API.PictureVO>()

/*
 * 空间信息
 */
const space = ref<API.SpaceVO>()
const pictureStatus = computed(() => {
  if (!picture.value) return ''
  if (picture.value.isDraft === 1) return localeStore.ll('Draft', '草稿')
  if (picture.value.reviewStatus === 3) return localeStore.ll('Returned', '退回修改')
  if (picture.value.reviewStatus === 2) return localeStore.ll('Rejected', '审核未通过')
  if (picture.value.reviewStatus === 1) return localeStore.ll('Published', '已发布')
  return localeStore.ll('In review', '待审核')
})

const saving = ref(false)
const recognizing = ref(false)
const recognizeModalOpen = ref(false)
const recognizeForm = reactive<{ description: string; tags: string[] }>({
  description: '',
  tags: [],
})

const hasHandwrittenContent = computed(() => {
  return Boolean(pictureForm.introduction?.trim() || pictureForm.tags?.length)
})

const canEditPicture = computed(() => {
  const currentPicture = picture.value
  if (!currentPicture) {
    return false
  }
  if (currentPicture.userId && String(currentPicture.userId) === String(loginUserStore.loginUser.id)) {
    return true
  }
  if (loginUserStore.loginUser.userRole === 'admin') return true
  const permissionList = currentPicture.permissionList ?? space.value?.permissionList ?? []
  return permissionList.includes('picture:edit')
})

// 识别结果先进入独立模态框，只有作者点击采用后才覆盖现有表单
const handleRecognize = async () => {
  if (!canEditPicture.value || !picture.value?.url || recognizing.value) {
    return
  }
  recognizing.value = true
  try {
    const res = await recognizePictureUsingPost({ pictureId: picture.value.id, url: picture.value.url })
    if (res.data.code === 0 && res.data.data) {
      recognizeForm.description = res.data.data.description ?? ''
      recognizeForm.tags = [...(res.data.data.tags ?? [])]
      recognizeModalOpen.value = true
    } else {
      message.error(localeStore.ll('Recognition failed: ', '图片识别失败：') + res.data.message)
    }
  } catch (error: any) {
    message.error(localeStore.ll('Recognition failed: ', '图片识别失败：') + (error?.message || ''))
  } finally {
    recognizing.value = false
  }
}

const applyRecognition = () => {
  pictureForm.introduction = recognizeForm.description
  pictureForm.tags = [...recognizeForm.tags]
  recognizeModalOpen.value = false
  message.success(localeStore.ll('Recognition applied. You can refine it before saving.', '已采用识别结果，可继续修改后保存'))
}
/*
 * 上传成功后返回的图片，以及回显图片名称
 */
// newPicture：这是函数的参数名称（变量名），表示传入的对象。你可以随意命名，例如data、img等。
// API.PictureVO；这是 类型注解**，强制要求newPicture必须是API.PictureVO类型的对象（否则代码会报错）。
const onSuccess = (newPicture: API.PictureVO) => {
  picture.value = newPicture
  pictureForm.name = newPicture.name
  pictureForm.introduction = newPicture.introduction
  pictureForm.category = newPicture.category
  pictureForm.tags = newPicture.tags
}
/**
 * 路由跳转组件
 */
//pictureouter 是一个钩子函数，用于在组件中获取路由对象，管理页面跳转、参数传递等导航功能

// ------图片编辑弹窗引用----------
const imageCropperRef = ref()


// 编辑图片
const doEditPicture = () => {
  if (imageCropperRef.value) {
    imageCropperRef.value.openModal()
  }
}

// 图片编辑成功事件
const onCropSuccess = (newPicture: API.PictureVO) => {
  picture.value = newPicture
  pictureForm.name = pictureForm.name || newPicture.name
}

// -----------图片AI扩图弹窗引用------
const imageOutPictureRef = ref()

// 图片AI扩图
const doImageOut = async () => {
    // 调用AI扩图组件的方法
    imageOutPictureRef.value?.openModal()
}

// 图片AI扩图成功事件
const onImageOutSuccess = (newPicture: API.PictureVO) => {
  picture.value = newPicture
  pictureForm.name = pictureForm.name || newPicture.name
}





/**
 * 提交表单
 * @param values
 */
/**
 * async 关键字：声明异步函数，内部可使用 await 等待异步操作（如API请求）
 * values: any：接收表单数据的参数,any 表示任意类型
 */
const handleSave = async (submitReview: boolean) => {
  if (saving.value) {
    return
  }
  const pictureId = picture.value?.id
  if (!pictureId) {
    return
  }
  if (!canEditPicture.value) {
    message.error(localeStore.ll('You do not have permission to edit this asset', '你没有编辑该素材的权限'))
    return
  }
  if (!pictureForm.name?.trim()) {
    message.warning(localeStore.ll('Enter an asset name', '请填写图片名称'))
    return
  }
  saving.value = true
  try {
    const submissionRequestId = submitReview
      ? (globalThis.crypto?.randomUUID?.() ?? `${Date.now()}-${Math.random()}`)
      : undefined
    const res = await editPictureUsingPost({
      id: pictureId,
      ...pictureForm,
      submitReview,
      submissionRequestId,
    })
    if (res.data.code === 0 && res.data.data) {
      if (submitReview) {
        message.success(picture.value?.isDraft === 1 ? localeStore.ll('Submitted for review', '已提交审核') : localeStore.ll('Saved and resubmitted for review', '已保存并重新提交审核'))
        router.push(`/picture/${pictureId}`)
      } else {
        message.success(localeStore.ll('Draft saved', '草稿已保存'))
        router.push(spaceId.value ? `/space/${spaceId.value}` : '/my_uploads')
      }
    } else {
      message.error(localeStore.ll('Save failed: ', '保存失败：') + res.data.message)
    }
  } catch (error: any) {
    message.error(localeStore.ll('Save failed: ', '保存失败：') + (error?.message || ''))
  } finally {
    saving.value = false
  }
}
interface SelectOption {
  value: string
  label: string
}

const categoryOptions = ref<SelectOption[]>([])
const tagOptions = ref<SelectOption[]>([])

// 获取标签和分类选项
const getTagCategoryOptions = async () => {
  const res = await listPictureTagCategoryUsingGet()
  if (res.data.code === 0 && res.data.data) {
    // 转换成下拉选项组件接受的格式
    //map的作用把数组中的每个元素都按照固定规则转换成新形式，生成一个新数组（原数组不变）。
    tagOptions.value = (res.data.data.tagList ?? []).map((data: string) => {
      return {
        value: data,
        label: data,
      }
    })
    categoryOptions.value = (res.data.data.categoryList ?? []).map((data: string) => {
      return {
        value: data,
        label: data,
      }
    })

  } else {
    message.error(localeStore.ll('Unable to load metadata options: ', '加载选项失败：') + res.data.message)
  }
}
//钩子函数：在组件挂载后执行
onMounted(() => {
  getTagCategoryOptions()
})

// 获取老数据
const getOldPicture = async () => {
  const id = route.query?.id
  if (!id) return
  const routePictureId = String(Array.isArray(id) ? id[0] : id)
  if (!/^\d+$/.test(routePictureId)) {
    message.error(localeStore.ll('Invalid asset ID', '图片 ID 无效'))
    await router.replace('/')
    return
  }
  try {
    const res = await getPictureVoByIdUsingGet({ id: routePictureId })
    if (res.data.code !== 0 || !res.data.data) {
      throw new Error(res.data.message || localeStore.ll('Asset not found', '素材不存在'))
    }
    const data = res.data.data
    picture.value = data
    pictureForm.name = data.name
    pictureForm.introduction = data.introduction
    pictureForm.category = data.category
    pictureForm.tags = data.tags
    await fetchSpace()
    if (!canEditPicture.value) {
      message.error(localeStore.ll('You do not have permission to edit this asset', '你没有编辑该素材的权限'))
      await router.replace('/picture/' + routePictureId)
    }
  } catch (error: any) {
    message.error(error?.response?.data?.message || error?.message || localeStore.ll('Unable to load asset', '素材加载失败'))
    await router.replace('/')
  }
}

// 获取空间信息
const fetchSpace = async () => {
  if (!spaceId.value) return
  try {
    const res = await getSpaceVoByIdUsingGet({ id: spaceId.value })
    if (res.data.code === 0 && res.data.data) {
      space.value = res.data.data
    }
  } catch (error) {
    console.error('空间信息加载失败', error)
  }
}

onMounted(() => {
  void getOldPicture()
  if (!route.query?.id) void fetchSpace()
})

</script>

<style scoped>
.target-space-link{display:inline-flex;padding-bottom:5px;color:var(--ty-ink);font-size:10px;font-weight:700;border-bottom:1px solid var(--ty-ink)}.upload-workbench{display:grid;grid-template-columns:minmax(0,1.35fr) minmax(260px,.65fr);gap:70px;padding-top:52px}.upload-intro{display:grid;grid-template-columns:52px minmax(0,1fr);gap:18px}.big-index{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:11px;font-style:italic}.upload-intro h2{margin:13px 0 8px;font-size:38px;font-weight:500;letter-spacing:-.05em}.upload-intro p{max-width:540px;margin:0;color:var(--ty-muted);font-size:12px;line-height:1.8}.upload-method{grid-column:1;margin-top:36px}.method-tabs{display:flex;gap:24px;padding-bottom:14px;border-bottom:1px solid var(--ty-line-strong)}.method-tabs button{padding:0 0 5px;color:var(--ty-muted);font-size:10px;font-weight:700;border:0;border-bottom:1px solid transparent;background:transparent;cursor:pointer}.method-tabs button.active{color:var(--ty-ink);border-color:var(--ty-ink)}.upload-stage{min-height:360px;padding:22px;margin-top:14px;border:1px solid var(--ty-line);background:var(--ty-surface)}.upload-stage :deep(.ant-upload){width:100%!important;height:310px!important;border:1px dashed var(--ty-line-strong)!important;background:transparent!important}.upload-stage :deep(.ant-upload img){max-height:280px;object-fit:contain}.upload-guidance{display:flex;justify-content:space-between;gap:16px;padding-top:11px;color:var(--ty-muted);font-size:8px;letter-spacing:.08em;text-transform:uppercase}.upload-side-notes{grid-column:2;grid-row:1/3;align-self:start;padding:24px;border:1px solid var(--ty-line);background:var(--ty-surface)}.upload-side-notes>div{padding:18px 0;border-bottom:1px solid var(--ty-line)}.upload-side-notes>div:last-child{border-bottom:0}.upload-side-notes span{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:9px;font-style:italic}.upload-side-notes strong{display:block;margin-top:10px;font-size:14px;font-weight:600}.upload-side-notes p{margin:6px 0 0;color:var(--ty-muted);font-size:10px;line-height:1.7}.editor-workbench{display:grid;grid-template-columns:minmax(0,1.25fr) minmax(360px,.75fr);gap:clamp(36px,5vw,76px);padding-top:44px}.preview-topline{display:flex;justify-content:space-between;gap:20px;padding-bottom:12px;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.08em}.preview-topline div{display:flex;gap:16px}.preview-topline button{padding:0;color:var(--ty-muted);font-size:9px;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.preview-surface{position:relative;display:grid;min-height:600px;background:#e9e9e9;place-items:center}.preview-surface img{display:block;width:100%;max-height:76vh;object-fit:contain}.preview-code{position:absolute;right:14px;bottom:13px;color:rgba(17,17,15,.42);font-size:8px;letter-spacing:.12em}.preview-facts{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));border-top:1px solid var(--ty-line);border-left:1px solid var(--ty-line)}.preview-facts>div{padding:12px;border-right:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.preview-facts span,.review-message span,.publish-note span{color:var(--ty-muted-light);font-size:8px;font-weight:700;letter-spacing:.12em}.preview-facts strong{display:block;overflow:hidden;margin-top:5px;font-size:10px;font-weight:500;text-overflow:ellipsis;white-space:nowrap}.metadata-panel{align-self:start;padding-top:20px}.panel-heading{display:flex;justify-content:space-between;gap:20px;padding-bottom:22px;border-bottom:1px solid var(--ty-line-strong)}.panel-heading h2{margin:12px 0 0;font-size:38px;font-weight:500;letter-spacing:-.05em}.panel-index{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:10px;font-style:italic}.ai-action-row{padding:20px 0;border-bottom:1px solid var(--ty-line)}.ai-action-row>button{display:flex;align-items:center;justify-content:space-between;width:100%;padding:12px;color:var(--ty-ink);font-size:10px;font-weight:700;border:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.ai-action-row small{display:block;margin-top:8px;color:var(--ty-muted);font-size:9px}.metadata-panel :deep(.ant-form){margin-top:24px}.metadata-panel :deep(.ant-form-item){margin-bottom:20px}.metadata-panel :deep(.ant-input),.metadata-panel :deep(.ant-input-affix-wrapper),.metadata-panel :deep(.ant-input-textarea textarea),.metadata-panel :deep(.ant-select-selector){border:0!important;border-bottom:1px solid var(--ty-line-strong)!important;border-radius:0!important;background:transparent!important}.metadata-panel :deep(.ant-input:focus){border-bottom-color:var(--ty-ink)!important}.form-row{display:grid;grid-template-columns:1fr 1.2fr;gap:16px}.review-message{padding:16px;margin-top:4px;border:1px solid var(--ty-line);background:var(--ty-surface-muted)}.review-message p{margin:7px 0 0;color:var(--ty-muted);font-size:10px;line-height:1.7}.publish-actions{display:grid;grid-template-columns:.72fr 1.28fr;gap:8px;margin-top:28px}.publish-actions button{height:50px;font-size:10px;font-weight:700;cursor:pointer}.draft-button{color:var(--ty-ink);border:1px solid var(--ty-line-strong);background:transparent}.submit-button{display:flex;align-items:center;justify-content:space-between;padding:0 16px;color:var(--ty-surface);border:1px solid var(--ty-ink);background:var(--ty-ink)}.submit-button b{font-size:18px;font-weight:400}.publish-note{margin-top:18px;padding-top:14px;border-top:1px solid var(--ty-line)}.publish-note p{margin:7px 0 0;color:var(--ty-muted);font-size:9px;line-height:1.7}@media(max-width:980px){.upload-workbench,.editor-workbench{grid-template-columns:1fr;gap:42px}.upload-side-notes{grid-column:auto;grid-row:auto}.preview-surface{min-height:420px}}@media(max-width:600px){.upload-guidance{flex-direction:column;gap:5px}.form-row{grid-template-columns:1fr}.preview-facts{grid-template-columns:1fr}.publish-actions{grid-template-columns:1fr}.metadata-panel h2{font-size:32px}}
</style>
