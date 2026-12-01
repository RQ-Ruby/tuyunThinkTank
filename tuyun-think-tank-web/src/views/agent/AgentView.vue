<template>
  <div class="agent-page ty-container">
    <header class="agent-page-head">
      <div class="agent-page-intro">
        <span class="ty-kicker">AI curator / ReAct workspace</span>
        <h1>{{ localeStore.ll('Ask the archive.', '把问题交给图库。') }} <span>{{ localeStore.ll('Leave with a direction.', '带着方向离开。') }}</span></h1>
        <p>{{ localeStore.ll('A working assistant for finding, comparing and preparing visual assets. Tool calls stay visible, and every write action asks for confirmation.', '一个用于查找、比较与整理视觉素材的工作助手。工具调用保持可见，所有写入动作都会先确认。') }}</p>
      </div>
      <div class="agent-page-meta">
        <span>{{ localeStore.ll('LIVE SESSION', '实时会话') }}</span>
        <strong>{{ sessionStatus }}</strong>
        <small>{{ localeStore.ll('Visible assets only', '仅返回可见素材') }}</small>
      </div>
    </header>

    <div class="agent-workspace">
      <aside class="agent-rail">
        <div class="rail-heading">
          <span class="ty-kicker">Conversations</span>
          <button type="button" :aria-label="localeStore.ll('New conversation', '新对话')" @click="newChat">＋</button>
        </div>
        <a-select
          v-if="agent.chats.length"
          :value="agent.activeChat?.id"
          :options="chatOptions"
          class="agent-chat-select"
          :placeholder="localeStore.ll('Choose a conversation', '选择会话')"
          @change="changeChat"
        />
        <button type="button" class="rail-new-chat" :disabled="agent.running" @click="newChat">{{ localeStore.ll('Start a new conversation', '开始新对话') }} <span>↗</span></button>

        <div class="rail-section">
          <span class="rail-label">{{ localeStore.ll('Session context', '会话上下文') }}</span>
          <div class="context-card">
            <strong>{{ contextTitle }}</strong>
            <p>{{ contextHint }}</p>
          </div>
        </div>

        <div class="rail-section rail-principles">
          <span class="rail-label">{{ localeStore.ll('Working contract', '工作约定') }}</span>
          <div><span>01</span><p>{{ localeStore.ll('Only assets you can see', '只检索你有权查看的素材') }}</p></div>
          <div><span>02</span><p>{{ localeStore.ll('Tool calls remain visible', '工具调用始终可见') }}</p></div>
          <div><span>03</span><p>{{ localeStore.ll('Writes require confirmation', '写入动作必须确认') }}</p></div>
        </div>
      </aside>

      <main class="agent-thread">
        <div ref="threadScroller" class="message-scroller">
          <div v-if="!agent.hasMessages" class="thread-empty">
            <span class="empty-mark"><PictureOutlined /></span>
            <span class="ty-kicker">{{ localeStore.ll('Ready when you are', '随时可以开始') }}</span>
            <h2>{{ localeStore.ll('What are you trying to make?', '你正在准备什么？') }}</h2>
            <p>{{ localeStore.ll('Describe a use case, attach a reference, or start from the assets already visible in the archive.', '描述用途、上传参考图，或者从当前可见的图库素材开始。') }}</p>
            <div class="starter-list">
              <button v-for="(item, index) in starters" :key="item" type="button" :disabled="agent.running" @click="sendStarter(item)">
                <span>{{ String(index + 1).padStart(2, '0') }}</span>{{ item }} <b>↗</b>
              </button>
            </div>
          </div>

          <div v-for="message in agent.messages" :key="message.key" class="message-row" :class="message.role">
            <div v-if="message.role === 'user'" class="user-bubble">{{ message.content }}</div>
            <div v-else class="assistant-block">
              <div v-if="message.toolEvents?.length" class="tool-timeline">
                <div v-for="(tool, index) in message.toolEvents" :key="`${tool.callId || index}-${index}`" class="tool-event" :class="tool.status">
                  <span class="tool-state"><LoadingOutlined v-if="tool.status === 'running'" spin /><CheckCircleFilled v-else-if="tool.status === 'success'" /><CloseCircleFilled v-else /></span>
                  <div class="tool-copy"><strong>{{ displayToolName(tool.displayName, tool.toolName) }}</strong><span>{{ displayToolSummary(tool.summary, tool.status) }}</span></div>
                </div>
              </div>
              <div v-if="message.content" class="assistant-text" :class="{ streaming: message.streaming }">{{ message.content }}</div>
              <div v-if="message.candidates?.length" class="candidate-grid">
                <button v-for="candidate in message.candidates" :key="candidate.itemId" type="button" class="candidate-card" :class="{ selected: candidate.selected }" :disabled="Boolean(agent.actionPending)" @click="agent.selectCandidate(candidate)">
                  <div class="candidate-image-wrap">
                    <img :src="candidate.picture?.thumbnailUrl || candidate.picture?.url" :alt="localeStore.entity(candidate.picture?.name) || localeStore.ll('Candidate image', '候选图片')" loading="lazy" />
                    <span class="candidate-index">{{ String(candidate.sequenceNo).padStart(2, '0') }}</span>
                    <span v-if="candidate.selected" class="selected-mark"><CheckOutlined /></span>
                  </div>
                  <div class="candidate-copy"><strong>{{ localeStore.entity(candidate.picture?.name) || localeStore.ll('Archive asset', '图库素材') }}</strong><span>{{ localeStore.entity(candidate.reason) || localeStore.ll('Archive match', '图库匹配') }}</span></div>
                </button>
              </div>
              <div v-if="message.type === 'error'" class="agent-error">{{ message.content }}</div>
              <div v-if="message.streaming" class="thinking-line"><span></span><span></span><span></span>{{ localeStore.ll('Organising the archive result', '正在整理图库结果') }}</div>
            </div>
          </div>

          <div v-if="agent.actionError" class="agent-error">{{ agent.actionError }}</div>
          <div v-if="agent.confirmation" class="confirmation-card">
            <div class="confirmation-head"><SafetyCertificateOutlined /><span>{{ localeStore.ll('Confirmation required', '需要你的确认') }}</span></div>
            <strong>{{ agent.confirmation.message }}</strong>
            <p>{{ confirmationDetail }}</p>
            <div class="confirmation-actions">
              <button type="button" :disabled="Boolean(agent.actionPending)" @click="agent.confirmAction(false)">{{ localeStore.ll('Cancel', '取消') }}</button>
              <button type="button" class="confirm-button" :disabled="Boolean(agent.actionPending)" @click="agent.confirmAction(true)">{{ localeStore.ll('Confirm action', '确认执行') }} <span>→</span></button>
            </div>
          </div>
          <div v-if="agent.running && !agent.confirmation" class="running-strip"><span class="pulse-dot"></span><span>{{ displayProgress }}</span><button type="button" :disabled="Boolean(agent.actionPending)" @click="agent.cancel">{{ localeStore.ll('Stop', '停止') }}</button></div>
          <div v-if="agent.followups.length" class="followup-bar"><span>{{ localeStore.ll('Continue with', '继续追问') }}</span><button v-for="item in agent.followups" :key="item" type="button" :disabled="agent.running" @click="sendStarter(item)">{{ item }}</button></div>
          <div ref="threadEnd"></div>
        </div>

        <div class="agent-composer">
          <div v-if="agent.attachments.length" class="attachment-row"><a-tag v-for="file in agent.attachments" :key="file.id" closable @close="agent.removeAttachment(file.id)">{{ file.originalName }}</a-tag></div>
          <div class="composer-box">
            <a-textarea v-model:value="draft" :auto-size="{ minRows: 2, maxRows: 6 }" :placeholder="localeStore.ll('Describe the image, the use case, or what you want to compare…', '描述画面、用途，或者你想比较的内容…')" :disabled="agent.running" @pressEnter="handleEnter" />
            <div class="composer-actions">
              <button type="button" class="composer-tool" :disabled="agent.running || Boolean(agent.actionPending)" @click="pickFile"><PaperClipOutlined /> {{ localeStore.ll('Attach reference', '附加参考图') }}</button>
              <input ref="fileInput" class="hidden-file" type="file" accept="image/*" @change="onFileChange" />
              <button type="button" class="send-button" :disabled="!draft.trim() || agent.running" @click="sendDraft"><SendOutlined /></button>
            </div>
          </div>
          <div class="composer-note"><span>{{ localeStore.ll('Enter to send · Shift + Enter for a new line', 'Enter 发送 · Shift + Enter 换行') }}</span><span>{{ localeStore.ll('Private session · local test environment', '私有会话 · 本地测试环境') }}</span></div>
        </div>
      </main>

      <aside class="agent-inspector">
        <div class="inspector-heading"><span class="ty-kicker">Turn inspector</span><span class="status-dot" :class="{ busy: agent.running }"></span></div>
        <div class="inspector-state">
          <span>{{ localeStore.ll('Current state', '当前状态') }}</span>
          <strong>{{ sessionStatus }}</strong>
          <p>{{ sessionStatusNote }}</p>
        </div>
        <div class="inspector-section">
          <span class="rail-label">{{ localeStore.ll('Tool policy', '工具策略') }}</span>
          <div class="policy-row"><span>R</span><div><strong>{{ localeStore.ll('Read', '读取') }}</strong><small>{{ localeStore.ll('Search and compare', '检索与比较') }}</small></div></div>
          <div class="policy-row"><span>W</span><div><strong>{{ localeStore.ll('Write', '写入') }}</strong><small>{{ localeStore.ll('Requires confirmation', '需要确认') }}</small></div></div>
          <div class="policy-row"><span>L</span><div><strong>{{ localeStore.ll('Local graph', '本地图谱') }}</strong><small>{{ localeStore.ll('Neo4j relationships', 'Neo4j 关系') }}</small></div></div>
        </div>
        <div class="inspector-section inspector-foot">
          <span class="rail-label">{{ localeStore.ll('Session scope', '会话范围') }}</span>
          <p>{{ localeStore.ll('Results are filtered by your current account and workspace access.', '结果会按当前账号与空间权限过滤。') }}</p>
        </div>
      </aside>
    </div>


  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import { message } from 'ant-design-vue'
import { BulbOutlined, CheckCircleFilled, CheckOutlined, CloseCircleFilled, LoadingOutlined, PaperClipOutlined, PictureOutlined, SafetyCertificateOutlined, SendOutlined } from '@ant-design/icons-vue'
import { useAgentStore } from '@/stores/useAgentStore'
import { useLocaleStore } from '@/stores/useLocaleStore'

const route = useRoute()
const localeStore = useLocaleStore()
const agent = useAgentStore()
const draft = ref('')
const fileInput = ref<HTMLInputElement>()
const threadScroller = ref<HTMLElement>()
const threadEnd = ref<HTMLElement>()
const chatOptions = computed(() => agent.chats.map((chat) => ({ label: localeStore.entity(chat.title) || localeStore.ll('Untitled conversation', '未命名对话'), value: chat.id })))
const starters = computed(() => [
  localeStore.ll('Find horizontal images for a welcome poster', '找几张适合迎新海报的横图'),
  localeStore.ll('Compare the negative space in these images', '比较一下这几张图的留白'),
  localeStore.ll('Use a reference image to find similar assets', '用参考图找相似素材'),
])
const pictureId = computed(() => {
  const value = Array.isArray(route.query.pictureId) ? route.query.pictureId[0] : route.query.pictureId
  const parsed = Number(value)
  return Number.isSafeInteger(parsed) && parsed > 0 ? parsed : undefined
})
const contextTitle = computed(() => {
  if (pictureId.value) return localeStore.ll('Selected archive asset', '已选图库素材')
  if (agent.activeChat?.contextSpaceId) return localeStore.ll('Workspace ', '空间 ') + agent.activeChat.contextSpaceId
  return localeStore.ll('Public archive', '公共图库')
})
const contextHint = computed(() => pictureId.value ? localeStore.ll('The asset context will be included in this session.', '本次会话会带上当前素材上下文。') : localeStore.ll('All candidates respect your current visibility scope.', '所有候选都会遵守当前可见范围。'))
const sessionStatus = computed(() => agent.running ? localeStore.ll('Working', '处理中') : agent.confirmation ? localeStore.ll('Awaiting confirmation', '等待确认') : localeStore.ll('Ready', '就绪'))
const displayProgress = computed(() => {
  const progress = agent.progress
  if (!progress || !localeStore.isEnglish || !/[\u4e00-\u9fff]/.test(progress)) return progress || localeStore.ll('Assistant working', '助手正在处理')
  const labels: Record<string, string> = {
    '正在理解图库需求': 'Understanding the archive request',
    '正在连接图库助手': 'Connecting to the archive assistant',
    '正在处理': 'Working through the archive',
    '等待你的确认': 'Waiting for your confirmation',
    '连接中断，正在等待重连': 'Connection interrupted. Waiting to reconnect.',
  }
  return labels[progress] || localeStore.ll('Assistant working', '助手正在处理')
})
const displayToolName = (displayName?: string, toolName?: string) => {
  const translated = localeStore.entity(displayName)
  if (!localeStore.isEnglish || !translated || !/[\u4e00-\u9fff]/.test(translated)) return translated || toolName || localeStore.ll('Archive tool', '图库工具')
  return (toolName || 'archive_tool').split('_').filter(Boolean).map((part) => part.charAt(0).toUpperCase() + part.slice(1)).join(' ')
}
const displayToolSummary = (summary: string | undefined, status: string) => {
  if (localeStore.isEnglish && summary && /[\u4e00-\u9fff]/.test(summary)) return status === 'running' ? localeStore.ll('Running', '正在执行') : localeStore.ll('Completed', '已完成')
  return summary || (status === 'running' ? localeStore.ll('Running…', '正在执行…') : localeStore.ll('Completed', '已完成'))
}
const sessionStatusNote = computed(() => agent.running ? localeStore.ll('The assistant is using a visible tool sequence.', '助手正在执行可追踪的工具步骤。') : agent.confirmation ? localeStore.ll('A write action is paused until you approve it.', '写入动作会在确认前暂停。') : localeStore.ll('No pending actions.', '当前没有待处理动作。'))
const confirmationDetail = computed(() => {
  const payload = agent.confirmation?.payload
  if (!payload) return localeStore.ll('Confirm the object, goal and impact before continuing.', '请确认对象、目标和影响范围。')
  return payload.message || localeStore.ll('Target: ', '操作对象：') + (payload.pictureId || payload.taskId || payload.submissionId || localeStore.ll('current candidate', '当前候选'))
})

const scrollToEnd = async () => { await nextTick(); threadScroller.value?.scrollTo({ top: threadScroller.value.scrollHeight, behavior: 'smooth' }) }
watch(() => [agent.messages.length, agent.messages.map((item) => item.content).join('|'), agent.confirmation], scrollToEnd)

const changeChat = async (chatId: number) => { try { await agent.openChat(chatId); await scrollToEnd() } catch (error: any) { message.error(error?.message || localeStore.ll('Unable to load conversation', '会话加载失败')) } }
const newChat = async () => { if (agent.running) return; try { await agent.newChat(agent.activeChat?.contextSpaceId); draft.value = ''; await scrollToEnd() } catch (error: any) { message.error(error?.message || localeStore.ll('Unable to create conversation', '创建会话失败')) } }
const sendDraft = async () => { const value = draft.value.trim(); if (!value || agent.running) return; draft.value = ''; await agent.send(value, undefined, pictureId.value); await scrollToEnd() }
const sendStarter = async (value: string) => { if (agent.running) return; draft.value = ''; await agent.send(value, undefined, pictureId.value); await scrollToEnd() }
const handleEnter = (event: KeyboardEvent) => { if (!event.shiftKey) { event.preventDefault(); void sendDraft() } }
const pickFile = () => fileInput.value?.click()
const onFileChange = async (event: Event) => { const file = (event.target as HTMLInputElement).files?.[0]; if (!file) return; try { await agent.attach(file) } catch (error: any) { message.error(error?.message || localeStore.ll('Attachment upload failed', '附件上传失败')) } finally { if (fileInput.value) fileInput.value.value = '' } }

onMounted(async () => {
  window.scrollTo(0, 0)
  try { await agent.bootstrap() } catch (error: any) { message.error(error?.message || localeStore.ll('Unable to open the curator', '策展助手打开失败')) }
  if (pictureId.value) draft.value = localeStore.ll('Analyse this asset and suggest related or visually similar selections.', '分析当前素材，并推荐同主题或画面相似的素材。')
  await scrollToEnd()
})
</script>

<style scoped>
.agent-page{padding-top:24px;padding-bottom:10px}.agent-page-head{display:grid;grid-template-columns:minmax(0,1fr) minmax(220px,260px);align-items:center;gap:32px;padding-bottom:18px;border-bottom:1px solid var(--ty-line-strong)}.agent-page-intro h1{margin:12px 0 10px;font-size:clamp(26px,2.5vw,34px);font-weight:450;letter-spacing:-.035em;line-height:1.1}.agent-page-intro h1 span{color:var(--ty-muted)}.agent-page-intro p{max-width:780px;margin:0;color:var(--ty-muted);font-size:12px;line-height:1.7}.agent-page-meta{display:flex;align-items:flex-end;flex-direction:column;gap:6px;color:var(--ty-muted);text-align:right}.agent-page-meta span,.rail-label,.inspector-state>span{color:var(--ty-muted-light);font-size:8px;font-weight:700;letter-spacing:.16em;text-transform:uppercase}.agent-page-meta strong{font-size:20px;font-weight:500;letter-spacing:-.03em}.agent-page-meta small{color:var(--ty-muted-light);font-size:9px}.agent-workspace{display:grid;grid-template-columns:220px minmax(0,1fr) 240px;gap:18px;height:clamp(340px,calc(100vh - 285px),720px);min-height:0;margin-top:18px}.agent-rail,.agent-thread,.agent-inspector{border-top:1px solid var(--ty-line-strong)}.agent-rail{min-height:0;overflow-y:auto;padding:16px 14px 0 0;border-right:1px solid var(--ty-line)}.rail-heading,.inspector-heading{display:flex;align-items:center;justify-content:space-between;gap:12px;padding-bottom:14px;border-bottom:1px solid var(--ty-line)}.rail-heading button{border:0;background:transparent;color:var(--ty-ink);font-size:19px;cursor:pointer}.agent-chat-select{width:100%;margin-top:14px}.agent-chat-select :deep(.ant-select-selection-item){font-size:10px}.rail-new-chat{display:flex;justify-content:space-between;width:100%;padding:11px 0;color:var(--ty-ink);font-size:10px;font-weight:700;text-align:left;border:0;border-bottom:1px solid var(--ty-line);background:transparent;cursor:pointer}.rail-new-chat span{font-size:16px;font-weight:400}.rail-section{padding:22px 0;border-bottom:1px solid var(--ty-line)}.rail-label{display:block}.context-card{margin-top:12px}.context-card strong{display:block;font-size:13px;font-weight:500}.context-card p{margin:5px 0 0;color:var(--ty-muted);font-size:10px;line-height:1.6}.rail-principles{display:flex;flex-direction:column;gap:12px}.rail-principles>div{display:grid;grid-template-columns:22px 1fr;gap:8px}.rail-principles>div>span{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:9px;font-style:italic}.rail-principles p{margin:0;color:var(--ty-muted);font-size:10px;line-height:1.5}.agent-thread{display:flex;min-width:0;min-height:0;flex-direction:column;overflow:hidden;padding:0 18px;background:var(--ty-surface)}.thread-empty{display:flex;min-height:100%;align-items:center;justify-content:center;flex-direction:column;padding:30px 18px;text-align:center}.empty-mark{display:grid;width:56px;height:56px;margin-bottom:18px;color:var(--ty-muted);font-size:21px;border:1px solid var(--ty-line-strong);border-radius:50%;place-items:center}.thread-empty h2{margin:14px 0 8px;font-size:clamp(24px,2.4vw,32px);font-weight:500;letter-spacing:-.05em}.thread-empty p{max-width:430px;margin:0;color:var(--ty-muted);font-size:12px;line-height:1.8}.starter-list{display:flex;width:min(100%,500px);flex-direction:column;gap:7px;margin-top:26px}.starter-list button{display:grid;grid-template-columns:30px minmax(0,1fr) auto;align-items:center;gap:10px;padding:12px 13px;color:var(--ty-ink-soft);font-size:10px;text-align:left;border:1px solid var(--ty-line);background:var(--ty-paper);cursor:pointer;transition:border-color .2s ease,transform .2s ease}.starter-list button:hover{border-color:var(--ty-ink);transform:translateX(3px)}.starter-list button>span{color:var(--ty-muted-light);font-family:var(--ty-font-serif);font-size:9px;font-style:italic}.starter-list button b{font-weight:400}.message-scroller{min-height:0;flex:1;overflow-y:auto}.message-row{display:flex;padding:18px 0;border-bottom:1px solid var(--ty-line)}.message-row.user{justify-content:flex-end}.user-bubble{max-width:78%;padding:12px 14px;color:var(--ty-ink-soft);font-size:12px;line-height:1.7;background:var(--ty-paper-deep)}.assistant-block{max-width:820px;color:var(--ty-ink-soft);font-size:13px;line-height:1.8}.assistant-text{white-space:pre-wrap}.assistant-text.streaming::after{display:inline-block;width:5px;height:14px;margin-left:3px;vertical-align:-2px;content:'';background:var(--ty-ink);animation:agent-blink 1s infinite}.tool-timeline{margin:0 0 14px;border-left:1px solid var(--ty-line-strong)}.tool-event{display:flex;align-items:flex-start;gap:9px;padding:6px 0 6px 10px}.tool-state{color:var(--ty-muted);font-size:12px}.tool-event.success .tool-state{color:var(--ty-success)}.tool-event.failed .tool-state{color:var(--ty-danger)}.tool-copy{display:flex;min-width:0;flex-direction:column}.tool-copy strong{font-size:10px;font-weight:600}.tool-copy span{overflow:hidden;margin-top:2px;color:var(--ty-muted);font-size:9px;text-overflow:ellipsis;white-space:nowrap}.candidate-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:10px;margin-top:14px}.candidate-card{min-width:0;padding:0;overflow:hidden;text-align:left;border:1px solid var(--ty-line);background:var(--ty-surface);cursor:pointer;transition:border-color .2s ease,transform .2s ease}.candidate-card:hover{border-color:var(--ty-ink);transform:translateY(-2px)}.candidate-card.selected{border:2px solid var(--ty-ink)}.candidate-image-wrap{position:relative;height:132px;overflow:hidden;background:var(--ty-paper-deep)}.candidate-image-wrap img{width:100%;height:100%;object-fit:cover;filter:grayscale(.12);transition:transform .4s ease}.candidate-card:hover img{transform:scale(1.035)}.candidate-index{position:absolute;top:8px;left:8px;padding:3px 6px;color:var(--ty-surface);font-size:8px;font-weight:700;background:rgba(17,17,15,.62)}.selected-mark{position:absolute;top:8px;right:8px;display:grid;width:20px;height:20px;color:var(--ty-surface);font-size:10px;background:var(--ty-ink);place-items:center}.candidate-copy{display:flex;flex-direction:column;padding:10px}.candidate-copy strong{overflow:hidden;font-size:11px;font-weight:600;text-overflow:ellipsis;white-space:nowrap}.candidate-copy span{overflow:hidden;margin-top:3px;color:var(--ty-muted);font-size:9px;text-overflow:ellipsis;white-space:nowrap}.agent-error{margin-top:12px;padding:10px 12px;color:var(--ty-danger);font-size:10px;border:1px solid rgba(127,63,56,.25);background:rgba(127,63,56,.04)}.thinking-line,.running-strip{display:flex;align-items:center;gap:7px;color:var(--ty-muted);font-size:9px}.thinking-line{margin-top:10px}.thinking-line span{width:4px;height:4px;border-radius:50%;background:var(--ty-muted);animation:agent-pulse 1.2s infinite}.thinking-line span:nth-child(2){animation-delay:.15s}.thinking-line span:nth-child(3){animation-delay:.3s}.confirmation-card{margin:16px 0;padding:15px;border:1px solid rgba(120,102,75,.38);background:rgba(120,102,75,.055)}.confirmation-head{display:flex;align-items:center;gap:6px;color:var(--ty-warning);font-size:9px;font-weight:700}.confirmation-card>strong{display:block;margin-top:8px;font-size:12px}.confirmation-card>p{margin:5px 0 0;color:var(--ty-muted);font-size:10px;line-height:1.6}.confirmation-actions{display:flex;justify-content:flex-end;gap:8px;margin-top:12px}.confirmation-actions button{padding:8px 11px;color:var(--ty-ink);font-size:10px;font-weight:700;border:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.confirmation-actions .confirm-button{color:var(--ty-surface);border-color:var(--ty-ink);background:var(--ty-ink)}.running-strip{margin:12px 0;padding:9px 10px;border:1px solid var(--ty-line)}.running-strip button{margin-left:auto;padding:0;color:var(--ty-muted);font-size:9px;border:0;border-bottom:1px solid var(--ty-line-strong);background:transparent;cursor:pointer}.pulse-dot,.status-dot{width:6px;height:6px;border-radius:50%;background:var(--ty-success)}.pulse-dot{background:var(--ty-warning);animation:agent-pulse 1.2s infinite}.status-dot.busy{background:var(--ty-warning);animation:agent-pulse 1.2s infinite}.agent-inspector{min-height:0;overflow-y:auto;padding:16px 0 0 4px}.inspector-state{padding:20px 0;border-bottom:1px solid var(--ty-line)}.inspector-state strong{display:block;margin-top:9px;font-size:22px;font-weight:500;letter-spacing:-.04em}.inspector-state p{margin:6px 0 0;color:var(--ty-muted);font-size:10px;line-height:1.6}.inspector-section{padding:20px 0;border-bottom:1px solid var(--ty-line)}.policy-row{display:grid;grid-template-columns:23px 1fr;gap:8px;margin-top:13px}.policy-row>span{display:grid;width:20px;height:20px;color:var(--ty-muted);font-family:var(--ty-font-serif);font-size:9px;font-style:italic;border:1px solid var(--ty-line);place-items:center}.policy-row div{display:flex;flex-direction:column}.policy-row strong{font-size:10px;font-weight:600}.policy-row small{margin-top:2px;color:var(--ty-muted);font-size:9px}.inspector-foot p{margin:9px 0 0;color:var(--ty-muted);font-size:10px;line-height:1.7}.agent-composer{flex:0 0 auto;padding:12px 0 0;margin-top:12px;border-top:1px solid var(--ty-line-strong)}.composer-box{padding:10px 11px;border:1px solid var(--ty-line-strong);background:var(--ty-surface);transition:border-color .2s ease}.composer-box:focus-within{border-color:var(--ty-ink)}.composer-box :deep(.ant-input){padding:0;color:var(--ty-ink);font-size:12px;line-height:1.7;border:0;background:transparent;box-shadow:none;resize:none}.composer-actions{display:flex;align-items:center;justify-content:space-between;margin-top:8px}.composer-tool{display:inline-flex;align-items:center;gap:6px;padding:0;color:var(--ty-muted);font-size:9px;border:0;background:transparent;cursor:pointer}.composer-tool:hover{color:var(--ty-ink)}.send-button{display:grid;width:34px;height:34px;color:var(--ty-surface);font-size:14px;border:1px solid var(--ty-ink);border-radius:50%;background:var(--ty-ink);place-items:center;cursor:pointer}.send-button:disabled,.composer-tool:disabled{opacity:.35;cursor:not-allowed}.hidden-file{display:none}.composer-note,.followup-bar{display:flex;justify-content:space-between;gap:12px;color:var(--ty-muted-light);font-size:8px}.composer-note{padding:8px 0 0}.followup-bar{align-items:center;margin-top:12px;padding:10px 0;border-top:1px solid var(--ty-line)}.followup-bar>span{letter-spacing:.08em;text-transform:uppercase}.followup-bar button{padding:5px 9px;color:var(--ty-muted);font-size:9px;border:1px solid var(--ty-line);border-radius:999px;background:transparent;cursor:pointer}.followup-bar button:hover{color:var(--ty-ink);border-color:var(--ty-line-strong)}.attachment-row{margin-bottom:7px}@keyframes agent-blink{50%{opacity:0}}@keyframes agent-pulse{0%,100%{opacity:.35;transform:scale(.8)}50%{opacity:1;transform:scale(1)}}@media(max-width:1100px){.agent-workspace{grid-template-columns:180px minmax(0,1fr)}.agent-inspector{display:none}}@media(max-width:800px){.agent-page{padding-top:18px}.agent-page-head{grid-template-columns:1fr;gap:12px;padding-bottom:14px}.agent-page-meta{display:none}.agent-workspace{grid-template-columns:1fr;height:calc(100dvh - 245px);min-height:430px;margin-top:14px}.agent-rail{display:none}.agent-thread{min-height:0;padding:0}.message-row,.agent-thread .thread-empty{padding-inline:14px}.agent-composer{padding-inline:0}.agent-chat-select{max-width:280px}.candidate-grid{grid-template-columns:1fr}.agent-page-intro h1{font-size:clamp(24px,7vw,30px);line-height:1.12}.agent-page-intro p{display:none}.composer-note{flex-direction:column;gap:3px}.followup-bar{align-items:flex-start;flex-direction:column}.followup-bar>span{width:100%}}
</style>
