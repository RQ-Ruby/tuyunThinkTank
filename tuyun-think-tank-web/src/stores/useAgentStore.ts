import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { message } from 'ant-design-vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import {
  cancelAgentTurn,
  confirmAgentAction,
  createAgentChat,
  deleteAgentChat,
  getAgentChat,
  renameAgentChat,
  getAgentFollowups,
  getLatestAgentBatch,
  listAgentChats,
  selectAgentCandidate,
  startAgentTurn,
  uploadAgentAttachment,
  type AgentAttachmentVO,
  type AgentChatVO,
  type AgentFollowupVO,
  type AgentTurnStartVO,
} from '@/api/agentController'

export interface AgentCandidate {
  batchId: number
  itemId: number
  sequenceNo: number
  pictureId: number
  pictureRevision?: number
  score?: number
  reason?: string
  picture?: any
  selected?: boolean
}

export interface AgentCandidateBatch {
  batchId: number
  batchNo?: number
  sourceTool?: string
  title?: string
  items: AgentCandidate[]
}

export interface AgentToolEvent {
  callId?: string
  toolCallId?: number
  toolName: string
  displayName?: string
  status: 'running' | 'success' | 'failed' | 'cancelled'
  summary?: string
  data?: Record<string, any>
  timestamp: string
}

export interface AgentUiMessage {
  key: string
  role: 'user' | 'assistant' | 'system'
  content: string
  displayContent?: string
  type?: 'text' | 'candidates' | 'error'
  candidates?: AgentCandidate[]
  candidateBatches?: AgentCandidateBatch[]
  candidateSourceTool?: string
  toolEvents?: AgentToolEvent[]
  streaming?: boolean
  createdAt?: string
}

interface ConfirmationState {
  toolCallId: number
  token: string
  toolName: string
  displayName?: string
  message: string
  payload?: any
}

const eventNames = [
  'turn.started',
  'progress',
  'assistant.delta',
  'assistant.final',
  'tool.call.started',
  'tool.call.completed',
  'tool.call.failed',
  'tool.call.cancelled',
  'candidate.batch',
  'selection.updated',
  'confirmation.required',
  'followups.updated',
  'turn.completed',
  'turn.failed',
  'turn.cancelled',
]

export const useAgentStore = defineStore('agent', () => {
  const localeStore = useLocaleStore()
  const isOpen = ref(false)
  const chats = ref<AgentChatVO[]>([])
  const activeChat = ref<AgentChatVO | null>(null)
  const messages = ref<AgentUiMessage[]>([])
  const followups = ref<string[]>([])
  const attachments = ref<AgentAttachmentVO[]>([])
  const running = ref(false)
  const progress = ref('')
  const currentTurnId = ref<number | null>(null)
  const confirmation = ref<ConfirmationState | null>(null)
  const actionPending = ref('')
  const actionError = ref('')
  const selectionPendingId = ref<number | null>(null)
  let source: EventSource | null = null
  let lastSeq = 0
  let typewriterTimer: number | null = null
  let typewriterTarget: AgentUiMessage | null = null
  const displayableCandidateSources = new Set(['rank_pictures', 'list_my_pictures', 'find_similar', 'recommend_related'])

  const hasMessages = computed(() => messages.value.length > 0)

  const open = () => { isOpen.value = true; if (!activeChat.value) void bootstrap() }
  const close = () => { isOpen.value = false }
  const toggle = () => isOpen.value ? close() : open()

  async function bootstrap() {
    await loadChats()
    if (chats.value.length) await openChat(chats.value[0].id)
    else await newChat()
  }

  async function loadChats() {
    try {
      const res = await listAgentChats()
      chats.value = (res.data.data ?? []).filter((chat: AgentChatVO) => Number(chat.lastTurnNo ?? 0) > 0)
      const active = chats.value.find((chat) => chat.id === activeChat.value?.id)
      if (active && activeChat.value) activeChat.value = { ...activeChat.value, ...active }
    } catch {
      // Silent refresh failures keep the current conversation list stable.
    }
  }

  async function newChat(contextSpaceId?: number) {
    suspendTurn()
    const res = await createAgentChat({ title: localeStore.ll('New archive conversation', '新的图库对话'), contextSpaceId })
    if (res.data.code !== 0) throw new Error(res.data.message || localeStore.ll('Unable to create conversation', '创建会话失败'))
    const created: AgentChatVO = res.data.data
    activeChat.value = created
    stopTypewriter()
    messages.value = []
    followups.value = []
    confirmation.value = null
    closeSource()
  }

  async function openChat(chatId: number) {
    suspendTurn()
    const res = await getAgentChat(chatId)
    if (res.data.code !== 0) throw new Error(res.data.message || localeStore.ll('Unable to load conversation', '加载会话失败'))
    const detail = res.data.data
    activeChat.value = detail.chat
    stopTypewriter()
    messages.value = (detail.messages ?? []).map((item: any, index: number) => ({
      key: `history-${item.id ?? index}`,
      role: item.messageRole === 'USER' ? 'user' : 'assistant',
      content: item.content ?? '',
      displayContent: item.content ?? '',
      type: 'text',
      createdAt: item.createTime,
    }))
    followups.value = detail.followups?.items ?? []
    confirmation.value = null
    closeSource()
    try {
      const latest = await getLatestAgentBatch(chatId)
      const items = latest.data.data?.items ?? []
      const sourceTool = latest.data.data?.sourceTool
      if (items.length && displayableCandidateSources.has(sourceTool)) {
        messages.value.push({ key: `batch-${latest.data.data.batchId}`, role: 'assistant', content: '', type: 'candidates', candidates: items, candidateSourceTool: sourceTool })
      }
    } catch { }
  }

  async function renameChat(chatId: number, title: string) {
    const nextTitle = title.trim()
    if (!nextTitle) throw new Error(localeStore.ll('Conversation title cannot be empty', '会话标题不能为空'))
    const res = await renameAgentChat(chatId, nextTitle)
    if (res.data.code !== 0) throw new Error(res.data.message || localeStore.ll('Unable to rename conversation', '重命名会话失败'))
    const chat = chats.value.find((item) => item.id === chatId)
    if (chat) chat.title = nextTitle
    if (activeChat.value?.id === chatId) activeChat.value = { ...activeChat.value, title: nextTitle }
  }

  async function deleteChat(chatId: number) {
    const wasActive = activeChat.value?.id === chatId
    const contextSpaceId = activeChat.value?.contextSpaceId
    const res = await deleteAgentChat(chatId)
    if (res.data.code !== 0) throw new Error(res.data.message || localeStore.ll('Unable to delete conversation', '删除会话失败'))
    if (wasActive) suspendTurn()
    chats.value = chats.value.filter((item) => item.id !== chatId)
    if (!wasActive) return
    const nextChat = chats.value[0]
    if (nextChat) await openChat(nextChat.id)
    else await newChat(contextSpaceId)
  }

  function isGenericTitle(title?: string) {
    return !title || title.includes('新的图库对话') || title.includes('New archive conversation') || title.includes('Untitled')
  }

  function friendlyError(raw?: string) {
    const text = (raw || '').trim()
    if (!text || /系统错误|50000|Failed to fetch|Network Error|timeout|超时/i.test(text)) return localeStore.ll('This request could not be completed. Try describing the image, space or purpose more specifically.', '这个请求暂时无法处理，请补充图片、空间或用途后重试。')
    return text
  }

  async function send(text: string, contextSpaceId?: number, pictureId?: string | number, generationMode?: string) {
    const content = text.trim()
    if (!content || running.value) return
    if (!activeChat.value) await newChat(contextSpaceId)
    if (!activeChat.value) return
    const targetChatId = activeChat.value.id
    messages.value.push({ key: `user-${Date.now()}`, role: 'user', content, type: 'text', createdAt: new Date().toISOString() })
    if (activeChat.value && isGenericTitle(activeChat.value.title)) {
      const nextTitle = content.slice(0, 32)
      activeChat.value.title = nextTitle
      const chat = chats.value.find((item) => item.id === activeChat.value?.id)
      if (chat) chat.title = nextTitle
    }
    if (activeChat.value && !chats.value.some((item) => item.id === activeChat.value?.id)) {
      chats.value = [activeChat.value, ...chats.value]
    }
    const assistant: AgentUiMessage = {
      key: `assistant-${Date.now()}`,
      role: 'assistant',
      content: '',
      displayContent: '',
      type: 'text',
      toolEvents: [],
      streaming: true,
      createdAt: new Date().toISOString(),
    }
    messages.value.push(assistant)
    running.value = true
    progress.value = localeStore.ll('Connecting to the archive assistant', '正在连接图库助手')
    actionError.value = ''
    followups.value = []
    confirmation.value = null
    try {
      const targetChatId = activeChat.value.id
      const res = await startAgentTurn(targetChatId, {
        message: content,
        clientRequestId: makeRequestId(),
        contextSpaceId: contextSpaceId ?? activeChat.value.contextSpaceId,
        pictureId,
        attachmentIds: attachments.value.map((item) => item.id),
        generationMode,
      })
      if (res.data.code !== 0) throw new Error(res.data.message || localeStore.ll('Unable to start the conversation', '启动对话失败'))
      if (activeChat.value?.id !== targetChatId) return
      const turn: AgentTurnStartVO = res.data.data
      currentTurnId.value = turn.turnId
      lastSeq = 0
      connectEvents(turn.turnId, targetChatId, 0)
      attachments.value = []
    } catch (e: any) {
      if (activeChat.value?.id !== targetChatId) return
      running.value = false
      progress.value = ''
      assistant.streaming = false
      assistant.type = 'error'
      assistant.content = friendlyError(e?.response?.data?.message || e?.message)
      assistant.displayContent = assistant.content
      message.error(assistant.content)
    }
  }

  function connectEvents(turnId: number, chatId: number, afterSeq = 0) {
    closeSource()
    source = new EventSource(`/api/agent/turn/${turnId}/events?afterSeq=${afterSeq}`)
    for (const name of eventNames) source.addEventListener(name, (event: MessageEvent) => {
      if (currentTurnId.value !== turnId || activeChat.value?.id !== chatId) return
      const envelope = parseEnvelope(event.data)
      if (!envelope || (envelope.seq >= 0 && envelope.seq <= lastSeq)) return
      if (envelope.seq >= 0) lastSeq = envelope.seq
      handleEvent(envelope.type, envelope.payload ?? {}, envelope)
    })
    source.onerror = () => {
      if (running.value && currentTurnId.value === turnId && activeChat.value?.id === chatId) {
        progress.value = localeStore.ll('Connection interrupted. Waiting to reconnect.', '连接中断，正在等待重连')
      }
    }
  }

  function handleEvent(type: string, payload: any, envelope: any) {
    if (type === 'assistant.delta') {
      const assistant = currentAssistant()
      if (assistant) { assistant.content += payload.delta ?? ''; assistant.streaming = true; startTypewriter(assistant) }
      return
    }
    if (type === 'assistant.final') {
      const assistant = currentAssistant()
      if (assistant) { assistant.content = payload.content ?? assistant.content; assistant.streaming = true; startTypewriter(assistant) }
      return
    }
    if (type === 'tool.call.started') {
      const assistant = currentAssistant()
      if (assistant) {
        assistant.toolEvents = assistant.toolEvents ?? []
        assistant.toolEvents.push({
          callId: payload.callId, toolCallId: payload.toolCallId, toolName: payload.toolName,
          displayName: payload.displayName, status: 'running', summary: payload.arguments ? summaryArgs(payload.arguments) : localeStore.ll('Running', '正在执行'),
          timestamp: envelope.timestamp,
        })
      }
      progress.value = localeStore.ll('Calling: ', '正在调用：') + (payload.displayName || payload.toolName || localeStore.ll('archive tool', '图库工具'))
      return
    }
    if (type === 'tool.call.completed' || type === 'tool.call.failed' || type === 'tool.call.cancelled') {
      const assistant = currentAssistant()
      const item = assistant?.toolEvents?.find((tool) => tool.callId === payload.callId || tool.toolCallId === payload.toolCallId)
      if (item) { item.status = type === 'tool.call.completed' ? 'success' : type === 'tool.call.cancelled' ? 'cancelled' : 'failed'; item.summary = payload.summary || item.summary; item.data = payload.data || item.data }
      progress.value = payload.summary || (type === 'tool.call.completed' ? localeStore.ll('Tool completed', '工具已完成') : localeStore.ll('Tool call failed', '工具调用失败'))
      return
    }
    if (type === 'progress') { progress.value = payload.label || localeStore.ll('Working', '正在处理'); return }
    if (type === 'candidate.batch') {
      const assistant = currentAssistant()
      if (assistant && payload.items?.length) {
        assistant.candidateBatches = assistant.candidateBatches ?? []
        const batch: AgentCandidateBatch = {
          batchId: payload.batchId,
          batchNo: payload.batchNo,
          sourceTool: payload.sourceTool || payload.toolName,
          title: payload.title,
          items: payload.items.map((item: any) => ({
            ...item, batchId: payload.batchId, pictureId: item.pictureId, selected: false,
          })),
        }
        const existingIndex = assistant.candidateBatches.findIndex((item) => item.batchId === batch.batchId)
        if (existingIndex >= 0) assistant.candidateBatches.splice(existingIndex, 1, batch)
        else assistant.candidateBatches.push(batch)
        progress.value = payload.title || localeStore.ll('Reviewing the image candidates', '正在整理图片候选')
      }
      return
    }
    if (type === 'selection.updated') return
    if (type === 'confirmation.required') {
      confirmation.value = null
      return
    }
    if (type === 'followups.updated') { followups.value = payload.items ?? []; return }
    if (type === 'turn.completed') { finishTurn(); return }
    if (type === 'turn.failed') {
      const assistant = currentAssistant()
      if (assistant) { assistant.streaming = false; assistant.type = 'error'; assistant.content = friendlyError(payload.message); assistant.displayContent = assistant.content }
      if (assistant?.content) message.error(assistant.content)
      finishTurn(false)
      return
    }
    if (type === 'turn.cancelled') { finishTurn(false); return }
  }

  async function selectCandidate(candidate: AgentCandidate) {
    if (!activeChat.value || actionPending.value || selectionPendingId.value !== null) return
    const snapshot = messages.value.flatMap((msg) => msg.candidates ?? []).map((item) => ({ item, selected: Boolean(item.selected) }))
    const nextSelected = !candidate.selected
    selectionPendingId.value = candidate.itemId
    actionError.value = ''
    candidate.selected = nextSelected
    if (nextSelected) {
      for (const item of messages.value.flatMap((msg) => msg.candidates ?? [])) {
        if (item !== candidate) item.selected = false
      }
    }
    try {
      const res = await selectAgentCandidate({
        chatId: activeChat.value.id, batchId: candidate.batchId, itemId: candidate.itemId,
        selected: nextSelected,
      })
      if (res.data.code !== 0) throw new Error(res.data.message || 'Failed to update selection')
    } catch (error: any) {
      for (const entry of snapshot) entry.item.selected = entry.selected
      actionError.value = friendlyError(error?.response?.data?.message || error?.message)
      message.error(actionError.value)
    } finally {
      selectionPendingId.value = null
    }
  }

  async function confirmAction(confirmed: boolean) {
    if (!confirmation.value || actionPending.value) return
    actionPending.value = 'confirm'
    actionError.value = ''
    try {
      const res = await confirmAgentAction({ toolCallId: confirmation.value.toolCallId, token: confirmation.value.token, confirmed })
      if (res.data.code !== 0) throw new Error(res.data.message || 'Confirmation failed')
      confirmation.value = null
    } catch (error: any) {
      actionError.value = friendlyError(error?.response?.data?.message || error?.message)
      message.error(actionError.value)
    } finally {
      actionPending.value = ''
    }
  }

  async function cancel() {
    if (!currentTurnId.value || actionPending.value) return
    actionPending.value = 'cancel'
    actionError.value = ''
    try {
      await cancelAgentTurn(currentTurnId.value)
      finishTurn(false)
    } catch (error: any) {
      actionError.value = friendlyError(error?.response?.data?.message || error?.message)
      message.error(actionError.value)
    } finally {
      actionPending.value = ''
    }
  }

  async function attach(file: File) {
    if (actionPending.value) return
    actionPending.value = 'attach'
    actionError.value = ''
    try {
      const res = await uploadAgentAttachment(file)
      if (res.data.code !== 0) throw new Error(res.data.message || localeStore.ll('Attachment upload failed', '附件上传失败'))
      attachments.value.push(res.data.data)
    } catch (error: any) {
      actionError.value = friendlyError(error?.response?.data?.message || error?.message)
      throw error
    } finally {
      actionPending.value = ''
    }
  }

  function removeAttachment(id: string) { attachments.value = attachments.value.filter((item) => item.id !== id) }
  function refreshFollowups(chatId?: number) {
    const id = chatId ?? activeChat.value?.id
    if (!id) return
    getAgentFollowups(id).then((res) => { followups.value = res.data.data?.items ?? [] }).catch(() => {})
  }

  function finishTurn(success = true) {
    const assistant = currentAssistant()
    stopTypewriter()
    if (assistant) {
      assistant.displayContent = assistant.content
      assistant.streaming = false
      if (success) applyFinalCandidateBatch(assistant)
    }
    running.value = false
    progress.value = success ? '' : localeStore.ll('This turn was stopped', '本轮已停止')
    currentTurnId.value = null
    closeSource()
    if (success) {
      void loadChats()
      window.setTimeout(() => void loadChats(), 900)
      window.setTimeout(() => void loadChats(), 2400)
    }
  }
  function applyFinalCandidateBatch(assistant: AgentUiMessage) {
    const batches = assistant.candidateBatches ?? []
    if (!batches.length) return
    const ranked = [...batches].reverse().find((batch) => batch.sourceTool === 'rank_pictures')
    const allowedSources = displayableCandidateSources
    const fallback = [...batches].reverse().find((batch) => allowedSources.has(batch.sourceTool || ''))
    const finalBatch = ranked ?? fallback
    if (!finalBatch?.items.length) return
    assistant.candidates = finalBatch.items
    assistant.candidateSourceTool = finalBatch.sourceTool
    assistant.type = assistant.content ? 'text' : 'candidates'
  }
  function suspendTurn() {
    if (!running.value && currentTurnId.value === null) return
    stopTypewriter()
    running.value = false
    progress.value = ''
    currentTurnId.value = null
    actionPending.value = ''
    confirmation.value = null
    closeSource()
  }
  function closeSource() { if (source) { source.close(); source = null } }
  function stopTypewriter() {
    if (typewriterTarget) typewriterTarget.displayContent = typewriterTarget.content
    if (typewriterTimer !== null) { window.clearTimeout(typewriterTimer); typewriterTimer = null }
    typewriterTarget = null
  }
  function startTypewriter(message: AgentUiMessage) {
    if (typewriterTarget && typewriterTarget !== message) {
      typewriterTarget.displayContent = typewriterTarget.content
    }
    typewriterTarget = message
    if (typewriterTimer !== null) return
    const pump = () => {
      const current = typewriterTarget
      if (!current) { typewriterTimer = null; return }
      const target = current.content || ''
      const shown = current.displayContent || ''
      if (shown.length < target.length) {
        const remaining = target.length - shown.length
        const step = Math.max(1, Math.min(5, Math.ceil(remaining / 5)))
        current.displayContent = target.slice(0, shown.length + step)
        typewriterTimer = window.setTimeout(pump, 16)
        return
      }
      current.displayContent = target
      typewriterTimer = null
    }
    typewriterTimer = window.setTimeout(pump, 12)
  }
  function currentAssistant() { return [...messages.value].reverse().find((item) => item.role === 'assistant') }
  function parseEnvelope(raw: string) { try { return JSON.parse(raw) } catch { return null } }
  function summaryArgs(args: any) { try { return Object.keys(args || {}).map((key) => `${key}: ${String(args[key])}`).join(' · ').slice(0, 120) } catch { return localeStore.ll('Arguments submitted', '已提交参数') } }
  function makeRequestId() { return globalThis.crypto?.randomUUID?.() ?? `agent-${Date.now()}` }

  return {
    isOpen, chats, activeChat, messages, followups, attachments, running, progress, confirmation, actionPending, actionError, selectionPendingId, hasMessages,
    open, close, toggle, bootstrap, loadChats, newChat, openChat, renameChat, deleteChat, send, selectCandidate, confirmAction, suspendTurn,
    cancel, attach, removeAttachment, refreshFollowups,
  }
})
