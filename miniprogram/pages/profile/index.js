const api = require('../../utils/api')
const { formatDate } = require('../../utils/format')

Page({
  data: {
    type: 'author',
    isAuthor: true,
    name: '',
    subtitle: '',
    sourceName: '',
    avatar: '',
    avatarText: '羽',
    userId: '',
    loading: false,
    articles: [],
    stats: []
  },

  onLoad(options) {
    const type = options.type || 'author'
    const isAuthor = type === 'author'
    const name = decodeURIComponent(options.name || '')
    const sourceName = decodeURIComponent(options.sourceName || '')
    const avatar = decodeURIComponent(options.avatar || '')
    const userId = options.userId || ''
    this.setData({
      type,
      isAuthor,
      name,
      subtitle: isAuthor ? (sourceName || '特约作者') : `用户 ID：${userId || '未知'}`,
      sourceName,
      avatar,
      userId,
      avatarText: (name || '羽').slice(0, 1),
      stats: isAuthor
        ? [{ label: '身份', value: '作者' }, { label: '来源', value: sourceName || '特约作者' }]
        : [{ label: '身份', value: '用户' }, { label: '公开信息', value: '基础资料' }]
    })

    if (isAuthor && name) {
      this.loadAuthorArticles(name)
    }
  },

  async loadAuthorArticles(authorName) {
    this.setData({ loading: true })
    try {
      const page = await api.getArticlesByAuthor(authorName, 1, 20)
      this.setData({
        articles: (page.records || []).map((item) => ({
          ...item,
          coverUrl: api.resolveUrl(item.coverUrl),
          tagText: this.buildTagText(item.tags),
          publishTimeText: formatDate(item.publishTime)
        })),
        stats: [{ label: '身份', value: '作者' }, { label: '文章数', value: String((page.records || []).length) }],
        loading: false
      })
    } catch (error) {
      this.setData({ loading: false })
      wx.showToast({ title: error.message || '作者文章加载失败', icon: 'none' })
    }
  },

  goArticle(event) {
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
  }
})