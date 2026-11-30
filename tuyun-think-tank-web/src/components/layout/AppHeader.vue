<template>
  <header class="app-header" :class="{ 'is-scrolled': scrolled, 'is-home': isHome }">
    <div class="header-inner">
      <router-link to="/" class="brand" aria-label="TUYUN home">
        <span class="brand-mark" aria-hidden="true">
          <span></span>
          <span></span>
        </span>
        <span class="brand-word">TUYUN<span>{{ localeStore.ll('Visual Archive', '图云智库') }}</span></span>
      </router-link>

      <nav class="desktop-nav" aria-label="主导航">
        <button class="nav-link" :class="{ active: route.path === '/' }" @click="goHomeExplore">{{ localeStore.ll('Explore', '探索') }}</button>
        <button class="nav-link" :class="{ active: spacesOpen }" @click="openSpaces">{{ localeStore.ll('Spaces', '空间') }}</button>
        <button class="nav-link" :class="{ active: route.path === '/agent' }" @click="openAgent">{{ localeStore.ll('AI Curator', 'AI 策展') }}</button>
        <router-link v-if="isAdmin" class="nav-link" :class="{ active: route.path.startsWith('/admin') }" to="/admin">{{ localeStore.ll('Admin', '管理') }}</router-link>
        <router-link class="nav-link" :class="{ active: route.path === '/about' }" to="/about">{{ localeStore.ll('About', '关于') }}</router-link>
      </nav>

      <div class="header-actions">
        <button class="icon-action" :aria-label="localeStore.ll('Search archive', '搜索图库')" @click="goSearch"><SearchOutlined /></button>
        <LocaleSwitch class="desktop-locale-switch" />
        <a-dropdown v-if="isLoggedIn" placement="bottomRight">
          <button class="account-trigger" aria-label="账户菜单">
            <span class="account-avatar">
              <img v-if="loginUser.userAvatar" :src="loginUser.userAvatar" alt="" />
              <span v-else>{{ accountInitial }}</span>
            </span>
          </button>
          <template #overlay>
            <a-menu class="account-menu">
              <div class="account-summary">
                <strong>{{ loginUser.userName || loginUser.userAccount }}</strong>
                <span>{{ isAdmin ? localeStore.ll('Studio Administrator', '图库管理员') : localeStore.ll('Archive Member', '图库成员') }}</span>
              </div>
              <a-menu-divider />
              <a-menu-item key="profile" @click="router.push('/user/profile')">{{ localeStore.ll('Profile', '个人资料') }}</a-menu-item>
              <a-menu-item key="spaces" @click="openSpaces">{{ localeStore.ll('My Spaces', '我的空间') }}</a-menu-item>
              <a-menu-item key="uploads" @click="router.push('/my_uploads')">{{ localeStore.ll('My Uploads', '我的上传') }}</a-menu-item>
              <a-menu-item key="favorites" @click="router.push('/favorites')">{{ localeStore.ll('Saved', '我的收藏') }}</a-menu-item>
              <a-menu-item v-if="isAdmin" key="admin" @click="router.push('/admin')">{{ localeStore.ll('Admin Console', '管理控制台') }}</a-menu-item>
              <a-menu-divider />
              <a-menu-item key="logout" @click="logout">{{ localeStore.ll('Sign Out', '退出登录') }}</a-menu-item>
            </a-menu>
          </template>
        </a-dropdown>
        <router-link v-else class="login-link" to="/user/login">{{ localeStore.ll('Sign In', '登录') }}</router-link>
        <button class="mobile-menu-button" :aria-label="localeStore.ll('Open menu', '打开菜单')" @click="mobileMenuOpen = true"><MenuOutlined /></button>
      </div>
    </div>
  </header>

  <a-drawer v-model:open="spacesOpen" placement="right" :width="drawerWidth" :body-style="{ padding: 0 }" class="workspace-drawer" :closable="false">
    <div class="workspace-panel">
      <div class="workspace-head">
        <span class="ty-kicker">Workspace index</span>
        <button class="drawer-close" aria-label="关闭空间面板" @click="spacesOpen = false"><CloseOutlined /></button>
      </div>
      <h2>{{ localeStore.ll('Choose your', '选择你的') }}<br />{{ localeStore.ll('visual workspace.', '视觉工作空间') }}</h2>
      <p class="workspace-intro">{{ localeStore.ll('Private files, team projects and review work stay separate. You only see what belongs to your workspace.', '私人素材、团队协作与审核项目各自独立。进入空间后，只看见与你有关的内容。') }}</p>
      <div class="workspace-actions">
        <router-link to="/my_space" @click="spacesOpen = false">{{ localeStore.ll('All spaces', '全部空间') }} <span>↗</span></router-link>
        <router-link to="/add_space" @click="spacesOpen = false">{{ localeStore.ll('Create space', '创建团队空间') }} <span>＋</span></router-link>
      </div>
      <div class="workspace-list">
        <router-link to="/my_space" class="workspace-item" @click="spacesOpen = false">
          <span class="workspace-index">00</span>
          <span class="workspace-copy"><strong>{{ localeStore.ll('My Spaces', '我的空间') }}</strong><small>{{ localeStore.ll('Personal archive and saved work', '个人资产与收藏') }}</small></span>
          <span class="workspace-arrow">↗</span>
        </router-link>
        <router-link v-for="(space, index) in teamSpaces" :key="space.id" :to="{ path: '/space/' + space.id }" class="workspace-item" @click="spacesOpen = false">
          <span class="workspace-index">{{ String(index + 1).padStart(2, '0') }}</span>
          <span class="workspace-copy">
            <strong>{{ localeStore.entity(space.spaceName) }}</strong>
            <small>{{ space.totalCount ?? 0 }} {{ localeStore.ll('assets', '件素材') }} · {{ space.spaceType === 1 ? localeStore.ll('Team', '团队') : localeStore.ll('Private', '私有') }}</small>
          </span>
          <span class="workspace-arrow">↗</span>
        </router-link>
        <div v-if="!teamSpaces.length" class="workspace-empty">{{ localeStore.ll('No team spaces yet. Create one to begin working together.', '还没有团队空间。创建一个空间，开始共同整理视觉资产。') }}</div>
      </div>
      <div class="workspace-foot"><span>TUYUN / Visual Archive Studio</span><span>EST. 2026</span></div>
    </div>
  </a-drawer>

  <a-drawer v-model:open="mobileMenuOpen" placement="right" :width="'100%'" :body-style="{ padding: 0 }" :closable="false" class="mobile-menu-drawer">
    <div class="mobile-menu">
      <div class="mobile-menu-head">
        <span class="brand-word">TUYUN<span>{{ localeStore.ll('Visual Archive', '图云智库') }}</span></span>
        <button class="drawer-close" @click="mobileMenuOpen = false"><CloseOutlined /></button>
      </div>
      <nav class="mobile-nav">
        <button @click="goHomeExplore">{{ localeStore.ll('Explore', '探索') }}</button>
        <button @click="openSpacesFromMobile">{{ localeStore.ll('Spaces', '空间') }}</button>
        <button @click="openAgentFromMobile">{{ localeStore.ll('AI Curator', 'AI 策展') }}</button>
        <button v-if="isAdmin" @click="router.push('/admin/pictureManage')">{{ localeStore.ll('Admin', '管理') }}</button>
        <button @click="router.push('/about')">{{ localeStore.ll('About', '关于') }}</button>
      </nav>
      <div class="mobile-menu-footer">
        <router-link v-if="!isLoggedIn" to="/user/login">{{ localeStore.ll('Sign In', '登录') }}</router-link>
        <template v-else>
          <router-link to="/my_uploads">{{ localeStore.ll('My Uploads', '我的上传') }}</router-link>
          <button @click="logout">{{ localeStore.ll('Sign Out', '退出登录') }}</button>
        </template>
      </div>
    </div>
  </a-drawer>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { CloseOutlined, MenuOutlined, SearchOutlined } from '@ant-design/icons-vue'
import { listMyTeamSpaceUsingPost } from '@/api/spaceUserController'
import { userLogoutUsingPost } from '@/api/userController'
import LocaleSwitch from '@/components/layout/LocaleSwitch.vue'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { useLocaleStore } from '@/stores/useLocaleStore'

const route = useRoute()
const router = useRouter()
const loginUserStore = useLoginUserStore()
const localeStore = useLocaleStore()

const scrolled = ref(false)
const spacesOpen = ref(false)
const mobileMenuOpen = ref(false)
const teamSpaces = ref<API.Space[]>([])
const viewportWidth = ref(typeof window === 'undefined' ? 1440 : window.innerWidth)

const loginUser = computed(() => loginUserStore.loginUser)
const isLoggedIn = computed(() => Boolean(loginUser.value.id))
const isAdmin = computed(() => loginUser.value.userRole === 'admin')
const isHome = computed(() => route.path === '/')
const accountInitial = computed(() => (loginUser.value.userName || loginUser.value.userAccount || 'U').slice(0, 1))
const drawerWidth = computed(() => (viewportWidth.value < 720 ? '100%' : '560px'))

const syncScroll = () => { scrolled.value = window.scrollY > 24 }
const syncViewport = () => { viewportWidth.value = window.innerWidth }

const fetchTeamSpaces = async () => {
  if (!isLoggedIn.value) { teamSpaces.value = []; return }
  try {
    const res = await listMyTeamSpaceUsingPost()
    if (res.data.code === 0) teamSpaces.value = (res.data.data ?? []).map((item: any) => (item?.space ? { ...item.space, memberRole: item.spaceRole } : item)).filter((item: any) => item?.id)
  } catch { teamSpaces.value = [] }
}

const goHomeExplore = () => {
  mobileMenuOpen.value = false
  if (route.path !== '/') { router.push({ path: '/', hash: '#discover' }); return }
  document.getElementById('discover')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

const goSearch = () => {
  if (route.path !== '/') { router.push({ path: '/', hash: '#gallery-search' }); return }
  document.getElementById('gallery-search')?.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

const requireLogin = (path = '/') => {
  if (isLoggedIn.value) return true
  message.info(localeStore.ll('Sign in to continue', '登录后即可继续'))
  router.push({ path: '/user/login', query: { redirect: path } })
  return false
}

const openSpaces = () => {
  if (!requireLogin('/my_space')) return
  spacesOpen.value = true
}

const openAgent = async () => {
  if (!requireLogin('/agent')) return
  mobileMenuOpen.value = false
  await router.push('/agent')
}
const openSpacesFromMobile = () => { mobileMenuOpen.value = false; if (!requireLogin('/my_space')) return; spacesOpen.value = true }
const openAgentFromMobile = () => { mobileMenuOpen.value = false; openAgent() }

const logout = async () => {
  try { await userLogoutUsingPost() } finally {
    loginUserStore.setLoginUser({ userName: '未登录' })
    mobileMenuOpen.value = false
    message.success(localeStore.ll('Signed out', '已退出登录'))
    await router.push('/')
  }
}

watch(() => [route.fullPath, isLoggedIn.value], () => void fetchTeamSpaces(), { immediate: true })
onMounted(() => {
  syncScroll()
  window.addEventListener('scroll', syncScroll, { passive: true })
  window.addEventListener('resize', syncViewport, { passive: true })
})
onBeforeUnmount(() => {
  window.removeEventListener('scroll', syncScroll)
  window.removeEventListener('resize', syncViewport)
})
</script>

<style scoped>
.app-header{position:fixed;z-index:var(--ty-z-header);top:0;right:0;left:0;height:var(--ty-header-height);border-bottom:1px solid transparent;background:transparent;transition:background .45s ease,border-color .45s ease,backdrop-filter .45s ease}.app-header.is-scrolled{border-bottom-color:var(--ty-line);background:rgba(242,240,235,.88);backdrop-filter:blur(18px)}.header-inner{display:grid;grid-template-columns:1fr auto 1fr;align-items:center;width:min(100% - var(--ty-page-x) * 2,1600px);height:100%;margin-inline:auto}.brand{display:inline-flex;align-items:center;gap:13px;justify-self:start}.brand-mark{position:relative;display:grid;width:30px;height:30px;border:1px solid var(--ty-ink);place-items:center;transform:rotate(45deg)}.brand-mark span{position:absolute;width:15px;height:1px;background:var(--ty-ink)}.brand-mark span:first-child{transform:translateY(-3px)}.brand-mark span:last-child{transform:translateY(3px)}.brand-word{display:flex;align-items:baseline;gap:10px;color:var(--ty-ink);font-size:20px;font-weight:700;letter-spacing:-.04em;line-height:1}.brand-word span{color:var(--ty-muted);font-size:10px;font-weight:600;letter-spacing:.08em}.desktop-nav{display:inline-flex;align-items:center;gap:clamp(22px,3vw,42px)}.nav-link{position:relative;padding:7px 0;color:var(--ty-muted);font-size:12px;font-weight:600;letter-spacing:.06em;border:0;background:transparent;cursor:pointer;transition:color .25s ease}.nav-link::after{position:absolute;right:0;bottom:0;left:0;height:1px;background:currentColor;content:'';transform:scaleX(0);transform-origin:right;transition:transform .3s ease}.nav-link:hover,.nav-link.active{color:var(--ty-ink)}.nav-link:hover::after,.nav-link.active::after{transform:scaleX(1);transform-origin:left}.header-actions{display:flex;align-items:center;justify-self:end;gap:12px}.icon-action,.mobile-menu-button,.drawer-close,.account-trigger{display:grid;width:38px;height:38px;padding:0;color:var(--ty-ink);border:0;background:transparent;place-items:center;cursor:pointer}.icon-action:hover,.mobile-menu-button:hover,.drawer-close:hover{background:rgba(17,17,15,.05)}.account-avatar{display:grid;width:30px;height:30px;overflow:hidden;color:var(--ty-surface);font-size:11px;font-weight:700;border-radius:50%;background:var(--ty-ink);place-items:center}.account-avatar img{width:100%;height:100%;object-fit:cover}.login-link{padding-bottom:4px;color:var(--ty-ink);font-size:12px;font-weight:700;border-bottom:1px solid var(--ty-ink)}.mobile-menu-button{display:none}:global(.account-menu){min-width:220px}:global(.account-summary){display:flex;flex-direction:column;padding:9px 12px 12px}:global(.account-summary strong){color:var(--ty-ink);font-size:13px}:global(.account-summary span){margin-top:3px;color:var(--ty-muted);font-size:10px;letter-spacing:.08em;text-transform:uppercase}:global(.workspace-drawer .ant-drawer-content),:global(.mobile-menu-drawer .ant-drawer-content){background:var(--ty-paper)}.workspace-panel{display:flex;min-height:100vh;flex-direction:column;padding:32px 36px}.workspace-head,.mobile-menu-head{display:flex;align-items:center;justify-content:space-between}.workspace-panel h2{margin:30px 0 16px;font-size:clamp(34px,4.6vw,54px);font-weight:500;letter-spacing:-.055em;line-height:1.02}.workspace-intro{max-width:410px;margin:0;color:var(--ty-muted);font-size:13px;line-height:1.85}.workspace-actions{display:flex;gap:26px;margin:30px 0 24px;padding:18px 0;border-top:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.workspace-actions a{display:flex;align-items:center;gap:7px;color:var(--ty-ink);font-size:12px;font-weight:700}.workspace-list{display:flex;flex-direction:column}.workspace-item{display:grid;grid-template-columns:36px minmax(0,1fr) auto;align-items:center;gap:14px;padding:18px 0;border-bottom:1px solid var(--ty-line);transition:padding .25s ease}.workspace-item:hover{padding-left:8px}.workspace-index{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:12px;font-style:italic}.workspace-copy{display:flex;min-width:0;flex-direction:column}.workspace-copy strong{overflow:hidden;color:var(--ty-ink);font-size:15px;font-weight:500;text-overflow:ellipsis;white-space:nowrap}.workspace-copy small{margin-top:2px;color:var(--ty-muted);font-size:10px}.workspace-arrow{color:var(--ty-muted);font-size:18px}.workspace-empty{padding:30px 0;color:var(--ty-muted);font-size:12px}.workspace-foot{display:flex;justify-content:space-between;gap:12px;margin-top:auto;padding-top:52px;color:var(--ty-muted-light);font-size:9px;letter-spacing:.12em;text-transform:uppercase}.mobile-menu{min-height:100vh;padding:26px 22px;background:var(--ty-paper)}.mobile-nav{display:flex;flex-direction:column;margin-top:54px}.mobile-nav button{padding:16px 0;color:var(--ty-ink);font-size:clamp(28px,8vw,42px);font-weight:500;letter-spacing:-.05em;text-align:left;border:0;border-bottom:1px solid var(--ty-line);background:transparent}.mobile-menu-footer{display:flex;gap:22px;margin-top:40px;color:var(--ty-muted);font-size:12px}.mobile-menu-footer button{padding:0;color:inherit;border:0;background:transparent}@media(max-width:960px){.header-inner{grid-template-columns:1fr auto}.desktop-nav{display:none}.mobile-menu-button{display:grid}.icon-action{display:none}}@media(max-width:600px){.brand-word span{display:none}.workspace-panel{padding:24px 22px}.workspace-actions{flex-direction:column;gap:12px}}
</style>
