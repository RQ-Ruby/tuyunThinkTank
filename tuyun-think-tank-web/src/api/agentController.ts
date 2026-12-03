import request from '@/request'

export interface AgentChatVO {
  id: number
  title: string
  contextSpaceId?: number
  lastTurnNo?: number
  lastMessageAt?: string
  createTime?: string
}

export interface AgentMessageVO {
  id?: number
  turnId?: number
  messageRole: string
  messageType: string
  content?: string
  contentJson?: string
  createTime?: string
}

export interface AgentFollowupVO {
  turnId?: number
  turnNo?: number
  items: string[]
}

export interface AgentAttachmentVO {
  id: string
  originalName: string
  contentType?: string
  size?: number
  previewUrl?: string
}

export interface AgentTurnStartVO {
  chatId: number
  turnId: number
  turnNo: number
  status: string
}

export const createAgentChat = (body: { title?: string; contextSpaceId?: number } = {}) =>
  request('/api/agent/chat', { method: 'POST', data: body })

export const listAgentChats = () => request('/api/agent/chat/list')

export const getAgentChat = (chatId: number) => request(`/api/agent/chat/${chatId}`)
export const renameAgentChat = (chatId: number, title: string) =>
  request(`/api/agent/chat/${chatId}/title`, { method: 'PATCH', data: { title } })

export const deleteAgentChat = (chatId: number) =>
  request(`/api/agent/chat/${chatId}`, { method: 'DELETE' })

export const getAgentFollowups = (chatId: number) => request(`/api/agent/chat/${chatId}/followups`)
export const getLatestAgentBatch = (chatId: number) => request(`/api/agent/chat/${chatId}/candidate-batches/latest`)

export const startAgentTurn = (chatId: number, body: {
  message: string
  clientRequestId: string
  contextSpaceId?: number
  pictureId?: string | number
  attachmentIds?: string[]
  generationMode?: string
}) => request(`/api/agent/chat/${chatId}/turn`, { method: 'POST', data: body })

export const cancelAgentTurn = (turnId: number) =>
  request(`/api/agent/turn/${turnId}/cancel`, { method: 'POST' })

export const selectAgentCandidate = (body: {
  chatId: number
  batchId: number
  itemId: number
  selected: boolean
}) => request('/api/agent/selection', { method: 'POST', data: body })

export const confirmAgentAction = (body: {
  toolCallId: number
  token: string
  confirmed: boolean
}) => request('/api/agent/confirm', { method: 'POST', data: body })

export const uploadAgentAttachment = (file: File) => {
  const data = new FormData()
  data.append('file', file)
  return request('/api/agent/attachment', { method: 'POST', data })
}
export interface AgentToolConfigVO {
  toolName: string
  displayName: string
  category?: string
  description?: string
  enabled: boolean
  readOnly: boolean
  requiresConfirmation: boolean
  sortOrder?: number
}

export interface AgentToolCallVO {
  id: number
  turnId: number
  callId?: string
  toolName: string
  displayName?: string
  summary?: string
  status: string
  requiresConfirmation?: boolean
  errorCode?: string
  errorMessage?: string
}

export const listAgentTools = () => request('/api/agent/admin/tools')
export const setAgentToolEnabled = (toolName: string, enabled: boolean) =>
  request(`/api/agent/admin/tools/${encodeURIComponent(toolName)}/enabled`, { method: 'POST', params: { enabled } })
export const listAgentToolCalls = (turnId?: number) =>
  request('/api/agent/admin/tool-calls', { params: turnId ? { turnId } : {} })
