<template>
  <div class="profile-page ty-page ty-container">
    <AccountNav />
    <TyPageHeader
      kicker="Account overview"
      :title="localeStore.ll('Account Overview', '账户概览')"
      :description="localeStore.ll('Manage your public profile and review recent uploads, saved assets and workspaces from one account surface.', '管理公开资料，查看最近上传、收藏与所属空间。所有个人工作内容都从同一个账户入口进入。')"
      :aside="localeStore.ll('Member since ', '成员自 ') + joinedAt"
    />

    <section class="profile-hero">
      <div class="profile-avatar">
        <img v-if="loginUser.userAvatar" :src="loginUser.userAvatar" alt="" />
        <span v-else>{{ initial }}</span>
      </div>
      <div class="profile-copy">
        <span class="ty-kicker">{{ loginUser.userRole === 'admin' ? 'Administrator' : 'Creator' }}</span>
        <h2>{{ loginUser.userName || localeStore.ll('Unnamed member', '未命名成员') }}</h2>
        <p>{{ loginUser.userProfile || localeStore.ll('No public profile has been added yet.', '还没有填写个人简介。') }}</p>
      </div>
      <div class="profile-account"><span>ACCOUNT</span><strong>{{ loginUser.userAccount }}</strong><small>{{ loginUser.userRole === 'admin' ? localeStore.ll('Admin console access', '可访问管理控制台') : localeStore.ll('Personal and team collaboration', '个人与团队协作权限') }}</small></div>
    </section>

    <TyMetricGrid class="profile-metrics" :items="metrics" />

    <div class="profile-layout">
      <section class="recent-panel">
        <div class="section-title"><div><span class="ty-kicker">Recent uploads</span><h2>{{ localeStore.ll('Recent Uploads', '最近上传') }}</h2></div><router-link to="/my_uploads">{{ localeStore.ll('All uploads', '全部上传') }} ↗</router-link></div>
        <div v-if="recentPictures.length" class="recent-list">
          <router-link v-for="picture in recentPictures" :key="picture.id" :to="{ path: '/picture/' + picture.id }" class="recent-item">
            <img :src="picture.thumbnailUrl || picture.url" alt="" />
            <div><strong>{{ localeStore.entity(picture.name) }}</strong><span>{{ localeStore.entity(picture.category) || localeStore.ll('Uncategorised', '未分类') }} · {{ pictureStatus(picture) }}</span></div>
            <span>↗</span>
          </router-link>
        </div>
        <TyEmptyState v-else :title="localeStore.ll('No uploads yet', '还没有上传素材')" :description="localeStore.ll('Start building your personal visual record with one image.', '从上传一张图片开始建立个人视觉档案。')" />
        <div class="space-preview">
          <div class="section-title"><div><span class="ty-kicker">My spaces</span><h2>{{ localeStore.ll('Personal Spaces', '个人空间') }}</h2></div><router-link to="/my_space">{{ localeStore.ll('Workspace index', '空间索引') }} ↗</router-link></div>
          <div class="space-links">
            <router-link v-for="space in personalSpaces" :key="space.id" :to="{ path: '/space/' + space.id }"><span>{{ space.spaceName }}</span><small>{{ space.totalCount || 0 }} ASSETS</small></router-link>
            <router-link v-if="!personalSpaces.length" to="/add_space"><span>创建个人空间</span><small>NEW ↗</small></router-link>
          </div>
        </div>
      </section>

      <section class="settings-panel">
        <div class="section-title"><div><span class="ty-kicker">Public profile</span><h2>{{ localeStore.ll('Public Profile', '资料设置') }}</h2></div></div>
        <a-form layout="vertical" :model="formState" @finish="saveProfile">
          <a-form-item :label="localeStore.ll('Display name', '显示名称')"><a-input v-model:value="formState.userName" :placeholder="localeStore.ll('Display name', '显示名称')" /></a-form-item>
          <a-form-item :label="localeStore.ll('Public bio', '个人简介')"><a-textarea v-model:value="formState.userProfile" :rows="4" :placeholder="localeStore.ll('What kind of visual work do you focus on?', '你关注什么类型的视觉内容？')" /></a-form-item>
          <a-form-item :label="localeStore.ll('Avatar URL', '头像地址')"><a-input v-model:value="formState.userAvatar" placeholder="https://..." /></a-form-item>
          <button class="save-button" type="submit" :disabled="saving">{{ saving ? localeStore.ll('Saving…', '保存中…') : localeStore.ll('Save profile', '保存资料') }} <span>→</span></button>
        </a-form>
        <div class="account-safety"><span>ACCOUNT SAFETY</span><p>{{ localeStore.ll('Account, password and role are intentionally not editable here.', '账号、密码与角色不由资料页修改，避免普通用户通过资料接口改变权限。') }}</p></div>
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { message } from 'ant-design-vue'
import dayjs from 'dayjs'
import AccountNav from '@/components/layout/AccountNav.vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import TyMetricGrid from '@/components/common/TyMetricGrid.vue'
import TyEmptyState from '@/components/common/TyEmptyState.vue'
import { updateMyProfileUsingPost } from '@/api/userController'
import { listMyPictureVoByPageUsingPost } from '@/api/pictureController'
import { listMyFavoritePictureByPageUsingPost } from '@/api/pictureFavoriteController'
import { listSpaceVoByPageUsingPost } from '@/api/spaceController'
import { useLoginUserStore } from '@/stores/useLoginUserStore'

const loginUserStore = useLoginUserStore()
const localeStore = useLocaleStore()
const loginUser = computed(() => loginUserStore.loginUser)
const recentPictures = ref<API.PictureVO[]>([])
const personalSpaces = ref<API.SpaceVO[]>([])
const uploadCount = ref(0)
const favoriteCount = ref(0)
const saving = ref(false)
const formState = reactive<API.UserProfileUpdateRequest>({ userName: '', userAvatar: '', userProfile: '' })
const initial = computed(() => (loginUser.value.userName || loginUser.value.userAccount || 'U').slice(0, 1))
const joinedAt = computed(() => (loginUser.value.createTime ? dayjs(loginUser.value.createTime).format('YYYY.MM') : '2026'))
const metrics = computed(() => [
  { label: localeStore.ll('Uploads', '上传素材'), value: uploadCount.value, note: localeStore.ll('All personal uploads', '个人全部上传') },
  { label: localeStore.ll('Saved assets', '收藏素材'), value: favoriteCount.value, note: localeStore.ll('Saved references', '已保存参考') },
  { label: localeStore.ll('Personal spaces', '个人空间'), value: personalSpaces.value.length, note: localeStore.ll('Private asset containers', '私有资产容器') },
  { label: localeStore.ll('Account role', '账户角色'), value: loginUser.value.userRole === 'admin' ? 'ADMIN' : 'USER', note: localeStore.ll('Access scope', '访问范围') },
])

const pictureStatus = (picture: API.PictureVO) => {
  if (picture.isDraft === 1) return localeStore.ll('Draft', '草稿')
  if (picture.reviewStatus === 1) return localeStore.ll('Published', '已发布')
  if (picture.reviewStatus === 0) return localeStore.ll('In review', '审核中')
  if (picture.reviewStatus === 2) return localeStore.ll('Rejected', '已拒绝')
  if (picture.reviewStatus === 3) return localeStore.ll('Needs changes', '需修改')
  return localeStore.ll('Recorded', '已记录')
}

const loadDashboard = async () => {
  const userId = loginUser.value.id
  if (!userId) return
  const [uploadsRes, favoritesRes, spacesRes] = await Promise.allSettled([
    listMyPictureVoByPageUsingPost({ current: 1, pageSize: 4, sortField: 'createTime', sortOrder: 'descend' }),
    listMyFavoritePictureByPageUsingPost({ current: 1, pageSize: 1 }),
    listSpaceVoByPageUsingPost({ userId, spaceType: 0, current: 1, pageSize: 20 }),
  ])
  if (uploadsRes.status === 'fulfilled' && uploadsRes.value.data.code === 0) {
    recentPictures.value = uploadsRes.value.data.data?.records ?? []
    uploadCount.value = Number(uploadsRes.value.data.data?.total ?? 0)
  }
  if (favoritesRes.status === 'fulfilled' && favoritesRes.value.data.code === 0) favoriteCount.value = Number(favoritesRes.value.data.data?.total ?? 0)
  if (spacesRes.status === 'fulfilled' && spacesRes.value.data.code === 0) personalSpaces.value = spacesRes.value.data.data?.records ?? []
  if ([uploadsRes, favoritesRes, spacesRes].every((item) => item.status === 'rejected')) message.error(localeStore.ll('Unable to load your account overview', '账户概览加载失败'))
}

const saveProfile = async () => {
  saving.value = true
  try {
    const res = await updateMyProfileUsingPost(formState)
    if (res.data.code === 0) {
      await loginUserStore.fetchLoginUser()
      message.success('个人资料已更新')
    } else message.error(res.data.message)
  } catch (error: any) {
    message.error(localeStore.ll('Save failed: ', '保存失败：') + (error?.message || localeStore.ll('Please try again later', '请稍后重试')))
  } finally { saving.value = false }
}

onMounted(async () => {
  Object.assign(formState, {
    userName: loginUser.value.userName,
    userAvatar: loginUser.value.userAvatar,
    userProfile: loginUser.value.userProfile,
  })
  await loadDashboard()
})
</script>

<style scoped>
.profile-hero{display:grid;grid-template-columns:92px minmax(0,1fr) minmax(200px,280px);align-items:center;gap:28px;margin-top:42px;padding:32px 0;border-bottom:1px solid var(--ty-line-strong)}.profile-avatar{display:grid;width:84px;height:84px;overflow:hidden;color:var(--ty-surface);font-size:30px;border-radius:50%;background:var(--ty-ink);place-items:center}.profile-avatar img{width:100%;height:100%;object-fit:cover}.profile-copy h2{margin:12px 0 6px;font-size:36px;font-weight:500;letter-spacing:-.05em}.profile-copy p{max-width:620px;margin:0;color:var(--ty-muted);font-size:12px;line-height:1.8}.profile-account{display:flex;flex-direction:column;align-items:flex-end}.profile-account span,.account-safety span{color:var(--ty-muted-light);font-size:8px;font-weight:700;letter-spacing:.14em}.profile-account strong{margin-top:7px;font-size:15px;font-weight:500}.profile-account small{margin-top:4px;color:var(--ty-muted);font-size:9px}.profile-metrics{margin-top:42px}.profile-layout{display:grid;grid-template-columns:minmax(0,1.15fr) minmax(340px,.85fr);gap:74px;margin-top:80px}.section-title{display:flex;align-items:flex-end;justify-content:space-between;gap:20px;padding-bottom:18px;border-bottom:1px solid var(--ty-line-strong)}.section-title h2{margin:11px 0 0;font-size:30px;font-weight:500;letter-spacing:-.04em}.section-title a{color:var(--ty-muted);font-size:9px;font-weight:700}.recent-list{margin-top:18px}.recent-item{display:grid;grid-template-columns:72px minmax(0,1fr) auto;align-items:center;gap:14px;padding:12px 0;border-bottom:1px solid var(--ty-line)}.recent-item img{width:72px;height:52px;object-fit:cover;filter:grayscale(.15)}.recent-item div{display:flex;min-width:0;flex-direction:column}.recent-item strong{overflow:hidden;font-size:12px;font-weight:600;text-overflow:ellipsis;white-space:nowrap}.recent-item span{color:var(--ty-muted);font-size:9px}.space-preview{margin-top:54px}.space-links{display:flex;flex-direction:column;margin-top:10px}.space-links a{display:flex;justify-content:space-between;gap:15px;padding:13px 0;border-bottom:1px solid var(--ty-line);font-size:11px}.space-links small{color:var(--ty-muted);font-size:8px;letter-spacing:.1em}.settings-panel :deep(.ant-form){margin-top:26px}.settings-panel :deep(.ant-form-item){margin-bottom:22px}.settings-panel :deep(.ant-input),.settings-panel :deep(.ant-input-affix-wrapper),.settings-panel :deep(.ant-input-textarea textarea){border:0!important;border-bottom:1px solid var(--ty-line-strong)!important;border-radius:0!important;background:transparent!important}.save-button{display:flex;align-items:center;justify-content:space-between;width:100%;height:48px;padding:0 16px;color:var(--ty-surface);font-size:11px;font-weight:700;border:1px solid var(--ty-ink);background:var(--ty-ink);cursor:pointer}.save-button:disabled{opacity:.6}.account-safety{margin-top:26px;padding-top:18px;border-top:1px solid var(--ty-line)}.account-safety p{margin:8px 0 0;color:var(--ty-muted);font-size:9px;line-height:1.7}@media(max-width:1000px){.profile-hero{grid-template-columns:72px 1fr}.profile-account{grid-column:2;align-items:flex-start}.profile-layout{grid-template-columns:1fr;gap:54px}}@media(max-width:600px){.profile-hero{grid-template-columns:1fr}.profile-avatar{width:68px;height:68px}.profile-account{grid-column:auto}.profile-copy h2{font-size:30px}}
</style>
