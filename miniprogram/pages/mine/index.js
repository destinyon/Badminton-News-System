const api = require('../../utils/api')
const auth = require('../../utils/auth')

Page({
  data: {
    loading: true,
    profile: null,
    commentsTotal: 0,
    submissionsTotal: 0,
    unreadNotifyCount: 0
  },

  async onShow() {
    try {
      await auth.ensureLogin()
      await this.loadPageData()
      this.bindNotificationListener()
    } catch (error) {
      this.setData({ loading: false })
    }
  },

  onHide() {
    this.unbindNotificationListener()
  },

  onUnload() {
    this.unbindNotificationListener()
  },

  async loadPageData() {
    this.setData({ loading: true })
    try {
      const [profile, commentPage, submissionPage, unreadNotifyCount] = await Promise.all([
        api.getMyProfile(),
        api.getMyComments(1, 1),
        api.getMySubmissions(1, 1),
        api.getNotificationUnreadCount().catch(() => 0)
      ])
      this.updateMineTabBadge(unreadNotifyCount || 0)
      this.setData({
        profile,
        commentsTotal: commentPage.total || 0,
        submissionsTotal: submissionPage.total || 0,
        unreadNotifyCount: unreadNotifyCount || 0,
        loading: false
      })
    } catch (error) {
      this.setData({ loading: false })
      wx.showToast({ title: error.message || '我的页面加载失败', icon: 'none' })
    } finally {
      wx.stopPullDownRefresh()
    }
  },

  goMyInfo() {
    wx.navigateTo({ url: '/pages/mine-info/index' })
  },

  goMyComments() {
    wx.navigateTo({ url: '/pages/mine-comments/index' })
  },

  goMySubmissions() {
    wx.navigateTo({ url: '/pages/mine-submissions/index' })
  },

  goNotifications() {
    wx.navigateTo({ url: '/pages/notifications/index' })
  },

  goFavorites() {
    wx.switchTab({ url: '/pages/favorites/index' })
  },

  goPublish() {
    wx.navigateTo({ url: '/pages/publish/index' })
  },

  goAbout() {
    wx.navigateTo({ url: '/pages/about/index' })
  },

  onPullDownRefresh() {
    this.loadPageData()
  },

  updateMineTabBadge(unreadCount) {
    const app = getApp()
    if (app && typeof app.setNotificationUnreadCount === 'function') {
      app.setNotificationUnreadCount(unreadCount)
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
      if (payload && typeof payload.unreadCount === 'number') {
        this.setData({ unreadNotifyCount: payload.unreadCount })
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