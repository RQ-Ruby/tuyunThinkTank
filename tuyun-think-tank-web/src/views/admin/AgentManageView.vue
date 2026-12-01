<template>
  <div class="agent-manage">
    <TyPageHeader
      kicker="Control room / Agent"
      title="助手治理"
      description="管理 ReAct 助手可调用的工具、权限边界与自动执行策略，并追踪真实执行结果。"
      :aside="tools.length + localeStore.ll(' tools · ', ' 个工具 · ') + calls.length + localeStore.ll(' recent calls', ' 条最近调用')"
    >
      <template #aside><a-button :loading="loading" @click="loadAll">{{ localeStore.ll('Refresh', '刷新数据') }}</a-button></template>
    </TyPageHeader>

    <div class="agent-layout">
      <section class="tool-panel">
        <div class="panel-head"><div><span class="ty-kicker">Tool registry</span><h2>{{ localeStore.ll('Tool Registry', '工具目录') }}</h2></div><span>{{ enabledCount }} / {{ tools.length }} {{ localeStore.ll('enabled', '已启用') }}</span></div>
        <a-spin :spinning="loading">
          <div v-if="tools.length" class="tool-index">
            <article v-for="(tool, index) in tools" :key="tool.toolName" class="tool-row" :class="{ disabled: !tool.enabled }">
              <span class="tool-index-number">{{ String(index + 1).padStart(2, '0') }}</span>
              <div class="tool-copy">
                <div class="tool-title"><strong>{{ displayToolName(tool.displayName, tool.toolName) }}</strong><code>{{ tool.toolName }}</code></div>
                <p>{{ displayToolDescription(tool) }}</p>
                <div class="tool-badges"><span v-if="!tool.requiresConfirmation">{{ tool.readOnly ? localeStore.ll('Read only', '只读') : localeStore.ll('Write', '写入') }}</span><span v-else>{{ localeStore.ll('Auto-executed', '自动执行') }}</span><span>{{ displayToolCategory(tool.category) }}</span></div>
              </div>
              <a-switch :checked="tool.enabled" :loading="togglingTool === tool.toolName" :disabled="Boolean(togglingTool)" size="small" @change="toggle(tool, $event)" />
            </article>
          </div>
          <TyEmptyState v-else :title="localeStore.ll('No tools registered', '工具目录为空')" :description="localeStore.ll('Sign in as an administrator to inspect registered agent tools.', '登录管理员账号后可查看当前注册的 Agent 工具。')" />
        </a-spin>
      </section>

      <aside class="audit-panel">
        <div class="panel-head"><div><span class="ty-kicker">Execution audit</span><h2>{{ localeStore.ll('Recent Calls', '最近调用') }}</h2></div><router-link to="/admin">{{ localeStore.ll('Overview', '总览') }} ↗</router-link></div>
        <a-spin :spinning="loading">
          <div v-if="calls.length" class="audit-list">
            <div v-for="call in calls" :key="call.id" class="audit-row">
              <span class="audit-state" :class="call.status?.toLowerCase()"></span>
              <div class="audit-copy"><strong>{{ displayToolName(call.displayName, call.toolName) }}</strong><p>{{ displayAuditText(call.summary || call.errorMessage) }}</p><small>turn #{{ call.turnId }} · {{ call.status }}</small></div>
            </div>
          </div>
          <TyEmptyState v-else :title="localeStore.ll('No calls yet', '还没有调用记录')" :description="localeStore.ll('Tool execution summaries appear after a curator conversation.', '发起一次图库策展对话后，工具执行摘要会显示在这里。')" />
        </a-spin>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { message } from 'ant-design-vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import TyEmptyState from '@/components/common/TyEmptyState.vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { listAgentToolCalls, listAgentTools, setAgentToolEnabled, type AgentToolCallVO, type AgentToolConfigVO } from '@/api/agentController'

const localeStore = useLocaleStore()
const tools = ref<AgentToolConfigVO[]>([])
const calls = ref<AgentToolCallVO[]>([])
const loading = ref(false)
const togglingTool = ref('')
const enabledCount = computed(() => tools.value.filter((tool) => tool.enabled).length)
const humanizeToolName = (toolName?: string) => (toolName || 'tool').split('_').filter(Boolean).map((part) => part.charAt(0).toUpperCase() + part.slice(1)).join(' ')
const displayToolName = (displayName?: string, toolName?: string) => {
  const translated = localeStore.entity(displayName)
  if (!localeStore.isEnglish || !translated || !/[\u4e00-\u9fff]/.test(translated)) return translated || humanizeToolName(toolName)
  return humanizeToolName(toolName)
}
const displayToolCategory = (category?: string) => {
  const translated = localeStore.entity(category)
  if (!localeStore.isEnglish || !translated || !/[\u4e00-\u9fff]/.test(translated)) return translated || localeStore.ll('General', '通用')
  return localeStore.ll('Archive', '图库')
}
const displayAuditText = (value?: string) => {
  if (!value?.trim()) return localeStore.ll('Call recorded', '调用已记录')
  if (localeStore.isEnglish && /[\u4e00-\u9fff]/.test(value)) return localeStore.ll('Execution recorded in the audit trail.', '执行结果已记录。')
  return value
}
const displayToolDescription = (tool: AgentToolConfigVO) => {
  const description = tool.description?.trim()
  if (!description) return localeStore.ll('No description', '暂无说明')
  if (localeStore.isEnglish && /[\u4e00-\u9fff]/.test(description)) return localeStore.ll('Registered assistant capability.', '已注册的助手能力。')
  return description
}

const loadAll = async () => {
  loading.value = true
  try {
    const [toolRes, callRes] = await Promise.all([listAgentTools(), listAgentToolCalls()])
    tools.value = toolRes.data.data ?? []
    calls.value = callRes.data.data ?? []
  } catch (error: any) {
    message.error(error?.message || localeStore.ll('Unable to load agent operations', 'Agent 管理数据加载失败'))
  } finally {
    loading.value = false
  }
}

const toggle = async (tool: AgentToolConfigVO, value: boolean | string | number) => {
  if (togglingTool.value) return
  togglingTool.value = tool.toolName
  try {
    await setAgentToolEnabled(tool.toolName, Boolean(value))
    tool.enabled = Boolean(value)
    message.success(tool.displayName + localeStore.ll(value ? ' enabled' : ' disabled', value ? ' 已启用' : ' 已停用'))
  } catch (error: any) {
    message.error(error?.message || localeStore.ll('Unable to update tool state', '工具状态更新失败'))
  } finally {
    togglingTool.value = ''
  }
}

onMounted(loadAll)
</script>

<style scoped>
.agent-manage{display:flex;height:calc(100dvh - var(--ty-header-height) - 110px);min-height:0;flex-direction:column;overflow:hidden}.agent-layout{display:grid;min-height:0;flex:1;grid-template-columns:minmax(0,1.45fr) minmax(320px,.55fr);gap:22px;margin-top:24px}.tool-panel,.audit-panel{display:flex;min-height:0;flex-direction:column;overflow:hidden;border-top:1px solid var(--ty-line-strong);padding-top:18px}.tool-panel :deep(.ant-spin-nested-loading),.audit-panel :deep(.ant-spin-nested-loading){display:flex;min-height:0;flex:1;flex-direction:column}.tool-panel :deep(.ant-spin-container),.audit-panel :deep(.ant-spin-container){min-height:0;height:100%;overflow:auto;padding-right:8px;scrollbar-gutter:stable}.panel-head{display:flex;align-items:flex-end;justify-content:space-between;gap:18px;padding-bottom:14px;border-bottom:1px solid var(--ty-line)}.panel-head h2{margin:8px 0 0;font-size:clamp(20px,1.8vw,25px);font-weight:500;letter-spacing:-.035em}.panel-head>span,.panel-head>a{color:var(--ty-muted);font-size:9px;font-weight:700;letter-spacing:.08em}.tool-index{display:flex;flex-direction:column}.tool-row{display:grid;grid-template-columns:34px minmax(0,1fr) auto;align-items:start;gap:16px;padding:19px 0;border-bottom:1px solid var(--ty-line)}.tool-row.disabled{opacity:.5}.tool-index-number{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:10px;font-style:italic}.tool-title{display:flex;align-items:baseline;flex-wrap:wrap;gap:10px}.tool-title strong{font-size:13px;font-weight:600}.tool-title code{color:var(--ty-muted);font-family:ui-monospace,SFMono-Regular,Menlo,monospace;font-size:9px}.tool-copy p{max-width:720px;margin:7px 0 0;color:var(--ty-muted);font-size:11px;line-height:1.7}.tool-badges{display:flex;flex-wrap:wrap;gap:5px;margin-top:9px}.tool-badges span{padding:2px 7px;color:var(--ty-muted);font-size:8px;border:1px solid var(--ty-line);border-radius:999px}.audit-list{display:flex;flex-direction:column}.audit-row{display:grid;grid-template-columns:8px minmax(0,1fr);align-items:start;gap:12px;padding:16px 0;border-bottom:1px solid var(--ty-line)}.audit-state{width:6px;height:6px;margin-top:5px;border-radius:50%;background:var(--ty-warning)}.audit-state.succeeded{background:var(--ty-success)}.audit-state.failed{background:var(--ty-danger)}.audit-copy{min-width:0}.audit-copy strong{font-size:11px;font-weight:600}.audit-copy p{margin:5px 0;color:var(--ty-muted);font-size:10px;line-height:1.55}.audit-copy small{color:var(--ty-muted-light);font-size:8px;letter-spacing:.04em}@media(max-width:1100px){.agent-manage{height:auto;overflow:visible}.agent-layout{grid-template-columns:1fr}.tool-panel,.audit-panel{height:min(72vh,720px)}.audit-panel{max-width:720px}}@media(max-width:600px){.tool-row{grid-template-columns:26px minmax(0,1fr) auto;gap:10px}.tool-title{align-items:flex-start;flex-direction:column;gap:3px}}
</style>
