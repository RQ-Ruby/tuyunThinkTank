<template>
  <div class="members-page ty-page ty-container">
    <TyPageHeader
      kicker="Workspace people"
      :title="space.spaceName || '空间成员'"
      description="角色决定成员能查看、上传、编辑或管理哪些内容。成员调整会影响整个空间的协作权限。"
      aside="Members & roles"
    >
      <template #aside><router-link class="back-link" :to="{ path: '/space/' + id }">{{ localeStore.ll('Back to workspace', '返回空间') }} <span>↗</span></router-link></template>
    </TyPageHeader>

    <div class="member-metrics"><div><strong>{{ dataList.length }}</strong><span>成员总数</span></div><div><strong>{{ editorCount }}</strong><span>可编辑</span></div><div><strong>{{ adminCount }}</strong><span>空间管理员</span></div></div>

    <div class="members-layout">
      <section class="roster-panel">
        <div class="panel-heading"><span class="ty-kicker">Member roster</span><h2>{{ localeStore.ll('Member Roster', '成员名单') }}</h2></div>
        <div v-if="dataList.length" class="member-list">
          <div v-for="member in dataList" :key="member.id" class="member-row">
            <img class="member-avatar" :src="member.user?.userAvatar" alt="" />
            <div class="member-copy"><strong>{{ member.user?.userName || '未命名成员' }}</strong><span>{{ member.user?.userAccount || member.user?.userProfile || '图云成员' }}</span></div>
            <a-select v-model:value="member.spaceRole" class="role-select" :options="SPACE_ROLE_OPTIONS" @change="editSpaceRole($event, member)" />
            <span class="joined-date">{{ dayjs(member.createTime).format('YYYY.MM.DD') }}</span>
            <a-popconfirm title="确定移除该成员？" description="移除后，对方将失去此空间对应的访问权限。" @confirm="doDelete(member.id)">
              <button class="remove-button">移除</button>
            </a-popconfirm>
          </div>
        </div>
        <TyEmptyState v-else title="空间还没有其他成员" description="使用右侧表单邀请协作者加入空间。" />
      </section>

      <aside class="invite-panel">
        <span class="ty-kicker">Invite collaborator</span>
        <h2>{{ localeStore.ll('Add Member', '添加成员') }}</h2>
        <p>先输入对方的图云账号，确认账号存在后将其加入当前空间。</p>
        <a-form layout="vertical" :model="formData" @finish="handleSubmit">
          <a-form-item label="用户账号" name="userAccount" :rules="[{ required: true, message: '请输入用户账号' }]">
            <a-input v-model:value="formData.userAccount" placeholder="例如 linxi" />
          </a-form-item>
          <a-form-item label="初始角色">
            <div class="role-options"><button v-for="role in roleCards" :key="role.value" type="button" :class="{ active: formData.spaceRole === role.value }" @click="formData.spaceRole = role.value"><strong>{{ role.label }}</strong><small>{{ role.note }}</small></button></div>
          </a-form-item>
          <button class="invite-submit" type="submit" :disabled="loading">{{ loading ? '添加中…' : '添加成员' }} <span>→</span></button>
        </a-form>
        <div class="role-guide"><span>ROLE GUIDE</span><p>浏览者只读；编辑者可上传与修改；管理员可管理成员与空间设置。</p></div>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import TyEmptyState from '@/components/common/TyEmptyState.vue'
import { SPACE_ROLE_OPTIONS } from '@/constants/space'
import { addSpaceUserUsingPost, deleteSpaceUserUsingPost, editSpaceUserUsingPost, listSpaceUserUsingPost } from '@/api/spaceUserController'
import { searchUserByAccountUsingPost } from '@/api/userController'
import { getSpaceVoByIdUsingGet } from '@/api/spaceController'
import { useLocaleStore } from '@/stores/useLocaleStore'

const props = defineProps<{ id: string }>()
const localeStore = useLocaleStore()
const space = ref<API.SpaceVO>({})
const dataList = ref<API.SpaceUserVO[]>([])
const loading = ref(false)
const formData = reactive<{ userAccount?: string; spaceRole: string }>({ userAccount: undefined, spaceRole: 'editor' })
const editorCount = computed(() => dataList.value.filter((item) => item.spaceRole === 'editor').length)
const adminCount = computed(() => dataList.value.filter((item) => item.spaceRole === 'admin').length)
const roleCards = [
  { value: 'viewer', label: '浏览者', note: '只读访问' },
  { value: 'editor', label: '编辑者', note: '上传与编辑' },
  { value: 'admin', label: '管理员', note: '成员与设置' },
]

const fetchData = async () => {
  const [spaceRes, membersRes] = await Promise.allSettled([
    getSpaceVoByIdUsingGet({ id: String(props.id) }),
    listSpaceUserUsingPost({ spaceId: String(props.id) }),
  ])
  if (spaceRes.status === 'fulfilled' && spaceRes.value.data.code === 0) space.value = spaceRes.value.data.data ?? {}
  if (membersRes.status === 'fulfilled' && membersRes.value.data.code === 0) dataList.value = membersRes.value.data.data ?? []
}

const handleSubmit = async () => {
  if (!formData.userAccount?.trim()) return
  loading.value = true
  try {
    const searchRes = await searchUserByAccountUsingPost({ userAccount: formData.userAccount.trim() })
    if (searchRes.data.code !== 0 || !searchRes.data.data?.id) {
      message.error('未找到该账号对应的用户')
      return
    }
    const res = await addSpaceUserUsingPost({ spaceId: String(props.id), userId: searchRes.data.data.id, spaceRole: formData.spaceRole })
    if (res.data.code === 0) {
      message.success('成员已加入空间')
      formData.userAccount = undefined
      await fetchData()
    } else message.error(res.data.message)
  } catch (error: any) {
    message.error('添加失败：' + (error?.message || '请稍后重试'))
  } finally {
    loading.value = false
  }
}

const editSpaceRole = async (value: string, record: API.SpaceUserVO) => {
  if (!record.id) return
  const res = await editSpaceUserUsingPost({ id: record.id, spaceRole: value })
  if (res.data.code === 0) message.success('角色已更新')
  else {
    message.error(res.data.message)
    await fetchData()
  }
}

const doDelete = async (id?: string) => {
  if (!id) return
  const res = await deleteSpaceUserUsingPost({ id })
  if (res.data.code === 0) {
    message.success('成员已移除')
    await fetchData()
  } else message.error(res.data.message)
}

onMounted(fetchData)
</script>

<style scoped>
.back-link{display:inline-flex;gap:8px;padding-bottom:5px;color:var(--ty-ink);font-size:11px;font-weight:700;border-bottom:1px solid var(--ty-ink)}.member-metrics{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));margin-top:42px;border-top:1px solid var(--ty-line-strong);border-bottom:1px solid var(--ty-line-strong)}.member-metrics>div{display:flex;align-items:baseline;gap:12px;padding:22px;border-right:1px solid var(--ty-line)}.member-metrics>div:last-child{border-right:0}.member-metrics strong{font-size:38px;font-weight:400;letter-spacing:-.05em}.member-metrics span{color:var(--ty-muted);font-size:10px;font-weight:700;letter-spacing:.1em}.members-layout{display:grid;grid-template-columns:minmax(0,1.35fr) minmax(310px,.65fr);gap:74px;margin-top:72px}.panel-heading h2,.invite-panel h2{margin:14px 0 0;font-size:clamp(30px,3vw,46px);font-weight:500;letter-spacing:-.05em}.member-list{margin-top:28px;border-top:1px solid var(--ty-line)}.member-row{display:grid;grid-template-columns:42px minmax(0,1fr) 130px 86px auto;align-items:center;gap:14px;padding:15px 0;border-bottom:1px solid var(--ty-line)}.member-avatar{width:38px;height:38px;border-radius:50%;object-fit:cover;filter:grayscale(.25)}.member-copy{display:flex;min-width:0;flex-direction:column}.member-copy strong{font-size:12px;font-weight:600}.member-copy span{overflow:hidden;color:var(--ty-muted);font-size:9px;text-overflow:ellipsis;white-space:nowrap}.role-select{width:130px}.role-select :deep(.ant-select-selector){height:30px!important;border:0!important;border-bottom:1px solid var(--ty-line)!important;background:transparent!important}.joined-date{color:var(--ty-muted);font-size:9px}.remove-button{padding:0 0 3px;color:var(--ty-danger);font-size:9px;border:0;border-bottom:1px solid rgba(127,63,56,.35);background:transparent;cursor:pointer}.invite-panel{align-self:start;padding:26px;border:1px solid var(--ty-line);background:var(--ty-surface)}.invite-panel>p{margin:12px 0 28px;color:var(--ty-muted);font-size:11px;line-height:1.8}.invite-panel :deep(.ant-form-item){margin-bottom:22px}.role-options{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:6px}.role-options button{padding:10px 8px;text-align:left;border:1px solid var(--ty-line);background:transparent;cursor:pointer}.role-options button.active{border-color:var(--ty-ink);background:var(--ty-paper)}.role-options strong{display:block;font-size:10px;font-weight:600}.role-options small{display:block;margin-top:3px;color:var(--ty-muted);font-size:8px}.invite-submit{display:flex;align-items:center;justify-content:space-between;width:100%;height:48px;padding:0 16px;color:var(--ty-surface);font-size:11px;font-weight:700;border:1px solid var(--ty-ink);background:var(--ty-ink);cursor:pointer}.invite-submit:disabled{opacity:.6}.role-guide{margin-top:24px;padding-top:18px;border-top:1px solid var(--ty-line)}.role-guide span{color:var(--ty-muted-light);font-size:8px;font-weight:700;letter-spacing:.12em}.role-guide p{margin:8px 0 0;color:var(--ty-muted);font-size:9px;line-height:1.7}@media(max-width:1000px){.members-layout{grid-template-columns:1fr;gap:48px}.invite-panel{max-width:560px}}@media(max-width:700px){.member-row{grid-template-columns:38px minmax(0,1fr) auto}.role-select{grid-column:2}.joined-date{display:none}.remove-button{grid-column:3;grid-row:1}.member-metrics{grid-template-columns:1fr}.member-metrics>div{border-right:0;border-bottom:1px solid var(--ty-line)}}
</style>
