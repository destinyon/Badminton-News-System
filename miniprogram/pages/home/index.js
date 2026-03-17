const api = require('../../utils/api')
const { formatDate } = require('../../utils/format')
const { ARTICLE_TAG_OPTIONS } = require('../../utils/article-tags')

Page({
  data: {
    loading: true,
    banners: [],
    hotArticles: [],
    latestArticles: [],
    hasLoaded: false,
    keyword: '',
    tagOptions: ARTICLE_TAG_OPTIONS.map((tag) => ({ value: tag, selected: false })),
    selectedTags: []
  },

  onShow() {
    this.loadData()
  },

  async loadData() {
    this.setData({ loading: true })
    try {
      const { banners, hotArticles, latestArticles } = await api.getHomeData()
      this.setData({
        banners,
        hotArticles: this.decorateArticles(hotArticles),
        latestArticles: this.decorateArticles(latestArticles),
        loading: false,
        hasLoaded: true
      })
    } catch (error) {
      this.setData({ loading: false, hasLoaded: true })
      wx.showToast({ title: error.message || '加载失败', icon: 'none' })
    } finally {
      wx.stopPullDownRefresh()
    }
  },

  decorateArticles(list) {
    return (list || []).map((item, index) => ({
      ...item,
      rankText: `TOP ${index + 1}`,
      likeCountText: `${Number(item.likeCount || 0)} 赞`,
      tagList: this.parseTags(item.tags),
      tagText: this.buildTagText(item.tags),
      publishTimeText: formatDate(item.publishTime)
    }))
  },

  parseTags(rawTags) {
    return String(rawTags || '')
      .split(',')
      .map((item) => item.trim())
      .filter(Boolean)
  },

  buildTagText(rawTags) {
    const tags = this.parseTags(rawTags)
    if (!tags.length) {
      return ''
    }
    const head = tags.slice(0, 3).join(' · ')
    return tags.length > 3 ? `${head} · ...` : head
  },

  onInputKeyword(event) {
    this.setData({ keyword: event.detail.value })
  },

  onSearch() {
    const keyword = String(this.data.keyword || '').trim()
    const selectedTags = this.data.selectedTags || []
    if (!keyword && !selectedTags.length) {
      wx.showToast({ title: '请输入关键词或选择标签', icon: 'none' })
      return
    }
    const query = []
    if (keyword) {
      query.push(`keyword=${encodeURIComponent(keyword)}`)
    }
    if (selectedTags.length) {
      query.push(`tags=${encodeURIComponent(selectedTags.join(','))}`)
    }
    wx.navigateTo({
      url: `/pages/category/index?${query.join('&')}`
    })
  },

  onTapQuickTag(event) {
    const tag = event.currentTarget.dataset.tag
    const selectedTags = this.data.selectedTags || []
    const nextSelectedTags = selectedTags.includes(tag)
      ? selectedTags.filter((item) => item !== tag)
      : selectedTags.concat(tag)
    this.syncTagOptions(nextSelectedTags)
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

  onTapBanner(event) {
    const banner = event.currentTarget.dataset.banner
    if (!banner || String(banner.targetType || '').toUpperCase() !== 'ARTICLE' || !banner.targetValue) {
      return
    }

    wx.navigateTo({
      url: `/pages/detail/index?id=${banner.targetValue}`
    })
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
  },

  onPullDownRefresh() {
    this.loadData()
  }
})