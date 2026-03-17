const api = require('../../utils/api')
const auth = require('../../utils/auth')

Page({
  data: {
    loading: true,
    sending: false,
    socketConnected: false,
    socketConnecting: false,
    inputContent: '',
    conversationTitle: '默认会话',
    activeConversationId: null,
    messages: [],
    scrollAnchor: ''
  },

  socketTask: null,
  reconnectTimer: null,
  reconnectAttempts: 0,

  async onShow() {
    try {
      await auth.ensureLogin()
      await this.initPage()
    } catch (error) {
      this.setData({ loading: false })
    }
  },

  onHide() {
    this.disconnectSocket()
  },

  onUnload() {
    this.disconnectSocket()
  },

  async initPage() {
    this.setData({ loading: true })
    try {
      const activeConversationId = await api.createAiConversation('默认会话')

      this.setData({
        conversationTitle: '默认会话',
        activeConversationId,
        loading: false
      })

      await this.loadMessages(activeConversationId)
      this.connectSocket()
    } catch (error) {
      this.setData({ loading: false })
      wx.showToast({ title: error.message || 'AI助手初始化失败', icon: 'none' })
    } finally {
      wx.stopPullDownRefresh()
    }
  },

  async loadMessages(conversationId) {
    if (!conversationId) {
      this.setData({ messages: [] })
      return
    }
    try {
      const page = await api.getAiMessages(conversationId, 1, 100)
      const messages = (page.records || []).map((item) => ({
        id: item.id,
        role: item.role,
        content: item.content
      }))
      this.setData({ messages })
      this.scrollToBottom()
    } catch (error) {
      wx.showToast({ title: error.message || '加载历史消息失败', icon: 'none' })
    }
  },

  onInputContent(event) {
    this.setData({ inputContent: event.detail.value })
  },

  async sendMessage() {
    const content = String(this.data.inputContent || '').trim()
    if (!content) {
      wx.showToast({ title: '请输入问题内容', icon: 'none' })
      return
    }
    if (!this.data.activeConversationId) {
      wx.showToast({ title: '会话未准备好', icon: 'none' })
      return
    }

    const tempId = Date.now()
    const nextMessages = this.data.messages.concat([{ id: tempId, role: 'user', content }])
    this.setData({
      messages: nextMessages,
      inputContent: '',
      sending: true
    })
    this.scrollToBottom()

    const sentBySocket = this.sendSocketChat(this.data.activeConversationId, content)
    if (!sentBySocket) {
      await this.sendByHttp(content)
    }
  },

  async sendByHttp(content) {
    try {
      const response = await api.sendAiMessage(this.data.activeConversationId, content)
      await this.renderAssistantMessage(response.content || 'AI未返回内容', response.id || Date.now() + 1)
      this.setData({ sending: false })
    } catch (error) {
      this.setData({ sending: false })
      wx.showToast({ title: error.message || 'AI回复失败', icon: 'none' })
    }
  },

  sendSocketChat(conversationId, content) {
    if (!this.socketTask || !this.data.socketConnected) {
      return false
    }
    try {
      this.socketTask.send({
        data: JSON.stringify({
          type: 'chat',
          conversationId,
          content
        })
      })
      return true
    } catch (error) {
      return false
    }
  },

  connectSocket() {
    if (this.socketTask || this.data.socketConnecting) {
      return
    }
    const app = getApp()
    const userProfile = app.globalData.userProfile || wx.getStorageSync('userProfile')
    const userId = userProfile && userProfile.id
    if (!userId) {
      return
    }

    const wsBase = app.globalData.baseUrl.replace(/^http/, 'ws')
    const socketUrl = `${wsBase}/ws/app/ai-chat?userId=${userId}`
    this.setData({ socketConnecting: true })

    const socketTask = wx.connectSocket({
      url: socketUrl,
      timeout: 8000
    })
    this.socketTask = socketTask

    socketTask.onOpen(() => {
      this.reconnectAttempts = 0
      this.setData({ socketConnected: true, socketConnecting: false })
    })

    socketTask.onMessage((event) => {
      this.handleSocketMessage(event)
    })

    socketTask.onClose(() => {
      this.setData({ socketConnected: false, socketConnecting: false, sending: false })
      this.socketTask = null
      this.scheduleReconnect()
    })

    socketTask.onError(() => {
      this.setData({ socketConnected: false, socketConnecting: false })
      this.socketTask = null
      this.scheduleReconnect()
    })
  },

  handleSocketMessage(event) {
    let payload = null
    try {
      payload = JSON.parse(event.data || '{}')
    } catch (error) {
      return
    }
    if (!payload || !payload.type) {
      return
    }

    if (payload.type === 'processing') {
      return
    }

    if (payload.type === 'assistant' && payload.data) {
      this.renderAssistantMessage(payload.data.content || 'AI未返回内容', payload.data.id || Date.now())
      this.setData({ sending: false })
      return
    }

    if (payload.type === 'error') {
      this.setData({ sending: false })
      wx.showToast({ title: payload.message || 'AI请求失败', icon: 'none' })
    }
  },

  scheduleReconnect() {
    if (this.reconnectTimer) {
      return
    }
    if (this.reconnectAttempts >= 3) {
      return
    }
    this.reconnectAttempts += 1
    this.reconnectTimer = setTimeout(() => {
      this.reconnectTimer = null
      this.connectSocket()
    }, 1500 * this.reconnectAttempts)
  },

  disconnectSocket() {
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
    if (this.socketTask) {
      try {
        this.socketTask.close({ code: 1000, reason: 'page hidden' })
      } catch (error) {
      }
      this.socketTask = null
    }
    this.setData({ socketConnected: false, socketConnecting: false })
  },

  scrollToBottom() {
    this.setData({ scrollAnchor: '' })
    setTimeout(() => {
      this.setData({ scrollAnchor: 'ai-scroll-bottom' })
    }, 20)
  },

  async renderAssistantMessage(fullText, id) {
    const baseMessages = this.data.messages.concat([{
      id,
      role: 'assistant',
      content: ''
    }])
    this.setData({ messages: baseMessages })
    this.scrollToBottom()

    const text = String(fullText || '')
    for (let index = 0; index < text.length; index += 1) {
      const current = text.slice(0, index + 1)
      const messages = this.data.messages.slice()
      const targetIndex = messages.length - 1
      if (targetIndex >= 0) {
        messages[targetIndex] = {
          ...messages[targetIndex],
          content: current
        }
        this.setData({ messages })
      }
      if (index % 3 === 0) {
        this.scrollToBottom()
      }
      await this.sleep(16)
    }
    this.scrollToBottom()
  },

  sleep(ms) {
    return new Promise((resolve) => setTimeout(resolve, ms))
  },

  onPullDownRefresh() {
    this.initPage()
  }
})
