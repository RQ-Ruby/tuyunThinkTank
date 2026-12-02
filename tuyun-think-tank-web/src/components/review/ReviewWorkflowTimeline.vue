<template>
  <section class="review-workflow">
    <div class="workflow-head">
      <div>
        <span class="workflow-kicker">APPROVAL WORKFLOW</span>
        <h3>{{ workflow?.statusText ? localeStore.entity(workflow.statusText) : localeStore.ll('Approval workflow', '审批流程') }}</h3>
        <p v-if="workflow?.roundNo">
          {{ localeStore.ll('Submission ', '第 ') }}{{ workflow.roundNo }} · {{ localeStore.ll('Resubmitted ', '已补交 ') }}{{ workflow.resubmitCount ?? 0 }} /
          {{ workflow.maxResubmitCount ?? 3 }}{{ localeStore.ll(' times', ' 次') }}
        </p>
      </div>
      <a-tag :color="statusColor">{{ workflow?.statusText ? localeStore.entity(workflow.statusText) : localeStore.ll('Not started', '未开始') }}</a-tag>
    </div>

    <a-alert
      v-if="workflow?.syncError"
      class="sync-alert"
      type="warning"
      show-icon
      :message="workflow.syncStatus === 'FAILED' ? localeStore.ll('Workflow engine sync failed', '流程引擎同步失败') : localeStore.ll('Workflow notice', '流程提示')"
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
        <strong>{{ localeStore.entity(step.title) }}</strong>
        <small>{{ localeStore.entity(step.caption) }}</small>
      </div>
    </div>

    <a-spin :spinning="!!loading">
      <div class="timeline-shell">
        <a-empty v-if="!loading && !events.length" :description="localeStore.ll('No approval events yet', '暂无审批事件')" />
        <a-timeline v-else class="event-timeline">
          <a-timeline-item
            v-for="event in events"
            :key="event.eventId"
            :color="eventColor(event.kind)"
          >
            <div class="event-row">
              <div class="event-main">
                <div class="event-title-line">
                  <strong>{{ displayEventTitle(event) }}</strong>
                  <a-tag v-if="event.submissionVersion" class="version-tag">
                    V{{ event.submissionVersion }}
                  </a-tag>
                  <a-tag v-if="event.decision" :color="decisionColor(event.decision)">
                    {{ decisionLabel(event.decision) }}
                  </a-tag>
                </div>
                <p v-if="event.description">{{ displayEventText(event.description) }}</p>
                <small v-if="event.actorName">{{ event.actorName }}</small>
              </div>
              <time>{{ formatTime(event.occurredAt) }}</time>
            </div>
          </a-timeline-item>
        </a-timeline>
      </div>
    </a-spin>

    <a-collapse v-if="workflow?.engineEvents?.length" ghost class="engine-collapse">
      <a-collapse-panel key="engine" :header="localeStore.ll('Flowable engine nodes', 'Flowable 引擎节点')">
        <div class="engine-list">
          <div v-for="task in workflow.engineEvents" :key="task.id" class="engine-row">
            <div>
              <strong>{{ task.nodeName || task.nodeKey }}</strong>
              <small>{{ task.nodeKey }} · {{ task.assignee || localeStore.ll('Unassigned candidate group', '候选组待领取') }}</small>
            </div>
            <a-tag :color="task.status === 'DONE' ? 'green' : 'orange'">
              {{ task.status === 'DONE' ? localeStore.ll('Completed', '已完成') : localeStore.ll('In progress', '进行中') }}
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
import { useLocaleStore } from '@/stores/useLocaleStore'
import {
  REVIEW_EVENT_COLOR,
  REVIEW_WORKFLOW_STATUS_COLOR,
  REVIEW_WORKFLOW_STEPS,
  reviewWorkflowStepIndex,
} from '@/constants/reviewWorkflow'

const localeStore = useLocaleStore()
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

const displayEventTitle = (event: any) => {
  if (!localeStore.isEnglish || !/[\u4e00-\u9fff]/.test(event.title || '')) return event.title
  const labels: Record<string, string> = {
    SUBMISSION: 'Asset submitted',
    AI_REVIEW: 'Automated review',
    MANUAL_REVIEW: 'Human review',
    DECISION: 'Review decision',
    RESUBMIT: 'Resubmitted',
    END: 'Workflow finished',
  }
  return labels[event.kind || ''] || localeStore.ll('Approval event', '审批事件')
}

const displayEventText = (value?: string) => {
  if (!value || !localeStore.isEnglish || !/[\u4e00-\u9fff]/.test(value)) return value
  return localeStore.ll('Approval details are recorded in the workflow history.', '审批详情已记录在流程历史中。')
}

const decisionLabel = (decision?: string) => {
  if (decision === 'PASS') return localeStore.ll('Approved', '通过')
  if (decision === 'RETURN') return localeStore.ll('Returned', '退回')
  if (decision === 'REJECT') return localeStore.ll('Rejected', '拒绝')
  if (decision === 'SUPERSEDED') return localeStore.ll('Superseded by a newer submission', '已被新提交替代')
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
.review-workflow{color:var(--ty-ink);font-family:var(--ty-font-ui)}.workflow-head{display:flex;align-items:flex-start;justify-content:space-between;gap:16px;margin-bottom:18px}.workflow-kicker{color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.16em;text-transform:uppercase}.workflow-head h3{margin:8px 0 4px;font-size:22px;font-weight:500;letter-spacing:-.035em}.workflow-head p{margin:0;color:var(--ty-muted);font-size:10px}.sync-alert{margin-bottom:16px}.workflow-rail{display:grid;grid-template-columns:repeat(5,minmax(0,1fr));padding:18px 10px 20px;border-top:1px solid var(--ty-line);border-bottom:1px solid var(--ty-line)}.workflow-rail.compact{padding:14px 6px 16px}.workflow-step{position:relative;display:flex;min-width:0;align-items:center;flex-direction:column;padding:0 8px;text-align:center}.workflow-step::after{position:absolute;top:14px;left:calc(50% + 18px);width:calc(100% - 36px);height:1px;background:var(--ty-line);content:''}.workflow-step:last-child::after{display:none}.step-marker{z-index:1;display:grid;width:29px;height:29px;color:var(--ty-muted);font-size:10px;border:1px solid var(--ty-line-strong);border-radius:50%;background:var(--ty-surface);place-items:center}.workflow-step strong{overflow:hidden;width:100%;margin-top:8px;color:var(--ty-muted);font-size:11px;font-weight:600;text-overflow:ellipsis;white-space:nowrap}.workflow-step small{display:none;margin-top:3px;color:var(--ty-muted-light);font-size:9px}.workflow-step.is-done .step-marker{color:var(--ty-surface);border-color:var(--ty-ink);background:var(--ty-ink)}.workflow-step.is-done::after{background:var(--ty-ink)}.workflow-step.is-active .step-marker{color:var(--ty-surface);border-color:var(--ty-olive);background:var(--ty-olive)}.workflow-step.is-active strong{color:var(--ty-ink)}.workflow-step.is-skipped{opacity:.4}.workflow-step.is-skipped .step-marker{border-style:dashed}.timeline-shell{min-height:80px;margin-top:20px}.event-timeline{margin-top:4px}.event-row{display:flex;align-items:flex-start;justify-content:space-between;gap:18px;padding-bottom:4px}.event-main{min-width:0}.event-title-line{display:flex;align-items:center;flex-wrap:wrap;gap:7px}.event-main strong{color:var(--ty-ink-soft);font-size:12px;font-weight:600}.event-main p{margin:4px 0;color:var(--ty-muted);font-size:10px;line-height:1.55}.event-main small,.event-row time{color:var(--ty-muted-light);font-size:9px}.event-row time{flex:0 0 auto}.version-tag{margin:0}.engine-collapse{margin-top:14px;border-top:1px solid var(--ty-line)}.engine-list{display:grid;gap:8px}.engine-row{display:grid;grid-template-columns:minmax(0,1fr) auto auto;align-items:center;gap:12px;padding:9px 11px;border:1px solid var(--ty-line)}.engine-row strong,.engine-row small{display:block}.engine-row strong{color:var(--ty-ink-soft);font-size:10px}.engine-row small,.engine-row time{margin-top:2px;color:var(--ty-muted);font-size:9px}@media(max-width:720px){.workflow-rail{grid-template-columns:1fr;gap:12px;padding:16px 0}.workflow-step{align-items:flex-start;flex-direction:row;gap:10px;text-align:left}.workflow-step::after{top:31px;left:14px;width:1px;height:calc(100% + 4px)}.workflow-step strong{margin-top:6px}.workflow-step small{display:block;margin-left:auto}.event-row{flex-direction:column;gap:4px}.engine-row{grid-template-columns:minmax(0,1fr) auto}.engine-row time{display:none}}
</style>
