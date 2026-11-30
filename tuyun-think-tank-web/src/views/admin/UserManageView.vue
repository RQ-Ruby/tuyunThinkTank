<template>
  <div class="admin-page">
    <TyPageHeader
      kicker="Control room / Identity"
      title="用户与权限"
      description="维护账号身份、公开资料与管理员权限。角色变更会影响后台治理和空间协作范围。"
      :aside="`${total} 个账号`"
    >
      <template #aside>
        <div class="header-actions"><span>最近同步 {{ lastUpdated }}</span><a-button @click="fetchData">刷新名单</a-button></div>
      </template>
    </TyPageHeader>

    <section class="admin-filter-panel">
      <a-form layout="vertical" :model="searchParams" class="admin-filter-grid" @finish="doSearch">
        <a-form-item label="账号">
          <a-input v-model:value="searchParams.userAccount" placeholder="按登录账号搜索" allow-clear />
        </a-form-item>
        <a-form-item label="用户名">
          <a-input v-model:value="searchParams.userName" placeholder="按显示名称搜索" allow-clear />
        </a-form-item>
        <a-form-item label="用户角色">
          <a-select v-model:value="searchParams.userRole" placeholder="全部身份" allow-clear>
            <a-select-option value="">全部身份</a-select-option>
            <a-select-option value="user">普通用户</a-select-option>
            <a-select-option value="admin">管理员</a-select-option>
          </a-select>
        </a-form-item>
        <a-form-item class="filter-action"><a-button type="primary" html-type="submit">搜索用户</a-button></a-form-item>
      </a-form>
    </section>

    <section class="admin-table-panel">
      <div class="table-head"><span>ACCOUNT INDEX</span><small>当前页 {{ dataList.length }} 条 · 共 {{ total }} 条</small></div>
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
              <span class="user-avatar">{{ initialOf(record) }}</span>
              <div><strong>{{ record.userName || '未命名用户' }}</strong><span>@{{ record.userAccount }}</span><small>ID {{ record.id }}</small></div>
            </div>
          </template>
          <template v-else-if="column.key === 'profile'">
            <p class="profile-copy">{{ record.userProfile || '尚未补充公开简介' }}</p>
          </template>
          <template v-else-if="column.key === 'role'">
            <span class="role-text" :class="{ admin: record.userRole === 'admin' }">{{ record.userRole === 'admin' ? '管理员' : '普通用户' }}</span>
          </template>
          <template v-else-if="column.key === 'createTime'">
            <span class="time-text">{{ formatTime(record.createTime) }}</span>
          </template>
          <template v-else-if="column.key === 'updateTime'">
            <span class="time-text">{{ formatTime(record.updateTime) }}</span>
          </template>
          <template v-else-if="column.key === 'action'">
            <div class="row-actions">
              <a-button type="link" @click="doEdit(record.id)">编辑</a-button>
              <a-popconfirm title="确定删除该用户？" description="账号删除后无法继续登录，请先确认没有未完成的空间协作。" @confirm="doDelete(record.id)">
                <a-button type="link" danger>删除</a-button>
              </a-popconfirm>
            </div>
          </template>
        </template>
      </a-table>
    </section>

    <a-modal v-model:open="open" title="编辑用户" ok-text="保存修改" cancel-text="取消" @ok="handleUpdate">
      <a-form :model="updateForm" layout="vertical">
        <a-form-item label="用户名"><a-input v-model:value="updateForm.userName" placeholder="请输入用户名" /></a-form-item>
        <a-form-item label="头像地址"><a-input v-model:value="updateForm.userAvatar" placeholder="https://..." /></a-form-item>
        <a-form-item label="公开简介"><a-textarea v-model:value="updateForm.userProfile" :rows="3" placeholder="描述用户在图库中的职责" /></a-form-item>
        <a-form-item label="用户角色">
          <a-select v-model:value="updateForm.userRole">
            <a-select-option value="user">普通用户</a-select-option>
            <a-select-option value="admin">管理员</a-select-option>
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
import { deleteUserUsingPost, getUserVoByIdUsingGet, listUserVoByPageUsingPost, updateUserUsingPost } from '@/api/userController'

const columns = [
  { title: '用户', key: 'user', width: 280 },
  { title: '公开简介', key: 'profile', width: 300 },
  { title: '角色', key: 'role', width: 100 },
  { title: '创建时间', key: 'createTime', width: 160 },
  { title: '更新时间', key: 'updateTime', width: 160 },
  { title: '操作', key: 'action', width: 120, fixed: 'right' as const },
]

const dataList = ref<API.UserVO[]>([])
const total = ref(0)
const lastUpdated = ref('—')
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
      message.error('用户名单加载失败：' + res.data.message)
    }
  } catch {
    message.error('用户名单接口暂不可用')
  }
}

const paging = computed(() => ({
  current: searchParams.current ?? 1,
  pageSize: searchParams.pageSize ?? 20,
  total: total.value,
  showSizeChanger: true,
  showTotal: (value: number) => `共 ${value} 条`,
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
    message.error('读取用户资料失败')
  }
}

const handleUpdate = async () => {
  if (!updateForm.id) return
  try {
    const res = await updateUserUsingPost(updateForm)
    if (res.data.code === 0) {
      message.success('用户资料已更新')
      open.value = false
      await fetchData()
    } else {
      message.error(res.data.message || '更新失败')
    }
  } catch {
    message.error('更新用户资料失败')
  }
}

const doDelete = async (id: string) => {
  if (!id) return
  try {
    const res = await deleteUserUsingPost({ id })
    if (res.data.code === 0 && res.data.data) {
      message.success('用户已删除')
      await fetchData()
    } else {
      message.error(res.data.message || '删除失败')
    }
  } catch {
    message.error('删除用户失败')
  }
}

onMounted(fetchData)
</script>

<style scoped>
.admin-page{min-height:0}.header-actions{display:flex;align-items:center;gap:14px;color:var(--ty-muted);font-size:10px}.admin-filter-panel{margin-top:34px;padding:22px 0;border-top:1px solid var(--ty-line-strong);border-bottom:1px solid var(--ty-line)}.admin-filter-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr)) minmax(130px,.55fr);align-items:end;gap:18px}.admin-filter-grid :deep(.ant-form-item){margin-bottom:0}.filter-action{display:flex;align-items:end}.filter-action :deep(.ant-btn){width:100%}.admin-table-panel{margin-top:24px}.table-head{display:flex;align-items:center;justify-content:space-between;gap:18px;padding:0 2px 14px;color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.12em}.table-head small{font-size:10px;font-weight:400;letter-spacing:0}.user-cell{display:flex;min-width:230px;align-items:center;gap:12px}.user-avatar{display:grid;width:38px;height:38px;flex:none;color:var(--ty-surface);font-size:12px;font-weight:700;border-radius:50%;background:var(--ty-ink);place-items:center}.user-cell div{display:flex;min-width:0;flex-direction:column}.user-cell strong{font-size:12px;font-weight:600}.user-cell span{color:var(--ty-muted);font-size:10px}.user-cell small{margin-top:2px;color:var(--ty-muted-light);font-size:8px;letter-spacing:.06em}.profile-copy{max-width:300px;margin:0;color:var(--ty-muted);font-size:11px;line-height:1.6}.role-text{padding:3px 8px;color:var(--ty-muted);font-size:9px;border:1px solid var(--ty-line);border-radius:999px;white-space:nowrap}.role-text.admin{color:var(--ty-ink);border-color:var(--ty-line-strong);background:rgba(17,17,15,.04)}.time-text{color:var(--ty-muted);font-size:10px;white-space:nowrap}.row-actions{display:flex;align-items:center;gap:12px}.row-actions :deep(.ant-btn){font-size:10px}@media(max-width:1000px){.admin-filter-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:640px){.header-actions{align-items:flex-start;flex-direction:column;gap:10px}.admin-filter-grid{grid-template-columns:1fr}.table-head{align-items:flex-start;flex-direction:column;gap:4px}.admin-filter-panel{margin-top:24px}}
</style>