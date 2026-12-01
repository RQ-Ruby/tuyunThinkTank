import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { message } from 'ant-design-vue'
import { useLocaleStore } from '@/stores/useLocaleStore'
import {
  cancelAgentTurn,
  confirmAgentAction,
  createAgentChat,
  getAgentChat,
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

export interface AgentToolEvent {
  callId?: string
  toolCallId?: number
  toolName: string
  displayName?: string
  status: 'running' | 'success' | 'failed'
  summary?: string
  timestamp: string
}

export interface AgentUiMessage {
  key: string
  role: 'user' | 'assistant' | 'system'
  content: string
  type?: 'text' | 'candidates' | 'error'
  candidates?: AgentCandidate[]
  toolEvents?: AgentToolEvent[]
  streaming?: boolean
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
  let source: EventSource | null = null
  let lastSeq = 0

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
      chats.value = res.data.data ?? []
    } catch {
      chats.value = []
    }
  }

  async function newChat(contextSpaceId?: number) {
    const res = await createAgentChat({ title: localeStore.ll('New archive conversation', '新的图库对话'), contextSpaceId })
    if (res.data.code !== 0) throw new Error(res.data.message || localeStore.ll('Unable to create conversation', '创建会话失败'))
    const created: AgentChatVO = res.data.data
    activeChat.value = created
    chats.value = [created, ...chats.value.filter((item) => item.id !== created.id)]
    messages.value = []
    followups.value = []
    confirmation.value = null
    closeSource()
  }

  async function openChat(chatId: number) {
    const res = await getAgentChat(chatId)
    if (res.data.code !== 0) throw new Error(res.data.message || localeStore.ll('Unable to load conversation', '加载会话失败'))
    const detail = res.data.data
    activeChat.value = detail.chat
    messages.value = (detail.messages ?? []).map((item: any, index: number) => ({
      key: `history-${item.id ?? index}`,
      role: item.messageRole === 'USER' ? 'user' : 'assistant',
      content: item.content ?? '',
      type: 'text',
    }))
    followups.value = detail.followups?.items ?? []
    confirmation.value = null
    closeSource()
    try {
      const latest = await getLatestAgentBatch(chatId)
      const items = latest.data.data?.items ?? []
      if (items.length) {
        messages.value.push({ key: `batch-${latest.data.data.batchId}`, role: 'assistant', content: '', type: 'candidates', candidates: items })
      }
    } catch { }
  }

  async function send(text: string, contextSpaceId?: number, pictureId?: number) {
    const content = text.trim()
    if (!content || running.value) return
    if (!activeChat.value) await newChat(contextSpaceId)
    if (!activeChat.value) return
    messages.value.push({ key: `user-${Date.now()}`, role: 'user', content, type: 'text' })
    const assistant: AgentUiMessage = {
      key: `assistant-${Date.now()}`,
      role: 'assistant',
      content: '',
      type: 'text',
      toolEvents: [],
      streaming: true,
    }
    messages.value.push(assistant)
    running.value = true
    progress.value = localeStore.ll('Connecting to the archive assistant', '正在连接图库助手')
    confirmation.value = null
    try {
      const res = await startAgentTurn(activeChat.value.id, {
        message: content,
        clientRequestId: makeRequestId(),
        contextSpaceId: contextSpaceId ?? activeChat.value.contextSpaceId,
        pictureId,
        attachmentIds: attachments.value.map((item) => item.id),
      })
      if (res.data.code !== 0) throw new Error(res.data.message || localeStore.ll('Unable to start the conversation', '启动对话失败'))
      const turn: AgentTurnStartVO = res.data.data
      currentTurnId.value = turn.turnId
      lastSeq = 0
      connectEvents(turn.turnId, 0)
      attachments.value = []
    } catch (e: any) {
      running.value = false
      progress.value = ''
      assistant.streaming = false
      assistant.type = 'error'
      assistant.content = e?.message || localeStore.ll('The assistant is temporarily unavailable', '助手暂时不可用')
      message.error(assistant.content)
    }
  }

  function connectEvents(turnId: number, afterSeq = 0) {
    closeSource()
    source = new EventSource(`/api/agent/turn/${turnId}/events?afterSeq=${afterSeq}`)
    for (const name of eventNames) source.addEventListener(name, (event: MessageEvent) => {
      const envelope = parseEnvelope(event.data)
      if (!envelope || (envelope.seq >= 0 && envelope.seq <= lastSeq)) return
      if (envelope.seq >= 0) lastSeq = envelope.seq
      handleEvent(envelope.type, envelope.payload ?? {}, envelope)
    })
    source.onerror = () => {
      if (running.value) progress.value = localeStore.ll('Connection interrupted. Waiting to reconnect.', '连接中断，正在等待重连')
    }
  }

  function handleEvent(type: string, payload: any, envelope: any) {
    if (type === 'assistant.delta') {
      const assistant = currentAssistant()
      if (assistant) { assistant.content += payload.delta ?? ''; assistant.streaming = true }
      return
    }
    if (type === 'assistant.final') {
      const assistant = currentAssistant()
      if (assistant) { assistant.content = payload.content ?? assistant.content; assistant.streaming = false }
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
    if (type === 'tool.call.completed' || type === 'tool.call.failed') {
      const assistant = currentAssistant()
      const item = assistant?.toolEvents?.find((tool) => tool.callId === payload.callId || tool.toolCallId === payload.toolCallId)
      if (item) { item.status = type === 'tool.call.completed' ? 'success' : 'failed'; item.summary = payload.summary || item.summary }
      progress.value = payload.summary || (type === 'tool.call.completed' ? localeStore.ll('Tool completed', '工具已完成') : localeStore.ll('Tool call failed', '工具调用失败'))
      return
    }
    if (type === 'progress') { progress.value = payload.label || localeStore.ll('Working', '正在处理'); return }
    if (type === 'candidate.batch') {
      const assistant = currentAssistant()
      if (assistant && payload.items?.length) {
        assistant.type = assistant.content ? 'text' : 'candidates'
        assistant.candidates = payload.items.map((item: any) => ({
          ...item, batchId: payload.batchId, pictureId: item.pictureId, selected: false,
        }))
      }
      return
    }
    if (type === 'selection.updated') return
    if (type === 'confirmation.required') { confirmation.value = payload; progress.value = localeStore.ll('Waiting for your confirmation', '等待你的确认'); return }
    if (type === 'followups.updated') { followups.value = payload.items ?? []; return }
    if (type === 'turn.completed') { finishTurn(); return }
    if (type === 'turn.failed') {
      const assistant = currentAssistant()
      if (assistant) { assistant.streaming = false; assistant.type = 'error'; assistant.content = payload.message || localeStore.ll('This turn failed', '本轮执行失败') }
      finishTurn(false)
      return
    }
    if (type === 'turn.cancelled') { finishTurn(false); return }
  }

  async function selectCandidate(candidate: AgentCandidate) {
    if (!activeChat.value || actionPending.value) return
    actionPending.value = 'select'
    actionError.value = ''
    try {
      const res = await selectAgentCandidate({
        chatId: activeChat.value.id, batchId: candidate.batchId, itemId: candidate.itemId,
        selected: !candidate.selected,
      })
      if (res.data.code !== 0) throw new Error(res.data.message || 'Failed to update selection')
      candidate.selected = !candidate.selected
      for (const item of messages.value.flatMap((msg) => msg.candidates ?? [])) {
        if (item !== candidate) item.selected = false
      }
    } catch (error: any) {
      actionError.value = error?.message || localeStore.ll('Failed to update selection', '选择更新失败')
      message.error(actionError.value)
    } finally {
      actionPending.value = ''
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
      actionError.value = error?.message || localeStore.ll('Confirmation failed', '确认失败')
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
      actionError.value = error?.message || localeStore.ll('Unable to stop this turn', '无法停止本轮对话')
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
      actionError.value = error?.message || localeStore.ll('Attachment upload failed', '附件上传失败')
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
    running.value = false
    progress.value = success ? '' : localeStore.ll('This turn was stopped', '本轮已停止')
    currentTurnId.value = null
    closeSource()
  }
  function closeSource() { if (source) { source.close(); source = null } }
  function currentAssistant() { return [...messages.value].reverse().find((item) => item.role === 'assistant') }
  function parseEnvelope(raw: string) { try { return JSON.parse(raw) } catch { return null } }
  function summaryArgs(args: any) { try { return Object.keys(args || {}).map((key) => `${key}: ${String(args[key])}`).join(' · ').slice(0, 120) } catch { return localeStore.ll('Arguments submitted', '已提交参数') } }
  function makeRequestId() { return globalThis.crypto?.randomUUID?.() ?? `agent-${Date.now()}` }

  return {
    isOpen, chats, activeChat, messages, followups, attachments, running, progress, confirmation, actionPending, actionError, hasMessages,
    open, close, toggle, bootstrap, loadChats, newChat, openChat, send, selectCandidate, confirmAction,
    cancel, attach, removeAttachment, refreshFollowups,
  }
})
