<template>
  <section class="review-overview" :class="{ compact }">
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
import {
  CheckCircleOutlined,
  ClockCircleOutlined,
  RollbackOutlined,
  WarningOutlined,
} from '@ant-design/icons-vue'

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
    label: '待我复核',
    value: props.summary?.pendingReview ?? 0,
    hint: '人工复核任务',
    icon: ClockCircleOutlined,
    tone: 'is-amber',
  },
  {
    key: 'resubmit' as const,
    label: '等待补交',
    value: props.summary?.waitingResubmit ?? 0,
    hint: '作者修改中',
    icon: RollbackOutlined,
    tone: 'is-coral',
  },
  {
    key: 'completed' as const,
    label: '今日完成',
    value: props.summary?.completedToday ?? 0,
    hint: '通过 / 拒绝 / 自动通过',
    icon: CheckCircleOutlined,
    tone: 'is-green',
  },
  {
    key: 'failed' as const,
    label: '同步异常',
    value: props.summary?.syncFailed ?? 0,
    hint: '需重新同步流程',
    icon: WarningOutlined,
    tone: 'is-red',
  },
])
</script>

<style scoped>
.review-overview {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 14px;
  max-width: 1420px;
  margin: 0 auto 18px;
}

.overview-card {
  display: flex;
  align-items: flex-start;
  gap: 14px;
  min-width: 0;
  padding: 16px 18px;
  border: 1px solid rgba(35, 57, 77, 0.09);
  border-radius: 16px;
  background: #fff;
  box-shadow: 0 5px 18px rgba(31, 50, 70, 0.05);
  cursor: pointer;
  font-family: inherit;
  text-align: left;
  transition:
    transform 0.18s ease,
    box-shadow 0.18s ease;
}

.overview-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 26px rgba(31, 50, 70, 0.09);
}

.overview-icon {
  display: grid;
  width: 38px;
  height: 38px;
  flex: 0 0 auto;
  place-items: center;
  border-radius: 12px;
  font-size: 18px;
}

.overview-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
}

.overview-copy small {
  color: #7e8b9c;
  font-size: 12px;
}

.overview-copy strong {
  margin: 2px 0 3px;
  color: #26354d;
  font-size: 28px;
  line-height: 1;
}

.overview-copy em {
  overflow: hidden;
  color: #a0aaba;
  font-size: 10px;
  font-style: normal;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.is-amber .overview-icon {
  color: #a36318;
  background: #fff4e2;
}

.is-coral .overview-icon {
  color: #b44d3b;
  background: #fff0ec;
}

.is-green .overview-icon {
  color: #157a63;
  background: #eaf8f3;
}

.is-red .overview-icon {
  color: #b42318;
  background: #fff0ef;
}

@media (max-width: 900px) {
  .review-overview {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 560px) {
  .review-overview {
    grid-template-columns: 1fr;
  }
}
</style>
