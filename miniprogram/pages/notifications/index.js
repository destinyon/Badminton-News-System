const api = require('../../utils/api')
const auth = require('../../utils/auth')

function formatTime(value) {
  if (!value) {
    return ''
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) {
    return value
  }
  const y = date.getFullYear()
  const m = `${date.getMonth() + 1}`.padStart(2, '0')
  const d = `${date.getDate()}`.padStart(2, '0')
  const hh = `${date.getHours()}`.padStart(2, '0')
  const mm = `${date.getMinutes()}`.padStart(2, '0')
  return `${y}-${m}-${d} ${hh}:${mm}`
}

function mapBizType(type) {
  const mapping = {
    article_comment: '评论提醒',
    comment_reply: '回复提醒',
    comment_like: '点赞提醒',
    article_like: '点赞提醒'
  }
  return mapping[type] || '系统提醒'
}

Page({
  data: {
    loading: true,
    list: [],
    unreadCount: 0,
    pageNum: 1,
    pageSize: 20,
    hasMore: true,
    loadingMore: false
  },

  async onShow() {
    try {
      await auth.ensureLogin()
    } catch (error) {
      return
    }
    await this.reloadAll()
    this.bindNotificationListener()
  },

  onHide() {
    this.unbindNotificationListener()
  },

  onUnload() {
    this.unbindNotificationListener()
  },

  async onPullDownRefresh() {
    await this.reloadAll()
    wx.stopPullDownRefresh()
  },

  async onReachBottom() {
    if (!this.data.hasMore || this.data.loadingMore) {
      return
    }
    await this.loadList(true)
  },

  async reloadAll() {
    this.setData({
      loading: true,
      pageNum: 1,
      hasMore: true,
      list: []
    })
    await Promise.all([this.loadUnreadCount(), this.loadList(false)])
    this.setData({ loading: false })
  },

  async loadUnreadCount() {
    try {
      const unreadCount = await api.getNotificationUnreadCount()
      this.setData({ unreadCount: unreadCount || 0 })
    } catch (error) {
      this.setData({ unreadCount: 0 })
    }
  },

  async loadList(loadMore) {
    const nextPageNum = loadMore ? this.data.pageNum + 1 : 1
    this.setData({ loadingMore: !!loadMore })
    try {
      const page = await api.getMyNotifications(nextPageNum, this.data.pageSize)
      const records = (page.records || []).map((item) => ({
        ...item,
        timeText: formatTime(item.createdAt),
        bizTypeText: mapBizType(item.bizType)
      }))
      const merged = loadMore ? this.data.list.concat(records) : records
      this.setData({
        list: merged,
        pageNum: nextPageNum,
        hasMore: merged.length < (page.total || 0),
        loadingMore: false
      })
    } catch (error) {
      this.setData({ loadingMore: false })
      wx.showToast({ title: error.message || '消息加载失败', icon: 'none' })
    }
  },

  async markAllRead() {
    if (!this.data.unreadCount) {
      return
    }
    try {
      await api.markAllNotificationsRead()
      const nextList = this.data.list.map((item) => ({
        ...item,
        readStatus: 1
      }))
      this.setData({ unreadCount: 0, list: nextList })
      const app = getApp()
      if (app && typeof app.setNotificationUnreadCount === 'function') {
        app.setNotificationUnreadCount(0)
      }
      wx.showToast({ title: '已全部标记已读', icon: 'success' })
    } catch (error) {
      wx.showToast({ title: error.message || '操作失败', icon: 'none' })
    }
  },

  async handleNotifyTap(event) {
    const notifyId = event.currentTarget.dataset.id
    const articleId = event.currentTarget.dataset.articleId
    const target = this.data.list.find((item) => item.id === notifyId)
    if (notifyId && target && target.readStatus === 0) {
      try {
        await api.markNotificationRead(notifyId)
        const nextList = this.data.list.map((item) => {
          if (item.id !== notifyId) {
            return item
          }
          return {
            ...item,
            readStatus: 1
          }
        })
        this.setData({
          list: nextList,
          unreadCount: Math.max(0, (this.data.unreadCount || 0) - 1)
        })
        const app = getApp()
        if (app && typeof app.setNotificationUnreadCount === 'function') {
          app.setNotificationUnreadCount(Math.max(0, (this.data.unreadCount || 0) - 1))
        }
      } catch (error) {
      }
    }

    if (articleId) {
      wx.navigateTo({ url: `/pages/detail/index?id=${articleId}` })
    }
  },

  bindNotificationListener() {
    if (this.notificationUnsubscribe) {
      return
    }
    const app = getApp()
    if (!app || typeof app.onNotificationChange !== 'function') {
      return
    }
    this.notificationUnsubscribe = app.onNotificationChange((payload) => {
      if (!payload) {
        return
      }
      if (payload.type === 'notify' && payload.data) {
        const item = payload.data
        const nextItem = {
          ...item,
          id: item.id || `ws-${Date.now()}`,
          timeText: formatTime(item.createdTime || item.createdAt || new Date()),
          bizTypeText: mapBizType(item.bizType),
          readStatus: typeof item.readStatus === 'number' ? item.readStatus : 0
        }
        this.setData({
          list: [nextItem].concat(this.data.list),
          unreadCount: payload.unreadCount
        })
      }
      if (payload.type === 'count' && typeof payload.unreadCount === 'number') {
        this.setData({ unreadCount: payload.unreadCount })
      }
    })
  },

  unbindNotificationListener() {
    if (this.notificationUnsubscribe) {
      this.notificationUnsubscribe()
      this.notificationUnsubscribe = null
    }
  }
})
