<template>
  <section class="review-workflow">
    <div class="workflow-head">
      <div>
        <span class="workflow-kicker">APPROVAL WORKFLOW</span>
        <h3>{{ workflow?.statusText || '审批流程' }}</h3>
        <p v-if="workflow?.roundNo">
          第 {{ workflow.roundNo }} 次提交 · 已补交 {{ workflow.resubmitCount ?? 0 }} /
          {{ workflow.maxResubmitCount ?? 3 }} 次
        </p>
      </div>
      <a-tag :color="statusColor">{{ workflow?.statusText || '未开始' }}</a-tag>
    </div>

    <a-alert
      v-if="workflow?.syncError"
      class="sync-alert"
      type="warning"
      show-icon
      :message="workflow.syncStatus === 'FAILED' ? '流程引擎同步失败' : '流程提示'"
      :description="workflow.syncError"
    />

    <div class="workflow-rail" :class="{ compact }">
      <div
        v-for="(step, index) in REVIEW_WORKFLOW_STEPS"
        :key="step.key"
        class="workflow-step"
        :class="stepClass(index)"
      >
        <div class="step-marker">
          <span>{{ index + 1 }}</span>
        </div>
        <strong>{{ step.title }}</strong>
        <small>{{ step.caption }}</small>
      </div>
    </div>

    <a-spin :spinning="!!loading">
      <div class="timeline-shell">
        <a-empty v-if="!loading && !events.length" description="暂无审批事件" />
        <a-timeline v-else class="event-timeline">
          <a-timeline-item
            v-for="event in events"
            :key="event.eventId"
            :color="eventColor(event.kind)"
          >
            <div class="event-row">
              <div class="event-main">
                <div class="event-title-line">
                  <strong>{{ event.title }}</strong>
                  <a-tag v-if="event.submissionVersion" class="version-tag">
                    V{{ event.submissionVersion }}
                  </a-tag>
                  <a-tag v-if="event.decision" :color="decisionColor(event.decision)">
                    {{ decisionLabel(event.decision) }}
                  </a-tag>
                </div>
                <p v-if="event.description">{{ event.description }}</p>
                <small v-if="event.actorName">{{ event.actorName }}</small>
              </div>
              <time>{{ formatTime(event.occurredAt) }}</time>
            </div>
          </a-timeline-item>
        </a-timeline>
      </div>
    </a-spin>

    <a-collapse v-if="workflow?.engineEvents?.length" ghost class="engine-collapse">
      <a-collapse-panel key="engine" header="Flowable 引擎节点">
        <div class="engine-list">
          <div v-for="task in workflow.engineEvents" :key="task.id" class="engine-row">
            <div>
              <strong>{{ task.nodeName || task.nodeKey }}</strong>
              <small>{{ task.nodeKey }} · {{ task.assignee || '候选组待领取' }}</small>
            </div>
            <a-tag :color="task.status === 'DONE' ? 'green' : 'orange'">
              {{ task.status === 'DONE' ? '已完成' : '进行中' }}
            </a-tag>
            <time>{{ formatTime(task.startedAt) }}</time>
          </div>
        </div>
      </a-collapse-panel>
    </a-collapse>
  </section>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import dayjs from 'dayjs'
import {
  REVIEW_EVENT_COLOR,
  REVIEW_WORKFLOW_STATUS_COLOR,
  REVIEW_WORKFLOW_STEPS,
  reviewWorkflowStepIndex,
} from '@/constants/reviewWorkflow'

const props = withDefaults(
  defineProps<{
    workflow?: API.PictureReviewWorkflowVO
    loading?: boolean
    compact?: boolean
  }>(),
  {
    workflow: undefined,
    loading: false,
    compact: false,
  },
)

const events = computed(() => props.workflow?.events ?? [])
const statusColor = computed(
  () => REVIEW_WORKFLOW_STATUS_COLOR[props.workflow?.status ?? 'NOT_STARTED'] ?? 'default',
)
const activeIndex = computed(() => reviewWorkflowStepIndex(props.workflow?.status))
const isAuto = computed(() => props.workflow?.status === 'AUTO_APPROVED')

const stepClass = (index: number) => {
  if (isAuto.value && (index === 2 || index === 3)) return 'is-skipped'
  if (index < activeIndex.value) return 'is-done'
  if (index === activeIndex.value) return 'is-active'
  return ''
}

const eventColor = (kind?: string) => REVIEW_EVENT_COLOR[kind ?? ''] ?? 'gray'

const decisionLabel = (decision?: string) => {
  if (decision === 'PASS') return '通过'
  if (decision === 'RETURN') return '退回'
  if (decision === 'REJECT') return '拒绝'
  return decision ?? ''
}

const decisionColor = (decision?: string) => {
  if (decision === 'PASS') return 'green'
  if (decision === 'RETURN') return 'volcano'
  if (decision === 'REJECT') return 'red'
  return 'default'
}

const formatTime = (value?: string) => (value ? dayjs(value).format('MM-DD HH:mm') : '-')
</script>

<style scoped>
.review-workflow {
  font-family: Inter, 'PingFang SC', 'Microsoft YaHei', sans-serif;
  color: #26354d;
}

.workflow-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.workflow-kicker {
  color: #8a6a4d;
  font-size: 10px;
  font-weight: 800;
  letter-spacing: 1.8px;
}

.workflow-head h3 {
  margin: 5px 0 4px;
  font-size: 20px;
  line-height: 1.25;
}

.workflow-head p {
  margin: 0;
  color: #7b8798;
  font-size: 12px;
}

.sync-alert {
  margin-bottom: 16px;
}

.workflow-rail {
  display: grid;
  grid-template-columns: repeat(5, minmax(0, 1fr));
  gap: 0;
  padding: 18px 10px 20px;
  border: 1px solid #e7ebf1;
  border-radius: 16px;
  background: linear-gradient(180deg, #fbfcfe, #f6f8fb);
}

.workflow-rail.compact {
  padding: 14px 6px 16px;
}

.workflow-step {
  position: relative;
  display: flex;
  align-items: center;
  flex-direction: column;
  min-width: 0;
  padding: 0 8px;
  text-align: center;
}

.workflow-step::after {
  position: absolute;
  top: 14px;
  left: calc(50% + 18px);
  width: calc(100% - 36px);
  height: 2px;
  background: #dde3eb;
  content: '';
}

.workflow-step:last-child::after {
  display: none;
}

.step-marker {
  z-index: 1;
  display: grid;
  width: 29px;
  height: 29px;
  place-items: center;
  border: 2px solid #d9e0e8;
  border-radius: 50%;
  color: #9aa5b4;
  background: #fff;
  font-size: 11px;
  font-weight: 800;
}

.workflow-step strong {
  overflow: hidden;
  width: 100%;
  margin-top: 8px;
  color: #5c6879;
  font-size: 12px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.workflow-step small {
  display: none;
  margin-top: 3px;
  color: #9aa5b4;
  font-size: 10px;
}

.workflow-step.is-done .step-marker {
  border-color: #156f66;
  color: #fff;
  background: #156f66;
}

.workflow-step.is-done::after {
  background: #156f66;
}

.workflow-step.is-active .step-marker {
  border-color: #9d6b44;
  color: #fff;
  background: #9d6b44;
  box-shadow: 0 0 0 5px rgba(157, 107, 68, 0.13);
}

.workflow-step.is-active strong {
  color: #7f5433;
}

.workflow-step.is-skipped {
  opacity: 0.45;
}

.workflow-step.is-skipped .step-marker {
  border-style: dashed;
}

.timeline-shell {
  min-height: 80px;
  margin-top: 20px;
}

.event-timeline {
  margin-top: 4px;
}

.event-row {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 18px;
  padding-bottom: 4px;
}

.event-main {
  min-width: 0;
}

.event-title-line {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 7px;
}

.event-main strong {
  color: #26354d;
  font-size: 14px;
}

.event-main p {
  margin: 4px 0;
  color: #68778a;
  font-size: 12px;
  line-height: 1.55;
}

.event-main small,
.event-row time {
  color: #9aa5b4;
  font-size: 11px;
}

.event-row time {
  flex: 0 0 auto;
}

.version-tag {
  margin: 0;
}

.engine-collapse {
  margin-top: 14px;
  border-top: 1px solid #edf0f4;
}

.engine-list {
  display: grid;
  gap: 8px;
}

.engine-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto auto;
  align-items: center;
  gap: 12px;
  padding: 9px 11px;
  border: 1px solid #edf0f4;
  border-radius: 10px;
  background: #fbfcfe;
}

.engine-row strong,
.engine-row small {
  display: block;
}

.engine-row strong {
  color: #3d4c61;
  font-size: 12px;
}

.engine-row small,
.engine-row time {
  margin-top: 2px;
  color: #93a0b0;
  font-size: 10px;
}

@media (max-width: 720px) {
  .workflow-rail {
    grid-template-columns: 1fr;
    gap: 12px;
  }

  .workflow-step {
    align-items: flex-start;
    flex-direction: row;
    gap: 10px;
    text-align: left;
  }

  .workflow-step::after {
    top: 31px;
    left: 14px;
    width: 2px;
    height: calc(100% + 4px);
  }

  .workflow-step strong {
    margin-top: 6px;
  }

  .workflow-step small {
    display: block;
    margin-left: auto;
  }

  .event-row {
    flex-direction: column;
    gap: 4px;
  }

  .engine-row {
    grid-template-columns: minmax(0, 1fr) auto;
  }

  .engine-row time {
    display: none;
  }
}
</style>
