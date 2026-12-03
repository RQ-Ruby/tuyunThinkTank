<template>
  <div class="space-index ty-page ty-container flow-page">
    <PageFlowBackground variant="space" />
    <TyPageHeader
      kicker="Workspace collection"
      title="我的空间"
      description="个人素材与团队项目被组织在同一套空间系统中。进入空间查看资产、成员、容量与最近活动。"
      aside="Private library + team collaboration"
    >
      <template #aside><router-link class="create-space-link" to="/add_space">{{ localeStore.ll('Create space', '创建空间') }} <span>↗</span></router-link></template>
    </TyPageHeader>

    <div class="flow-content">
      <AccountNav links-only />
      <TyMetricGrid class="space-metrics" :items="metrics" />

    <section class="space-section">
      <div class="section-head"><div><span class="ty-kicker">Private</span><h2>{{ localeStore.ll('Personal Spaces', '个人空间') }}</h2></div><span>{{ formatSpaceCount(privateSpaces.length) }}</span></div>
      <div class="private-layout">
        <div class="private-list">
          <div v-if="loading" class="space-grid"><div v-for="i in 2" :key="i" class="space-card skeleton"></div></div>
          <div v-else-if="privateSpaces.length" class="space-grid">
            <router-link v-for="space in privateSpaces" :key="space.id" :to="{ path: '/space/' + space.id }" class="space-card">
              <div class="space-cover" :style="{ backgroundImage: coverMap[String(space.id)] ? 'url(' + coverMap[String(space.id)] + ')' : undefined }"></div>
              <div class="space-copy">
                <div class="space-card-top"><span>PRIVATE / {{ String(space.id).slice(-4) }}</span><span>↗</span></div>
                <h3>{{ localeStore.entity(space.spaceName) }}</h3>
                <div class="space-card-stats">
                  <span>{{ localeStore.ll('Assets', '素材') }} {{ space.totalCount ?? 0 }} / {{ space.maxCount ?? 0 }}</span>
                  <span>{{ formatBytes(space.totalSize) }} / {{ formatBytes(space.maxSize) }}</span>
                </div>
                <div class="capacity-row"><span>{{ localeStore.ll('Count', '数量') }}</span><i><b :style="{ width: countPercent(space) + '%', minWidth: countPercent(space) > 0 ? '2px' : '0' }"></b></i><small>{{ formatPercent(countPercent(space)) }}%</small></div>
                <div class="capacity-row"><span>{{ localeStore.ll('Storage', '容量') }}</span><i><b :style="{ width: capacityPercent(space) + '%', minWidth: capacityPercent(space) > 0 ? '2px' : '0' }"></b></i><small>{{ formatPercent(capacityPercent(space)) }}%</small></div>
              </div>
            </router-link>
          </div>
          <TyEmptyState v-else :title="localeStore.ll('No personal spaces yet', '还没有个人空间')" :description="localeStore.ll('Create a workspace for private files, curation and review.', '创建一个空间来保存、整理和审核你的个人视觉资产。')"><router-link to="/add_space">{{ localeStore.ll('Create personal space', '创建个人空间') }} ↗</router-link></TyEmptyState>
        </div>
        <aside v-if="privateSpaces.length" class="space-brief">
          <span class="ty-kicker">Archive brief</span>
          <h3>{{ localeStore.ll('Private collection', '个人收藏') }}</h3>
          <p>{{ localeStore.ll('A quiet place for source files, personal curation and work that is not ready for the public archive.', '用于保存源文件、个人策展与尚未准备公开的素材。') }}</p>
          <div class="brief-stats">
            <div><span>{{ localeStore.ll('Assets', '资产') }}</span><strong>{{ privateAssets }}</strong></div>
            <div><span>{{ localeStore.ll('Storage', '容量') }}</span><strong>{{ formatBytes(privateSize) }}</strong></div>
          </div>
          <div class="brief-capacity"><span>{{ localeStore.ll('Collection capacity', '收藏容量') }}</span><i><b :style="{ width: privateCapacity + '%' }"></b></i><small>{{ privateCapacity }}%</small></div>
          <router-link to="/add_space">{{ localeStore.ll('Create another space', '再创建一个空间') }} ↗</router-link>
        </aside>
      </div>
    </section>

    <section class="space-section">
      <div class="section-head"><div><span class="ty-kicker">Collaboration</span><h2>{{ localeStore.ll('Team Spaces', '团队空间') }}</h2></div><span>{{ formatSpaceCount(teamSpaces.length) }}</span></div>
      <div v-if="teamSpaces.length" class="team-grid">
        <router-link v-for="(space, index) in teamSpaces" :key="space.id" :to="{ path: '/space/' + space.id }" class="team-card">
          <div class="team-cover" :style="{ backgroundImage: coverMap[String(space.id)] ? 'url(' + coverMap[String(space.id)] + ')' : undefined }">
            <span>{{ String(index + 1).padStart(2, '0') }}</span>
            <div class="team-overlay"><strong>{{ localeStore.entity(space.spaceName) }}</strong><small>{{ roleLabel(space.memberRole) }}</small></div>
          </div>
          <div class="team-meta"><span>{{ space.totalCount ?? 0 }} / {{ space.maxCount ?? 0 }} {{ localeStore.ll('ASSETS', '件素材') }}</span><span>{{ formatBytes(space.totalSize) }} / {{ formatBytes(space.maxSize) }}</span><span>↗</span></div><div class="team-capacity"><i><b :style="{ width: capacityPercent(space) + '%', minWidth: capacityPercent(space) > 0 ? '2px' : '0' }"></b></i><small>{{ formatPercent(capacityPercent(space)) }}%</small></div>
        </router-link>
      </div>
      <TyEmptyState v-else :title="localeStore.ll('No team spaces yet', '还没有加入团队空间')" :description="localeStore.ll('Team assets and shared projects appear here after an administrator invites you.', '空间管理员邀请你之后，团队素材与协作项目会出现在这里。')" />
      </section>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import PageFlowBackground from '@/components/common/PageFlowBackground.vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import AccountNav from '@/components/layout/AccountNav.vue'
import TyMetricGrid from '@/components/common/TyMetricGrid.vue'
import TyEmptyState from '@/components/common/TyEmptyState.vue'
import { listPictureVoByPageUsingPost } from '@/api/pictureController'
import { listSpaceVoByPageUsingPost } from '@/api/spaceController'
import { listMyTeamSpaceUsingPost } from '@/api/spaceUserController'
import { SPACE_ROLE_MAP } from '@/constants/space'
import { message } from 'ant-design-vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { formatSize } from '@/util'

const loginUserStore = useLoginUserStore()
const router = useRouter()
const localeStore = useLocaleStore()
const loading = ref(true)
const privateSpaces = ref<API.SpaceVO[]>([])
type TeamSpaceView = API.SpaceVO & { memberRole?: string }
const teamSpaces = ref<TeamSpaceView[]>([])
const coverMap = ref<Record<string, string>>({})
const privateAssets = computed(() => privateSpaces.value.reduce((sum, item) => sum + Number(item.totalCount ?? 0), 0))
const privateSize = computed(() => privateSpaces.value.reduce((sum, item) => sum + Number(item.totalSize ?? 0), 0))
const privateCapacity = computed(() => {
  const max = privateSpaces.value.reduce((sum, item) => sum + Number(item.maxSize ?? 0), 0)
  return max ? Math.min(100, Math.round((privateSize.value / max) * 100)) : 0
})
const formatSpaceCount = (count: number) => count + ' ' + localeStore.ll(count === 1 ? 'space' : 'spaces', '个')

const metrics = computed(() => {
  const all = [...privateSpaces.value, ...teamSpaces.value]
  const totalCount = all.reduce((sum, item) => sum + Number(item.totalCount ?? 0), 0)
  const totalSize = all.reduce((sum, item) => sum + Number(item.totalSize ?? 0), 0)
  return [
    { label: localeStore.ll('Spaces', '可访问空间'), value: all.length, note: localeStore.ll('Private and team', '私有与团队') },
    { label: localeStore.ll('Assets', '资产总量'), value: totalCount, note: localeStore.ll('Across visible spaces', '当前空间累计') },
    { label: localeStore.ll('Storage', '占用容量'), value: formatBytes(totalSize), note: localeStore.ll('Used storage', '已使用存储') },
    { label: localeStore.ll('Team work', '团队协作'), value: teamSpaces.value.length, note: localeStore.ll('Shared projects', '跨成员项目') },
  ]
})

const formatBytes = (size?: number) => (size ? formatSize(size) : '0 B')
const formatPercent = (value: number) => value > 0 && value <= 0.1 ? '<0.1' : String(value)
const countPercent = (space: API.SpaceVO) => {
  if (!space.maxCount || !space.totalCount) return 0
  return Math.max(0, Math.min(100, Number(((Number(space.totalCount) / Number(space.maxCount)) * 100).toFixed(1))))
}

const roleLabel = (role?: string) => localeStore.entity(role ? SPACE_ROLE_MAP[role] || '团队成员' : '团队成员') || localeStore.ll('Team member', '团队成员')

const capacityPercent = (space: API.SpaceVO) => {
  if (!space.maxSize || !space.totalSize) return 0
  const raw = (Number(space.totalSize) / Number(space.maxSize)) * 100
  return raw > 0 ? Math.max(0.1, Math.min(100, Number(raw.toFixed(1)))) : 0
}

const loadCovers = async () => {
  const spaces = [...privateSpaces.value, ...teamSpaces.value].filter((item) => item.id)
  const results = await Promise.allSettled(
    spaces.map(async (space) => {
      const res = await listPictureVoByPageUsingPost({ spaceId: space.id, current: 1, pageSize: 1 })
      const picture = res.data.code === 0 ? res.data.data?.records?.[0] : undefined
      return { id: String(space.id), cover: picture?.thumbnailUrl || picture?.url || '' }
    }),
  )
  const next: Record<string, string> = {}
  results.forEach((result) => {
    if (result.status === 'fulfilled' && result.value.cover) next[result.value.id] = result.value.cover
  })
  coverMap.value = next
}

const loadSpaces = async () => {
  loading.value = true
  const userId = loginUserStore.loginUser.id
  if (!userId) {
    loading.value = false
    return
  }
  const [privateRes, teamRes] = await Promise.allSettled([
    listSpaceVoByPageUsingPost({ userId, spaceType: 0, current: 1, pageSize: 20 }),
    listMyTeamSpaceUsingPost(),
  ])
  if (privateRes.status === 'fulfilled' && privateRes.value.data.code === 0) {
    privateSpaces.value = privateRes.value.data.data?.records ?? []
  }
  if (teamRes.status === 'fulfilled' && teamRes.value.data.code === 0) {
    teamSpaces.value = (teamRes.value.data.data ?? [])
      .map((item: any) => (item?.space ? { ...item.space, memberRole: item.spaceRole } : item))
      .filter((item: any) => item?.id) as TeamSpaceView[]
  }
  const failed = privateRes.status === 'rejected' && teamRes.status === 'rejected'
  if (failed) message.error(localeStore.ll('Unable to load workspaces. Please try again.', '空间加载失败，请稍后重试。'))
  await loadCovers()
  loading.value = false
}

const initializePage = async () => {
  if (!loginUserStore.loginUser.id) {
    try {
      await loginUserStore.fetchLoginUser()
    } catch {
      // The route guard will handle the final redirect when no session exists.
    }
  }
  if (!loginUserStore.loginUser.id) {
    loading.value = false
    await router.replace({ path: '/user/login', query: { redirect: '/my_space' } })
    return
  }
  await loadSpaces()
}

onMounted(initializePage)
</script>

<style scoped>
.space-metrics{margin-top:52px}.create-space-link{display:inline-flex;gap:8px;padding-bottom:5px;color:var(--ty-ink);font-size:11px;font-weight:700;border-bottom:1px solid var(--ty-ink)}.space-section{margin-top:106px}.section-head{display:flex;align-items:flex-end;justify-content:space-between;gap:24px;padding-bottom:20px;border-bottom:1px solid var(--ty-line-strong)}.section-head h2{margin:12px 0 0;font-size:clamp(24px,2.6vw,32px);font-weight:500;letter-spacing:-.03em}.section-head>span{color:var(--ty-muted);font-size:10px;letter-spacing:.12em}.private-layout{display:grid;grid-template-columns:minmax(0,1.25fr) minmax(280px,.75fr);gap:24px;margin-top:22px}.private-list{min-width:0}.space-grid{display:grid;max-height:min(62vh,700px);grid-template-columns:repeat(auto-fit,minmax(320px,1fr));gap:24px;overflow-y:auto;margin-top:0;padding-right:8px;scrollbar-gutter:stable;overscroll-behavior:contain}.space-brief{padding:24px;border:1px solid var(--ty-line);background:var(--ty-surface);align-self:start}.space-brief h3{margin:14px 0 8px;font-size:24px;font-weight:500;letter-spacing:-.04em}.space-brief p{margin:0;color:var(--ty-muted);font-size:11px;line-height:1.8}.brief-stats{display:grid;grid-template-columns:1fr 1fr;gap:0;margin-top:24px;border-top:1px solid var(--ty-line);border-left:1px solid var(--ty-line)}.brief-stats>div{padding:14px;border-right:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.brief-stats span{display:block;color:var(--ty-muted);font-size:8px;font-weight:700;letter-spacing:.12em;text-transform:uppercase}.brief-stats strong{display:block;margin-top:8px;font-size:25px;font-weight:400;letter-spacing:-.04em}.brief-capacity{display:grid;grid-template-columns:minmax(0,1fr) 58px;gap:8px 12px;align-items:center;margin-top:22px;color:var(--ty-muted);font-size:9px}.brief-capacity i{grid-column:1/3;height:1px;background:var(--ty-line)}.brief-capacity b{display:block;height:1px;background:var(--ty-ink)}.brief-capacity small{justify-self:end;grid-column:2;grid-row:1}.space-brief>a{display:inline-block;margin-top:24px;padding-bottom:4px;color:var(--ty-ink);font-size:10px;font-weight:700;border-bottom:1px solid var(--ty-ink)}.space-card{display:flex;min-height:390px;flex-direction:column;border:1px solid var(--ty-line);background:var(--ty-surface);overflow:hidden}.space-card.skeleton{background:linear-gradient(90deg,var(--ty-paper-deep),var(--ty-surface),var(--ty-paper-deep));background-size:200% 100%;animation:skeleton 1.4s infinite}.space-cover{min-height:270px;background:linear-gradient(140deg,var(--ty-paper-deep),#dedede);background-position:center;background-size:cover;filter:grayscale(.15);transition:transform .7s ease}.space-card:hover .space-cover{transform:scale(1.01)}.space-copy{padding:20px 22px 22px}.space-card-top{display:flex;justify-content:space-between;color:var(--ty-muted);font-size:8px;font-weight:700;letter-spacing:.14em}.space-copy h3{margin:15px 0 5px;font-size:22px;font-weight:500;letter-spacing:-.04em}.space-copy p{margin:0;color:var(--ty-muted);font-size:11px}.space-card-stats{display:flex;justify-content:space-between;gap:10px;margin-top:18px;color:var(--ty-muted);font-size:9px}.capacity-row{display:grid;grid-template-columns:34px minmax(0,1fr) 30px;align-items:center;gap:8px;margin-top:8px;color:var(--ty-muted);font-size:8px}.capacity-row i{height:6px;overflow:hidden;border-radius:999px;background:var(--ty-paper-deep)}.capacity-row i b{display:block;height:6px;border-radius:999px;background:var(--ty-ink)}.capacity-row small{text-align:right;font-size:8px}.team-capacity{display:grid;grid-template-columns:1fr auto;align-items:center;gap:8px;margin-top:8px;color:var(--ty-muted);font-size:8px}.team-capacity i{height:4px;overflow:hidden;border-radius:999px;background:var(--ty-paper-deep)}.team-capacity i b{display:block;height:4px;background:var(--ty-ink)}.team-capacity small{font-size:8px}.team-grid{display:grid;max-height:min(62vh,700px);grid-template-columns:repeat(3,minmax(0,1fr));gap:26px 20px;overflow-y:auto;margin-top:28px;padding-right:8px;scrollbar-gutter:stable;overscroll-behavior:contain}.team-card{display:block}.team-cover{position:relative;aspect-ratio:4/5;overflow:hidden;background:linear-gradient(140deg,var(--ty-paper-deep),#dfdfdf);background-position:center;background-size:cover}.team-cover::after{position:absolute;inset:0;background:linear-gradient(180deg,rgba(17,17,15,.1),transparent 45%,rgba(17,17,15,.55));content:''}.team-cover>span{position:absolute;z-index:2;top:14px;left:14px;color:rgba(255,255,255,.76);font-size:9px}.team-overlay{position:absolute;z-index:2;right:16px;bottom:16px;left:16px;color:#fff}.team-overlay strong{display:block;font-size:17px;font-weight:500}.team-overlay small{margin-top:3px;color:rgba(255,255,255,.55);font-size:9px}.team-meta{display:flex;justify-content:space-between;gap:10px;padding:10px 0 0;color:var(--ty-muted);font-size:8px;letter-spacing:.1em}.empty-state-link{margin-top:16px}@keyframes skeleton{to{background-position:-100% 0}}@media(max-width:1100px){.team-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:800px){.private-layout{grid-template-columns:1fr}.space-grid{grid-template-columns:1fr}.team-grid{grid-template-columns:1fr}.space-section{margin-top:80px}}
.space-metrics{margin-top:26px}.space-section{margin-top:58px}.space-section+.space-section{margin-top:68px}.space-grid{margin-top:22px}.team-grid{margin-top:22px}.space-card{min-height:350px}.space-cover{min-height:230px}.space-copy{padding:18px 20px 20px}.section-head{padding-bottom:17px}.section-head h2{font-size:clamp(22px,2.2vw,28px)}@media(max-width:800px){.space-section{margin-top:42px}.space-section+.space-section{margin-top:52px}}
</style>
