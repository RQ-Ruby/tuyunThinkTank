<template>
  <section id="workflow" class="ab-section ab-workflow" data-reveal>
    <div class="ty-container">
      <div class="ab-section__marker">
        <span class="ab-kicker"><i></i>03 / WORKFLOW</span>
        <span class="ab-mono">FLOWABLE / BPMN</span>
      </div>

      <div class="ab-workflow__layout">
        <div class="ab-workflow__copy">
          <h2>{{ localeStore.ll('Every decision leaves a record.', '每个决定，都留下记录。') }}</h2>
          <p>
            {{ localeStore.ll('The review process is not a hidden status field. It is a real flow with a start, a decision, a return path and a bounded resubmit loop.', '审核不是藏在字段里的状态，而是一条真实的流程：开始、判断、退回与有上限的重提循环都清楚可见。') }}
          </p>
          <div class="ab-workflow__rules">
            <span><i></i>{{ localeStore.ll('Sequential handoff', '顺序执行') }}</span>
            <span><i></i>{{ localeStore.ll('Conditional branch', '条件分支') }}</span>
            <span><i></i>{{ localeStore.ll('Bounded loop', '有限循环') }}</span>
          </div>
          <router-link class="ab-text-link" to="/my_uploads">{{ localeStore.ll('Open review center', '打开审核中心') }} <span>↗</span></router-link>
        </div>

        <div class="ab-workflow__diagram">
          <div class="ab-workflow__diagram-top">
            <span class="ab-mono">APPROVAL / REVISION / RELEASE</span>
            <span class="ab-workflow__diagram-count">04 STAGES / 01 LOOP</span>
          </div>
          <div class="ab-workflow__canvas">
            <svg viewBox="0 0 760 360" fill="none" aria-hidden="true">
              <g class="workflow-grid">
                <path d="M0 90h760M0 180h760M0 270h760M120 0v360M260 0v360M400 0v360M540 0v360M680 0v360" />
              </g>
              <path class="workflow-path workflow-path--main" d="M86 132h126M302 132h128M520 132h132" />
              <path class="workflow-path workflow-path--return" d="M456 152v100c0 22-18 40-40 40H302v-62" />
              <path class="workflow-arrow" d="M196 126l16 6-16 6M418 126l16 6-16 6M636 126l16 6-16 6" />
              <path class="workflow-arrow workflow-arrow--return" d="M298 222l6-16 6 16" />
              <circle cx="86" cy="132" r="12" class="workflow-node workflow-node--solid" />
              <circle cx="302" cy="132" r="12" class="workflow-node" />
              <circle cx="520" cy="132" r="12" class="workflow-node" />
              <circle cx="652" cy="132" r="12" class="workflow-node workflow-node--solid" />
              <circle cx="302" cy="252" r="9" class="workflow-node" />
              <text x="583" y="94" class="workflow-small">HUMAN REVIEW</text>
              <text x="242" y="94" class="workflow-small">AUTOMATED</text>
            </svg>

            <div class="ab-workflow__node ab-workflow__node--submit">
              <span>01</span>
              <strong>{{ localeStore.ll('Submit', '提交') }}</strong>
              <small>{{ localeStore.ll('A version enters the queue', '版本进入队列') }}</small>
            </div>
            <div class="ab-workflow__node ab-workflow__node--check">
              <span>02</span>
              <strong>{{ localeStore.ll('Check', '检查') }}</strong>
              <small>{{ localeStore.ll('Risk and metadata', '风险与元数据') }}</small>
            </div>
            <div class="ab-workflow__node ab-workflow__node--decide">
              <span>03</span>
              <strong>{{ localeStore.ll('Decide', '决定') }}</strong>
              <small>{{ localeStore.ll('Reviewer action recorded', '记录审核动作') }}</small>
            </div>
            <div class="ab-workflow__node ab-workflow__node--publish">
              <span>04</span>
              <strong>{{ localeStore.ll('Publish', '发布') }}</strong>
              <small>{{ localeStore.ll('Available for reuse', '可供继续使用') }}</small>
            </div>
            <div class="ab-workflow__node ab-workflow__node--return">
              <span>↩</span>
              <strong>{{ localeStore.ll('Return', '退回') }}</strong>
              <small>{{ localeStore.ll('Revise, then resubmit', '修改后重新提交') }}</small>
            </div>
          </div>
          <div class="ab-workflow__diagram-foot">
            <span>{{ localeStore.ll('Every action carries an operator, opinion and timestamp.', '每个动作都带操作人、意见与时间。') }}</span>
            <span>↗</span>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<script setup lang="ts">
import { useLocaleStore } from '@/stores/useLocaleStore'

const localeStore = useLocaleStore()
</script>
