const api = require('../../utils/api')
const { formatDate } = require('../../utils/format')
const { ARTICLE_TAG_OPTIONS } = require('../../utils/article-tags')

Page({
  data: {
    categories: [],
    activeCategoryId: 0,
    keyword: '',
    selectedTags: [],
    tagOptions: ARTICLE_TAG_OPTIONS.map((tag) => ({ value: tag, selected: false })),
    pageNum: 1,
    pageSize: 10,
    total: 0,
    records: [],
    loading: false,
    finished: false,
    hasLoaded: false
  },

  onLoad(options) {
    this.initialCategoryId = options.categoryId ? Number(options.categoryId) : null
    this.initialKeyword = options.keyword ? decodeURIComponent(options.keyword) : ''
    this.initialTags = options.tags ? decodeURIComponent(options.tags).split(',').map((item) => item.trim()).filter(Boolean) : []
    if (options.tag) {
      this.initialTags = decodeURIComponent(options.tag).split(',').map((item) => item.trim()).filter(Boolean)
    }
  },

  onShow() {
    const app = getApp()
    if (app.globalData.pendingCategoryId) {
      this.initialCategoryId = Number(app.globalData.pendingCategoryId)
      app.globalData.pendingCategoryId = null
    }
    this.loadCategories()
  },

  async loadCategories() {
    try {
      const categories = await api.getCategories()
      const activeCategoryId = this.initialCategoryId || 0
      this.setData({
        categories,
        activeCategoryId,
        keyword: this.initialKeyword || '',
        selectedTags: this.initialTags || []
      })
      this.syncTagOptions(this.initialTags || [])
      await this.resetAndLoad()
    } catch (error) {
      wx.showToast({ title: error.message || '分类加载失败', icon: 'none' })
    } finally {
      wx.stopPullDownRefresh()
    }
  },

  async resetAndLoad() {
    this.setData({ pageNum: 1, total: 0, records: [], finished: false, hasLoaded: false })
    await this.loadArticles()
  },

  async loadArticles() {
    if (this.data.loading || this.data.finished) {
      return
    }

    this.setData({ loading: true })
    try {
      const requestParams = {
        keyword: this.data.keyword,
        tags: this.data.selectedTags,
        pageNum: this.data.pageNum,
        pageSize: this.data.pageSize
      }
      if (this.data.activeCategoryId) {
        requestParams.categoryId = this.data.activeCategoryId
      }
      const data = this.data.activeCategoryId
        ? await api.getArticlesByCategory(requestParams)
        : await api.searchArticles(requestParams)

      const merged = this.data.records.concat(this.decorateArticles(data.records || []))
      const finished = merged.length >= (data.total || 0)
      this.setData({
        total: data.total || 0,
        records: merged,
        loading: false,
        finished,
        pageNum: this.data.pageNum + 1,
        hasLoaded: true
      })
    } catch (error) {
      this.setData({ loading: false, hasLoaded: true })
      wx.showToast({ title: error.message || '文章加载失败', icon: 'none' })
    }
  },

  decorateArticles(records) {
    return records.map((item) => ({
      ...item,
      tagText: this.buildTagText(item.tags),
      publishTimeText: formatDate(item.publishTime)
    }))
  },

  parseTags(rawTags) {
    return String(rawTags || '').split(',').map((item) => item.trim()).filter(Boolean)
  },

  buildTagText(rawTags) {
    const tags = this.parseTags(rawTags)
    if (!tags.length) {
      return ''
    }
    const head = tags.slice(0, 3).join(' · ')
    return tags.length > 3 ? `${head} · ...` : head
  },

  onChooseCategory(event) {
    const categoryId = Number(event.currentTarget.dataset.id || 0)
    this.setData({ activeCategoryId: categoryId })
    this.resetAndLoad()
  },

  onInputKeyword(event) {
    this.setData({ keyword: event.detail.value })
  },

  onSearch() {
    this.resetAndLoad()
  },

  onChooseTag(event) {
    const nextTag = event.currentTarget.dataset.tag || ''
    const selectedTags = this.data.selectedTags || []
    const nextSelectedTags = selectedTags.includes(nextTag)
      ? selectedTags.filter((item) => item !== nextTag)
      : selectedTags.concat(nextTag)
    this.syncTagOptions(nextSelectedTags)
    this.resetAndLoad()
  },

  syncTagOptions(selectedTags) {
    this.setData({
      selectedTags,
      tagOptions: ARTICLE_TAG_OPTIONS.map((tag) => ({
        value: tag,
        selected: selectedTags.includes(tag)
      }))
    })
  },

  onReachBottom() {
    this.loadArticles()
  },

  onPullDownRefresh() {
    this.loadCategories()
  },

  onTapArticle(event) {
    const id = event.currentTarget.dataset.id
    wx.navigateTo({
      url: `/pages/detail/index?id=${id}`
    })
  },

  openPublish() {
    wx.navigateTo({
      url: '/pages/publish/index'
    })
  }
})