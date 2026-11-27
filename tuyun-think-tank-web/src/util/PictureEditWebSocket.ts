export default class PictureEditWebSocket {
  private pictureId: string
  private socket: WebSocket | null
  private eventHandlers: Record<string, Array<(data?: any) => void>>
  private manualClose = false
  private reconnectTimer: ReturnType<typeof setTimeout> | null = null
  private reconnectAttempts = 0
  private pendingMessages: string[] = []

  constructor(pictureId: string) {
    this.pictureId = pictureId
    this.socket = null
    this.eventHandlers = {}
  }

  /**
   * 初始化 WebSocket 连接
   */
  connect() {
    if (this.socket && this.socket.readyState <= WebSocket.OPEN) {
      return
    }
    this.manualClose = false
    this.openSocket()
  }

  private openSocket() {
    const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:'
    const apiOrigin = import.meta.env.VITE_API_ORIGIN
    let wsOrigin = `${protocol}//${window.location.host}`

    if (apiOrigin) {
      const apiUrl = new URL(apiOrigin)
      const wsProtocol = apiUrl.protocol === 'https:' ? 'wss:' : 'ws:'
      wsOrigin = `${wsProtocol}//${apiUrl.host}`
    }

    const url = `${wsOrigin}/api/ws/picture/edit?pictureId=${this.pictureId}`
    const socket = new WebSocket(url)
    this.socket = socket

    socket.binaryType = 'blob'

    // 监听连接成功事件
    socket.onopen = () => {
      if (this.socket !== socket) {
        return
      }
      console.log('WebSocket 连接已建立')
      this.reconnectAttempts = 0
      this.triggerEvent('open')
      this.pendingMessages.forEach((payload) => socket.send(payload))
      this.pendingMessages = []
    }

    // 监听消息事件
    socket.onmessage = (event) => {
      const message = JSON.parse(event.data)
      console.log('收到消息:', message)
      // 根据消息类型触发对应事件
      const type = message.type
      this.triggerEvent(type, message)
    }

    // 监听连接关闭事件
    socket.onclose = (event) => {
      if (this.socket !== socket) {
        return
      }
      console.log('WebSocket 连接已关闭:', event)
      this.socket = null
      this.triggerEvent('close', event)
      if (!this.manualClose) {
        this.scheduleReconnect()
      }
    }

    // 监听错误事件
    socket.onerror = (error) => {
      console.error('WebSocket 发生错误:', error)
      this.triggerEvent('error', error)
    }
  }

  /**
   * 关闭 WebSocket 连接
   */
  disconnect() {
    this.manualClose = true
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    this.pendingMessages = []
    if (this.socket) {
      this.socket.close()
      console.log('WebSocket 连接已手动关闭')
      this.socket = null
    }
  }

  /**
   * 发送消息到后端
   * @param message 消息对象
   */
  sendMessage(message: object) {
    const payload = JSON.stringify(message)
    if (this.socket && this.socket.readyState === WebSocket.OPEN) {
      this.socket.send(payload)
      console.log('消息已发送:', message)
    } else if (!this.manualClose) {
      this.pendingMessages.push(payload)
      if (this.pendingMessages.length > 20) {
        this.pendingMessages.shift()
      }
      console.warn('WebSocket 尚未连接，消息已加入重连队列:', message)
    }
  }

  private scheduleReconnect() {
    if (this.reconnectTimer) {
      return
    }
    const delay = Math.min(1000 * 2 ** this.reconnectAttempts, 10000)
    this.reconnectAttempts++
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null
      if (!this.manualClose) {
        this.openSocket()
      }
    }, delay)
  }

  /**
   * 添加自定义事件监听
   * @param type 消息类型
   * @param handler 消息处理函数
   */
  on(type: string, handler: (data?: any) => void) {
    if (!this.eventHandlers[type]) {
      this.eventHandlers[type] = []
    }
    this.eventHandlers[type].push(handler)
  }

  /**
   * 触发事件
   * @param type 消息类型
   * @param data 消息数据
   */
  triggerEvent(type: string, data?: any) {
    const handlers = this.eventHandlers[type]
    if (handlers) {
      handlers.forEach((handler) => handler(data))
    }
  }
}
