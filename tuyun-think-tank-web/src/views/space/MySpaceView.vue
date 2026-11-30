<template>
  <div class="space-index ty-page ty-container">
    <TyPageHeader
      kicker="Workspace collection"
      title="我的空间"
      description="个人素材与团队项目被组织在同一套空间系统中。进入空间查看资产、成员、容量与最近活动。"
      aside="Private library + team collaboration"
    >
      <template #aside><router-link class="create-space-link" to="/add_space">{{ localeStore.ll('Create space', '创建空间') }} <span>↗</span></router-link></template>
    </TyPageHeader>

    <TyMetricGrid class="space-metrics" :items="metrics" />

    <section class="space-section">
      <div class="section-head"><div><span class="ty-kicker">Private</span><h2>{{ localeStore.ll('Personal Spaces', '个人空间') }}</h2></div><span>{{ privateSpaces.length }} {{ localeStore.ll('spaces', '个') }}</span></div>
      <div v-if="loading" class="space-grid"><div v-for="i in 2" :key="i" class="space-card skeleton"></div></div>
      <div v-else-if="privateSpaces.length" class="space-grid">
        <router-link v-for="space in privateSpaces" :key="space.id" :to="{ path: '/space/' + space.id }" class="space-card">
          <div class="space-cover" :style="{ backgroundImage: coverMap[String(space.id)] ? 'url(' + coverMap[String(space.id)] + ')' : undefined }"></div>
          <div class="space-copy">
            <div class="space-card-top"><span>PRIVATE / {{ String(space.id).slice(-4) }}</span><span>↗</span></div>
            <h3>{{ localeStore.entity(space.spaceName) }}</h3>
            <p>{{ space.totalCount ?? 0 }} {{ localeStore.ll('assets', '张素材') }} · {{ formatBytes(space.totalSize) }}</p>
            <div class="capacity-bar"><i :style="{ width: capacityPercent(space) + '%' }"></i></div>
          </div>
        </router-link>
      </div>
      <TyEmptyState v-else title="还没有个人空间" description="创建一个空间来保存、整理和审核你的个人视觉资产。"><router-link to="/add_space">创建个人空间 ↗</router-link></TyEmptyState>
    </section>

    <section class="space-section">
      <div class="section-head"><div><span class="ty-kicker">Collaboration</span><h2>{{ localeStore.ll('Team Spaces', '团队空间') }}</h2></div><span>{{ teamSpaces.length }} {{ localeStore.ll('spaces', '个') }}</span></div>
      <div v-if="teamSpaces.length" class="team-grid">
        <router-link v-for="(space, index) in teamSpaces" :key="space.id" :to="{ path: '/space/' + space.id }" class="team-card">
          <div class="team-cover" :style="{ backgroundImage: coverMap[String(space.id)] ? 'url(' + coverMap[String(space.id)] + ')' : undefined }">
            <span>{{ String(index + 1).padStart(2, '0') }}</span>
            <div class="team-overlay"><strong>{{ localeStore.entity(space.spaceName) }}</strong><small>{{ roleLabel(space.memberRole) }}</small></div>
          </div>
          <div class="team-meta"><span>{{ space.totalCount ?? 0 }} {{ localeStore.ll('ASSETS', '件素材') }}</span><span>{{ formatBytes(space.totalSize) }}</span><span>↗</span></div>
        </router-link>
      </div>
      <TyEmptyState v-else title="还没有加入团队空间" description="空间管理员邀请你之后，团队素材与协作项目会出现在这里。" />
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import TyMetricGrid from '@/components/common/TyMetricGrid.vue'
import TyEmptyState from '@/components/common/TyEmptyState.vue'
import { listPictureVoByPageUsingPost } from '@/api/pictureController'
import { listSpaceVoByPageUsingPost } from '@/api/spaceController'
import { listMyTeamSpaceUsingPost } from '@/api/spaceUserController'
import { SPACE_ROLE_MAP } from '@/constants/space'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { useLoginUserStore } from '@/stores/useLoginUserStore'
import { formatSize } from '@/util'

const loginUserStore = useLoginUserStore()
const localeStore = useLocaleStore()
const loading = ref(true)
const privateSpaces = ref<API.SpaceVO[]>([])
type TeamSpaceView = API.SpaceVO & { memberRole?: string }
const teamSpaces = ref<TeamSpaceView[]>([])
const coverMap = ref<Record<string, string>>({})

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

const roleLabel = (role?: string) => localeStore.entity(role ? SPACE_ROLE_MAP[role] || '团队成员' : '团队成员')

const capacityPercent = (space: API.SpaceVO) => {
  if (!space.maxSize || !space.totalSize) return 0
  return Math.min(100, Math.round((Number(space.totalSize) / Number(space.maxSize)) * 100))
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
  await loadCovers()
  loading.value = false
}

onMounted(loadSpaces)
</script>

<style scoped>
.space-metrics{margin-top:52px}.create-space-link{display:inline-flex;gap:8px;padding-bottom:5px;color:var(--ty-ink);font-size:11px;font-weight:700;border-bottom:1px solid var(--ty-ink)}.space-section{margin-top:106px}.section-head{display:flex;align-items:flex-end;justify-content:space-between;gap:24px;padding-bottom:20px;border-bottom:1px solid var(--ty-line-strong)}.section-head h2{margin:12px 0 0;font-size:clamp(30px,4vw,54px);font-weight:500;letter-spacing:-.05em}.section-head>span{color:var(--ty-muted);font-size:10px;letter-spacing:.12em}.space-grid{display:grid;grid-template-columns:1.25fr .75fr;gap:24px;margin-top:28px}.space-card{display:flex;min-height:390px;flex-direction:column;border:1px solid var(--ty-line);background:var(--ty-surface);overflow:hidden}.space-card.skeleton{background:linear-gradient(90deg,var(--ty-paper-deep),var(--ty-surface),var(--ty-paper-deep));background-size:200% 100%;animation:skeleton 1.4s infinite}.space-cover{min-height:270px;background:linear-gradient(140deg,var(--ty-paper-deep),#dedede);background-position:center;background-size:cover;filter:grayscale(.15);transition:transform .7s ease}.space-card:hover .space-cover{transform:scale(1.01)}.space-copy{padding:20px 22px 22px}.space-card-top{display:flex;justify-content:space-between;color:var(--ty-muted);font-size:8px;font-weight:700;letter-spacing:.14em}.space-copy h3{margin:17px 0 5px;font-size:27px;font-weight:500;letter-spacing:-.04em}.space-copy p{margin:0;color:var(--ty-muted);font-size:11px}.capacity-bar{height:1px;margin-top:22px;background:var(--ty-line)}.capacity-bar i{display:block;height:1px;background:var(--ty-ink)}.team-grid{display:grid;grid-template-columns:repeat(3,minmax(0,1fr));gap:26px 20px;margin-top:28px}.team-card{display:block}.team-cover{position:relative;aspect-ratio:4/5;overflow:hidden;background:linear-gradient(140deg,var(--ty-paper-deep),#dfdfdf);background-position:center;background-size:cover}.team-cover::after{position:absolute;inset:0;background:linear-gradient(180deg,rgba(17,17,15,.1),transparent 45%,rgba(17,17,15,.55));content:''}.team-cover>span{position:absolute;z-index:2;top:14px;left:14px;color:rgba(255,255,255,.76);font-size:9px}.team-overlay{position:absolute;z-index:2;right:16px;bottom:16px;left:16px;color:#fff}.team-overlay strong{display:block;font-size:19px;font-weight:500}.team-overlay small{margin-top:3px;color:rgba(255,255,255,.55);font-size:9px}.team-meta{display:flex;justify-content:space-between;gap:10px;padding:10px 0 0;color:var(--ty-muted);font-size:8px;letter-spacing:.1em}.empty-state-link{margin-top:16px}@keyframes skeleton{to{background-position:-100% 0}}@media(max-width:1100px){.team-grid{grid-template-columns:repeat(2,minmax(0,1fr))}}@media(max-width:800px){.space-grid{grid-template-columns:1fr}.team-grid{grid-template-columns:1fr}.space-section{margin-top:80px}}
</style>
