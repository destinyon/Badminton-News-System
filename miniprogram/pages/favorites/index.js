const api = require('../../utils/api')
const auth = require('../../utils/auth')
const { formatDate } = require('../../utils/format')

Page({
  data: {
    list: [],
    loading: false,
    pageNum: 1,
    pageSize: 10,
    total: 0,
    finished: false,
    hasLoaded: false
  },

  async onShow() {
    try {
      await auth.ensureLogin()
      await this.refreshFavorites()
    } catch (error) {
      this.setData({ loading: false })
    }
  },

  async refreshFavorites() {
    this.setData({ pageNum: 1, total: 0, list: [], finished: false, hasLoaded: false, loading: false })
    await this.loadFavorites()
  },

  async loadFavorites() {
    if (this.data.loading || this.data.finished) {
      return
    }

    this.setData({ loading: true })
    try {
      const page = await api.getMyFavorites(this.data.pageNum, this.data.pageSize)
      const incoming = (page.records || []).map((item) => ({
        ...item,
        tagText: this.buildTagText(item.tags),
        favoritedAtText: formatDate(item.favoritedAt),
        publishTimeText: formatDate(item.publishTime)
      }))
      const merged = this.data.list.concat(incoming)
      this.setData({
        list: merged,
        total: page.total || merged.length,
        pageNum: this.data.pageNum + 1,
        finished: merged.length >= (page.total || 0),
        loading: false,
        hasLoaded: true
      })
    } catch (error) {
      this.setData({ loading: false, hasLoaded: true })
      wx.showToast({ title: error.message || '收藏加载失败', icon: 'none' })
    } finally {
      wx.stopPullDownRefresh()
    }
  },

  onTapArticle(event) {
    const id = event.currentTarget.dataset.id
    wx.navigateTo({
      url: `/pages/detail/index?id=${id}`
    })
  },

  buildTagText(rawTags) {
    const tags = String(rawTags || '').split(',').map((item) => item.trim()).filter(Boolean)
    if (!tags.length) {
      return ''
    }
    const head = tags.slice(0, 3).join(' · ')
    return tags.length > 3 ? `${head} · ...` : head
  },

  onOpenFavoriteAction(event) {
    this.onTapArticle(event)
  },

  async onDeleteFavorite(event) {
    const articleId = event.currentTarget.dataset.id
    try {
      await api.deleteFavorite(articleId)
      wx.showToast({ title: '已移除', icon: 'success' })
      await this.refreshFavorites()
    } catch (error) {
      wx.showToast({ title: error.message || '删除失败', icon: 'none' })
    }
  },

  onPullDownRefresh() {
    this.refreshFavorites()
  },

  onReachBottom() {
    this.loadFavorites()
  },

  openPublish() {
    wx.navigateTo({
      url: '/pages/publish/index'
    })
  }
})