<template>
  <div id="addPicturePage">
    <div v-if="picture" class="edit-bar">

      <CorpPicture
        ref="imageCropperRef"
        :imageUrl="picture?.url"
        :picture="picture"
        :spaceId="spaceId"
        :space="space"
        :editable="canEditPicture"
        :onSuccess="onCropSuccess"
      />
    </div>


    <h2 style="margin-bottom: 16px">
      {{ route.query?.id ? '修改图片' : '创建图片' }}
    </h2>
    <a-typography-paragraph v-if="spaceId" type="secondary">
      保存至空间：<a :href="`/space/${spaceId}`" target="_blank">{{ spaceId }}</a>
    </a-typography-paragraph>

    <!-- 选择上传方式 -->
    <a-tabs v-model:activeKey="uploadType"
    >>
      <a-tab-pane key="file" tab="文件上传">
        <PictureUpload :picture="picture" :onSuccess="onSuccess" :spaceId="spaceId" />
      </a-tab-pane>
      <a-tab-pane key="url" tab="URL 上传" force-render>
        <UrlPictureUpload :picture="picture" :onSuccess="onSuccess" :spaceId="spaceId" />
      </a-tab-pane>
    </a-tabs>
<!--图片编辑   -->
    <a-space v-if="picture" style="margin-bottom: 16px">
      <a-tag v-if="picture.isDraft === 1" color="orange">草稿</a-tag>
      <a-tag v-else-if="picture.reviewStatus === 0" color="orange">待审核</a-tag>
      <a-tag v-else-if="picture.reviewStatus === 1" color="green">已通过</a-tag>
      <a-tag v-else-if="picture.reviewStatus === 2" color="red">已拒绝</a-tag>
      <a-tag v-else-if="picture.reviewStatus === 3" color="volcano">退回修改</a-tag>
      <span v-if="picture.reviewMessage" class="review-message">{{ picture.reviewMessage }}</span>
    </a-space>
    <a-button v-if="canEditPicture" :icon="h(EditOutlined)" @click="doEditPicture">编辑图片</a-button>
<!--AI扩图    -->
    <AiOutPicture ref="imageOutPictureRef" :picture="picture" :on-success="onImageOutSuccess" />
    <a-button v-if="canEditPicture" type="primary" @click="doImageOut">AI扩图</a-button>
    <a-form layout="vertical" v-if="picture" :model="pictureForm">
<!--      name属性用于标识表单元素的名称，在提交表单时会被提交到服务器-->
      <a-form-item>
        <a-space>
          <a-button :loading="recognizing" @click="handleRecognize">识别图片</a-button>
          <span class="recognize-hint">一次生成简介和候选标签，结果确认后再写入表单</span>
        </a-space>
      </a-form-item>
      <a-form-item label="名称" name="name">
        <a-input v-model:value="pictureForm.name" placeholder="请输入名称" />
      </a-form-item>
      <a-form-item label="简介" name="introduction">
        <a-textarea
          v-model:value="pictureForm.introduction"
          placeholder="请输入简介"
          :auto-size="{ minRows: 3, maxRows: 6 }"
          allowClear
        />
      </a-form-item>
      <a-form-item label="分类" name="category">
        <a-auto-complete v-model:value="pictureForm.category"
                         placeholder="请输入分类"
                         :options="categoryOptions"
                         allowClear />
      </a-form-item>
      <a-form-item label="标签" name="tags">
        <a-select
          v-model:value="pictureForm.tags"
        mode="tags"
        placeholder="请输入标签"
        :options="tagOptions"
        allowClear
        />
      </a-form-item>
      <a-form-item>
        <a-space style="width: 100%">
          <a-button style="min-width: 140px" @click="handleSave(false)">保存草稿</a-button>
          <a-button type="primary" style="min-width: 140px" :loading="saving" @click="handleSave(true)">
            {{ picture.isDraft === 1 ? '提交审核' : '保存并重新提交' }}
          </a-button>
        </a-space>
      </a-form-item>
    </a-form>

    <a-modal
      v-model:open="recognizeModalOpen"
      title="AI 识别结果"
      ok-text="采用识别结果"
      cancel-text="保留原内容"
      @ok="applyRecognition"
    >
      <a-alert
        v-if="hasHandwrittenContent"
        type="warning"
        show-icon
        message="当前已有手写简介或标签，采用后会覆盖；你可以先在下方修改候选结果。"
        style="margin-bottom: 16px"
      />
      <a-form layout="vertical">
        <a-form-item label="简介">
          <a-textarea v-model:value="recognizeForm.description" :rows="3" />
        </a-form-item>
        <a-form-item label="候选标签">
          <a-select v-model:value="recognizeForm.tags" mode="tags" placeholder="可删除或补充标签" />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import PictureUpload from '@/components/PictureUpload.vue'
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
// 上传方式
const uploadType = ref<string>('file')

// 正确初始化路由实例
const route = useRoute()
const router = useRouter()
const loginUserStore = useLoginUserStore()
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
  if (currentPicture.userId && currentPicture.userId === loginUserStore.loginUser.id) {
    return true
  }
  const permissionList = currentPicture.permissionList ?? space.value?.permissionList ?? []
  return permissionList.includes('picture:edit')
})

// 识别结果先进入独立模态框，只有作者点击采用后才覆盖现有表单
const handleRecognize = async () => {
  if (!picture.value?.url || recognizing.value) {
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
      message.error('图片识别失败：' + res.data.message)
    }
  } catch (error: any) {
    message.error('图片识别失败：' + error.message)
  } finally {
    recognizing.value = false
  }
}

const applyRecognition = () => {
  pictureForm.introduction = recognizeForm.description
  pictureForm.tags = [...recognizeForm.tags]
  recognizeModalOpen.value = false
  message.success('已采用识别结果，可继续修改后保存')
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
  if (!pictureForm.name?.trim()) {
    message.warning('请填写图片名称')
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
        message.success(picture.value?.isDraft === 1 ? '已提交审核' : '已保存并重新提交审核')
        router.push(`/picture/${pictureId}`)
      } else {
        message.success('草稿已保存')
        router.push(spaceId.value ? `/space/${spaceId.value}` : '/my_uploads')
      }
    } else {
      message.error('保存失败：' + res.data.message)
    }
  } catch (error: any) {
    message.error('保存失败：' + error.message)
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
    message.error('加载选项失败' + res.data.message)
  }
}
//钩子函数：在组件挂载后执行
onMounted(() => {
  //在页面加载时获取标签和分类选项
  getTagCategoryOptions()
})

// 获取老数据
const getOldPicture = async () => {
  // 获取数据
  const id = route.query?.id
  if (id) {
    const routePictureId = String(Array.isArray(id) ? id[0] : id)
    if (!/^\d+$/.test(routePictureId)) {
      message.error('图片 ID 无效')
      return
    }
    const res = await getPictureVoByIdUsingGet({
      id: routePictureId,
    })
    if (res.data.code === 0 && res.data.data) {
      const data = res.data.data
      picture.value = data
      pictureForm.name = data.name
      pictureForm.introduction = data.introduction
      pictureForm.category = data.category
      pictureForm.tags = data.tags
      await fetchSpace()
    }
  }
}

// 获取空间信息
const fetchSpace = async () => {
  // 获取数据
  if (spaceId.value) {
    const res = await getSpaceVoByIdUsingGet({
      id: spaceId.value,
    })
    if (res.data.code === 0 && res.data.data) {
      space.value = res.data.data
    }
  }
}

onMounted(() => {
  getOldPicture()
  fetchSpace()
})

</script>

<style scoped>

#addPicturePage {
  background: linear-gradient(145deg, #e0f2f1 0%, #b2dfdb 100%) url('data:image/svg+xml;utf8,<svg width="100" height="100" xmlns="http://www.w3.org/2000/svg"><rect width="100%" height="100%" fill="none" stroke="%23b2dfdb" stroke-width="2" stroke-dasharray="4 6" /></svg>');
  border: 2px solid #8ab7b5;
  border-radius: 12px;
  box-shadow: 0 8px 24px rgba(42,121,121,0.15);
  padding: 24px 32px;
}

h2 {
  font-family: '华文篆书', 'ZCOOL XiaoWei', serif;
  background: linear-gradient(to right, #2a7979, #3a9e8d);
  -webkit-background-clip: text;
  color: transparent;
  text-shadow: 1px 1px 2px rgba(0,0,0,0.1);
}

.recognize-hint {
  color: #7d899c;
  font-size: 12px;
}

#addPicturePage {
  max-width: 720px;
  margin: 0 auto;
}
</style>
