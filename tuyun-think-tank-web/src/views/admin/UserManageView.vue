<template>
  <div class="admin-page">
    <TyPageHeader
      kicker="Control room / Identity"
      title="用户与权限"
      description="维护账号身份、公开资料与管理员权限。角色变更会影响后台治理和空间协作范围。"
      :aside="total + ' ' + localeStore.ll('accounts', '个账号')"
    >
      <template #aside>
        <div class="header-actions"><span>{{ localeStore.ll('Last sync ', '最近同步 ') }}{{ lastUpdated }}</span><a-button @click="fetchData">{{ localeStore.ll('Refresh list', '刷新名单') }}</a-button></div>
      </template>
    </TyPageHeader>

    <section class="admin-filter-panel">
      <a-form layout="vertical" :model="searchParams" class="admin-filter-grid" @finish="doSearch">
        <a-form-item :label="localeStore.ll('Account', '账号')">
          <a-input v-model:value="searchParams.userAccount" :placeholder="localeStore.ll('Search by account', '按登录账号搜索')" allow-clear />
        </a-form-item>
        <a-form-item :label="localeStore.ll('Display name', '用户名')">
          <a-input v-model:value="searchParams.userName" :placeholder="localeStore.ll('Search by display name', '按显示名称搜索')" allow-clear />
        </a-form-item>
        <a-form-item :label="localeStore.ll('User role', '用户角色')">
          <a-select v-model:value="searchParams.userRole" :placeholder="localeStore.ll('All roles', '全部身份')" allow-clear>
            <a-select-option value="">{{ localeStore.ll('All roles', '全部身份') }}</a-select-option>
            <a-select-option value="user">{{ localeStore.ll('Member', '普通用户') }}</a-select-option>
            <a-select-option value="admin">{{ localeStore.ll('Administrator', '管理员') }}</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item class="filter-action"><a-button type="primary" html-type="submit">{{ localeStore.ll('Search users', '搜索用户') }}</a-button></a-form-item>
      </a-form>
    </section>

    <section class="admin-table-panel">
      <div class="table-head"><span>ACCOUNT INDEX</span><small>{{ localeStore.ll('Page', '当前页') }} {{ dataList.length }} · {{ localeStore.ll('Total', '共') }} {{ total }}</small></div>
      <a-table
        :columns="columns"
        :data-source="dataList"
        :pagination="paging"
        :scroll="{ x: 920 }"
        row-key="id"
        @change="doTableChange"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'user'">
            <div class="user-cell">
              <span class="user-avatar"><img v-if="record.userAvatar" :src="record.userAvatar" alt="" /><template v-else>{{ initialOf(record) }}</template></span>
              <div><strong>{{ record.userName || localeStore.ll('Unnamed user', '未命名用户') }}</strong><span>@{{ record.userAccount }}</span><small>ID {{ record.id }}</small></div>
            </div>
          </template>
          <template v-else-if="column.key === 'profile'">
            <p class="profile-copy">{{ record.userProfile || localeStore.ll('No public bio yet', '尚未补充公开简介') }}</p>
          </template>
          <template v-else-if="column.key === 'role'">
            <span class="role-text" :class="{ admin: record.userRole === 'admin' }">{{ record.userRole === 'admin' ? localeStore.ll('Administrator', '管理员') : localeStore.ll('Member', '普通用户') }}</span>
          </template>
          <template v-else-if="column.key === 'createTime'">
            <span class="time-text">{{ formatTime(record.createTime) }}</span>
          </template>
          <template v-else-if="column.key === 'updateTime'">
            <span class="time-text">{{ formatTime(record.updateTime) }}</span>
          </template>
          <template v-else-if="column.key === 'action'">
            <div class="row-actions">
              <a-button type="link" @click="doEdit(record.id)">{{ localeStore.ll('Edit', '编辑') }}</a-button>
              <a-popconfirm :title="localeStore.ll('Delete this user?', '确定删除该用户？')" :description="localeStore.ll('The account can no longer sign in. Confirm there are no active workspace collaborations.', '账号删除后无法继续登录，请先确认没有未完成的空间协作。')" :ok-text="localeStore.ll('Delete', '删除')" :cancel-text="localeStore.ll('Cancel', '取消')" @confirm="doDelete(record.id)">
                <a-button type="link" danger :loading="deletingId === record.id">{{ localeStore.ll('Delete', '删除') }}</a-button>
              </a-popconfirm>
            </div>
          </template>
        </template>
      </a-table>
    </section>

    <a-modal v-model:open="open" :width="520" :title="localeStore.ll('Edit user', '编辑用户')" :ok-text="localeStore.ll('Save changes', '保存修改')" :cancel-text="localeStore.ll('Cancel', '取消')" :confirm-loading="updating" @ok="handleUpdate">
      <a-form :model="updateForm" layout="vertical">
        <a-form-item :label="localeStore.ll('Display name', '用户名')"><a-input v-model:value="updateForm.userName" placeholder="请输入用户名" /></a-form-item>
        <a-form-item :label="localeStore.ll('Avatar', '头像')"><ImageUploadField v-model="updateForm.userAvatar" folder="avatar" /></a-form-item>
        <a-form-item :label="localeStore.ll('Public bio', '公开简介')"><a-textarea v-model:value="updateForm.userProfile" :rows="3" :placeholder="localeStore.ll('Describe this member’s role in the archive', '描述用户在图库中的职责')" /></a-form-item>
        <a-form-item :label="localeStore.ll('User role', '用户角色')">
          <a-select v-model:value="updateForm.userRole">
            <a-select-option value="user">{{ localeStore.ll('Member', '普通用户') }}</a-select-option>
            <a-select-option value="admin">{{ localeStore.ll('Administrator', '管理员') }}</a-select-option>
          </a-select>
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import ImageUploadField from '@/components/common/ImageUploadField.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { deleteUserUsingPost, getUserVoByIdUsingGet, listUserVoByPageUsingPost, updateUserUsingPost } from '@/api/userController'

const localeStore = useLocaleStore()
const columns = computed(() => [
  { title: localeStore.ll('User', '用户'), key: 'user', width: 280 },
  { title: localeStore.ll('Public bio', '公开简介'), key: 'profile', width: 300 },
  { title: localeStore.ll('Role', '角色'), key: 'role', width: 100 },
  { title: localeStore.ll('Created', '创建时间'), key: 'createTime', width: 160 },
  { title: localeStore.ll('Updated', '更新时间'), key: 'updateTime', width: 160 },
  { title: localeStore.ll('Actions', '操作'), key: 'action', width: 120, fixed: 'right' as const },
])

const dataList = ref<API.UserVO[]>([])
const total = ref(0)
const lastUpdated = ref('—')
const updating = ref(false)
const deletingId = ref('')
const open = ref(false)
const searchParams = reactive<API.UserQueryRequest>({ current: 1, pageSize: 20, userName: '', userAccount: '', userRole: '' })
const updateForm = reactive<API.UserUpdateRequest>({ id: undefined, userName: '', userRole: 'user', userProfile: '', userAvatar: '' })

const initialOf = (record: API.UserVO) => (record.userName || record.userAccount || 'U').slice(0, 1).toUpperCase()
const formatTime = (value?: string) => (value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '—')

const fetchData = async () => {
  try {
    const res = await listUserVoByPageUsingPost({ ...searchParams })
    if (res.data.code === 0 && res.data.data) {
      dataList.value = res.data.data.records ?? []
      total.value = Number(res.data.data.total ?? 0)
      lastUpdated.value = dayjs().format('MM-DD HH:mm')
    } else {
      message.error(localeStore.ll('Unable to load users: ', '用户名单加载失败：') + res.data.message)
    }
  } catch {
    message.error(localeStore.ll('User service is temporarily unavailable', '用户名单接口暂不可用'))
  }
}

const paging = computed(() => ({
  current: searchParams.current ?? 1,
  pageSize: searchParams.pageSize ?? 20,
  total: total.value,
  showSizeChanger: true,
  showTotal: (value: number) => localeStore.ll('Total ' + value + ' records', '共 ' + value + ' 条'),
}))

const doTableChange = (page: any) => {
  searchParams.current = page.current
  searchParams.pageSize = page.pageSize
  void fetchData()
}

const doSearch = () => {
  searchParams.current = 1
  void fetchData()
}

const doEdit = async (id: string) => {
  try {
    const res = await getUserVoByIdUsingGet({ id })
    if (res.data.code === 0 && res.data.data) {
      Object.assign(updateForm, res.data.data)
      open.value = true
    }
  } catch {
    message.error(localeStore.ll('Unable to read the user profile', '读取用户资料失败'))
  }
}

const handleUpdate = async () => {
  if (!updateForm.id || updating.value) return
  updating.value = true
  try {
    const res = await updateUserUsingPost(updateForm)
    if (res.data.code === 0) {
      message.success(localeStore.ll('User profile updated', '用户资料已更新'))
      open.value = false
      await fetchData()
    } else {
      message.error(res.data.message || localeStore.ll('Update failed', '更新失败'))
    }
  } catch {
    message.error(localeStore.ll('Unable to update the user profile', '更新用户资料失败'))
  } finally {
    updating.value = false
  }
}

const doDelete = async (id: string) => {
  if (!id || deletingId.value) return
  deletingId.value = id
  try {
    const res = await deleteUserUsingPost({ id })
    if (res.data.code === 0) {
      message.success(localeStore.ll('User deleted', '用户已删除'))
      await fetchData()
    } else {
      message.error(res.data.message || localeStore.ll('Delete failed', '删除失败'))
    }
  } catch {
    message.error(localeStore.ll('Unable to delete the user', '删除用户失败'))
  } finally {
    deletingId.value = ''
  }
}

onMounted(fetchData)
</script>

<style scoped>
.admin-page{min-height:0}.header-actions{display:flex;flex-wrap:wrap;align-items:center;justify-content:flex-end;gap:10px;color:var(--ty-muted);font-size:10px}.admin-filter-panel{margin-top:28px;padding:20px;border:1px solid var(--ty-line);border-radius:var(--ty-radius-xs);background:var(--ty-surface)}.admin-filter-grid{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));align-items:end;gap:16px 18px}.admin-filter-grid :deep(.ant-form-item){margin-bottom:0}.filter-action{display:flex;align-items:end}.filter-action :deep(.ant-btn){width:100%}.admin-table-panel{margin-top:24px}.table-head{display:flex;align-items:center;justify-content:space-between;gap:18px;padding:0 2px 14px;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.12em}.table-head small{font-size:10px;font-weight:400;letter-spacing:0}.user-cell{display:flex;min-width:230px;align-items:center;gap:12px}.user-avatar{display:grid;width:38px;height:38px;flex:none;overflow:hidden;color:var(--ty-surface);font-size:12px;font-weight:700;border:1px solid var(--ty-line);border-radius:50%;background:var(--ty-ink);place-items:center}.user-avatar img{width:100%;height:100%;object-fit:cover}.user-cell div{display:flex;min-width:0;flex-direction:column}.user-cell strong{font-size:12px;font-weight:600}.user-cell span{color:var(--ty-muted);font-size:10px}.user-cell small{margin-top:2px;color:var(--ty-muted-light);font-size:8px;letter-spacing:.06em}.profile-copy{max-width:300px;margin:0;color:var(--ty-muted);font-size:11px;line-height:1.6}.role-text{padding:3px 8px;color:var(--ty-muted);font-size:9px;border:1px solid var(--ty-line);border-radius:999px;white-space:nowrap}.role-text.admin{color:var(--ty-ink);border-color:var(--ty-line-strong);background:rgba(17,17,15,.04)}.time-text{color:var(--ty-muted);font-size:10px;white-space:nowrap}.row-actions{display:flex;align-items:center;gap:12px}.row-actions :deep(.ant-btn){font-size:10px}@media(max-width:1000px){.admin-filter-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:640px){.header-actions{align-items:flex-start;flex-direction:column;gap:10px}.admin-filter-grid{grid-template-columns:1fr}.table-head{align-items:flex-start;flex-direction:column;gap:4px}.admin-filter-panel{margin-top:24px}}
</style>
