const api = require('../../utils/api')
const auth = require('../../utils/auth')

Page({
  data: {
    loading: true,
    sending: false,
    inputContent: '',
    conversationTitle: '默认会话',
    activeConversationId: null,
    confidenceThreshold: 75,
    messages: [],
    scrollAnchor: '',
    quickPrompts: [
      '总结一下最近羽毛球赛事热点',
      '我最近更偏好的内容板块是什么？',
      '我最近收藏的文章主题有哪些？'
    ]
  },

  sseRequestTask: null,
  sseBuffer: '',

  async onShow() {
    try {
      await auth.ensureLogin()
      await this.initPage()
    } catch (error) {
      this.setData({ loading: false })
    }
  },

  onHide() {
    this.abortSseRequest()
  },

  onUnload() {
    this.abortSseRequest()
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
      const messages = (page.records || []).map((item) => this.normalizeMessage(item))
      this.setData({ messages })
      this.scrollToBottom()
    } catch (error) {
      wx.showToast({ title: error.message || '加载历史消息失败', icon: 'none' })
    }
  },

  normalizeMessage(item) {
    const references = this.parseJsonSafe(item.referencesJson, [])
    const toolCalls = this.parseJsonSafe(item.toolCallsJson, {})
    return {
      id: item.id,
      role: item.role,
      content: item.content || '',
      references,
      toolCalls,
      routeLabel: this.buildRouteLabel(toolCalls, references),
      hitSummary: this.buildHitSummary(references)
    }
  },

  parseJsonSafe(raw, fallback) {
    if (!raw) {
      return fallback
    }
    if (typeof raw === 'object') {
      return raw
    }
    try {
      return JSON.parse(raw)
    } catch (error) {
      return fallback
    }
  },

  buildRouteLabel(toolCalls, references) {
    const route = toolCalls && toolCalls.route
    if (route === 'knowledge_qa') {
      return references && references.length ? '知识问答链路' : '知识问答降级'
    }
    if (route === 'function_calling') {
      return 'Function Calling'
    }
    if (references && references.length) {
      return '知识问答链路'
    }
    return ''
  },

  buildHitSummary(references) {
    if (!Array.isArray(references) || !references.length) {
      return ''
    }
    const best = references.reduce((max, item) => {
      const score = Number(item.score || 0)
      return score > max ? score : max
    }, 0)
    return `命中 ${references.length} 条，最高相关度 ${(best * 100).toFixed(1)}%`
  },

  onInputContent(event) {
    this.setData({ inputContent: event.detail.value })
  },

  onTapQuickPrompt(event) {
    const text = event.currentTarget.dataset.text || ''
    this.setData({ inputContent: text })
  },

  async sendMessage() {
    if (this.data.sending) {
      return
    }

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
    const nextMessages = this.data.messages.concat([{
      id: tempId,
      role: 'user',
      content,
      references: [],
      toolCalls: {},
      routeLabel: '',
      hitSummary: ''
    }])

    this.setData({
      messages: nextMessages,
      inputContent: '',
      sending: true
    })
    this.scrollToBottom()

    const sseStatus = await this.sendBySse(content)
    if (sseStatus === 'unsupported') {
      await this.sendByHttp(content)
    }
  },

  async sendBySse(content) {
    if (typeof wx.request !== 'function') {
      return 'unsupported'
    }
    if (!this.supportsSseStream()) {
      return 'unsupported'
    }

    const app = getApp()
    const userProfile = app.globalData.userProfile || wx.getStorageSync('userProfile')
    const userId = userProfile && userProfile.id
    if (!userId) {
      return 'unsupported'
    }

    const streamUrl = api.resolveUrl('/api/app/ai/chat/stream')
    const streamMessageId = Date.now() + 1
    this.appendAssistantPlaceholder(streamMessageId)
    this.sseBuffer = ''

    return new Promise((resolve) => {
      let settled = false
      const streamState = {
        latestText: '',
        finalPayload: null,
        errorMessage: ''
      }

      const finish = (status) => {
        if (settled) {
          return
        }
        settled = true
        this.sseRequestTask = null
        this.sseBuffer = ''
        this.setData({ sending: false })
        resolve(status)
      }

      const requestTask = wx.request({
        url: streamUrl,
        method: 'POST',
        timeout: 90000,
        enableChunked: true,
        responseType: 'arraybuffer',
        header: {
          'content-type': 'application/json',
          'X-User-Id': userId
        },
        data: {
          conversationId: this.data.activeConversationId,
          content
        },
        success: () => {
          if (streamState.finalPayload) {
            this.replaceAssistantMessage(streamMessageId, streamState.finalPayload)
            finish('done')
            return
          }
          if (streamState.latestText) {
            this.updateAssistantText(streamMessageId, streamState.latestText)
            finish('done')
            return
          }
          this.removeMessageById(streamMessageId)
          if (streamState.errorMessage) {
            wx.showToast({ title: streamState.errorMessage, icon: 'none' })
          }
          finish('done')
        },
        fail: () => {
          this.removeMessageById(streamMessageId)
          finish('done')
        }
      })

      this.sseRequestTask = requestTask
      if (!requestTask || typeof requestTask.onChunkReceived !== 'function') {
        if (requestTask && typeof requestTask.abort === 'function') {
          requestTask.abort()
        }
        this.removeMessageById(streamMessageId)
        wx.showToast({ title: '当前环境不支持流式回调，请升级微信后重试', icon: 'none' })
        finish('done')
        return
      }

      requestTask.onChunkReceived((event) => {
        const text = this.decodeChunk(event && event.data)
        if (!text) {
          return
        }
        this.consumeSseChunk(text, (payloadText) => {
          const payload = this.parseJsonSafe(payloadText, null)
          if (!payload || !payload.type) {
            return
          }
          if (payload.type === 'processing') {
            return
          }
          if (payload.type === 'delta') {
            streamState.latestText += String(payload.delta || '')
            this.updateAssistantText(streamMessageId, streamState.latestText)
            return
          }
          if (payload.type === 'assistant' && payload.data) {
            streamState.finalPayload = payload.data
            streamState.latestText = String(payload.data.content || streamState.latestText)
            this.replaceAssistantMessage(streamMessageId, payload.data)
            return
          }
          if (payload.type === 'error') {
            streamState.errorMessage = payload.message || 'AI请求失败'
          }
        })
      })
    })
  },

  supportsSseStream() {
    if (typeof wx.canIUse !== 'function') {
      return true
    }
    // Guard before request to avoid sending /chat/stream and then falling back to /chat,
    // which can trigger duplicate backend persistence on unsupported clients.
    return !!wx.canIUse('request.enableChunked')
  },

  async sendByHttp(content) {
    try {
      const response = await api.sendAiMessage(this.data.activeConversationId, content)
      await this.renderAssistantMessage(response.content || 'AI未返回内容', response.id || Date.now() + 1, response)
      this.setData({ sending: false })
    } catch (error) {
      this.setData({ sending: false })
      wx.showToast({ title: error.message || 'AI回复失败', icon: 'none' })
    }
  },

  appendAssistantPlaceholder(messageId) {
    const normalized = this.normalizeMessage({
      id: messageId,
      role: 'assistant',
      content: ''
    })
    this.setData({
      messages: this.data.messages.concat([normalized])
    })
    this.scrollToBottom()
  },

  updateAssistantText(messageId, content) {
    const messages = this.data.messages.slice()
    const targetIndex = messages.findIndex((item) => item.id === messageId)
    if (targetIndex < 0) {
      return
    }
    messages[targetIndex] = {
      ...messages[targetIndex],
      content
    }
    this.setData({ messages })
    this.scrollToBottom()
  },

  replaceAssistantMessage(messageId, payload = {}) {
    const normalized = this.normalizeMessage({
      id: payload.id || messageId,
      role: 'assistant',
      content: payload.content || '',
      referencesJson: payload.referencesJson,
      toolCallsJson: payload.toolCallsJson
    })
    const messages = this.data.messages.slice()
    const targetIndex = messages.findIndex((item) => item.id === messageId)
    if (targetIndex < 0) {
      messages.push(normalized)
    } else {
      messages[targetIndex] = normalized
    }
    this.setData({ messages })
    this.scrollToBottom()
  },

  removeMessageById(messageId) {
    const messages = this.data.messages.filter((item) => item.id !== messageId)
    this.setData({ messages })
  },

  abortSseRequest() {
    if (this.sseRequestTask && typeof this.sseRequestTask.abort === 'function') {
      this.sseRequestTask.abort()
    }
    this.sseRequestTask = null
    this.sseBuffer = ''
  },

  decodeChunk(chunkBuffer) {
    if (!chunkBuffer) {
      return ''
    }
    try {
      if (typeof TextDecoder !== 'undefined') {
        const decoder = new TextDecoder('utf-8')
        return decoder.decode(new Uint8Array(chunkBuffer))
      }
    } catch (error) {
    }

    try {
      const bytes = new Uint8Array(chunkBuffer)
      let binary = ''
      for (let index = 0; index < bytes.length; index += 1) {
        binary += String.fromCharCode(bytes[index])
      }
      return decodeURIComponent(escape(binary))
    } catch (error) {
      return ''
    }
  },

  consumeSseChunk(chunkText, onPayload) {
    this.sseBuffer += chunkText
    let separatorIndex = this.sseBuffer.indexOf('\n\n')
    while (separatorIndex >= 0) {
      const frame = this.sseBuffer.slice(0, separatorIndex)
      this.sseBuffer = this.sseBuffer.slice(separatorIndex + 2)
      const payloadLines = frame
        .split('\n')
        .map((line) => line.trimEnd())
        .filter((line) => line.startsWith('data:'))
        .map((line) => line.substring(5).trimStart())
      if (payloadLines.length) {
        onPayload(payloadLines.join('\n'))
      }
      separatorIndex = this.sseBuffer.indexOf('\n\n')
    }
  },

  scrollToBottom() {
    this.setData({ scrollAnchor: '' })
    setTimeout(() => {
      this.setData({ scrollAnchor: 'ai-scroll-bottom' })
    }, 20)
  },

  async renderAssistantMessage(fullText, id, payload = {}) {
    const normalized = this.normalizeMessage({
      id,
      role: 'assistant',
      content: '',
      referencesJson: payload.referencesJson,
      toolCallsJson: payload.toolCallsJson
    })

    const baseMessages = this.data.messages.concat([normalized])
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
