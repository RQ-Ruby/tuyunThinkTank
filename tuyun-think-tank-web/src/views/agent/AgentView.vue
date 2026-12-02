<template>
  <div class="agent-page ty-page flow-page" :class="{ 'is-zh': !localeStore.isEnglish }">
    <PageFlowBackground variant="agent" />
    <div class="agent-title ty-container">
      <TyPageHeader
        kicker="TUYUN agent"
        :title="localeStore.ll('Image assistant', '图片助手')"
        :description="localeStore.ll('Find, compare and prepare images with your archive context.', '查找、比较和整理图片，结果只来自你有权限查看的素材。')"
      >
        <template #aside>
          <div class="intro-status">
            <span class="status-line"><i class="status-dot" :class="{ busy: agent.running }"></i>{{ sessionStatus }}</span>
            <small>{{ activeChatTitle }}</small>
          </div>
        </template>
      </TyPageHeader>
    </div>

    <section class="agent-workspace ty-container flow-content">
      <aside class="conversation-rail">
        <div class="rail-header">
          <div>
            <span>{{ localeStore.ll('Conversations', '会话') }}</span>
            <small>{{ agent.chats.length }} {{ localeStore.ll('saved', '个记录') }}</small>
          </div>
          <button type="button" class="new-chat-button" :aria-label="localeStore.ll('New conversation', '新建会话')" @click="newChat">
            <PlusOutlined />
          </button>
        </div>

        <div class="conversation-list">
          <button
            v-for="(chat, index) in agent.chats"
            :key="chat.id"
            type="button"
            class="conversation-item"
            :class="{ active: agent.activeChat?.id === chat.id }"
            @click="changeChat(chat.id)"
          >
            <span class="conversation-number">{{ String(index + 1).padStart(2, '0') }}</span>
            <span class="conversation-copy">
              <strong>{{ localeStore.entity(chat.title) || localeStore.ll('Untitled conversation', '未命名会话') }}</strong>
              <small>{{ conversationMeta(chat.lastTurnNo) }}</small>
            </span>
            <span class="conversation-arrow">→</span>
          </button>
          <button v-if="!agent.chats.length" type="button" class="conversation-item empty active" @click="newChat">
            <span class="conversation-number">01</span>
            <span class="conversation-copy">
              <strong>{{ localeStore.ll('New conversation', '新的会话') }}</strong>
              <small>{{ localeStore.ll('Start here', '从这里开始') }}</small>
            </span>
            <span class="conversation-arrow">→</span>
          </button>
        </div>

        <div v-if="pictureId" class="context-note">
          <div>
            <span>{{ localeStore.ll('Reference asset', '当前参考素材') }}</span>
            <strong>#{{ pictureId }}</strong>
          </div>
          <button type="button" :aria-label="localeStore.ll('Remove image context', '移除素材参考')" @click="clearContext">×</button>
        </div>

        <div class="rail-footer">
          <span>{{ localeStore.ll('Current access', '当前权限') }}</span>
          <small>{{ localeStore.ll('Visible assets only', '仅展示可查看素材') }}</small>
        </div>
      </aside>

      <main class="conversation-stage">
        <header class="stage-bar">
          <div class="stage-title">
            <span>{{ localeStore.ll('Active conversation', '当前会话') }}</span>
            <strong>{{ activeChatTitle }}</strong>
            <div class="mobile-chat-actions">
              <select v-if="agent.chats.length" class="mobile-conversation-select" :value="agent.activeChat?.id" @change="changeChat(Number(($event.target as HTMLSelectElement).value))">
                <option v-for="chat in agent.chats" :key="chat.id" :value="chat.id">{{ localeStore.entity(chat.title) || localeStore.ll('Untitled conversation', '未命名会话') }}</option>
              </select>
              <button type="button" class="mobile-new-chat" :aria-label="localeStore.ll('New conversation', '新建会话')" @click="newChat"><PlusOutlined /></button>
            </div>
          </div>
          <div class="stage-progress">
            <i :class="{ active: agent.running }"></i>
            <span>{{ agent.running ? displayProgress : localeStore.ll('Ready when you are', '随时可以开始') }}</span>
          </div>
          <button v-if="agent.running" type="button" class="stop-button" :disabled="Boolean(agent.actionPending)" @click="agent.cancel">
            {{ localeStore.ll('Stop', '停止') }}
          </button>
        </header>
        <div ref="threadScroller" class="message-thread" @scroll="onThreadScroll">
          <section v-if="!agent.hasMessages" class="thread-empty">
            <div class="empty-mark" aria-hidden="true">
              <span class="empty-orbit"></span>
              <span class="empty-cross"></span>
              <span class="empty-word">TY</span>
            </div>
            <div class="empty-copy">
              <span class="ty-kicker">{{ localeStore.ll('Start a search', '开始查找') }}</span>
              <h2>{{ localeStore.ll('What image do you need?', '描述你要找的图片') }}</h2>
              <p>{{ localeStore.ll('Choose an example, or describe the subject, setting and purpose. You can also attach a reference.', '选择一个示例，或直接写下主体、场景和用途；也可以附上一张参考图。') }}</p>
            </div>
            <div class="starter-list">
              <button v-for="(item, index) in starters" :key="item" type="button" @click="fillStarter(item)">
                <span>{{ String(index + 1).padStart(2, '0') }}</span>
                <strong>{{ item }}</strong>
                <b>↗</b>
              </button>
            </div>
          </section>

          <article v-for="message in agent.messages" :key="message.key" class="message-row" :class="message.role">
            <template v-if="message.role === 'user'">
              <div class="message-label user-label">
                <time>{{ formatMessageTime(message.createdAt) }}</time>
                <span>{{ localeStore.ll('You', '你') }}</span>
              </div>
              <div class="user-message">{{ message.content }}</div>
            </template>

            <template v-else>
              <div class="assistant-heading">
                <span class="assistant-mark">TY</span>
                <div>
                  <strong>{{ localeStore.ll('Library assistant', '图库助手') }}</strong>
                  <small>{{ formatMessageTime(message.createdAt) }}</small>
                </div>
                <span v-if="message.streaming" class="typing-state">
                  <i></i><i></i><i></i>{{ localeStore.ll('Typing', '正在回复') }}
                </span>
              </div>

              <details v-if="message.toolEvents?.length" class="tool-trace" :open="hasRunningTool(message)">
                <summary>
                  <span class="tool-trace-mark"></span>
                  <span>{{ toolTraceLabel(message) }}</span>
                  <span class="tool-trace-toggle">⌄</span>
                </summary>
                <div class="tool-trace-list">
                  <div v-for="(tool, index) in message.toolEvents" :key="`${tool.callId || index}-${index}`" class="tool-event" :class="tool.status">
                    <span class="tool-index">{{ String(index + 1).padStart(2, '0') }}</span>
                    <span class="tool-state">
                      <LoadingOutlined v-if="tool.status === 'running'" spin />
                      <CheckCircleFilled v-else-if="tool.status === 'success'" />
                      <CloseCircleFilled v-else />
                    </span>
                    <div>
                      <strong>{{ displayToolName(tool.displayName, tool.toolName) }}</strong>
                      <small>{{ displayToolSummary(tool.summary, tool.status) }}</small>
                    </div>
                  </div>
                </div>
              </details>

              <section v-if="editPreviewEvents(message).length" class="edit-preview-section">
                <div v-for="preview in editPreviewEvents(message)" :key="`${preview.callId}-${preview.data?.taskId}`" class="edit-preview-card">
                  <a-image class="edit-preview-image" :src="preview.data?.previewUrl" :preview="true" :alt="`AI edit preview ${preview.data?.taskId}`" />
                  <div class="edit-preview-meta">
                    <span>EDIT PREVIEW</span>
                    <strong>{{ localeStore.ll('Generated preview', '已生成预览') }}{{ preview.data?.ratio ? ` · ${preview.data.ratio}` : '' }}</strong>
                    <small v-if="preview.data?.savedToDraft">{{ localeStore.ll('Saved to drafts automatically', '已自动保存为草稿') }} · #{{ preview.data?.draftPictureId }}</small>
                    <small v-else-if="preview.data?.autoSaveError" class="edit-preview-warning">{{ localeStore.ll('Preview generated; draft save failed', '预览已生成，草稿保存失败') }}</small>
                    <router-link v-if="preview.data?.draftDetailUrl" :to="preview.data?.draftDetailUrl">{{ localeStore.ll('Open draft', '查看草稿') }} ↗</router-link>
                  </div>
                </div>
              </section>

              <div v-if="message.type === 'error'" class="assistant-error">
                <p>{{ message.content }}</p>
                <button type="button" @click="retryMessage(message)">{{ localeStore.ll('Try again', '再试一次') }} ↗</button>
              </div>
              <div v-else-if="message.displayContent || message.content" class="assistant-text markdown-body" :class="{ streaming: message.streaming }">
                <div v-html="renderMarkdown(message.displayContent ?? message.content)"></div><span v-if="message.streaming" class="type-caret"></span>
              </div>
              <div v-else-if="message.streaming" class="thinking-state">
                <span class="thinking-symbol"><i></i><i></i><i></i></span>
                <span>{{ displayProgress }}</span>
              </div>

              <section v-if="message.candidates?.length" class="candidate-section">
                <div class="candidate-heading">
                  <span>{{ localeStore.ll('Selected for this brief', '为本次需求筛选') }}</span>
                  <strong>{{ message.candidates.length }} {{ localeStore.ll('images', '张') }}</strong>
                </div>
                <div class="candidate-guidance">
                  <span><b>01</b>{{ localeStore.ll('Select the images you need', '勾选需要的图片') }}</span>
                  <i aria-hidden="true"></i>
                  <span><b>02</b>{{ localeStore.ll('Describe the use below', '在下方补充用途') }}</span>
                  <strong>{{ selectedCandidateCount }} {{ localeStore.ll('selected', '张已选') }}</strong>
                </div>
                <p class="candidate-score-note">{{ localeStore.ll('The percentage shows visual match for this request, not image quality.', '百分比表示与本次需求的画面匹配度，不代表图片质量评分。') }}</p>
                <div class="candidate-grid">
                  <button
                    v-for="candidate in message.candidates"
                    :key="candidate.itemId"
                    type="button"
                    class="candidate-card"
                    :class="{ selected: candidate.selected, pending: agent.selectionPendingId === candidate.itemId }"
                    :aria-pressed="Boolean(candidate.selected)"
                    :disabled="agent.selectionPendingId === candidate.itemId"
                    @click="agent.selectCandidate(candidate)"
                  >
                    <span class="candidate-media">
                      <img :src="candidate.picture?.thumbnailUrl || candidate.picture?.url" :alt="localeStore.entity(candidate.picture?.name) || ''" loading="lazy" />
                      <span class="candidate-rank">{{ String(candidate.sequenceNo).padStart(2, '0') }}</span>
                      <span class="candidate-check"><CheckOutlined v-if="candidate.selected" /></span>
                      <span class="candidate-open">↗</span>
                    </span>
                    <span class="candidate-caption">
                      <strong>{{ localeStore.entity(candidate.picture?.name) || localeStore.ll('Archive image', '图库图片') }}</strong>
                      <small>{{ localeStore.entity(candidate.reason) || localeStore.ll('Matching image', '匹配素材') }}</small>
                    </span>
                    <span class="candidate-footer">
                      <span>{{ candidate.picture?.category ? localeStore.entity(candidate.picture.category) : localeStore.ll('Archive', '图库') }}</span>
                      <span v-if="scoreText(candidate)">{{ scoreText(candidate) }}</span>
                      <span>{{ candidate.selected ? localeStore.ll('Selected', '已选择') : localeStore.ll('Select', '选择') }}</span>
                    </span>
                  </button>
                </div>
              </section>
            </template>
          </article>

          <div v-if="agent.actionError" class="inline-error">{{ agent.actionError }}</div>


          <nav v-if="agent.followups.length" class="followup-nav" :aria-label="localeStore.ll('Suggested next steps', '下一步建议')">
            <span>{{ localeStore.ll('Next', '下一步') }}</span>
            <button v-for="item in agent.followups" :key="item" type="button" @click="fillStarter(item)">{{ item }}</button>
          </nav>
          <div ref="threadEnd"></div>
        </div>

        <footer class="composer-area">
          <div v-if="agent.attachments.length" class="attachment-list">
            <div v-for="file in agent.attachments" :key="file.id" class="attachment-item">
              <a-image v-if="file.previewUrl" class="attachment-thumb" :src="file.previewUrl" :width="38" :height="38" :preview="true" :alt="file.originalName" />
              <span v-else class="attachment-placeholder"><PictureOutlined /></span>
              <span class="attachment-copy">
                <small>{{ localeStore.ll('Reference image', '参考图片') }}</small>
                <strong>{{ file.originalName }}</strong>
              </span>
              <button type="button" :aria-label="localeStore.ll('Remove attachment', '移除附件')" @click="agent.removeAttachment(file.id)">×</button>
            </div>
          </div>
          <div class="composer-shell">
            <a-textarea
              ref="composerInput"
              v-model:value="draft"
              :auto-size="{ minRows: 1, maxRows: 6 }"
              :placeholder="localeStore.ll('Describe the subject, use case or comparison you need…', '描述主体、用途，或你想比较的内容…')"
              @pressEnter="handleEnter"
            />
            <div class="composer-bottom">
              <div class="composer-tools">
                <button type="button" class="attach-button" :disabled="agent.running || Boolean(agent.actionPending)" @click="pickFile">
                  <PaperClipOutlined /> {{ localeStore.ll('Add reference', '添加参考图') }}
                </button>
                <span v-if="draft.trim()">{{ draft.trim().length }}</span>
              </div>
              <button type="button" class="send-button" :disabled="!draft.trim() || agent.running" :aria-label="localeStore.ll('Send message', '发送消息')" @click="sendDraft">
                <LoadingOutlined v-if="agent.running" spin />
                <SendOutlined v-else />
              </button>
            </div>
          </div>
          <div class="composer-note">
            <span>{{ localeStore.ll('Enter to send · Shift + Enter for a new line', 'Enter 发送 · Shift + Enter 换行') }}</span>
            <span>{{ localeStore.ll('Results follow your account access', '结果按当前账号权限返回') }}</span>
          </div>
          <input ref="fileInput" class="hidden-file" type="file" accept="image/png,image/jpeg,image/webp" @change="onFileChange" />
        </footer>
      </main>
    </section>
  </div>
</template>
<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  CheckCircleFilled,
  CheckOutlined,
  CloseCircleFilled,
  LoadingOutlined,
  PaperClipOutlined,
  PictureOutlined,
  PlusOutlined,
  SendOutlined,
} from '@ant-design/icons-vue'
import MarkdownIt from 'markdown-it'
import DOMPurify from 'dompurify'
import PageFlowBackground from '@/components/common/PageFlowBackground.vue'
import TyPageHeader from '@/components/common/TyPageHeader.vue'
import { useAgentStore, type AgentUiMessage } from '@/stores/useAgentStore'
import { useLocaleStore } from '@/stores/useLocaleStore'

const route = useRoute()
const router = useRouter()
const localeStore = useLocaleStore()
const agent = useAgentStore()
const draft = ref('')
const composerInput = ref<any>()
const fileInput = ref<HTMLInputElement>()
const threadScroller = ref<HTMLElement>()
const threadEnd = ref<HTMLElement>()
const shouldAutoScroll = ref(true)
const markdown = new MarkdownIt({ html: false, linkify: true, breaks: true, typographer: true })
markdown.renderer.rules.link_open = (tokens, index, options, _env, self) => {
  tokens[index].attrSet('target', '_blank')
  tokens[index].attrSet('rel', 'noopener noreferrer')
  return self.renderToken(tokens, index, options)
}
const renderMarkdown = (text?: string) => DOMPurify.sanitize(markdown.render(text || ''))

const pictureId = computed(() => {
  const value = Array.isArray(route.query.pictureId) ? route.query.pictureId[0] : route.query.pictureId
  return typeof value === 'string' && /^\d+$/.test(value) ? value : undefined
})
const activeChatTitle = computed(() => localeStore.entity(agent.activeChat?.title) || localeStore.ll('New conversation', '新的会话'))
const sessionStatus = computed(() => agent.running
  ? localeStore.ll('Working', '处理中')
  : localeStore.ll('Online', '在线'))
const displayProgress = computed(() => {
  const progress = agent.progress
  if (!progress || !localeStore.isEnglish || !/[\u4e00-\u9fff]/.test(progress)) return progress || localeStore.ll('Working through the archive', '正在查看图库')
  const labels: Record<string, string> = {
    '正在连接图库助手': 'Connecting to the library',
    '正在查找合适的图片': 'Searching the library',
    '正在整理图库结果': 'Preparing the selection',
    '连接中断，正在等待重连': 'Reconnecting',
  }
  return labels[progress] || localeStore.ll('Working through the archive', '正在查看图库')
})
const starters = computed(() => {
  const items = [
    localeStore.ll('Find horizontal images for a website hero', '找适合官网首屏的横版图片'),
    localeStore.ll('Select photographs for a welcome event', '帮我筛选适合迎新活动的照片'),
  ]
  if (pictureId.value) {
    items.splice(1, 0, localeStore.ll('Find images visually similar to this one', '从当前图片找画面相近的素材'))
  }
  return items
})

const conversationMeta = (lastTurnNo?: number) => lastTurnNo
  ? localeStore.ll(`${lastTurnNo} turns`, `第 ${lastTurnNo} 轮`)
  : localeStore.ll('No messages yet', '还没有消息')
const formatMessageTime = (value?: string) => {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  return new Intl.DateTimeFormat(localeStore.isEnglish ? 'en-GB' : 'zh-CN', { hour: '2-digit', minute: '2-digit' }).format(date)
}
const displayToolName = (displayName?: string, toolName?: string) => {
  const translated = localeStore.entity(displayName)
  if (!localeStore.isEnglish || !translated || !/[\u4e00-\u9fff]/.test(translated)) return translated || toolName || localeStore.ll('Library action', '图库操作')
  return (toolName || 'archive_action').split('_').filter(Boolean).map((part) => part.charAt(0).toUpperCase() + part.slice(1)).join(' ')
}
const displayToolSummary = (summary: string | undefined, status: string) => {
  if (localeStore.isEnglish && summary && /[\u4e00-\u9fff]/.test(summary)) {
    if (status === 'running') return localeStore.ll('In progress', '进行中')
    if (status === 'cancelled') return localeStore.ll('Cancelled', '已取消')
    return status === 'failed' ? localeStore.ll('Failed', '失败') : localeStore.ll('Completed', '已完成')
  }
  return summary || (status === 'running' ? localeStore.ll('In progress', '进行中') : status === 'cancelled' ? localeStore.ll('Cancelled', '已取消') : status === 'failed' ? localeStore.ll('Failed', '失败') : localeStore.ll('Completed', '已完成'))
}

const editPreviewEvents = (message: AgentUiMessage) => message.toolEvents?.filter((tool) => tool.data?.kind === 'image_preview' && tool.data?.previewUrl && !(message.displayContent ?? message.content ?? '').includes(String(tool.data.previewUrl))) ?? []
const hasRunningTool = (message: AgentUiMessage) => Boolean(message.toolEvents?.some((tool) => tool.status === 'running'))
const toolTraceLabel = (message: AgentUiMessage) => {
  const count = message.toolEvents?.length ?? 0
  return hasRunningTool(message)
    ? localeStore.ll(`Working through ${count} steps`, `正在处理 ${count} 个步骤`)
    : localeStore.ll(`${count} steps completed`, `已完成 ${count} 个步骤`)
}
const scoreText = (candidate: { score?: number; reason?: string }) => {
  const reason = candidate.reason || ''
  const isVisualMatch = /画面|相似|semantic|visual/i.test(reason)
  if (!isVisualMatch) return ''
  const score = candidate.score
  if (score === undefined || score === null || Number.isNaN(Number(score))) return ''
  const value = Number(score)
  const percent = value <= 1 ? value * 100 : value
  return localeStore.ll(`Match ${Math.round(percent)}%`, `匹配度 ${Math.round(percent)}%`)
}
const selectedCandidateCount = computed(() => agent.messages.reduce(
  (count, message) => count + (message.candidates?.filter((candidate) => candidate.selected).length ?? 0),
  0,
))

const scrollToEnd = async (behavior: ScrollBehavior = 'smooth') => {
  await nextTick()
  if (!threadScroller.value) return
  threadScroller.value.scrollTo({ top: threadScroller.value.scrollHeight, behavior })
}
const onThreadScroll = () => {
  const element = threadScroller.value
  if (!element) return
  shouldAutoScroll.value = element.scrollHeight - element.scrollTop - element.clientHeight < 96
}
watch(() => agent.messages.length, () => {
  shouldAutoScroll.value = true
  void scrollToEnd('smooth')
})
watch(() => agent.messages.map((item) => item.displayContent ?? item.content).join('|'), () => {
  if (shouldAutoScroll.value) void scrollToEnd('auto')
})


const changeChat = async (chatId: number) => {
  try {
    await agent.openChat(chatId)
    shouldAutoScroll.value = true
    await scrollToEnd('auto')
  } catch (error: any) {
    message.error(error?.response?.data?.message || error?.message || localeStore.ll('Unable to load conversation', '会话加载失败'))
  }
}
const newChat = async () => {
  try {
    await agent.newChat(agent.activeChat?.contextSpaceId)
    draft.value = ''
    shouldAutoScroll.value = true
    await scrollToEnd('auto')
  } catch (error: any) {
    message.error(error?.response?.data?.message || error?.message || localeStore.ll('Unable to create conversation', '创建会话失败'))
  }
}
const submitMessage = async (value: string) => {
  if (!value.trim() || agent.running) return
  shouldAutoScroll.value = true
  await agent.send(value.trim(), undefined, pictureId.value)
  await scrollToEnd('smooth')
}
const sendDraft = async () => {
  const value = draft.value.trim()
  if (!value || agent.running) return
  draft.value = ''
  await submitMessage(value)
}
const fillStarter = async (value: string) => {
  draft.value = value
  shouldAutoScroll.value = true
  await nextTick()
  composerInput.value?.focus?.()
  await scrollToEnd('smooth')
}
const handleEnter = (event: KeyboardEvent) => {
  if (event.isComposing || event.shiftKey) return
  event.preventDefault()
  void sendDraft()
}
const retryMessage = async (messageItem: AgentUiMessage) => {
  if (agent.running) return
  const index = agent.messages.findIndex((item) => item.key === messageItem.key)
  const previousUser = [...agent.messages.slice(0, index)].reverse().find((item) => item.role === 'user')
  if (previousUser?.content) await submitMessage(previousUser.content)
}
const pickFile = () => fileInput.value?.click()
const onFileChange = async (event: Event) => {
  const file = (event.target as HTMLInputElement).files?.[0]
  if (!file) return
  try {
    await agent.attach(file)
  } catch (error: any) {
    message.error(error?.response?.data?.message || error?.message || localeStore.ll('Attachment upload failed', '附件上传失败'))
  } finally {
    if (fileInput.value) fileInput.value.value = ''
  }
}
const clearContext = () => {
  const next: Record<string, string | string[]> = {}
  Object.entries(route.query).forEach(([key, value]) => {
    if (key === 'pictureId') return
    if (typeof value === 'string') next[key] = value
    else if (Array.isArray(value)) next[key] = value.filter((item): item is string => typeof item === 'string')
  })
  void router.replace({ query: next })
}

onMounted(async () => {
  window.scrollTo(0, 0)
  try {
    await agent.bootstrap()
  } catch (error: any) {
    message.error(error?.response?.data?.message || error?.message || localeStore.ll('Unable to open the assistant', '图库助手打开失败'))
  }
  if (pictureId.value) draft.value = localeStore.ll('Analyse this image and suggest related or similar assets.', '分析这张素材，并推荐主题相关或画面相似的图片。')
  await scrollToEnd('auto')
})
</script>
<style scoped>
.agent-page {
  position: relative;
  display: flex;
  height: auto;
  min-height: calc(100dvh - var(--ty-header-height));
  flex-direction: column;
  overflow: visible;
  padding: clamp(22px, 2.4vw, 34px) 0 28px;
  background: #f5f5f5;
}
.agent-backdrop {
  position: absolute;
  z-index: 0;
  top: 0;
  right: 0;
  left: 0;
  height: 300px;
  overflow: hidden;
  pointer-events: none;
}
.agent-backdrop span {
  position: absolute;
  top: -210px;
  right: -80px;
  width: 620px;
  height: 620px;
  border: 1px solid rgba(0, 0, 0, 0.06);
  border-radius: 50%;
  opacity: 0;
  animation: backdrop-line-in 1.4s cubic-bezier(0.2, 0.7, 0.2, 1) 0.15s forwards;
}
.agent-backdrop span::after {
  position: absolute;
  inset: 92px;
  border: 1px solid rgba(0, 0, 0, 0.035);
  border-radius: inherit;
  content: '';
}
.agent-intro {
  position: relative;
  z-index: 1;
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  gap: 16px;
  flex: 0 0 auto;
  padding: 0 0 12px;
}
.intro-monogram {
  display: flex;
  flex-direction: column;
  padding-top: 3px;
  color: var(--ty-muted-light);
  font-family: var(--ty-font-serif);
  font-size: 10px;
  font-style: italic;
  letter-spacing: 0.1em;
  line-height: 1.2;
}
.intro-copy {
  max-width: 760px;
  animation: intro-rise 0.85s cubic-bezier(0.2, 0.68, 0.2, 1) 0.06s both;
}
.intro-copy h1 {
  margin: 7px 0 0;
  color: var(--ty-ink);
  font-family: var(--ty-font-ui);
  font-size: clamp(25px, 2.1vw, 28px);
  font-weight: 480;
  letter-spacing: -0.035em;
  line-height: 1.15;
}
.intro-copy p {
  max-width: 660px;
  margin: 6px 0 0;
  color: var(--ty-muted);
  font-size: 12px;
  line-height: 1.7;
}
.agent-page.is-zh .intro-copy h1 {
  letter-spacing: 0.01em;
  line-height: 1.25;
}
.agent-page.is-zh .intro-copy p {
  font-size: 12px;
  letter-spacing: 0.01em;
}
.intro-status {
  display: flex;
  min-width: 150px;
  flex-direction: column;
  align-items: flex-end;
  gap: 6px;
  padding-top: 0;
  animation: intro-rise 0.85s cubic-bezier(0.2, 0.68, 0.2, 1) 0.18s both;
}
.status-line {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--ty-ink);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}
.status-dot {
  display: inline-block;
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--ty-muted-light);
}
.status-dot.busy {
  background: var(--ty-ink);
  animation: status-pulse 1.4s ease-in-out infinite;
}
.intro-status small {
  max-width: 220px;
  overflow: hidden;
  color: var(--ty-muted);
  font-size: 10px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.agent-workspace {
  position: relative;
  z-index: 1;
  display: grid;
  height: clamp(760px, calc(100dvh - var(--ty-header-height) + 120px), 920px);
  min-height: 760px;
  flex: 0 0 auto;
  grid-template-columns: 226px minmax(0, 1fr);
  overflow: hidden;
  border: 0;
  background: transparent;
  animation: workspace-in 0.95s cubic-bezier(0.2, 0.68, 0.2, 1) 0.18s both;
}
.conversation-rail {
  display: flex;
  min-width: 0;
  flex-direction: column;
  padding: 16px 16px 16px 0;
  border-right: 0;
  background: transparent;
}
.rail-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 0 2px 14px;
}
.rail-header > div {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.rail-header span {
  color: var(--ty-ink);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}
.rail-header small {
  color: var(--ty-muted-light);
  font-size: 9px;
}
.new-chat-button {
  display: grid;
  width: 32px;
  height: 32px;
  padding: 0;
  color: var(--ty-ink);
  font-size: 15px;
  border: 1px solid var(--ty-line-strong);
  border-radius: 50%;
  background: transparent;
  place-items: center;
  cursor: pointer;
  transition: color 0.25s ease, border-color 0.25s ease, background 0.25s ease, transform 0.25s ease;
}
.new-chat-button:hover:not(:disabled) {
  color: var(--ty-surface);
  border-color: var(--ty-ink);
  background: var(--ty-ink);
  transform: rotate(90deg);
}
.new-chat-button:disabled { opacity: 0.35; cursor: not-allowed; }
.conversation-list {
  display: flex;
  min-height: 0;
  flex: 1;
  flex-direction: column;
  gap: 2px;
  overflow-y: auto;
}
.conversation-item {
  display: grid;
  grid-template-columns: 24px minmax(0, 1fr) auto;
  align-items: center;
  gap: 10px;
  width: 100%;
  min-height: 60px;
  padding: 10px 8px;
  text-align: left;
  border: 0;
  border-radius: 4px;
  background: transparent;
  cursor: pointer;
  transition: background 0.25s ease, box-shadow 0.25s ease;
}
.conversation-item:hover:not(:disabled) { background: rgba(255, 255, 255, 0.6); }
.conversation-item.active {
  background: var(--ty-surface);
  box-shadow: inset 2px 0 0 var(--ty-ink);
}
.conversation-item:disabled { cursor: wait; opacity: 0.56; }
.conversation-number {
  align-self: start;
  padding-top: 2px;
  color: var(--ty-muted-light);
  font-family: var(--ty-font-serif);
  font-size: 9px;
  font-style: italic;
}
.conversation-copy {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 3px;
}
.conversation-copy strong {
  overflow: hidden;
  color: var(--ty-ink-soft);
  font-size: 11px;
  font-weight: 600;
  line-height: 1.5;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.conversation-copy small {
  color: var(--ty-muted-light);
  font-size: 9px;
}
.conversation-arrow {
  color: var(--ty-muted-light);
  font-size: 13px;
  opacity: 0;
  transform: translateX(-4px);
  transition: opacity 0.25s ease, transform 0.25s ease;
}
.conversation-item:hover .conversation-arrow,
.conversation-item.active .conversation-arrow {
  opacity: 1;
  transform: translateX(0);
}
.context-note {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 14px;
  padding: 12px 2px 0;
  border-top: 1px solid var(--ty-line);
}
.context-note > div { display: flex; flex-direction: column; gap: 2px; }
.context-note span { color: var(--ty-muted-light); font-size: 8px; letter-spacing: 0.08em; text-transform: uppercase; }
.context-note strong { color: var(--ty-ink); font-size: 10px; font-weight: 600; }
.context-note button { padding: 0 3px; color: var(--ty-muted); font-size: 16px; border: 0; background: transparent; cursor: pointer; }
.rail-footer {
  display: flex;
  flex-direction: column;
  gap: 2px;
  margin-top: 16px;
  padding: 12px 2px 0;
  border-top: 1px solid var(--ty-line);
}
.rail-footer span { color: var(--ty-muted); font-size: 9px; font-weight: 600; }
.rail-footer small { color: var(--ty-muted-light); font-size: 8px; }
.conversation-stage {
  display: flex;
  min-width: 0;
  min-height: 0;
  flex-direction: column;
  overflow: hidden;
  border: 1px solid #e4e4e4;
  border-radius: 18px;
  background: #ffffff;
  box-shadow: 0 14px 42px rgba(0, 0, 0, 0.05);
}
.stage-bar {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto auto;
  align-items: center;
  gap: 22px;
  min-height: 52px;
  padding: 9px 22px;
  border-bottom: 1px solid #ededed;
}
.stage-title {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 2px;
}
.stage-title span {
  color: var(--ty-muted-light);
  font-size: 8px;
  font-weight: 700;
  letter-spacing: 0.1em;
  text-transform: uppercase;
}
.stage-title strong {
  overflow: hidden;
  color: var(--ty-ink);
  font-size: 12px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.mobile-chat-actions { display: none; }\n.mobile-conversation-select { display: none; }
.stage-progress {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--ty-muted);
  font-size: 9px;
}
.stage-progress i {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--ty-muted-light);
}
.stage-progress i.active { background: var(--ty-ink); animation: status-pulse 1.4s ease-in-out infinite; }
.stop-button {
  padding: 3px 0;
  color: var(--ty-muted);
  font-size: 10px;
  font-weight: 600;
  border: 0;
  border-bottom: 1px solid var(--ty-line-strong);
  background: transparent;
  cursor: pointer;
}
.stop-button:hover { color: var(--ty-ink); border-color: var(--ty-ink); }

.message-thread {
  position: relative;
  min-height: 0;
  flex: 1;
  overflow-y: auto;
  scroll-behavior: smooth;
  padding: 24px clamp(22px, 4vw, 58px) 20px;
}
.message-thread::-webkit-scrollbar,
.conversation-list::-webkit-scrollbar { width: 5px; }
.message-thread::-webkit-scrollbar-thumb,
.conversation-list::-webkit-scrollbar-thumb { border-radius: 8px; background: rgba(17, 17, 15, 0.12); }

.thread-empty {
  display: flex;
  max-width: 880px;
  min-height: 100%;
  flex-direction: column;
  justify-content: center;
  margin: 0 auto;
  padding: 20px 0 40px;
  animation: empty-in 0.9s cubic-bezier(0.2, 0.68, 0.2, 1) 0.42s both;
}
.empty-mark {
  position: relative;
  width: 96px;
  height: 96px;
  margin-bottom: 22px;
}
.empty-orbit {
  position: absolute;
  inset: 8px;
  border: 1px solid var(--ty-line-strong);
  border-radius: 50%;
  animation: orbit-drift 14s linear infinite;
}
.empty-cross::before,
.empty-cross::after {
  position: absolute;
  top: 50%;
  left: 0;
  width: 100%;
  height: 1px;
  background: var(--ty-line);
  content: '';
}
.empty-cross::after { transform: rotate(90deg); }
.empty-word {
  position: absolute;
  top: 50%;
  left: 50%;
  color: var(--ty-muted);
  font-family: var(--ty-font-serif);
  font-size: 18px;
  font-style: italic;
  letter-spacing: -0.06em;
  transform: translate(-50%, -50%);
}
.empty-copy { max-width: 640px; }
.empty-copy h2 {
  margin: 13px 0 0;
  color: var(--ty-ink);
  font-size: clamp(22px, 2vw, 26px);
  font-weight: 500;
  letter-spacing: -0.035em;
  line-height: 1.16;
}
.agent-page.is-zh .empty-copy h2 { letter-spacing: -0.025em; line-height: 1.3; }
.empty-copy p {
  max-width: 540px;
  margin: 12px 0 0;
  color: var(--ty-muted);
  font-size: 12px;
  line-height: 1.8;
}
.starter-list {
  display: grid;
  gap: 0;
  max-width: 760px;
  margin-top: 22px;
  border-top: 1px solid var(--ty-line-strong);
}
.starter-list button {
  display: grid;
  grid-template-columns: 36px minmax(0, 1fr) auto;
  align-items: center;
  gap: 14px;
  width: 100%;
  padding: 12px 2px;
  text-align: left;
  border: 0;
  border-bottom: 1px solid var(--ty-line);
  background: transparent;
  cursor: pointer;
  transition: padding 0.3s ease, background 0.3s ease;
}
.starter-list button:hover:not(:disabled) { padding-right: 8px; padding-left: 8px; background: rgba(255, 255, 255, 0.5); }
.starter-list button:disabled { opacity: 0.42; cursor: wait; }
.starter-list button > span { color: var(--ty-muted-light); font-family: var(--ty-font-serif); font-size: 10px; font-style: italic; }
.starter-list button > strong { color: var(--ty-ink-soft); font-size: 12px; font-weight: 500; letter-spacing: 0; }
.starter-list button > b { color: var(--ty-muted); font-size: 17px; font-weight: 400; transition: transform 0.25s ease; }
.starter-list button:hover > b { transform: translate(3px, -3px); }

.message-row {
  max-width: 960px;
  margin: 0 auto 28px;
  animation: message-in 0.55s cubic-bezier(0.2, 0.68, 0.2, 1) both;
}
.message-row.user {
  width: min(64%, 620px);
  margin-right: 0;
  margin-left: auto;
}
.message-label {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-bottom: 7px;
  color: var(--ty-muted-light);
  font-size: 9px;
}
.message-label span { color: var(--ty-muted); font-weight: 600; }
.user-message {
  padding: 10px 15px;
  color: var(--ty-ink);
  font-size: 13px;
  line-height: 1.65;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
  border-radius: 17px 17px 5px 17px;
  background: #ececec;
}
.assistant-heading {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-bottom: 13px;
}
.assistant-mark {
  display: grid;
  width: 29px;
  height: 29px;
  color: var(--ty-surface);
  font-family: var(--ty-font-serif);
  font-size: 8px;
  font-style: italic;
  letter-spacing: 0.08em;
  border-radius: 50%;
  background: var(--ty-ink);
  place-items: center;
}
.assistant-heading > div {
  display: flex;
  flex-direction: column;
  gap: 1px;
}
.assistant-heading strong { color: var(--ty-ink); font-size: 11px; font-weight: 600; }
.assistant-heading small { color: var(--ty-muted-light); font-size: 8px; }
.typing-state {
  display: inline-flex;
  align-items: center;
  gap: 3px;
  margin-left: auto;
  color: var(--ty-muted-light);
  font-size: 8px;
  letter-spacing: 0.04em;
}
.typing-state i {
  width: 3px;
  height: 3px;
  border-radius: 50%;
  background: var(--ty-muted);
  animation: typing-bounce 1.1s ease-in-out infinite;
}
.typing-state i:nth-child(2) { animation-delay: 0.12s; }
.typing-state i:nth-child(3) { animation-delay: 0.24s; }
.assistant-text {
  max-width: 860px;
  margin: 0;
  color: var(--ty-ink-soft);
  font-size: 13px;
  line-height: 1.75;
  overflow-wrap: anywhere;
}
.assistant-text :deep(img) {
  display: block;
  width: min(100%, 860px);
  max-height: 260px;
  margin: 14px 0;
  border-radius: 10px;
  object-fit: contain;
  background: #f3f2ef;
}
.assistant-text.streaming { min-height: 24px; }
.type-caret {
  display: inline-block;
  width: 1px;
  height: 1.05em;
  margin-left: 2px;
  background: var(--ty-ink);
  vertical-align: -0.12em;
  animation: caret-blink 0.75s step-end infinite;
}
.thinking-state {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: var(--ty-muted);
  font-size: 11px;
}
.thinking-symbol {
  display: inline-flex;
  align-items: center;
  gap: 3px;
}
.thinking-symbol i {
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: var(--ty-muted);
  animation: typing-bounce 1.1s ease-in-out infinite;
}
.thinking-symbol i:nth-child(2) { animation-delay: 0.12s; }
.thinking-symbol i:nth-child(3) { animation-delay: 0.24s; }
.tool-trace {
  max-width: 760px;
  margin: 4px 0 15px;
  padding-left: 2px;
  border-left: 0;
}
.tool-trace summary {
  display: flex;
  align-items: center;
  gap: 8px;
  width: max-content;
  max-width: 100%;
  padding: 1px 0;
  color: var(--ty-muted);
  font-size: 9px;
  list-style: none;
  cursor: pointer;
}
.tool-trace summary::-webkit-details-marker { display: none; }
.tool-trace-mark {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--ty-muted-light);
}
.tool-trace-toggle { font-size: 12px; transition: transform 0.25s ease; }
.tool-trace[open] .tool-trace-toggle { transform: rotate(180deg); }
.tool-trace-list {
  display: grid;
  gap: 7px;
  padding: 10px 0 2px;
}
.tool-event {
  display: grid;
  grid-template-columns: 22px 14px minmax(0, 1fr);
  align-items: start;
  gap: 7px;
}
.tool-index { color: var(--ty-muted-light); font-family: var(--ty-font-serif); font-size: 8px; font-style: italic; }
.tool-state { padding-top: 1px; color: var(--ty-muted); font-size: 10px; }
.tool-event.success .tool-state { color: var(--ty-success); }
.tool-event.failed .tool-state { color: var(--ty-danger); }
.tool-event strong { display: block; color: var(--ty-ink-soft); font-size: 9px; font-weight: 600; }
.tool-event small { display: block; margin-top: 1px; color: var(--ty-muted); font-size: 8px; line-height: 1.5; }
.assistant-error {
  max-width: 800px;
  padding-left: 2px;
  border-left: 0;
}
.assistant-error p { margin: 0; color: var(--ty-danger); font-size: 12px; line-height: 1.75; }
.assistant-error button {
  margin-top: 9px;
  padding: 0 0 2px;
  color: var(--ty-danger);
  font-size: 9px;
  border: 0;
  border-bottom: 1px solid rgba(127, 63, 56, 0.3);
  background: transparent;
  cursor: pointer;
}

.edit-preview-section {
  display: grid;
  max-width: 900px;
  gap: 12px;
  margin: 10px 0 20px;
}

.edit-preview-card {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 170px;
  overflow: hidden;
  border: 1px solid rgba(17, 17, 15, 0.1);
  border-radius: 12px;
  background: #fff;
}

.edit-preview-image,
.edit-preview-image :deep(.ant-image-img) {
  display: block;
  width: 100%;
  min-height: 120px;
  max-height: 220px;
  object-fit: contain;
  background: #f3f2ef;
}

.edit-preview-meta {
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 6px;
  padding: 18px;
  border-left: 1px solid rgba(17, 17, 15, 0.08);
}

.edit-preview-meta > span {
  color: var(--ty-muted-light);
  font-size: 8px;
  font-weight: 650;
  letter-spacing: 0.12em;
}

.edit-preview-meta strong {
  color: var(--ty-ink);
  font-size: 12px;
  font-weight: 600;
  line-height: 1.45;
}

.edit-preview-meta small {
  color: var(--ty-muted);
  font-size: 9px;
  line-height: 1.55;
}

.edit-preview-warning { color: var(--ty-danger) !important; }

.edit-preview-meta a {
  width: max-content;
  margin-top: 4px;
  color: var(--ty-ink);
  border-bottom: 1px solid currentColor;
  font-size: 9px;
  line-height: 1.5;
}

@media (max-width: 760px) {
  .edit-preview-card { grid-template-columns: 1fr; }
  .edit-preview-meta { border-top: 1px solid rgba(17, 17, 15, 0.08); border-left: 0; }
}
.candidate-section {
  margin-top: 22px;
  padding-top: 14px;
  border-top: 1px solid var(--ty-line);
}
.candidate-heading {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 13px;
}
.candidate-heading span { color: var(--ty-muted); font-size: 9px; letter-spacing: 0.08em; text-transform: uppercase; }
.candidate-heading strong { color: var(--ty-ink); font-size: 11px; font-weight: 600; }
.candidate-guidance {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 7px;
  padding: 9px 0;
  color: var(--ty-muted);
  font-size: 9px;
  border-top: 1px solid var(--ty-line-soft);
  border-bottom: 1px solid var(--ty-line-soft);
}
.candidate-guidance span {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}
.candidate-guidance b {
  color: var(--ty-muted-light);
  font-family: var(--ty-font-serif);
  font-size: 9px;
  font-weight: 400;
}
.candidate-guidance i {
  width: 20px;
  height: 1px;
  background: var(--ty-line-strong);
}
.candidate-guidance strong {
  margin-left: auto;
  color: var(--ty-ink);
  font-size: 9px;
  font-weight: 600;
  white-space: nowrap;
}
.candidate-score-note {
  margin: 0 0 14px;
  color: var(--ty-muted-light);
  font-size: 9px;
  line-height: 1.55;
}
.candidate-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 18px 14px;
}
.candidate-card {
  display: flex;
  min-width: 0;
  flex-direction: column;
  padding: 0;
  text-align: left;
  border: 0;
  background: transparent;
  cursor: pointer;
  animation: candidate-in 0.65s cubic-bezier(0.2, 0.68, 0.2, 1) both;
}
.candidate-card:nth-child(2) { animation-delay: 0.06s; }
.candidate-card:nth-child(3) { animation-delay: 0.12s; }
.candidate-card:nth-child(4) { animation-delay: 0.18s; }
.candidate-card:nth-child(5) { animation-delay: 0.24s; }
.candidate-card:nth-child(6) { animation-delay: 0.3s; }
.candidate-card:nth-child(7) { animation-delay: 0.36s; }
.candidate-card:nth-child(8) { animation-delay: 0.42s; }
.candidate-card:nth-child(9) { animation-delay: 0.48s; }
.candidate-card:nth-child(10) { animation-delay: 0.54s; }
.candidate-card:nth-child(11) { animation-delay: 0.6s; }
.candidate-card:nth-child(12) { animation-delay: 0.66s; }
.candidate-card:disabled { cursor: wait; }
.candidate-media {
  position: relative;
  display: block;
  width: 100%;
  overflow: hidden;
  aspect-ratio: 4 / 3;
  background: var(--ty-paper-deep);
}
.candidate-media img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  filter: grayscale(0.25);
  transition: transform 0.65s cubic-bezier(0.2, 0.7, 0.2, 1), filter 0.4s ease;
}
.candidate-card:hover .candidate-media img,
.candidate-card.selected .candidate-media img { transform: scale(1.025); filter: grayscale(0); }
.candidate-card.selected .candidate-media {
  outline: 2px solid var(--ty-ink);
  outline-offset: 2px;
}
.candidate-rank {
  position: absolute;
  top: 9px;
  left: 9px;
  padding: 3px 5px;
  color: var(--ty-surface);
  font-family: var(--ty-font-serif);
  font-size: 8px;
  font-style: italic;
  background: rgba(17, 17, 15, 0.48);
}
.candidate-check {
  position: absolute;
  top: 9px;
  right: 9px;
  display: grid;
  width: 20px;
  height: 20px;
  color: var(--ty-ink);
  font-size: 10px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.92);
  place-items: center;
}
.candidate-open {
  position: absolute;
  right: 10px;
  bottom: 8px;
  color: white;
  font-size: 15px;
  opacity: 0;
  transform: translate(-4px, 4px);
  transition: opacity 0.25s ease, transform 0.25s ease;
}
.candidate-card:hover .candidate-open { opacity: 1; transform: translate(0, 0); }
.candidate-caption {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 3px;
  padding-top: 9px;
}
.candidate-caption strong {
  overflow: hidden;
  color: var(--ty-ink);
  font-size: 11px;
  font-weight: 600;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.candidate-caption small {
  display: -webkit-box;
  overflow: hidden;
  color: var(--ty-muted);
  font-size: 9px;
  line-height: 1.55;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}
.candidate-footer {
  display: flex;
  align-items: center;
  gap: 9px;
  margin-top: 6px;
  color: var(--ty-muted-light);
  font-size: 8px;
}
.candidate-footer span:last-child { margin-left: auto; color: var(--ty-muted); font-weight: 600; }
.candidate-card.selected .candidate-footer span:last-child { color: var(--ty-ink); }

.inline-error {
  max-width: 900px;
  margin: 8px auto 18px;
  padding-left: 14px;
  color: var(--ty-danger);
  font-size: 11px;
  border-left: 1px solid rgba(127, 63, 56, 0.35);
}
.confirmation-note {
  max-width: 820px;
  margin: 22px auto;
  padding: 18px 20px;
  border-radius: 16px;
  background: #f1f1f1;
}
.confirmation-label {
  display: flex;
  align-items: center;
  gap: 7px;
  color: var(--ty-muted);
  font-size: 9px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}
.confirmation-note > strong { display: block; margin-top: 10px; color: var(--ty-ink); font-size: 13px; font-weight: 600; }
.confirmation-note > p { margin: 5px 0 0; color: var(--ty-muted); font-size: 11px; line-height: 1.7; }
.confirmation-actions { display: flex; justify-content: flex-end; gap: 14px; margin-top: 14px; }
.confirmation-actions button {
  padding: 7px 11px;
  color: var(--ty-muted);
  font-size: 10px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  cursor: pointer;
}
.confirmation-actions .confirm-button { color: var(--ty-surface); background: var(--ty-ink); }
.confirmation-actions button:disabled { opacity: 0.4; cursor: wait; }
.followup-nav {
  display: flex;
  max-width: 900px;
  flex-wrap: wrap;
  align-items: center;
  gap: 5px 16px;
  margin: 18px auto 0;
  padding-top: 13px;
  border-top: 1px solid var(--ty-line);
}
.followup-nav > span { color: var(--ty-muted-light); font-size: 8px; font-weight: 700; letter-spacing: 0.12em; text-transform: uppercase; }
.followup-nav button {
  padding: 0;
  color: var(--ty-muted);
  font-size: 10px;
  text-align: left;
  border: 0;
  background: transparent;
  cursor: pointer;
  transition: color 0.2s ease;
}
.followup-nav button::before { margin-right: 5px; color: var(--ty-muted-light); content: '·'; }
.followup-nav button:hover { color: var(--ty-ink); }
.composer-area {
  flex: 0 0 auto;
  padding: 12px clamp(22px, 4vw, 62px) 16px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0) 0%, rgba(255, 255, 255, 0.94) 30%, #ffffff 100%);
}
.attachment-list { display: flex; max-height: 130px; flex-wrap: wrap; gap: 8px; overflow-y: auto; margin-bottom: 9px; padding-right: 4px; scrollbar-gutter: stable; }
.attachment-item {
  display: inline-flex;
  min-width: 0;
  max-width: 290px;
  min-height: 52px;
  align-items: center;
  gap: 9px;
  padding: 6px 8px 6px 6px;
  color: var(--ty-muted);
  font-size: 9px;
  border: 1px solid #dedede;
  border-radius: 12px;
  background: #f7f7f7;
}
.attachment-copy { display: flex; min-width: 0; flex-direction: column; gap: 2px; }
.attachment-copy small { color: var(--ty-muted-light); font-size: 8px; font-weight: 700; letter-spacing: 0.06em; text-transform: uppercase; }
.attachment-copy strong { overflow: hidden; color: var(--ty-ink); font-size: 10px; font-weight: 600; text-overflow: ellipsis; white-space: nowrap; }
.attachment-placeholder { display: grid; width: 38px; height: 38px; flex: none; color: var(--ty-muted); border-radius: 8px; background: #ededed; place-items: center; }
.attachment-list button { flex: none; padding: 3px 4px; color: var(--ty-muted); border: 0; background: transparent; cursor: pointer; }
.composer-shell {
  max-width: 980px;
  margin: 0 auto;
  padding: 11px 14px 8px;
  border: 0;
  border-radius: 20px;
  background: #ffffff;
  box-shadow: none;
  transition: background 0.22s ease;
}
.composer-shell:focus-within {
  border: 0;
  background: #ffffff;
  box-shadow: none;
}
.composer-shell :deep(.ant-input),
.composer-shell :deep(.ant-input:focus),
.composer-shell :deep(.ant-input-focused),
.composer-shell :deep(textarea:focus),
.composer-shell :deep(textarea:focus-visible) {
  padding: 0;
  color: var(--ty-ink);
  font-size: 13px;
  line-height: 1.75;
  border: 0 !important;
  outline: 0 !important;
  background: transparent !important;
  box-shadow: none !important;
  resize: none;
}
.composer-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 9px;
}
.composer-tools {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--ty-muted-light);
  font-size: 9px;
}
.attach-button {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 0;
  color: var(--ty-muted);
  font-size: 9px;
  border: 0;
  background: transparent;
  cursor: pointer;
}
.attach-button:hover:not(:disabled) { color: var(--ty-ink); }
.attach-button:disabled { opacity: 0.35; cursor: not-allowed; }
.send-button {
  display: grid;
  width: 34px;
  height: 34px;
  padding: 0;
  color: var(--ty-surface);
  font-size: 14px;
  border: 0;
  border-radius: 50%;
  background: var(--ty-ink);
  place-items: center;
  cursor: pointer;
  transition: transform 0.2s ease, opacity 0.2s ease;
}
.send-button:hover:not(:disabled) { transform: scale(1.06); }
.send-button:disabled { opacity: 0.24; cursor: not-allowed; }
.composer-note {
  display: flex;
  justify-content: space-between;
  gap: 18px;
  max-width: 980px;
  margin: 8px auto 0;
  padding: 0 7px;
  color: var(--ty-muted-light);
  font-size: 8px;
}
.hidden-file { display: none; }

.attachment-thumb {
  overflow: hidden;
  border-radius: 7px;
  filter: grayscale(0.15);
}

.markdown-body > div > :first-child { margin-top: 0; }
.markdown-body > div > :last-child { margin-bottom: 0; }
.markdown-body p { margin: 0 0 0.72em; }
.markdown-body h1,
.markdown-body h2,
.markdown-body h3,
.markdown-body h4 {
  margin: 1.15em 0 0.45em;
  color: var(--ty-ink);
  font-weight: 600;
  letter-spacing: -0.02em;
  line-height: 1.35;
}
.markdown-body h1 { font-size: 17px; }
.markdown-body h2 { font-size: 15px; }
.markdown-body h3,
.markdown-body h4 { font-size: 14px; }
.markdown-body ul,
.markdown-body ol { margin: 0.45em 0 0.8em; padding-left: 1.35em; }
.markdown-body li { margin: 0.22em 0; }
.markdown-body strong { color: var(--ty-ink); font-weight: 650; }
.markdown-body a {
  color: var(--ty-ink);
  text-decoration: underline;
  text-decoration-color: rgba(0, 0, 0, 0.28);
  text-underline-offset: 3px;
}
.markdown-body blockquote {
  margin: 0.8em 0;
  padding: 2px 0 2px 12px;
  color: var(--ty-muted);
  border-left: 1px solid #c9c9c9;
}
.markdown-body code {
  padding: 1px 4px;
  color: var(--ty-ink);
  font-family: 'Cascadia Code', 'SFMono-Regular', Consolas, monospace;
  font-size: 11px;
  border-radius: 4px;
  background: #ededed;
}
.markdown-body pre {
  overflow-x: auto;
  margin: 0.8em 0;
  padding: 11px 12px;
  color: #ededed;
  border-radius: 10px;
  background: #161616;
}
.markdown-body pre code {
  padding: 0;
  color: inherit;
  font-size: 11px;
  background: transparent;
}
.markdown-body table {
  width: 100%;
  margin: 0.8em 0;
  overflow: hidden;
  font-size: 12px;
  border-spacing: 0;
  border: 1px solid #dddddd;
  border-radius: 8px;
}
.markdown-body th,
.markdown-body td {
  padding: 6px 8px;
  text-align: left;
  border-right: 1px solid #e5e5e5;
  border-bottom: 1px solid #e5e5e5;
}
.markdown-body th { color: var(--ty-ink); background: #f4f4f4; }
.markdown-body tr:last-child td { border-bottom: 0; }
.markdown-body th:last-child,
.markdown-body td:last-child { border-right: 0; }
.markdown-body hr { margin: 1em 0; border: 0; border-top: 1px solid #e0e0e0; }

@keyframes backdrop-line-in {
  from { opacity: 0; transform: scale(0.92); }
  to { opacity: 1; transform: scale(1); }
}
@keyframes trace-draw {
  to { stroke-dashoffset: 0; opacity: 0.15; }
}
@keyframes wash-in {
  from { opacity: 0; transform: scale(1.08) rotate(0deg); }
  to { opacity: 0.11; transform: scale(1) rotate(var(--wash-rotate, 0deg)); }
}
@keyframes point-in {
  from { opacity: 0; transform: scale(0); }
  to { transform: scale(1); }
}
@keyframes intro-rise {
  from { opacity: 0; transform: translateY(14px); }
  to { opacity: 1; transform: translateY(0); }
}
@keyframes workspace-in {
  from { opacity: 0; transform: translateY(18px); }
  to { opacity: 1; transform: translateY(0); }
}
@keyframes empty-in {
  from { opacity: 0; transform: translateY(12px); }
  to { opacity: 1; transform: translateY(0); }
}
@keyframes message-in {
  from { opacity: 0; transform: translateY(8px); }
  to { opacity: 1; transform: translateY(0); }
}
@keyframes candidate-in {
  from { opacity: 0; transform: translateY(10px); clip-path: inset(0 0 100% 0); }
  to { opacity: 1; transform: translateY(0); clip-path: inset(0); }
}
@keyframes status-pulse {
  0%, 100% { opacity: 0.35; transform: scale(0.8); }
  50% { opacity: 1; transform: scale(1); }
}
@keyframes typing-bounce {
  0%, 60%, 100% { opacity: 0.28; transform: translateY(0); }
  30% { opacity: 1; transform: translateY(-2px); }
}
@keyframes caret-blink { 50% { opacity: 0; } }
@keyframes orbit-drift { to { transform: rotate(360deg); } }

@media (max-width: 1050px) {
  .agent-workspace { grid-template-columns: 218px minmax(0, 1fr); }
  .message-thread { padding-inline: 28px; }
  .composer-area { padding-inline: 28px; }
}
@media (max-width: 780px) {
  .agent-page { padding-top: calc(var(--ty-header-height) + 8px); height: auto; min-height: calc(100dvh - var(--ty-header-height)); overflow: visible; }
  .agent-workspace { height: clamp(680px, calc(100dvh - var(--ty-header-height) + 80px), 820px); min-height: 680px; }
  .stage-title > span,
  .stage-title > strong { display: none; }
  .mobile-chat-actions { display: flex; align-items: center; gap: 8px; }\n  .mobile-conversation-select { display: block; width: 100%; padding: 4px 0; color: var(--ty-ink); font-size: 12px; font-weight: 600; border: 0; border-bottom: 1px solid var(--ty-line-strong); border-radius: 0; background: transparent; }\n  .mobile-new-chat { display: grid; width: 30px; height: 30px; flex: none; padding: 0; color: var(--ty-ink); font-size: 13px; border: 1px solid #dddddd; border-radius: 50%; background: #ffffff; place-items: center; cursor: pointer; }
  .agent-intro { grid-template-columns: 1fr; gap: 12px; padding-bottom: 12px; }
  .intro-status { display: none; }
  .intro-copy h1 { font-size: 26px; }
  .intro-copy p { font-size: 11px; }
  .agent-workspace { grid-template-columns: 1fr; min-height: 0; }
  .conversation-rail { display: none; }
  .stage-bar { grid-template-columns: minmax(0, 1fr) auto; padding-inline: 16px; }
  .stage-progress { display: none; }
  .message-thread { padding: 20px 16px 16px; }
  .composer-area { padding: 8px 16px 10px; }
  .candidate-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .message-row.user { width: 84%; }
}
@media (max-width: 520px) {
  .candidate-guidance { flex-wrap: wrap; gap: 7px 10px; }
  .candidate-guidance strong { margin-left: 0; }
  .candidate-guidance i { display: none; }
  .agent-page { min-height: 100dvh; height: auto; overflow: visible; padding-bottom: 18px; }
  .agent-intro { grid-template-columns: 1fr; gap: 6px; padding-bottom: 9px; }
  .intro-monogram { display: none; }
  .intro-copy h1 { font-size: 24px; }
  .intro-copy p { max-width: none; font-size: 11px; line-height: 1.55; }
  .candidate-grid { grid-template-columns: 1fr; }
  .message-row.user { width: 92%; }
  .thread-empty { padding-top: 2px; padding-bottom: 24px; }
  .empty-mark { width: 62px; height: 62px; margin-bottom: 10px; }
  .empty-copy h2 { font-size: 24px; }
  .starter-list { margin-top: 18px; }
  .composer-note { flex-direction: column; gap: 3px; }
  .confirmation-note { padding: 16px; }
}
@media (prefers-reduced-motion: reduce) {
  .ambient-path,
  .ambient-wash,
  .ambient-point,
  .intro-copy,
  .intro-status,
  .agent-workspace,
  .thread-empty,
  .message-row,
  .candidate-card,
  .status-dot.busy,
  .typing-state i,
  .thinking-symbol i,
  .type-caret,
  .empty-orbit {
    animation: none !important;
  }
  .ambient-path { stroke-dashoffset: 0; opacity: 0.1; }
  .ambient-wash { opacity: 0.08; }
  .ambient-point { opacity: 0.2; }
}
</style>
