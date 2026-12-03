<template>
  <div class="space-form-page ty-page ty-container">
    <header class="form-heading">
      <span class="ty-kicker">{{ isEdit ? 'Workspace settings' : 'New workspace' }}</span>
      <div class="heading-row">
        <div>
          <h1>{{ isEdit ? localeStore.ll('Workspace settings', '空间设置') : isTeamSpace ? localeStore.ll('Create team space', '创建团队空间') : localeStore.ll('Create workspace', '创建视觉空间') }}</h1>
          <p>{{ isEdit ? localeStore.ll('Manage the workspace identity, capacity level and access boundaries.', '管理空间名称、容量级别与访问边界。') : localeStore.ll('Define the workspace boundary for assets, members and review work.', '为素材、成员与审核工作定义清晰的空间边界。') }}</p>
        </div>
        <span class="heading-index">{{ isEdit ? 'WORKSPACE / SETTINGS' : 'WORKSPACE / NEW' }}</span>
      </div>
    </header>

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

          <section class="form-section">
            <div class="section-label"><span>01</span><strong>{{ localeStore.ll('Identity', '基础信息') }}</strong></div>
            <a-form-item :label="localeStore.ll('Workspace name', '空间名称')" name="spaceName" :rules="[{ required: true, message: localeStore.ll('Enter a workspace name', '请输入空间名称') }]">
              <a-input v-model:value="formData.spaceName" :maxlength="30" show-count :placeholder="localeStore.ll('e.g. Brand Visual Archive 2026', '例如：2026 品牌视觉资产')" />
            </a-form-item>
            <div v-if="isEdit" class="fact-grid">
              <div class="fact"><span>{{ localeStore.ll('Owner', '所有者') }}</span><strong>{{ currentSpace.user?.userName || currentSpace.user?.userAccount || '—' }}</strong></div>
              <div class="fact"><span>{{ localeStore.ll('Workspace type', '空间类型') }}</span><strong>{{ spaceTypeText }}</strong></div>
              <div class="fact"><span>{{ localeStore.ll('Created', '创建时间') }}</span><strong>{{ formatDate(currentSpace.createTime) }}</strong></div>
              <div class="fact"><span>{{ localeStore.ll('Workspace ID', '空间 ID') }}</span><strong>{{ currentSpace.id || '—' }}</strong></div>
            </div>
          </section>

          <section class="form-section">
            <div class="section-label"><span>02</span><strong>{{ localeStore.ll('Capacity', '容量设置') }}</strong></div>
            <a-form-item v-if="!isEdit || canManageCapacity" :label="localeStore.ll('Capacity level', '容量级别')">
              <div class="level-grid">
                <button v-for="item in SPACE_LEVEL_OPTIONS" :key="item.value" type="button" :class="{ active: formData.spaceLevel === item.value }" @click="formData.spaceLevel = item.value">
                  <span>{{ localeStore.entity(item.label) }}</span><small>{{ formatLevel(item.value) }}</small>
                </button>
              </div>
            </a-form-item>
            <div v-else class="level-readonly"><span>{{ localeStore.ll('Current level', '当前级别') }}</span><strong>{{ levelName }}</strong><small>{{ formatLevel(Number(formData.spaceLevel ?? 0)) }}</small></div>
            <div v-if="isEdit" class="usage-list">
              <div class="usage-item">
                <div><span>{{ localeStore.ll('Assets', '素材数量') }}</span><strong>{{ currentSpace.totalCount ?? 0 }} / {{ currentSpace.maxCount ?? 0 }}</strong></div>
                <i><b :style="{ width: countPercent + '%', minWidth: countPercent > 0 ? '2px' : '0' }"></b></i><small>{{ formatPercent(countPercent) }}%</small>
              </div>
              <div class="usage-item">
                <div><span>{{ localeStore.ll('Storage', '存储容量') }}</span><strong>{{ formatBytes(currentSpace.totalSize) }} / {{ formatBytes(currentSpace.maxSize) }}</strong></div>
                <i><b :style="{ width: sizePercent + '%', minWidth: sizePercent > 0 ? '2px' : '0' }"></b></i><small>{{ formatPercent(sizePercent) }}%</small>
              </div>
            </div>
          </section>

          <div class="form-actions">
            <button type="button" class="cancel-button" @click="cancel">{{ localeStore.ll('Cancel', '取消') }}</button>
            <button type="submit" class="submit-button" :disabled="loading">{{ loading ? localeStore.ll('Saving…', '保存中…') : isEdit ? localeStore.ll('Save changes', '保存修改') : localeStore.ll('Create workspace', '创建空间') }} <span>→</span></button>
          </div>
        </a-form>
      </div>

      <aside class="form-aside">
        <span class="ty-kicker">Guide</span>
        <div v-for="(note, index) in notes" :key="note.title" class="aside-note">
          <span>{{ String(index + 1).padStart(2, '0') }}</span>
          <div><strong>{{ localeStore.entity(note.title) }}</strong><p>{{ note.text }}</p></div>
        </div>
        <router-link v-if="isEdit && isTeamSpace" class="member-link" :to="{ path: '/spaceUserManage/' + spaceId }">{{ localeStore.ll('Manage members', '管理空间成员') }} ↗</router-link>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import { addSpaceUsingPost, editSpaceUsingPost, getSpaceVoByIdUsingGet } from '@/api/spaceController'
import { SPACE_LEVEL_MAP, SPACE_LEVEL_OPTIONS, SPACE_TYPE_ENUM, SPACE_TYPE_MAP } from '@/constants/space'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { formatSize } from '@/util'

const route = useRoute()
const router = useRouter()
const localeStore = useLocaleStore()
const loginUserStore = useLoginUserStore()
const loading = ref(false)
const currentSpace = ref<API.SpaceVO>({})
const spaceId = computed(() => {
  const raw = Array.isArray(route.params.id) ? route.params.id[0] : route.params.id
  const id = String(raw ?? '')
  return /^\d+$/.test(id) ? id : undefined
})
const isEdit = computed(() => Boolean(spaceId.value))
const isTeamSpace = computed(() => isEdit.value ? Number(currentSpace.value.spaceType) === SPACE_TYPE_ENUM.TEAM : Number(route.query.type) === SPACE_TYPE_ENUM.TEAM)
const canManageCapacity = computed(() => loginUserStore.loginUser.userRole === 'admin')
const formData = reactive<API.SpaceAddRequest>({ spaceName: '', spaceLevel: 0, spaceType: undefined })
const notes = computed(() => [
  {
    title: '用途先于规模',
    text: localeStore.ll('A workspace can serve one brand, one project or a team visual memory.', '空间可以服务一个品牌、一个项目，也可以承载团队长期资产。'),
  },
  {
    title: '权限边界清晰',
    text: localeStore.ll('Team spaces keep viewer, editor and administrator roles separate.', '团队空间将浏览、编辑和管理权限分开管理。'),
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
const formatBytes = (size?: number) => (size ? formatSize(size) : '0 B')
const formatDate = (value?: string) => (value ? dayjs(value).format('YYYY.MM.DD') : '—')
const spaceTypeText = computed(() => localeStore.entity(SPACE_TYPE_MAP[Number(currentSpace.value.spaceType ?? formData.spaceType ?? 0)] || '空间'))
const levelName = computed(() => localeStore.entity(SPACE_LEVEL_MAP[Number(formData.spaceLevel ?? 0)] || '普通版'))
const percent = (used?: number, max?: number) => { if (!max || max <= 0 || !used || used <= 0) return 0; const raw = (Number(used) / Number(max)) * 100; return Math.max(0.1, Math.min(100, Number(raw.toFixed(1)))) }
const formatPercent = (value: number) => value > 0 && value <= 0.1 ? '<0.1' : String(value)
const sizePercent = computed(() => percent(currentSpace.value.totalSize, currentSpace.value.maxSize))
const countPercent = computed(() => percent(currentSpace.value.totalCount, currentSpace.value.maxCount))

const cancel = () => router.back()

const handleSubmit = async () => {
  if (!formData.spaceName?.trim()) {
    message.warning(localeStore.ll('Enter a workspace name', '请输入空间名称'))
    return
  }
  loading.value = true
  try {
    if (isEdit.value && spaceId.value) {
      const res = await editSpaceUsingPost({ id: spaceId.value, spaceName: formData.spaceName.trim(), spaceLevel: formData.spaceLevel })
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
    message.error((isEdit.value ? localeStore.ll('Save failed: ', '保存失败：') : localeStore.ll('Create failed: ', '创建失败：')) + (error?.message || localeStore.ll('Please try again later', '请稍后重试')))
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  if (isEdit.value && spaceId.value) {
    try {
      const res = await getSpaceVoByIdUsingGet({ id: spaceId.value })
      if (res.data.code !== 0 || !res.data.data) throw new Error(res.data.message || localeStore.ll('Workspace not found', '空间不存在'))
      const data = res.data.data
      const canEdit = loginUserStore.loginUser.userRole === 'admin' || String(data.user?.id) === String(loginUserStore.loginUser.id)
      if (!canEdit) {
        message.error(localeStore.ll('You do not have permission to edit this workspace', '你没有编辑该空间的权限'))
        await router.replace('/space/' + spaceId.value)
        return
      }
      currentSpace.value = data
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
.space-form-page{padding-bottom:var(--ty-section-y)}.form-heading{padding-bottom:30px;border-bottom:1px solid var(--ty-line-strong)}.heading-row{display:flex;align-items:flex-end;justify-content:space-between;gap:24px}.form-heading h1{margin:16px 0 10px;font-size:clamp(26px,2.4vw,32px);font-weight:500;letter-spacing:-.035em;line-height:1.15}.form-heading p{max-width:620px;margin:0;color:var(--ty-muted);font-size:12px;line-height:1.75}.heading-index{color:var(--ty-muted-light);font-size:8px;font-weight:700;letter-spacing:.14em;white-space:nowrap}.form-layout{display:grid;grid-template-columns:minmax(0,1fr) minmax(240px,300px);gap:54px;padding-top:32px}.form-main{min-width:0}.type-selector{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px;margin-bottom:26px}.type-selector button{display:grid;grid-template-columns:26px minmax(0,1fr);align-items:start;gap:5px 10px;padding:16px;text-align:left;border:1px solid var(--ty-line);border-radius:8px;background:transparent;cursor:pointer}.type-selector button.active{border-color:var(--ty-ink);background:var(--ty-surface)}.type-selector button>span{grid-row:span 2;color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:9px;font-style:italic}.type-selector strong{font-size:12px;font-weight:600}.type-selector small{color:var(--ty-muted);font-size:10px}.form-section{padding:22px 0 8px;border-top:1px solid var(--ty-line)}.form-section:first-of-type{border-top:0}.section-label{display:flex;align-items:center;gap:10px;margin-bottom:18px}.section-label span{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:10px;font-style:italic}.section-label strong{font-size:12px;font-weight:600}.form-main :deep(.ant-form-item){margin-bottom:22px}.form-main :deep(.ant-form-item-label){padding-bottom:7px}.form-main :deep(.ant-form-item-label > label){color:var(--ty-muted);font-size:11px;font-weight:600}.form-main :deep(.ant-input){height:44px;padding-inline:12px;font-size:14px;border:1px solid var(--ty-line-strong);border-radius:8px;background:var(--ty-surface);box-shadow:none}.form-main :deep(.ant-input:focus){border-color:var(--ty-ink);box-shadow:none}.level-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:8px}.level-grid button{padding:13px;text-align:left;border:1px solid var(--ty-line);border-radius:8px;background:transparent;cursor:pointer}.level-grid button.active{border-color:var(--ty-ink);background:var(--ty-surface)}.level-grid span{display:block;font-size:11px;font-weight:600}.level-grid small{display:block;margin-top:4px;color:var(--ty-muted);font-size:9px}.level-readonly{display:flex;align-items:center;gap:12px;padding:12px;border:1px solid var(--ty-line);border-radius:8px;background:var(--ty-surface)}.level-readonly span,.level-readonly small{color:var(--ty-muted);font-size:10px}.level-readonly strong{font-size:12px}.level-readonly small{margin-left:auto}.fact-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:1px;border:1px solid var(--ty-line);background:var(--ty-line)}.fact{padding:13px 14px;background:var(--ty-surface)}.fact span{display:block;color:var(--ty-muted);font-size:9px}.fact strong{display:block;margin-top:6px;overflow:hidden;color:var(--ty-ink-soft);font-size:11px;font-weight:600;text-overflow:ellipsis;white-space:nowrap}.usage-list{display:flex;flex-direction:column;gap:14px;margin-top:18px}.usage-item{display:grid;grid-template-columns:1fr 44px;align-items:center;gap:7px 16px}.usage-item>div{display:flex;align-items:baseline;justify-content:space-between;grid-column:1/2;gap:12px}.usage-item span{color:var(--ty-muted);font-size:10px}.usage-item strong{color:var(--ty-ink-soft);font-size:10px;font-weight:600}.usage-item i{height:6px;overflow:hidden;grid-column:1/2;border-radius:999px;background:var(--ty-paper-deep)}.usage-item i b{display:block;height:6px;border-radius:999px;background:var(--ty-ink)}.usage-item small{grid-column:2;grid-row:1/3;text-align:right;color:var(--ty-muted);font-size:10px}.form-actions{display:flex;justify-content:space-between;gap:20px;margin-top:18px;padding-top:22px;border-top:1px solid var(--ty-line)}.cancel-button,.submit-button{padding:0 0 7px;font-size:11px;font-weight:700;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.submit-button{display:inline-flex;gap:12px;color:var(--ty-ink);border-color:var(--ty-ink)}.submit-button:disabled{opacity:.55;cursor:wait}.submit-button span{font-size:16px;font-weight:400}.form-aside{align-self:start;padding-top:2px}.aside-note{display:grid;grid-template-columns:28px 1fr;gap:10px;padding:16px 0;border-bottom:1px solid var(--ty-line)}.aside-note>span{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:9px;font-style:italic}.aside-note strong{font-size:11px;font-weight:600}.aside-note p{margin:5px 0 0;color:var(--ty-muted);font-size:10px;line-height:1.65}.member-link{display:inline-block;margin-top:20px;padding-bottom:4px;color:var(--ty-ink);font-size:10px;font-weight:700;border-bottom:1px solid var(--ty-ink)}@media(max-width:900px){.form-layout{grid-template-columns:1fr;gap:40px}.form-aside{max-width:560px}}@media(max-width:600px){.heading-row{align-items:flex-start;flex-direction:column;gap:8px}.form-heading h1{font-size:26px}.type-selector,.level-grid,.fact-grid{grid-template-columns:1fr}}
</style>
