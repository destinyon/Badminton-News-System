const api = require('./utils/api')

App({
  globalData: {
    baseUrl: 'http://10.27.248.95:8081',
    userProfile: null,
    userId: null,
    pendingCategoryId: null,
    notificationUnreadCount: 0
  },

  notificationSocketTask: null,
  notificationSocketConnecting: false,
  notificationReconnectTimer: null,
  notificationReconnectAttempts: 0,
  notificationListeners: [],

  onLaunch() {
    let userProfile = wx.getStorageSync('userProfile') || null
    if (userProfile && /^demo-openid-\d+$/.test(userProfile.openid || '') && userProfile.openid !== 'demo-openid-2001') {
      wx.removeStorageSync('userProfile')
      userProfile = null
    }
    this.globalData.userProfile = userProfile
    this.globalData.userId = userProfile ? userProfile.id : null
    this.globalData.notificationUnreadCount = 0
    if (this.globalData.userId) {
      this.refreshNotificationUnreadCount()
      this.connectNotificationSocket()
    }
  },

  setUserProfile(userProfile) {
    this.globalData.userProfile = userProfile
    this.globalData.userId = userProfile ? userProfile.id : null
    if (userProfile) {
      wx.setStorageSync('userProfile', userProfile)
    } else {
      wx.removeStorageSync('userProfile')
      this.setNotificationUnreadCount(0)
      this.disconnectNotificationSocket()
      return
    }
    this.refreshNotificationUnreadCount()
    this.connectNotificationSocket()
  },

  onNotificationChange(callback) {
    if (typeof callback !== 'function') {
      return () => {}
    }
    this.notificationListeners.push(callback)
    return () => {
      this.notificationListeners = this.notificationListeners.filter((listener) => listener !== callback)
    }
  },

  emitNotificationChange(payload) {
    this.notificationListeners.forEach((listener) => {
      try {
        listener(payload)
      } catch (error) {
      }
    })
  },

  setNotificationUnreadCount(count) {
    const nextCount = Math.max(0, Number(count) || 0)
    this.globalData.notificationUnreadCount = nextCount
    wx.setStorageSync('notificationUnreadCount', nextCount)
    const tabIndex = 3
    if (nextCount > 0) {
      wx.showTabBarRedDot({ index: tabIndex })
      wx.setTabBarBadge({
        index: tabIndex,
        text: nextCount > 99 ? '99+' : String(nextCount)
      })
    } else {
      wx.hideTabBarRedDot({ index: tabIndex })
      wx.removeTabBarBadge({ index: tabIndex })
    }
    this.emitNotificationChange({ type: 'count', unreadCount: nextCount })
  },

  incrementNotificationUnreadCount(delta = 1) {
    this.setNotificationUnreadCount((this.globalData.notificationUnreadCount || 0) + delta)
  },

  async refreshNotificationUnreadCount() {
    if (!this.globalData.userId) {
      return
    }
    try {
      const unreadCount = await api.getNotificationUnreadCount()
      this.setNotificationUnreadCount(unreadCount || 0)
    } catch (error) {
      const cachedCount = wx.getStorageSync('notificationUnreadCount') || 0
      this.setNotificationUnreadCount(cachedCount)
    }
  },

  connectNotificationSocket() {
    if (this.notificationSocketTask || this.notificationSocketConnecting) {
      return
    }
    const userId = this.globalData.userId || (wx.getStorageSync('userProfile') || {}).id
    if (!userId) {
      return
    }
    const wsBase = this.globalData.baseUrl.replace(/^http/, 'ws')
    const socketUrl = `${wsBase}/ws/app/notifications?userId=${userId}`
    this.notificationSocketConnecting = true

    const socketTask = wx.connectSocket({
      url: socketUrl,
      timeout: 8000
    })
    this.notificationSocketTask = socketTask

    socketTask.onOpen(() => {
      this.notificationReconnectAttempts = 0
      this.notificationSocketConnecting = false
    })

    socketTask.onMessage((event) => {
      this.handleNotificationSocketMessage(event)
    })

    socketTask.onClose(() => {
      this.notificationSocketTask = null
      this.notificationSocketConnecting = false
      this.scheduleNotificationReconnect()
    })

    socketTask.onError(() => {
      this.notificationSocketTask = null
      this.notificationSocketConnecting = false
      this.scheduleNotificationReconnect()
    })
  },

  handleNotificationSocketMessage(event) {
    let payload = null
    try {
      payload = JSON.parse(event.data || '{}')
    } catch (error) {
      return
    }
    if (!payload || !payload.type) {
      return
    }
    if (payload.type === 'connected') {
      return
    }
    if (payload.type === 'notify' && payload.data) {
      const nextUnread = (this.globalData.notificationUnreadCount || 0) + 1
      this.globalData.notificationUnreadCount = nextUnread
      wx.setStorageSync('notificationUnreadCount', nextUnread)
      this.emitNotificationChange({
        type: 'notify',
        unreadCount: nextUnread,
        data: payload.data
      })
      const tabIndex = 3
      wx.showTabBarRedDot({ index: tabIndex })
      wx.setTabBarBadge({
        index: tabIndex,
        text: nextUnread > 99 ? '99+' : String(nextUnread)
      })
    }
  },

  scheduleNotificationReconnect() {
    if (this.notificationReconnectTimer || this.notificationReconnectAttempts >= 3) {
      return
    }
    this.notificationReconnectAttempts += 1
    this.notificationReconnectTimer = setTimeout(() => {
      this.notificationReconnectTimer = null
      this.connectNotificationSocket()
    }, 1500 * this.notificationReconnectAttempts)
  },

  disconnectNotificationSocket() {
    if (this.notificationReconnectTimer) {
      clearTimeout(this.notificationReconnectTimer)
      this.notificationReconnectTimer = null
    }
    this.notificationReconnectAttempts = 0
    if (this.notificationSocketTask) {
      try {
        this.notificationSocketTask.close({ code: 1000, reason: 'user offline' })
      } catch (error) {
      }
      this.notificationSocketTask = null
    }
    this.notificationSocketConnecting = false
  }
})