const api = require('../../utils/api')
const auth = require('../../utils/auth')
const { formatDate } = require('../../utils/format')
const { LIMITS, buildLimitText } = require('../../utils/media')
const { ARTICLE_TAG_OPTIONS } = require('../../utils/article-tags')

function createSubmissionEditForm() {
  return {
    id: null,
    categoryId: null,
    title: '',
    summary: '',
    tags: [],
    contentText: '',
    coverUrl: '',
    coverPreviewUrl: '',
    coverSizeBytes: 0,
    mediaItems: []
  }
}

Page({
  data: {
    loading: true,
    categories: [],
    mySubmissions: [],
    submissionsTotal: 0,
    hasLoaded: false,
    tagOptions: ARTICLE_TAG_OPTIONS.map((tag) => ({ value: tag, selected: false })),
    editingSubmissionId: null,
    submissionEditForm: createSubmissionEditForm(),
    submissionCategoryIndex: 0,
    submissionCoverLimitText: buildLimitText(0, LIMITS.coverImageMaxBytes),
    submissionImageLimitText: buildLimitText(0, LIMITS.submissionImageTotalBytes)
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
      const [categories, submissionPage] = await Promise.all([
        api.getCategories(),
        api.getMySubmissions(1, 20)
      ])
      this.setData({
        categories,
        mySubmissions: this.decorateSubmissions(submissionPage.records || []),
        submissionsTotal: submissionPage.total || 0,
        loading: false,
        hasLoaded: true
      })
    } catch (error) {
      this.setData({ loading: false, hasLoaded: true })
      wx.showToast({ title: error.message || '投稿加载失败', icon: 'none' })
    } finally {
      wx.stopPullDownRefresh()
    }
  },

  decorateSubmissions(records) {
    return (records || []).map((item) => {
      const mediaItems = (item.mediaItems || []).map((mediaItem) => ({
        ...mediaItem,
        rawUrl: mediaItem.url,
        url: api.resolveUrl(mediaItem.url),
        sizeBytes: Number(mediaItem.sizeBytes || 0)
      }))
      return {
        ...item,
        tagList: this.parseTags(item.tags),
        tagText: this.buildTagText(item.tags),
        rawCoverUrl: item.coverUrl,
        coverUrl: api.resolveUrl(item.coverUrl),
        mediaItems,
        previewMediaItems: mediaItems.slice(0, 3),
        hiddenMediaCount: Math.max(0, mediaItems.length - 3),
        createdAtText: formatDate(item.createdAt),
        updatedAtText: formatDate(item.updatedAt || item.createdAt),
        statusText: this.getSubmissionStatusText(item.status),
        statusClass: this.getSubmissionStatusClass(item.status)
      }
    })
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

  syncTagOptions(selectedTags = this.data.submissionEditForm.tags || []) {
    this.setData({
      tagOptions: ARTICLE_TAG_OPTIONS.map((tag) => ({
        value: tag,
        selected: selectedTags.includes(tag)
      }))
    })
  },

  getSubmissionStatusText(status) {
    if (status === 1) {
      return '已发布'
    }
    if (status === 2) {
      return '未通过'
    }
    return '处理中'
  },

  getSubmissionStatusClass(status) {
    if (status === 1) {
      return 'status-approved'
    }
    if (status === 2) {
      return 'status-rejected'
    }
    return 'status-pending'
  },

  resolveSubmissionCategoryIndex(categoryId) {
    const matchedIndex = (this.data.categories || []).findIndex((item) => item.id === categoryId)
    return matchedIndex >= 0 ? matchedIndex : 0
  },

  goPublish() {
    wx.navigateTo({
      url: '/pages/publish/index'
    })
  },

  previewSubmissionImage(event) {
    const id = Number(event.currentTarget.dataset.id)
    const current = event.currentTarget.dataset.url
    const submission = (this.data.mySubmissions || []).find((item) => Number(item.id) === id)
    const urls = (submission && submission.mediaItems ? submission.mediaItems : []).filter((item) => item.type === 'image').map((item) => item.url)
    if (!urls.length) {
      return
    }
    wx.previewImage({ current, urls })
  },

  syncSubmissionEditMetrics(form) {
    const imageBytes = (form.mediaItems || []).reduce((total, item) => {
      if (!item || item.type !== 'image') {
        return total
      }
      return total + Number(item.sizeBytes || 0)
    }, 0)
    this.setData({
      submissionCoverLimitText: buildLimitText(Number(form.coverSizeBytes || 0), LIMITS.coverImageMaxBytes),
      submissionImageLimitText: buildLimitText(imageBytes, LIMITS.submissionImageTotalBytes)
    })
  },

  setSubmissionEditForm(formPatch, extra = {}) {
    const submissionEditForm = {
      ...this.data.submissionEditForm,
      ...formPatch
    }
    this.setData({
      submissionEditForm,
      ...extra
    })
    this.syncSubmissionEditMetrics(submissionEditForm)
  },

  startEditSubmission(event) {
    const id = Number(event.currentTarget.dataset.id)
    const target = (this.data.mySubmissions || []).find((item) => Number(item.id) === id)
    if (!target) {
      return
    }
    this.setData({
      editingSubmissionId: id,
      submissionCategoryIndex: this.resolveSubmissionCategoryIndex(target.categoryId)
    })
    this.setSubmissionEditForm({
      id,
      categoryId: target.categoryId,
      title: target.title || '',
      summary: target.summary || '',
      tags: this.parseTags(target.tags),
      contentText: target.contentText || '',
      coverUrl: target.rawCoverUrl || '',
      coverPreviewUrl: target.coverUrl || '',
      coverSizeBytes: 0,
      mediaItems: (target.mediaItems || []).map((item) => ({
        type: item.type,
        rawUrl: item.rawUrl || item.url,
        url: item.url,
        sizeBytes: Number(item.sizeBytes || 0)
      }))
    })
    this.syncTagOptions(this.parseTags(target.tags))
  },

  cancelEditSubmission() {
    this.setData({
      editingSubmissionId: null,
      submissionEditForm: createSubmissionEditForm(),
      submissionCategoryIndex: 0,
      submissionCoverLimitText: buildLimitText(0, LIMITS.coverImageMaxBytes),
      submissionImageLimitText: buildLimitText(0, LIMITS.submissionImageTotalBytes)
    })
    this.syncTagOptions([])
  },

  onPickSubmissionCategory(event) {
    const submissionCategoryIndex = Number(event.detail.value || 0)
    const category = this.data.categories[submissionCategoryIndex] || null
    this.setData({ submissionCategoryIndex })
    this.setSubmissionEditForm({
      categoryId: category ? category.id : null
    })
  },

  onInputSubmissionField(event) {
    const field = event.currentTarget.dataset.field
    this.setData({
      [`submissionEditForm.${field}`]: event.detail.value
    })
  },

  onToggleSubmissionTag(event) {
    const nextTag = event.currentTarget.dataset.tag || ''
    const selectedTags = this.data.submissionEditForm.tags || []
    const nextSelectedTags = selectedTags.includes(nextTag)
      ? selectedTags.filter((item) => item !== nextTag)
      : selectedTags.concat(nextTag).slice(0, 8)
    this.setSubmissionEditForm({ tags: nextSelectedTags })
    this.syncTagOptions(nextSelectedTags)
  },

  async chooseSubmissionCoverImage() {
    try {
      const files = await this.pickMedia('image', 1)
      if (!files.length) {
        return
      }
      const file = files[0]
      if (Number(file.size || 0) > LIMITS.coverImageMaxBytes) {
        wx.showToast({ title: '封面不能超过 5MB', icon: 'none' })
        return
      }
      const response = await api.uploadAppImage(file.tempFilePath)
      this.setSubmissionEditForm({
        coverUrl: response.fileUrl,
        coverPreviewUrl: api.resolveUrl(response.fileUrl),
        coverSizeBytes: Number(file.size || 0)
      })
    } catch (error) {
      wx.showToast({ title: error.message || '封面上传失败', icon: 'none' })
    }
  },

  async clearSubmissionCoverImage() {
    const confirmed = await this.confirmAction('移除封面', '确认移除当前封面图片吗？')
    if (!confirmed) {
      return
    }
    this.setSubmissionEditForm({
      coverUrl: '',
      coverPreviewUrl: '',
      coverSizeBytes: 0
    })
  },

  async chooseSubmissionImages() {
    await this.chooseSubmissionMedia()
  },

  async chooseSubmissionVideo() {
    await this.chooseSubmissionMedia('video')
  },

  async chooseSubmissionMedia(mediaType) {
    const current = this.data.submissionEditForm.mediaItems || []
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
      if (currentImageBytes + incomingBytes > LIMITS.submissionImageTotalBytes) {
        wx.showToast({ title: '投稿图片总量不能超过 20MB', icon: 'none' })
        return
      }
      wx.showLoading({ title: '上传中', mask: true })
      const uploaded = []
      for (const file of files) {
        const nextType = this.resolvePickedMediaType(file, mediaType)
        const response = mediaType === 'video'
          ? await api.uploadAppVideo(file.tempFilePath)
          : await this.uploadSubmissionFile(file.tempFilePath, nextType)
        uploaded.push({
          type: nextType,
          rawUrl: response.fileUrl,
          url: api.resolveUrl(response.fileUrl),
          sizeBytes: Number(file.size || 0)
        })
      }
      this.setSubmissionEditForm({
        mediaItems: current.concat(uploaded).slice(0, LIMITS.maxMediaCount)
      })
    } catch (error) {
      wx.showToast({ title: error.message || '媒体上传失败', icon: 'none' })
    } finally {
      wx.hideLoading()
    }
  },

  uploadSubmissionFile(filePath, mediaType) {
    return mediaType === 'video' ? api.uploadAppVideo(filePath) : api.uploadAppImage(filePath)
  },

  resolvePickedMediaType(file, fallbackType) {
    if (fallbackType) {
      return fallbackType
    }
    return file && file.fileType === 'video' ? 'video' : 'image'
  },

  async removeSubmissionMedia(event) {
    const index = Number(event.currentTarget.dataset.index)
    const confirmed = await this.confirmAction('移除媒体', '确认移除当前已选媒体吗？')
    if (!confirmed) {
      return
    }
    const mediaItems = (this.data.submissionEditForm.mediaItems || []).slice()
    mediaItems.splice(index, 1)
    this.setSubmissionEditForm({ mediaItems })
  },

  previewEditSubmissionImage(event) {
    const current = event.currentTarget.dataset.url
    const urls = (this.data.submissionEditForm.mediaItems || []).filter((item) => item.type === 'image').map((item) => item.url)
    if (!urls.length) {
      return
    }
    wx.previewImage({ current, urls })
  },

  async saveEditedSubmission() {
    const form = this.data.submissionEditForm
    const category = this.data.categories[this.data.submissionCategoryIndex]
    if (!String(form.title || '').trim()) {
      wx.showToast({ title: '请输入标题', icon: 'none' })
      return
    }
    if (!category) {
      wx.showToast({ title: '请选择分类', icon: 'none' })
      return
    }
    if (!String(form.contentText || '').trim()) {
      wx.showToast({ title: '请输入正文内容', icon: 'none' })
      return
    }
    const confirmed = await this.confirmAction('保存投稿修改', '确认保存当前投稿修改吗？')
    if (!confirmed) {
      return
    }
    try {
      await api.updateSubmission(form.id, {
        categoryId: category.id,
        title: String(form.title || '').trim(),
        summary: String(form.summary || '').trim(),
        tags: (form.tags || []).join(','),
        contentText: String(form.contentText || '').trim(),
        coverUrl: form.coverUrl,
        mediaItems: (form.mediaItems || []).map((item) => ({
          type: item.type,
          url: item.rawUrl || item.url
        }))
      })
      wx.showToast({ title: '投稿已更新', icon: 'success' })
      this.cancelEditSubmission()
      await this.loadPageData()
    } catch (error) {
      wx.showToast({ title: error.message || '更新失败', icon: 'none' })
    }
  },

  async deleteMySubmission(event) {
    const id = Number(event.currentTarget.dataset.id)
    const confirmed = await this.confirmAction('删除投稿', '删除后不可恢复，确认继续吗？')
    if (!confirmed) {
      return
    }
    try {
      await api.deleteSubmission(id)
      wx.showToast({ title: '投稿已删除', icon: 'success' })
      if (Number(this.data.editingSubmissionId) === id) {
        this.cancelEditSubmission()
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
  }
})