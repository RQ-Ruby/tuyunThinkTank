<template>
  <section v-if="loading" class="review-overview is-loading" :class="{ compact }" aria-busy="true">
    <div v-for="i in 4" :key="i" class="overview-card skeleton"></div>
  </section>
  <section v-else class="review-overview" :class="{ compact }">
    <button
      v-for="card in cards"
      :key="card.key"
      type="button"
      class="overview-card"
      :class="card.tone"
      @click="$emit('select', card.key)"
    >
      <span class="overview-icon"><component :is="card.icon" /></span>
      <span class="overview-copy">
        <small>{{ card.label }}</small>
        <strong>{{ card.value }}</strong>
        <em>{{ card.hint }}</em>
      </span>
    </button>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import {
  CheckCircleOutlined,
  ClockCircleOutlined,
  RollbackOutlined,
  WarningOutlined,
} from '@ant-design/icons-vue'

const localeStore = useLocaleStore()
const props = withDefaults(
  defineProps<{
    summary?: API.PictureReviewSummaryVO
    loading?: boolean
    compact?: boolean
  }>(),
  {
    summary: () => ({}),
    loading: false,
    compact: false,
  },
)

defineEmits<{
  (event: 'select', key: 'pending' | 'resubmit' | 'completed' | 'failed'): void
}>()

const cards = computed(() => [
  {
    key: 'pending' as const,
    label: localeStore.ll('Waiting for me', '待我复核'),
    value: props.summary?.pendingReview ?? 0,
    hint: localeStore.ll('Human review tasks', '人工复核任务'),
    icon: ClockCircleOutlined,
    tone: 'is-amber',
  },
  {
    key: 'resubmit' as const,
    label: localeStore.ll('Waiting for resubmit', '等待补交'),
    value: props.summary?.waitingResubmit ?? 0,
    hint: localeStore.ll('Authors are revising', '作者修改中'),
    icon: RollbackOutlined,
    tone: 'is-coral',
  },
  {
    key: 'completed' as const,
    label: localeStore.ll('Completed today', '今日完成'),
    value: props.summary?.completedToday ?? 0,
    hint: localeStore.ll('Approved / rejected / auto-passed', '通过 / 拒绝 / 自动通过'),
    icon: CheckCircleOutlined,
    tone: 'is-green',
  },
  {
    key: 'failed' as const,
    label: localeStore.ll('Sync issues', '同步异常'),
    value: props.summary?.syncFailed ?? 0,
    hint: localeStore.ll('Workflow resync required', '需重新同步流程'),
    icon: WarningOutlined,
    tone: 'is-red',
  },
])
</script>

<style scoped>
.review-overview{display:grid;grid-template-columns:repeat(4,minmax(0,1fr));margin:24px 0 20px;border-top:1px solid var(--ty-line-strong);border-bottom:1px solid var(--ty-line-strong)}.overview-card{display:flex;min-width:0;min-height:132px;align-items:flex-start;gap:14px;padding:20px 18px;text-align:left;border:0;border-right:1px solid var(--ty-line);border-radius:0;background:transparent;box-shadow:none;cursor:pointer;font-family:inherit;transition:background .2s ease}.overview-card:last-child{border-right:0}.overview-card:hover{background:rgba(17,17,15,.025)}.overview-icon{display:grid;width:22px;height:22px;flex:0 0 auto;color:var(--ty-muted);font-size:15px;place-items:center}.overview-copy{display:flex;min-width:0;flex-direction:column}.overview-copy small{color:var(--ty-muted);font-size:10px}.overview-copy strong{margin:8px 0 4px;color:var(--ty-ink);font-size:clamp(28px,2.8vw,44px);font-weight:400;letter-spacing:-.04em;line-height:1}.overview-copy em{overflow:hidden;color:var(--ty-muted-light);font-size:9px;font-style:normal;text-overflow:ellipsis;white-space:nowrap}.is-amber .overview-icon,.is-coral .overview-icon,.is-green .overview-icon,.is-red .overview-icon{color:var(--ty-muted)}.overview-card.skeleton{background:linear-gradient(90deg,var(--ty-paper-deep),var(--ty-surface),var(--ty-paper-deep));background-size:200% 100%;animation:overview-skeleton 1.4s infinite}@keyframes overview-skeleton{to{background-position:-100% 0}}@media(max-width:900px){.review-overview{grid-template-columns:repeat(2,minmax(0,1fr))}.overview-card:nth-child(2){border-right:0}.overview-card:nth-child(-n+2){border-bottom:1px solid var(--ty-line)}}@media(max-width:520px){.review-overview{grid-template-columns:1fr}.overview-card{border-right:0;border-bottom:1px solid var(--ty-line)}.overview-card:last-child{border-bottom:0}}
</style>
