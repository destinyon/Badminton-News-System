const api = require('../../utils/api')
const auth = require('../../utils/auth')
const { formatDate } = require('../../utils/format')
const { LIMITS, buildLimitText } = require('../../utils/media')

function createCommentEditForm() {
  return {
    id: null,
    articleId: null,
    articleTitle: '',
    content: '',
    mediaItems: []
  }
}

Page({
  data: {
    loading: true,
    myComments: [],
    commentsPageNum: 1,
    commentsPageSize: 10,
    commentsTotal: 0,
    commentsFinished: false,
    commentsLoading: false,
    hasLoaded: false,
    expandedMediaMap: {},
    editingCommentId: null,
    commentEditForm: createCommentEditForm(),
    commentImageLimitText: buildLimitText(0, LIMITS.commentImageTotalBytes)
  },

  async onShow() {
    try {
      await auth.ensureLogin()
      await this.loadPageData()
    } catch (error) {
      this.setData({ loading: false })
    }
  },

  async loadPageData() {
    this.setData({ loading: true })
    try {
      const commentPage = await api.getMyComments(1, this.data.commentsPageSize)
      this.setData({
        myComments: this.decorateComments(commentPage.records || []),
        commentsPageNum: 2,
        commentsTotal: commentPage.total || 0,
        commentsFinished: (commentPage.records || []).length >= (commentPage.total || 0),
        loading: false,
        commentsLoading: false,
        hasLoaded: true
      })
    } catch (error) {
      this.setData({ loading: false, hasLoaded: true })
      wx.showToast({ title: error.message || '评论加载失败', icon: 'none' })
    } finally {
      wx.stopPullDownRefresh()
    }
  },

  decorateComments(records) {
    return (records || []).map((item) => {
      const mediaItems = (item.mediaItems || []).map((mediaItem) => ({
        ...mediaItem,
        url: api.resolveUrl(mediaItem.url)
      }))
      const expanded = !!this.data.expandedMediaMap[item.id]
      const previewMediaItems = expanded ? mediaItems : mediaItems.slice(0, 3)
      return {
        ...item,
        createdAtText: formatDate(item.createdAt),
        updatedAtText: formatDate(item.updatedAt || item.createdAt),
        articleTitleText: item.articleTitle || '未命名文章',
        replyText: item.replyToUserNickname ? `@${item.replyToUserNickname}` : '',
        mediaItems,
        previewMediaItems,
        hiddenMediaCount: Math.max(0, mediaItems.length - previewMediaItems.length),
        mediaExpanded: expanded
      }
    })
  },

  async loadMoreComments() {
    if (this.data.commentsLoading || this.data.commentsFinished) {
      return
    }
    this.setData({ commentsLoading: true })
    try {
      const commentPage = await api.getMyComments(this.data.commentsPageNum, this.data.commentsPageSize)
      const merged = this.decorateComments(this.data.myComments.concat(commentPage.records || []))
      this.setData({
        myComments: merged,
        commentsPageNum: this.data.commentsPageNum + 1,
        commentsTotal: commentPage.total || merged.length,
        commentsFinished: merged.length >= (commentPage.total || 0),
        commentsLoading: false
      })
    } catch (error) {
      this.setData({ commentsLoading: false })
      wx.showToast({ title: error.message || '评论加载失败', icon: 'none' })
    }
  },

  goCommentArticle(event) {
    const articleId = event.currentTarget.dataset.articleId
    if (!articleId) {
      return
    }
    wx.navigateTo({
      url: `/pages/detail/index?id=${articleId}`
    })
  },

  toggleCommentMedia(event) {
    const id = event.currentTarget.dataset.id
    const expandedMediaMap = {
      ...this.data.expandedMediaMap,
      [id]: !this.data.expandedMediaMap[id]
    }
    this.setData({
      expandedMediaMap,
      myComments: this.decorateComments(this.data.myComments)
    })
  },

  previewCommentImage(event) {
    const id = Number(event.currentTarget.dataset.id)
    const current = event.currentTarget.dataset.url
    const target = this.data.myComments.find((item) => Number(item.id) === id)
    const urls = (target && target.mediaItems ? target.mediaItems : []).filter((item) => item.type === 'image').map((item) => item.url)
    if (!urls.length) {
      return
    }
    wx.previewImage({ current, urls })
  },

  syncCommentEditMetrics(form) {
    const imageBytes = (form.mediaItems || []).reduce((total, item) => {
      if (!item || item.type !== 'image') {
        return total
      }
      return total + Number(item.sizeBytes || 0)
    }, 0)
    this.setData({
      commentImageLimitText: buildLimitText(imageBytes, LIMITS.commentImageTotalBytes)
    })
  },

  setCommentEditForm(formPatch, extra = {}) {
    const commentEditForm = {
      ...this.data.commentEditForm,
      ...formPatch
    }
    this.setData({
      commentEditForm,
      ...extra
    })
    this.syncCommentEditMetrics(commentEditForm)
  },

  startEditComment(event) {
    const id = Number(event.currentTarget.dataset.id)
    const target = (this.data.myComments || []).find((item) => Number(item.id) === id)
    if (!target) {
      return
    }
    this.setData({ editingCommentId: id })
    this.setCommentEditForm({
      id,
      articleId: target.articleId,
      articleTitle: target.articleTitleText,
      content: target.content || '',
      mediaItems: (target.mediaItems || []).map((item) => ({
        type: item.type,
        rawUrl: item.rawUrl || item.url,
        url: item.url,
        sizeBytes: Number(item.sizeBytes || 0)
      }))
    })
  },

  cancelEditComment() {
    this.setData({
      editingCommentId: null,
      commentEditForm: createCommentEditForm(),
      commentImageLimitText: buildLimitText(0, LIMITS.commentImageTotalBytes)
    })
  },

  onInputEditComment(event) {
    this.setData({
      'commentEditForm.content': event.detail.value
    })
  },

  async chooseEditCommentImages() {
    await this.chooseEditCommentMedia()
  },

  async chooseEditCommentVideo() {
    await this.chooseEditCommentMedia('video')
  },

  async chooseEditCommentMedia(mediaType) {
    const current = this.data.commentEditForm.mediaItems || []
    const remain = LIMITS.maxMediaCount - current.length
    if (remain <= 0) {
      wx.showToast({ title: `最多上传 ${LIMITS.maxMediaCount} 个媒体项`, icon: 'none' })
      return
    }
    try {
      const files = mediaType
        ? await this.pickMedia(mediaType, mediaType === 'video' ? Math.min(remain, 3) : remain)
        : await this.pickMedia(['image', 'video'], remain)
      if (!files.length) {
        return
      }
      const currentImageBytes = current.reduce((total, item) => item.type === 'image' ? total + Number(item.sizeBytes || 0) : total, 0)
      const incomingBytes = files.reduce((total, item) => {
        const nextType = this.resolvePickedMediaType(item, mediaType)
        return nextType === 'image' ? total + Number(item.size || 0) : total
      }, 0)
      if (currentImageBytes + incomingBytes > LIMITS.commentImageTotalBytes) {
        wx.showToast({ title: '评论图片总量不能超过 9MB', icon: 'none' })
        return
      }
      wx.showLoading({ title: '上传中', mask: true })
      const uploaded = []
      for (const file of files) {
        const nextType = this.resolvePickedMediaType(file, mediaType)
        const response = nextType === 'video'
          ? await api.uploadAppVideo(file.tempFilePath)
          : await api.uploadAppImage(file.tempFilePath)
        uploaded.push({
          type: nextType,
          rawUrl: response.fileUrl,
          url: api.resolveUrl(response.fileUrl),
          sizeBytes: Number(file.size || 0)
        })
      }
      this.setCommentEditForm({
        mediaItems: current.concat(uploaded).slice(0, LIMITS.maxMediaCount)
      })
    } catch (error) {
      wx.showToast({ title: error.message || '媒体上传失败', icon: 'none' })
    } finally {
      wx.hideLoading()
    }
  },

  resolvePickedMediaType(file, fallbackType) {
    if (fallbackType) {
      return fallbackType
    }
    return file && file.fileType === 'video' ? 'video' : 'image'
  },

  async removeEditCommentMedia(event) {
    const index = Number(event.currentTarget.dataset.index)
    const confirmed = await this.confirmAction('移除媒体', '确认移除当前已选媒体吗？')
    if (!confirmed) {
      return
    }
    const mediaItems = (this.data.commentEditForm.mediaItems || []).slice()
    mediaItems.splice(index, 1)
    this.setCommentEditForm({ mediaItems })
  },

  previewEditCommentImage(event) {
    const current = event.currentTarget.dataset.url
    const urls = (this.data.commentEditForm.mediaItems || []).filter((item) => item.type === 'image').map((item) => item.url)
    if (!urls.length) {
      return
    }
    wx.previewImage({ current, urls })
  },

  async saveEditedComment() {
    const form = this.data.commentEditForm
    if (!String(form.content || '').trim()) {
      wx.showToast({ title: '请输入评论内容', icon: 'none' })
      return
    }
    const confirmed = await this.confirmAction('保存评论修改', '确认保存当前评论修改吗？')
    if (!confirmed) {
      return
    }
    try {
      await api.updateComment(form.id, {
        content: String(form.content || '').trim(),
        mediaItems: (form.mediaItems || []).map((item) => ({
          type: item.type,
          url: item.rawUrl || item.url
        }))
      })
      wx.showToast({ title: '评论已更新', icon: 'success' })
      this.cancelEditComment()
      await this.loadPageData()
    } catch (error) {
      wx.showToast({ title: error.message || '更新失败', icon: 'none' })
    }
  },

  async deleteMyComment(event) {
    const id = Number(event.currentTarget.dataset.id)
    const confirmed = await this.confirmAction('删除评论', '删除后不可恢复，确认继续吗？')
    if (!confirmed) {
      return
    }
    try {
      await api.deleteComment(id)
      wx.showToast({ title: '评论已删除', icon: 'success' })
      if (Number(this.data.editingCommentId) === id) {
        this.cancelEditComment()
      }
      await this.loadPageData()
    } catch (error) {
      wx.showToast({ title: error.message || '删除失败', icon: 'none' })
    }
  },

  pickMedia(mediaType, count) {
    return new Promise((resolve, reject) => {
      wx.chooseMedia({
        count,
        mediaType: Array.isArray(mediaType) ? mediaType : [mediaType],
        sourceType: ['album', 'camera'],
        success: (res) => resolve(res.tempFiles || []),
        fail: (error) => {
          if (error && /cancel/i.test(error.errMsg || '')) {
            resolve([])
            return
          }
          reject(new Error('选择媒体失败'))
        }
      })
    })
  },

  confirmAction(title, content) {
    return new Promise((resolve) => {
      wx.showModal({
        title,
        content,
        confirmColor: '#0f766e',
        success: (res) => resolve(!!res.confirm),
        fail: () => resolve(false)
      })
    })
  },

  noop() {
  },

  onPullDownRefresh() {
    this.loadPageData()
  },

  onReachBottom() {
    this.loadMoreComments()
  }
})