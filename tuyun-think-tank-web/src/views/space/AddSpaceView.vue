<template>
  <div class="space-form-page ty-page ty-container">
    <div class="form-heading">
      <span class="ty-kicker">{{ isEdit ? 'Workspace settings' : 'New workspace' }}</span>
      <h1>{{ isEdit ? localeStore.ll('Edit Workspace', '编辑空间') : isTeamSpace ? localeStore.ll('Create Team Space', '创建团队空间') : localeStore.ll('Create Workspace', '创建视觉空间') }}</h1>
      <p>{{ isEdit ? localeStore.ll('Adjust the workspace name and base information. Members and roles remain in workspace settings.', '调整空间名称与基础信息。成员和权限仍在空间内单独管理。') : localeStore.ll('A workspace is the boundary for assets, members and review work.', '空间是素材、成员与审核项目的边界。先确定用途，再邀请协作者。') }}</p>
    </div>

    <div class="form-layout">
      <div class="form-main">
        <a-form :model="formData" layout="vertical" @finish="handleSubmit">
          <div v-if="!isEdit" class="type-selector">
            <button type="button" :class="{ active: formData.spaceType === 0 }" @click="formData.spaceType = 0">
              <span>01</span><strong>{{ localeStore.ll('Personal space', '个人空间') }}</strong><small>{{ localeStore.ll('Private files and curation', '私人素材与个人策展') }}</small>
            </button>
            <button type="button" :class="{ active: formData.spaceType === 1 }" @click="formData.spaceType = 1">
              <span>02</span><strong>{{ localeStore.ll('Team space', '团队空间') }}</strong><small>{{ localeStore.ll('Members, roles and review', '成员协作、权限与审核') }}</small>
            </button>
          </div>

          <a-form-item :label="localeStore.ll('Workspace name', '空间名称')" name="spaceName" :rules="[{ required: true, message: localeStore.ll('Enter a workspace name', '请输入空间名称') }]">
            <a-input v-model:value="formData.spaceName" size="large" :placeholder="localeStore.ll('e.g. Brand Visual Archive 2026', '例如：2026 品牌视觉资产')" />
          </a-form-item>

          <a-form-item v-if="!isEdit" :label="localeStore.ll('Capacity', '容量级别')">
            <div class="level-grid">
              <button v-for="item in SPACE_LEVEL_OPTIONS" :key="item.value" type="button" :class="{ active: formData.spaceLevel === item.value }" @click="formData.spaceLevel = item.value">
                <span>{{ localeStore.entity(item.label) }}</span><small>{{ formatLevel(item.value) }}</small>
              </button>
            </div>
          </a-form-item>

          <div class="form-actions">
            <button type="button" class="cancel-button" @click="cancel">{{ localeStore.ll('Cancel', '取消') }}</button>
            <button type="submit" class="submit-button" :disabled="loading">{{ loading ? localeStore.ll('Saving…', '保存中…') : isEdit ? localeStore.ll('Save changes', '保存修改') : localeStore.ll('Create workspace', '创建空间') }} <span>→</span></button>
          </div>
        </a-form>
      </div>

      <aside class="form-aside">
        <span class="ty-kicker">Notes</span>
        <div v-for="(note, index) in notes" :key="note.title" class="aside-note">
          <span>{{ String(index + 1).padStart(2, '0') }}</span>
          <div><strong>{{ localeStore.entity(note.title) }}</strong><p>{{ note.text }}</p></div>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { addSpaceUsingPost, editSpaceUsingPost, getSpaceVoByIdUsingGet } from '@/api/spaceController'
import { SPACE_LEVEL_OPTIONS, SPACE_TYPE_ENUM } from '@/constants/space'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { formatSize } from '@/util'

const route = useRoute()
const router = useRouter()
const localeStore = useLocaleStore()
const loginUserStore = useLoginUserStore()
const loading = ref(false)
const spaceId = computed(() => {
  const raw = Array.isArray(route.params.id) ? route.params.id[0] : route.params.id
  const id = String(raw ?? '')
  return /^\d+$/.test(id) ? id : undefined
})
const isEdit = computed(() => Boolean(spaceId.value))
const isTeamSpace = computed(() => Number(route.query.type) === SPACE_TYPE_ENUM.TEAM)

const formData = reactive<API.SpaceAddRequest>({ spaceName: '', spaceLevel: 0, spaceType: undefined })
const notes = computed(() => [
  {
    title: '用途先于规模',
    text: localeStore.ll(
      'A workspace can serve one brand, one project, or a team’s long-term visual memory.',
      '空间可以服务一个品牌、一个项目，也可以承载整个团队的长期资产。',
    ),
  },
  {
    title: '权限边界清晰',
    text: localeStore.ll(
      'Personal spaces stay private by default. Team spaces assign viewer, editor and admin roles.',
      '个人空间默认私有；团队空间按浏览者、编辑者和管理员分配权限。',
    ),
  },
  {
    title: '后续可以继续调整',
    text: localeStore.ll(
      'Rename the workspace later, and add or remove collaborators from the members page.',
      '创建后仍可在空间设置中修改名称，并在成员页添加或移除协作者。',
    ),
  },
])

const levelCapacity: Record<number, { size: number; count: number }> = {
  0: { size: 100 * 1024 * 1024, count: 100 },
  1: { size: 1024 * 1024 * 1024, count: 1000 },
  2: { size: 10 * 1024 * 1024 * 1024, count: 10000 },
}

const formatLevel = (value: number) => {
  const item = levelCapacity[value] ?? levelCapacity[0]
  return formatSize(item.size) + ' / ' + item.count + localeStore.ll(' assets', ' 张')
}

const cancel = () => router.back()

const handleSubmit = async () => {
  if (!formData.spaceName?.trim()) {
    message.warning(localeStore.ll('Enter a workspace name', '请输入空间名称'))
    return
  }
  loading.value = true
  try {
    if (isEdit.value && spaceId.value) {
      const res = await editSpaceUsingPost({ id: spaceId.value, spaceName: formData.spaceName.trim() })
      if (res.data.code === 0) {
        message.success(localeStore.ll('Workspace updated', '空间信息已更新'))
        await router.push('/space/' + spaceId.value)
      } else message.error(res.data.message)
      return
    }
    const res = await addSpaceUsingPost(formData)
    if (res.data.code === 0 && res.data.data) {
      message.success(localeStore.ll('Workspace created', '空间已创建'))
      await router.push('/space/' + res.data.data)
    } else message.error(res.data.message)
  } catch (error: any) {
    message.error(
      (isEdit.value ? localeStore.ll('Save failed: ', '保存失败：') : localeStore.ll('Create failed: ', '创建失败：')) +
        (error?.message || localeStore.ll('Please try again later', '请稍后重试')),
    )
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  if (isEdit.value && spaceId.value) {
    try {
      const res = await getSpaceVoByIdUsingGet({ id: spaceId.value })
      if (res.data.code !== 0 || !res.data.data) {
        throw new Error(res.data.message || localeStore.ll('Workspace not found', '空间不存在'))
      }
      const data = res.data.data
      const canEdit = loginUserStore.loginUser.userRole === 'admin' || data.user?.id === loginUserStore.loginUser.id
      if (!canEdit) {
        message.error(localeStore.ll('You do not have permission to edit this workspace', '你没有编辑该空间的权限'))
        await router.replace('/space/' + spaceId.value)
        return
      }
      Object.assign(formData, data)
    } catch (error: any) {
      message.error(error?.message || localeStore.ll('Unable to load workspace', '空间加载失败'))
      await router.replace('/my_space')
    }
  } else {
    formData.spaceType = Number(route.query.type) === SPACE_TYPE_ENUM.TEAM ? SPACE_TYPE_ENUM.TEAM : 0
  }
})
</script>

<style scoped>
.form-heading{padding-bottom:48px;border-bottom:1px solid var(--ty-line-strong)}.form-heading h1{margin:20px 0 16px;font-size:clamp(32px,3.4vw,44px);font-weight:500;letter-spacing:-.035em;line-height:1.08}.form-heading p{max-width:620px;margin:0;color:var(--ty-muted);font-size:14px;line-height:1.9}.form-layout{display:grid;grid-template-columns:minmax(0,1fr) minmax(280px,380px);gap:90px;padding-top:54px}.type-selector{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:12px;margin-bottom:32px}.type-selector button{display:grid;grid-template-columns:30px 1fr;align-items:start;gap:5px 12px;padding:22px;text-align:left;border:1px solid var(--ty-line);background:transparent;cursor:pointer}.type-selector button.active{border-color:var(--ty-ink);background:var(--ty-surface)}.type-selector button>span{grid-row:span 2;color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:10px;font-style:italic}.type-selector strong{font-size:14px;font-weight:600}.type-selector small{color:var(--ty-muted);font-size:10px}.form-main :deep(.ant-form-item){margin-bottom:28px}.form-main :deep(.ant-input){height:54px;padding-inline:0;border:0!important;border-bottom:1px solid var(--ty-line-strong)!important;border-radius:0!important;background:transparent!important;font-size:20px}.form-main :deep(.ant-input:focus){border-bottom-color:var(--ty-ink)!important}.level-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:10px}.level-grid button{padding:16px;text-align:left;border:1px solid var(--ty-line);background:transparent;cursor:pointer}.level-grid button.active{border-color:var(--ty-ink);background:var(--ty-surface)}.level-grid span{display:block;font-size:12px;font-weight:600}.level-grid small{display:block;margin-top:5px;color:var(--ty-muted);font-size:9px}.form-actions{display:flex;justify-content:space-between;gap:20px;margin-top:42px;padding-top:24px;border-top:1px solid var(--ty-line)}.cancel-button,.submit-button{padding:0 0 7px;font-size:11px;font-weight:700;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.submit-button{display:inline-flex;gap:14px;color:var(--ty-ink);border-color:var(--ty-ink)}.submit-button span{font-size:17px;font-weight:400}.form-aside{align-self:start;padding-top:14px}.aside-note{display:grid;grid-template-columns:34px 1fr;gap:12px;padding:20px 0;border-bottom:1px solid var(--ty-line)}.aside-note>span{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:9px;font-style:italic}.aside-note strong{font-size:12px;font-weight:600}.aside-note p{margin:5px 0 0;color:var(--ty-muted);font-size:10px;line-height:1.7}@media(max-width:900px){.form-layout{grid-template-columns:1fr;gap:50px}.form-aside{max-width:520px}}@media(max-width:600px){.type-selector,.level-grid{grid-template-columns:1fr}.form-heading h1{font-size:38px}}
</style>
