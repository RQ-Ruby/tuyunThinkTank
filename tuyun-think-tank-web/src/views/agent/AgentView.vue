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
          <div
            v-for="(chat, index) in agent.chats"
            :key="chat.id"
            class="conversation-item"
            :class="{ active: agent.activeChat?.id === chat.id, deleting: deletingChatId === chat.id }"
            role="button"
            tabindex="0"
            @click="changeChat(chat.id)"
            @keydown.enter.self.prevent="changeChat(chat.id)"
          >
            <span class="conversation-number">{{ String(index + 1).padStart(2, '0') }}</span>
            <span class="conversation-copy" @dblclick.stop="beginChatRename(chat)">
              <input
                v-if="editingChatId === chat.id"
                v-model="editingChatTitle"
                class="conversation-rename-input"
                :aria-label="localeStore.ll('Conversation title', '会话标题')"
                maxlength="64"
                @click.stop
                @dblclick.stop
                @keydown.enter.prevent.stop="saveChatTitle(chat)"
                @keydown.esc.prevent.stop="cancelChatRename"
                @blur="saveChatTitle(chat)"
              />
              <strong v-else :title="localeStore.ll('Double-click to rename', '双击重命名')">{{ localeStore.entity(chat.title) || localeStore.ll('Untitled conversation', '未命名会话') }}</strong>
              <small>{{ conversationMeta(chat.lastTurnNo) }}</small>
            </span>
            <button
              type="button"
              class="conversation-delete"
              :disabled="deletingChatId === chat.id"
              :aria-label="localeStore.ll('Delete conversation', '删除会话')"
              @click.stop="removeChat(chat)"
            >
              <LoadingOutlined v-if="deletingChatId === chat.id" spin />
              <DeleteOutlined v-else />
            </button>
          </div>

          <button v-if="!agent.chats.length" type="button" class="conversation-item empty active" @click="newChat">
            <span class="conversation-number">01</span>
            <span class="conversation-copy">
              <strong>{{ localeStore.ll('New conversation', '新的会话') }}</strong>
              <small>{{ localeStore.ll('Start here', '从这里开始') }}</small>
            </span>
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
        <div ref="threadScroller" class="message-thread" @scroll="onThreadScroll" @wheel="onThreadWheel" @touchstart="onThreadTouchStart" @touchmove="onThreadTouchMove">
          <div ref="threadContent" class="thread-content">
          <section v-if="!agent.hasMessages" class="thread-empty">
            <div class="empty-mark" aria-hidden="true">
              <span class="empty-orbit"></span>
              <span class="empty-cross"></span>
              <span class="empty-word">TY</span>
            </div>
            <div class="empty-copy">
              <span class="ty-kicker">{{ localeStore.ll('Start a search', '开始查找') }}</span>
              <h2>{{ localeStore.ll('What image do you need?', '描述你要找的图片') }}</h2>
            </div>
            <div class="starter-shell">
              <div class="starter-toolbar">
                <span>{{ localeStore.ll('Capability prompts', '能力推荐') }}</span>
              </div>
              <div class="starter-grid">
                <button
                  v-for="(item, index) in visibleStarterPrompts"
                  :key="item.id"
                  type="button"
                  class="starter-card"
                  :class="item.risk"
                  @click="fillStarter(item.prompt)"
                >
                  <div class="starter-card-top">
                    <span>{{ String(index + 1).padStart(2, '0') }}</span>
                    <em v-if="item.risk">{{ item.riskLabel }}</em>
                  </div>
                  <strong>{{ item.title }}</strong>
                  <p>{{ item.description }}</p>
                  <small>{{ item.coverage }}</small>
                  <b>{{ localeStore.ll('Load into composer', '填入输入框') }} ↗</b>
                </button>
              </div>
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

              <details v-if="message.toolEvents?.length" class="tool-trace">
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
                  <router-link v-if="preview.data?.draftDetailUrl" :to="preview.data.draftDetailUrl" class="edit-preview-image-link">
                    <a-image class="edit-preview-image" :src="preview.data?.previewUrl" :preview="false" :alt="`AI edit preview ${preview.data?.taskId}`" />
                  </router-link>
                  <a-image v-else class="edit-preview-image" :src="preview.data?.previewUrl" :preview="true" :alt="`AI edit preview ${preview.data?.taskId}`" />
                  <div class="edit-preview-meta">
                    <span>{{ preview.data?.kind === 'image_generation' ? localeStore.ll('AI CREATED', 'AI 创作') : 'EDIT PREVIEW' }}</span>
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
                <div v-if="message.streaming" class="streaming-copy">{{ message.displayContent ?? message.content }}</div>
                <div v-else v-html="renderMessageMarkdown(message)"></div><span v-if="message.streaming" class="type-caret"></span>
              </div>
              <div v-else-if="message.streaming" class="thinking-state">
                <span class="thinking-symbol"><i></i><i></i><i></i></span>
                <span>{{ displayProgress }}</span>
              </div>

              <section v-if="message.candidates?.length && !hasImageTool(message)" class="candidate-section">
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
                <div v-if="selectedCandidateCount > 0" class="selection-next-step">
                  <div>
                    <span>{{ localeStore.ll('Next step', '下一步') }}</span>
                    <strong>{{ selectedCandidateCount }} {{ localeStore.ll('selected. Choose an action or describe your intended use below.', '张已选。可以直接选择一个操作，或在下方补充用途。') }}</strong>
                  </div>
                  <div class="selection-next-actions">
                    <button type="button" @click="fillStarter(localeStore.ll('Compare the selected image by color, composition and intended use.', '请比较这张已选图片的主色调、构图和适用场景。'))">{{ localeStore.ll('Compare', '比较差异') }}</button>
                    <button type="button" @click="fillStarter(localeStore.ll('Submit the selected image for review and return the review status and receipt.', '请把这张已选图片提交审核，并返回审核状态和回执。'))">{{ localeStore.ll('Submit for review', '提交审核') }}</button>
                    <button type="button" @click="fillStarter(localeStore.ll('Import the selected image into a space where I have upload permission and return the receipt.', '请把这张已选图片导入我有上传权限的空间，并返回回执。'))">{{ localeStore.ll('Import to space', '导入空间') }}</button>
                  </div>
                </div>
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
        </div>
        <button v-if="agent.hasMessages && !shouldAutoScroll" type="button" class="jump-to-latest" @click="jumpToLatest">
          {{ localeStore.ll('Back to latest', '回到最新') }} ↓
        </button>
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
            <div class="composer-modebar">
              <span>{{ localeStore.ll('Mode', '模式') }}</span>
              <div class="mode-options" data-testid="agent-mode-options">
                <button
                  v-for="option in modeOptions"
                  :key="option.value"
                  type="button"
                  :class="{ active: generationMode === option.value }"
                  @click="generationMode = option.value"
                >{{ option.label }}</button>
              </div>
            </div>
            <a-textarea
              ref="composerInput"
              v-model:value="draft"
              data-testid="agent-composer"
              :data-chat-id="agent.activeChat?.id ?? ''"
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
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { message, Modal } from 'ant-design-vue'
import {
  CheckCircleFilled,
  CheckOutlined,
  CloseCircleFilled,
  DeleteOutlined,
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
import type { AgentChatVO } from '@/api/agentController'
import { useAgentStore, type AgentUiMessage } from '@/stores/useAgentStore'
import { useLocaleStore } from '@/stores/useLocaleStore'
import { useLoginUserStore } from '@/stores/useLoginUserStore'

const route = useRoute()
const router = useRouter()
const localeStore = useLocaleStore()
const loginUserStore = useLoginUserStore()
const agent = useAgentStore()
const isAdmin = computed(() => loginUserStore.loginUser.userRole === 'admin')
const editingChatId = ref<number | null>(null)
const editingChatTitle = ref('')
const renamingChat = ref(false)
const deletingChatId = ref<number | null>(null)
const draft = ref('')
const generationMode = ref('auto')
const modeOptions = computed(() => [
  { value: 'auto', label: localeStore.ll('Auto', '智能调度') },
  { value: 'standard', label: localeStore.ll('Standard', '标准创作') },
  { value: 'studio', label: localeStore.ll('Studio', '旗舰精绘') },
  { value: 'draft', label: localeStore.ll('Draft', '极速草图') },
  { value: 'transparent', label: localeStore.ll('Transparent', '透明素材') },
  { value: 'blend', label: localeStore.ll('Blend', '多图融合') },
])
const composerInput = ref<{ focus?: () => void }>()
const errorText = (error: unknown, fallback: string) => {
  const value = error as { response?: { data?: { message?: string } }; message?: string }
  return value?.response?.data?.message || value?.message || fallback
}
const fileInput = ref<HTMLInputElement>()
const threadScroller = ref<HTMLElement>()
const threadContent = ref<HTMLElement>()
const shouldAutoScroll = ref(true)
const markdown = new MarkdownIt({ html: false, linkify: true, breaks: true, typographer: true })
markdown.renderer.rules.link_open = (tokens, index, options, _env, self) => {
  tokens[index].attrSet('target', '_blank')
  tokens[index].attrSet('rel', 'noopener noreferrer')
  return self.renderToken(tokens, index, options)
}
const escapeHtmlAttribute = (value: string) => value
  .replace(/&/g, '&amp;')
  .replace(/"/g, '&quot;')
  .replace(/</g, '&lt;')
  .replace(/>/g, '&gt;')
markdown.renderer.rules.image = (tokens, index, options, env, self) => {
  const token = tokens[index]
  const source = token.attrGet('src') || ''
  const links = (env as { imageLinks?: Record<string, string> } | undefined)?.imageLinks
  const href = links?.[source]
  const image = self.renderToken(tokens, index, options)
  return href ? `<a class="generated-image-link" href="${escapeHtmlAttribute(href)}">${image}</a>` : image
}
const renderMarkdown = (text?: string, imageLinks: Record<string, string> = {}) =>
  DOMPurify.sanitize(markdown.render(text || '', { imageLinks }))
const messageImageLinks = (message: AgentUiMessage) => {
  const links: Record<string, string> = {}
  for (const tool of message.toolEvents ?? []) {
    if (tool.data?.previewUrl && tool.data?.draftDetailUrl) {
      links[String(tool.data.previewUrl)] = String(tool.data.draftDetailUrl)
    }
  }
  if (Object.keys(links).length === 0) {
    const content = message.displayContent ?? message.content
    const imageMatch = content.match(/!\[[^\]]*\]\(([^)\s]+)(?:\s+["'][^"']*["'])?\)/)
    const draftMatch = content.match(/\/picture\/\d+/)
    if (imageMatch && draftMatch) links[imageMatch[1]] = draftMatch[0]
  }
  return links
}
const renderMessageMarkdown = (message: AgentUiMessage) =>
  renderMarkdown(message.displayContent ?? message.content, messageImageLinks(message))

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
interface StarterPrompt {
  id: string
  title: string
  description: string
  prompt: string
  coverage: string
  risk: '' | 'write' | 'danger' | 'admin'
  riskLabel: string
  adminOnly?: boolean
}

const starterPrompts = computed<StarterPrompt[]>(() => [
  {
    id: 'multi-route-search',
    title: localeStore.ll('Multi-route search', '多路检索与视觉排序'),
    description: localeStore.ll('Run every retrieval route, inspect the shortlist visually and return the strongest images.', '同时跑完各条检索路线，亲自查看候选图，再返回最符合需求的图片。'),
    prompt: localeStore.ll('First list my recent pictures. Run keyword search, text-semantic search, attribute search and tag exploration as separate routes. Read the candidates visually and rank them with the original request. Return the best three with detail links and explain each choice.', '先列出我的最近图片，再分别执行关键词检索、文字语义检索、属性检索和标签探索；亲自查看候选图片，按我的原始需求排序，返回最合适的三张并给出详情链接和选择理由。'),
    coverage: localeStore.ll('My uploads · Keyword · Semantics · Attributes · Tags · Visual ranking · Links', '我的图片 · 关键词检索 · 文字语义 · 属性筛选 · 标签探索 · 看图排序 · 图片链接'),
    risk: '', riskLabel: '',
  },
  {
    id: 'image-to-image',
    title: localeStore.ll('Find visual matches', '以图找同款'),
    description: localeStore.ll('Start from one upload, compare image similarity and explore related themes without mixing the routes.', '从一张上传图出发，分别检查画面相似和主题关系，不把两种结果混在一起。'),
    prompt: localeStore.ll('List my recent uploads and choose one landscape image. Run image-to-image search first, then run related-theme recommendations independently. Read the visual candidates, rank only the images that genuinely match, and return three close matches with links.', '列出我最近上传的图片并选一张山水素材，先独立执行以图找图，再独立执行主题相关推荐；查看候选图片后只保留真正相近的三张，完成排序并给出详情链接。'),
    coverage: localeStore.ll('My uploads · Image similarity · Related themes · Visual inspection · Ranking · Links', '我的图片 · 以图找图 · 主题推荐 · 查看图片 · 看图排序 · 图片链接'),
    risk: '', riskLabel: '',
  },
  {
    id: 'crop-and-save',
    title: localeStore.ll('Crop and save a draft', '裁切并自动存草稿'),
    description: localeStore.ll('Create a 1:8 preview, show the result in the conversation and save it as a draft.', '生成 1:8 预览，在对话里展示结果，并自动保存为草稿。'),
    prompt: localeStore.ll('Find a landscape image suitable for a long banner. Crop it to 1:8, generate a preview in the conversation, save it as a new draft automatically, then query the edit result and return the draft ID and detail link.', '找一张适合长横幅的山水图，裁成 1:8，在对话里生成预览并自动另存为草稿；随后查询编辑结果，返回草稿编号和详情链接，并明确告诉我应该在哪里验收。'),
    coverage: localeStore.ll('Search · Edit preview · Auto draft · Edit result · Detail link', '检索 · 编辑预览 · 自动草稿 · 编辑结果 · 详情链接'),
    risk: 'write', riskLabel: localeStore.ll('Creates data', '会创建数据'),
  },
  {
    id: 'metadata-favorite',
    title: localeStore.ll('Complete metadata', '补全资料并收藏'),
    description: localeStore.ll('Find an incomplete upload, generate metadata, save it and add the image to favourites.', '找一张资料不完整的上传图，生成资料并保存，再加入收藏。'),
    prompt: localeStore.ll('Review my three most recent uploads, choose the image with the least complete metadata, read its current details, generate a name, introduction, tags and category, save the suggestions, add the image to favourites and return its detail link.', '查看我最近上传的三张图片，挑出资料最不完整的一张，读取当前详情；生成名称、简介、标签和分类并保存，再加入收藏，最后返回详情链接。'),
    coverage: localeStore.ll('My uploads · Read · Suggest metadata · Edit · Favourite · Link', '我的图片 · 查看图片 · 资料建议 · 编辑资料 · 收藏 · 详情链接'),
    risk: 'write', riskLabel: localeStore.ll('Changes data', '会修改数据'),
  },
  {
    id: 'submit-review',
    title: localeStore.ll('Submit and track', '提交审核并跟踪'),
    description: localeStore.ll('Submit a complete draft and read back the application number and review status.', '提交一张完整草稿，再读回申请编号和审核状态。'),
    prompt: localeStore.ll('Check my recent drafts, choose one with a complete name and tags, submit it for review, then query the review status and explain the latest application number, decision and current image state.', '检查我最近上传的草稿，选一张名称和标签完整的提交审核；随后查询审核状态，说明最新申请编号、审核意见和图片当前状态，并给出详情链接。'),
    coverage: localeStore.ll('My uploads · Read · Submit · Review status · Link', '我的图片 · 查看图片 · 提交入库 · 审核状态 · 详情链接'),
    risk: 'write', riskLabel: localeStore.ll('Changes data', '会修改数据'),
  },
  {
    id: 'space-import',
    title: localeStore.ll('Import to spaces', '空间导入与回执'),
    description: localeStore.ll('Check upload permissions, import drafts and return a receipt for every image.', '检查上传权限，将草稿导入空间并逐张返回回执。'),
    prompt: localeStore.ll('List the spaces where I can upload, then import two recent drafts into suitable spaces. Use single import for one image and batch import for the other, and return every permission check, receipt and detail link.', '列出我有上传权限的空间，把最近两张草稿导入合适空间；一张走单张导入，另一张必须走批量导入，并返回每一张的权限检查、导入回执和详情链接。'),
    coverage: localeStore.ll('Spaces · My uploads · Single import · Batch import · Links', '空间列表 · 我的图片 · 单张导入 · 批量导入 · 详情链接'),
    risk: 'write', riskLabel: localeStore.ll('Changes data', '会修改数据'),
  },
  {
    id: 'upload-organize',
    title: localeStore.ll('Upload and organize', '上传、识别并整理'),
    description: localeStore.ll('Attach one image first. The assistant will save it as a draft, enrich metadata and import it.', '先附上一张图片，助手会保存草稿、补全资料并导入空间。'),
    prompt: localeStore.ll('I will attach one image. Save it as a draft, generate its name, introduction, tags and category, apply the metadata, crop it to 1:8 and save a preview as another draft, query the edit result, then import the original draft into a space where I can upload and return all receipts.', '我会先附上一张图片。请把它保存为草稿，生成名称、简介、标签和分类并补全资料；再裁成 1:8 生成预览并另存一份草稿，查询编辑结果后把原始草稿导入我有权限的空间，返回每一步的回执和链接。'),
    coverage: localeStore.ll('Upload draft · Suggest metadata · Edit · Preview draft · Result · Space import', '上传草稿 · 资料建议 · 编辑资料 · 编辑预览 · 编辑结果 · 空间导入'),
    risk: 'write', riskLabel: localeStore.ll('Needs attachment', '需要附件'),
  },
  {
    id: 'admin-review',
    title: localeStore.ll('Admin review drill', '管理员审核演练'),
    description: localeStore.ll('Read a pending item, inspect the image and record a review decision. Administrator only.', '读取待审核条目、查看图片并记录审核决定，仅管理员可用。'),
    prompt: localeStore.ll('As an administrator, list current review tasks, choose one pending submission, inspect its image, application status and metadata, then record a review decision with a short reason and return the final receipt.', '以管理员身份查看当前待审核任务，选择一条待审申请，检查图片、申请状态和资料后，记录审核决定并附简短理由，最后返回完整回执。'),
    coverage: localeStore.ll('Review tasks · Image inspection · Review status · Review decision · Receipt', '审核待办 · 查看图片 · 审核状态 · 审核决定 · 审核回执'),
    risk: 'admin', riskLabel: localeStore.ll('Admin / changes data', '管理员 / 会改状态'), adminOnly: true,
  },
  {
    id: 'delete-draft',
    title: localeStore.ll('Clean up a draft', '清理测试草稿'),
    description: localeStore.ll('Find a draft whose name contains a test marker and delete exactly one image with a receipt.', '找一张名称含测试标记的草稿，只删除这一张并返回回执。'),
    prompt: localeStore.ll('List my recent drafts, find one whose name contains the word test, delete exactly one image and return the deleted object, permission check and receipt. If none exists, stop and tell me without deleting anything.', '列出我最近上传的草稿，找出名称中含“测试”的一张，只删除这一张，并返回删除对象、权限检查和回执；如果找不到就停止并告诉我，不要删除任何图片。'),
    coverage: localeStore.ll('My uploads · Permission check · Delete · Receipt', '我的图片 · 权限检查 · 删除图片 · 删除回执'),
    risk: 'danger', riskLabel: localeStore.ll('Deletes data', '高风险 / 会删除'),
  },
  {
    id: 'next-steps',
    title: localeStore.ll('Plan next steps', '整理下一步建议'),
    description: localeStore.ll('Use archive signals to suggest the next useful actions and save them as clickable follow-ups.', '结合图库信号给出真正有用的下一步，并保存成可点击的追问。'),
    prompt: localeStore.ll('Review my recent pictures and the tags around the current conversation. Explore related tags and theme recommendations, propose up to four useful next actions, and save them as clickable follow-ups so I can continue testing from the chat.', '查看我最近的图片以及当前会话相关的标签，探索关联标签和主题推荐，给出最多四条有用的下一步操作，并保存成可点击的追问，方便我继续测试。'),
    coverage: localeStore.ll('My uploads · Tag exploration · Related themes · Follow-ups', '我的图片 · 标签探索 · 主题推荐 · 对话追问'),
    risk: '', riskLabel: '',
  },
])
const visibleStarterPrompts = computed(() => starterPrompts.value.filter((item) => !item.adminOnly || isAdmin.value))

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

const hasImageTool = (message: AgentUiMessage) => Boolean(message.toolEvents?.some((tool) => tool.toolName === 'edit_image_preview' || tool.toolName === 'generate_image' || tool.data?.kind === 'image_preview' || tool.data?.kind === 'image_generation'))
const editPreviewEvents = (message: AgentUiMessage) => message.toolEvents?.filter((tool) => (tool.data?.kind === 'image_preview' || tool.data?.kind === 'image_generation') && tool.data?.previewUrl && !(message.displayContent ?? message.content ?? '').includes(String(tool.data.previewUrl))) ?? []
const hasRunningTool = (message: AgentUiMessage) => Boolean(message.toolEvents?.some((tool) => tool.status === 'running'))
const toolTraceLabel = (message: AgentUiMessage) => {
  const events = message.toolEvents ?? []
  const count = events.length
  const latest = events[count - 1]
  const latestName = latest ? displayToolName(latest.displayName, latest.toolName) : ''
  const suffix = latestName ? ` · ${latestName}` : ''
  return hasRunningTool(message)
    ? localeStore.ll(`Working through ${count} steps${suffix}`, `正在处理 ${count} 个步骤${suffix}`)
    : localeStore.ll(`${count} steps completed${suffix}`, `已完成 ${count} 个步骤${suffix}`)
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
const streamSignature = computed(() => {
  const last = agent.messages[agent.messages.length - 1]
  const lastTool = last?.toolEvents?.[last.toolEvents.length - 1]
  return [
    agent.messages.length,
    last?.key,
    last?.displayContent?.length,
    last?.content?.length,
    last?.toolEvents?.length,
    lastTool?.status,
    lastTool?.data?.previewUrl,
    last?.candidates?.length,
    agent.followups.length,
    agent.actionError?.length,
  ].join(':')
})

let scrollFrame = 0
let lastThreadScrollTop = 0
let lastTouchY = 0
const scrollToEnd = async (force = true) => {
  if (!force && !shouldAutoScroll.value) return
  await nextTick()
  const element = threadScroller.value
  if (!element) return
  if (scrollFrame) cancelAnimationFrame(scrollFrame)
  scrollFrame = requestAnimationFrame(() => {
    if (!force && !shouldAutoScroll.value) return
    element.scrollTop = element.scrollHeight
    lastThreadScrollTop = element.scrollTop
  })
}
const scrollThreadToTop = async () => {
  await nextTick()
  const element = threadScroller.value
  if (!element) return
  element.scrollTop = 0
  lastThreadScrollTop = 0
  shouldAutoScroll.value = false
}
const onThreadScroll = () => {
  const element = threadScroller.value
  if (!element) return
  const currentTop = element.scrollTop
  const distance = element.scrollHeight - element.clientHeight - currentTop
  if (distance <= 28) shouldAutoScroll.value = true
  else if (currentTop < lastThreadScrollTop - 1) shouldAutoScroll.value = false
  lastThreadScrollTop = currentTop
}
const onThreadWheel = (event: WheelEvent) => {
  if (event.deltaY < 0) shouldAutoScroll.value = false
}
const onThreadTouchStart = (event: TouchEvent) => {
  lastTouchY = event.touches[0]?.clientY ?? 0
}
const onThreadTouchMove = (event: TouchEvent) => {
  const nextY = event.touches[0]?.clientY ?? lastTouchY
  if (nextY > lastTouchY + 1) shouldAutoScroll.value = false
  lastTouchY = nextY
}
const jumpToLatest = () => {
  shouldAutoScroll.value = true
  void scrollToEnd(true)
}
watch(() => agent.messages.length, () => {
  if (shouldAutoScroll.value) void scrollToEnd(false)
}, { flush: 'post' })
watch(streamSignature, () => {
  if (shouldAutoScroll.value) void scrollToEnd(false)
}, { flush: 'post' })
watch(() => agent.running, (running) => {
  if (!running && shouldAutoScroll.value) void scrollToEnd(false)
}, { flush: 'post' })
const beginChatRename = (chat: AgentChatVO) => {
  if (deletingChatId.value === chat.id || renamingChat.value) return
  editingChatId.value = chat.id
  editingChatTitle.value = chat.title || ''
  void nextTick(() => {
    const input = document.querySelector<HTMLInputElement>('.conversation-rename-input')
    input?.focus()
    input?.select()
  })
}
const cancelChatRename = () => {
  editingChatId.value = null
  editingChatTitle.value = ''
}
const saveChatTitle = async (chat: AgentChatVO) => {
  if (editingChatId.value !== chat.id || renamingChat.value) return
  const nextTitle = editingChatTitle.value.trim()
  const currentTitle = chat.title || ''
  editingChatId.value = null
  editingChatTitle.value = ''
  if (!nextTitle || nextTitle === currentTitle) return
  renamingChat.value = true
  try {
    await agent.renameChat(chat.id, nextTitle)
  } catch (error: unknown) {
    message.error(errorText(error, localeStore.ll('Unable to rename conversation', '重命名会话失败')))
  } finally {
    renamingChat.value = false
  }
}
const removeChat = (chat: AgentChatVO) => {
  Modal.confirm({
    title: localeStore.ll('Delete this conversation?', '删除这个会话？'),
    content: localeStore.entity(chat.title) || localeStore.ll('This conversation will be removed from your history.', '该会话会从历史记录中移除。'),
    okText: localeStore.ll('Delete', '删除'),
    cancelText: localeStore.ll('Cancel', '取消'),
    centered: true,
    okButtonProps: { danger: true },
    async onOk() {
      deletingChatId.value = chat.id
      try {
        await agent.deleteChat(chat.id)
        if (editingChatId.value === chat.id) cancelChatRename()
      } catch (error: unknown) {
        message.error(errorText(error, localeStore.ll('Unable to delete conversation', '删除会话失败')))
        throw error
      } finally {
        deletingChatId.value = null
      }
    },
  })
}
const changeChat = async (chatId: number) => {
  try {
    await agent.openChat(chatId)
    shouldAutoScroll.value = true
    if (agent.hasMessages) await scrollToEnd()
    else await scrollThreadToTop()
  } catch (error: unknown) {
    message.error(errorText(error, localeStore.ll('Unable to load conversation', '会话加载失败')))
  }
}
const newChat = async () => {
  try {
    await agent.newChat(agent.activeChat?.contextSpaceId)
    draft.value = ''
    shouldAutoScroll.value = false
    await scrollThreadToTop()
  } catch (error: unknown) {
    message.error(errorText(error, localeStore.ll('Unable to create conversation', '创建会话失败')))
  }
}
const submitMessage = async (value: string) => {
  if (!value.trim() || agent.running) return
  shouldAutoScroll.value = true
  await agent.send(value.trim(), undefined, pictureId.value, generationMode.value === 'auto' ? undefined : generationMode.value)
  await scrollToEnd()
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
  await scrollToEnd()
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
  } catch (error: unknown) {
    message.error(errorText(error, localeStore.ll('Attachment upload failed', '附件上传失败')))
  } finally {
    if (fileInput.value) fileInput.value.value = ''
  }
}
let threadResizeObserver: ResizeObserver | null = null

const clearContext = () => {
  const next: Record<string, string | string[]> = {}
  Object.entries(route.query).forEach(([key, value]) => {
    if (key === 'pictureId') return
    if (typeof value === 'string') next[key] = value
    else if (Array.isArray(value)) next[key] = value.filter((item): item is string => typeof item === 'string')
  })
  void router.replace({ query: next })
}

onBeforeUnmount(() => {
  threadResizeObserver?.disconnect()
  if (scrollFrame) cancelAnimationFrame(scrollFrame)
})

onMounted(async () => {
  threadResizeObserver = new ResizeObserver(() => {
    if (shouldAutoScroll.value) void scrollToEnd(false)
  })
  if (threadContent.value) threadResizeObserver.observe(threadContent.value)
  window.scrollTo(0, 0)
  try {
    await agent.bootstrap()
  } catch (error: unknown) {
    message.error(errorText(error, localeStore.ll('Unable to open the assistant', '图库助手打开失败')))
  }
  if (pictureId.value) draft.value = localeStore.ll('Analyse this image and suggest related or similar assets.', '分析这张素材，并推荐主题相关或画面相似的图片。')
  if (agent.hasMessages) await scrollToEnd()
  else await scrollThreadToTop()
})
</script>
<style scoped>
.agent-page {
  position: relative;
  display: flex;
  height: calc(100dvh - var(--ty-header-height));
  min-height: 0;
  flex-direction: column;
  overflow: hidden;
  padding: 20px 0 22px;
  background: #f2f2f0;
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
  height: auto;
  min-height: 0;
  flex: 1 1 auto;
  grid-template-columns: 226px minmax(0, 1fr);
  grid-template-rows: minmax(0, 1fr);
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
  grid-template-columns: 24px minmax(0, 1fr) 22px;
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
.conversation-item:focus-visible { outline: 1px solid var(--ty-ink); outline-offset: 1px; }
.conversation-item.deleting { opacity: 0.55; pointer-events: none; }
.conversation-delete {
  display: grid;
  width: 22px;
  height: 22px;
  padding: 0;
  color: var(--ty-muted);
  font-size: 11px;
  border: 0;
  border-radius: 50%;
  opacity: 0;
  background: transparent;
  cursor: pointer;
  place-items: center;
  transition: opacity 0.2s ease, color 0.2s ease, background 0.2s ease;
}
.conversation-item:hover .conversation-delete,
.conversation-item.active .conversation-delete { opacity: 0.55; }
.conversation-delete:hover { color: var(--ty-danger); opacity: 1; background: rgba(127, 63, 56, 0.08); }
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
.conversation-rename-input {
  width: 100%;
  min-width: 0;
  padding: 2px 4px;
  color: var(--ty-ink);
  font-size: 11px;
  font-weight: 600;
  line-height: 1.4;
  border: 1px solid var(--ty-ink);
  border-radius: 3px;
  outline: 0;
  background: #fff;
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
  background: #f6f6f4;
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
.mobile-chat-actions { display: none; }
.mobile-conversation-select { display: none; }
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
  background: #fbfbfa;
  min-height: 0;
  flex: 1 1 0;
  overflow-y: auto;
  scroll-behavior: auto;
  overflow-anchor: none;
  scrollbar-gutter: stable;
  overscroll-behavior: contain;
  padding: 24px clamp(22px, 4vw, 58px) 20px;
}
.thread-content { min-height: 100%; }
.jump-to-latest {
  position: sticky;
  z-index: 4;
  bottom: 12px;
  display: block;
  width: max-content;
  margin: 0 auto 12px;
  padding: 7px 12px;
  color: #fff;
  border: 0;
  border-radius: 999px;
  background: var(--ty-ink);
  font-size: 9px;
  cursor: pointer;
  box-shadow: 0 8px 22px rgba(0,0,0,.16);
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
  justify-content: flex-start;
  margin: 0 auto;
  padding: 12px 0 28px;
  animation: empty-in 0.9s cubic-bezier(0.2, 0.68, 0.2, 1) 0.42s both;
}
.empty-mark {
  position: relative;
  width: 66px;
  height: 66px;
  margin-bottom: 12px;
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
  font-size: 15px;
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
.starter-shell {
  width: 100%;
  margin-top: 20px;
}
.starter-toolbar {
  padding: 0 2px 8px;
}
.starter-toolbar span {
  color: var(--ty-ink);
  font-size: 10px;
  font-weight: 700;
  letter-spacing: 0.08em;
  text-transform: uppercase;
}
.starter-grid {
  display: grid;
  max-height: 254px;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px;
  overflow-y: auto;
  padding: 1px 4px 5px 1px;
  scrollbar-gutter: stable;
  overscroll-behavior: contain;
}
.starter-grid::-webkit-scrollbar { width: 4px; }
.starter-grid::-webkit-scrollbar-thumb { border-radius: 4px; background: rgba(17,17,15,.14); }
.starter-card {
  display: flex;
  min-width: 0;
  min-height: 126px;
  flex-direction: column;
  gap: 5px;
  padding: 11px 12px;
  color: var(--ty-ink);
  border: 1px solid transparent;
  border-radius: 10px;
  background: #f1f1ef;
  text-align: left;
  cursor: pointer;
  transition: transform .2s ease, border-color .2s ease, background .2s ease, box-shadow .2s ease;
}
.starter-card:hover { border-color: rgba(17,17,15,.16); background: #fff; box-shadow: 0 8px 20px rgba(0,0,0,.04); transform: translateY(-1px); }
.starter-card-top { display: flex; align-items: center; justify-content: space-between; gap: 8px; min-height: 16px; }
.starter-card-top span { color: var(--ty-muted-light); font-family: var(--ty-font-serif); font-size: 9px; font-style: italic; }
.starter-card-top em { padding: 2px 5px; color: var(--ty-muted); border: 1px solid var(--ty-line); border-radius: 999px; font-size: 7px; font-style: normal; white-space: nowrap; }
.starter-card.danger .starter-card-top em { color: #7f2f2f; border-color: rgba(127,47,47,.22); }
.starter-card.admin .starter-card-top em { color: var(--ty-ink); border-color: rgba(17,17,15,.24); }
.starter-card > strong { overflow: hidden; font-size: 12px; font-weight: 650; line-height: 1.35; text-overflow: ellipsis; white-space: nowrap; }
.starter-card > p { display: -webkit-box; margin: 0; overflow: hidden; color: var(--ty-muted); font-size: 9px; line-height: 1.45; -webkit-box-orient: vertical; -webkit-line-clamp: 2; }
.starter-card > small { overflow: hidden; color: var(--ty-muted-light); font-size: 8px; line-height: 1.35; text-overflow: ellipsis; white-space: nowrap; }
.starter-card > b { margin-top: auto; color: var(--ty-ink); font-size: 9px; font-weight: 600; }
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
  width: min(72%, 560px);
  max-height: 190px;
  margin: 12px 0;
  border-radius: 8px;
  object-fit: contain;
  background: #f3f2ef;
}
.assistant-text.streaming { min-height: 24px; }
.streaming-copy { white-space: pre-wrap; overflow-wrap: anywhere; }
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
  max-height: 180px;
  gap: 7px;
  overflow-y: auto;
  overscroll-behavior: contain;
  padding: 10px 8px 2px 0;
  scrollbar-width: thin;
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
  max-width: 720px;
  gap: 10px;
  margin: 10px 0 18px;
}

.edit-preview-card {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 154px;
  overflow: hidden;
  border: 1px solid rgba(17, 17, 15, 0.1);
  border-radius: 12px;
  background: #fff;
}

.edit-preview-image,
.edit-preview-image :deep(.ant-image-img) {
  display: block;
  width: 100%;
  min-height: 100px;
  max-height: 180px;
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
.selection-next-step {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  margin: 10px 0 14px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #f2f2f0;
}
.selection-next-step > div:first-child {
  display: flex;
  min-width: 0;
  flex-direction: column;
  gap: 3px;
}
.selection-next-step span { color: var(--ty-muted-light); font-size: 8px; font-weight: 700; letter-spacing: .1em; text-transform: uppercase; }
.selection-next-step strong { color: var(--ty-ink); font-size: 10px; font-weight: 600; line-height: 1.5; }
.selection-next-actions { display: flex; flex: 0 0 auto; flex-wrap: wrap; gap: 5px; }
.selection-next-actions button { padding: 5px 8px; color: var(--ty-ink); font-size: 9px; border: 1px solid var(--ty-line-strong); border-radius: 7px; background: #fff; cursor: pointer; }
.selection-next-actions button:hover { color: #fff; border-color: var(--ty-ink); background: var(--ty-ink); }
.generated-image-link { display: block; width: fit-content; max-width: 100%; }
.edit-preview-image-link { display: block; }
.candidate-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px 12px;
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
  aspect-ratio: 16 / 10;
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
.composer-modebar {
  display: flex;
  align-items: center;
  gap: 9px;
  min-height: 30px;
  margin-bottom: 8px;
  padding: 0 2px 8px;
  border-bottom: 1px solid rgba(17,17,15,.08);
}
.composer-modebar > span { flex: none; color: var(--ty-muted-light); font-size: 9px; letter-spacing: .08em; text-transform: uppercase; }
.mode-options { display: flex; min-width: 0; flex-wrap: wrap; gap: 3px; }
.mode-options button { padding: 4px 8px; color: var(--ty-muted); font-size: 9px; border: 1px solid transparent; border-radius: 7px; background: transparent; cursor: pointer; transition: color .2s ease, background .2s ease, border-color .2s ease; }
.mode-options button:hover { color: var(--ty-ink); background: rgba(255,255,255,.72); }
.mode-options button.active { color: #fff; border-color: var(--ty-ink); background: var(--ty-ink); }
.composer-shell {
  background: #f1f1ef;
  border: 1px solid #dededb;
  box-shadow: inset 0 1px 0 rgba(255,255,255,.8);
  max-width: 980px;
  margin: 0 auto;
  padding: 11px 14px 8px;
  border: 0;
  border-radius: 20px;
  transition: background 0.22s ease, border-color 0.22s ease;
}
.composer-shell:focus-within {
  border-color: rgba(17,17,15,.22);
  background: #f7f7f5;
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
@media (max-width: 900px) {
  .candidate-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); }
}
@media (max-width: 780px) {
  .starter-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .agent-page { height: calc(100dvh - var(--ty-header-height)); min-height: 0; overflow: hidden; padding-top: 0; padding-bottom: 10px; }
  .agent-workspace { height: auto; min-height: 0; flex: 1 1 auto; }
  .stage-title > span,
  .stage-title > strong { display: none; }
  .mobile-chat-actions { display: flex; align-items: center; gap: 8px; }
  .mobile-conversation-select { display: block; width: 100%; padding: 4px 0; color: var(--ty-ink); font-size: 12px; font-weight: 600; border: 0; border-bottom: 1px solid var(--ty-line-strong); border-radius: 0; background: transparent; }
  .mobile-new-chat { display: grid; width: 30px; height: 30px; flex: none; padding: 0; color: var(--ty-ink); font-size: 13px; border: 1px solid #dddddd; border-radius: 50%; background: #ffffff; place-items: center; cursor: pointer; }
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

  .message-row.user { width: 84%; }
}
@media (max-width: 700px) {
  .candidate-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }

  .assistant-text :deep(img) { width: 100%; max-width: 100%; max-height: 180px; }
}
@media (max-width: 520px) {
  .candidate-guidance { flex-wrap: wrap; gap: 7px 10px; }
  .candidate-guidance strong { margin-left: 0; }
  .agent-page { height: calc(100dvh - var(--ty-header-height)); min-height: 0; overflow: hidden; padding-bottom: 8px; }
  .agent-intro { grid-template-columns: 1fr; gap: 6px; padding-bottom: 9px; }
  .intro-monogram { display: none; }
  .intro-copy h1 { font-size: 24px; }
  .intro-copy p { max-width: none; font-size: 11px; line-height: 1.55; }

  .message-row.user { width: 92%; }
  .thread-empty { padding-top: 2px; padding-bottom: 24px; }
  .starter-shell { margin-top: 16px; }
  .starter-grid { grid-template-columns: 1fr; max-height: 300px; }
  .starter-card { min-height: 118px; }
  .empty-copy h2 { font-size: 24px; }
  .composer-note { flex-direction: column; gap: 3px; }
  .confirmation-note { padding: 16px; }
}
@media (max-width: 420px) {
  .candidate-grid { grid-template-columns: 1fr; }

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
