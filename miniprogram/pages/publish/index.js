const api = require('../../utils/api')
const auth = require('../../utils/auth')
const { formatDate } = require('../../utils/format')
const { LIMITS, buildLimitText } = require('../../utils/media')
const { ARTICLE_TAG_OPTIONS } = require('../../utils/article-tags')

function createDefaultForm() {
  return {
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
    categoryIndex: 0,
    tagOptions: ARTICLE_TAG_OPTIONS.map((tag) => ({ value: tag, selected: false })),
    form: createDefaultForm(),
    submitting: false,
    coverLimitText: buildLimitText(0, LIMITS.coverImageMaxBytes),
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
      const categories = await api.getCategories()
      this.setData({
        categories,
        loading: false,
        categoryIndex: this.resolveCategoryIndex(categories, this.data.form.categoryId)
      })
    } catch (error) {
      this.setData({ loading: false })
      wx.showToast({ title: error.message || '投稿页加载失败', icon: 'none' })
    } finally {
      wx.stopPullDownRefresh()
    }
  },

  resolveCategoryIndex(categories, categoryId) {
    const matchedIndex = (categories || []).findIndex((item) => item.id === categoryId)
    return matchedIndex >= 0 ? matchedIndex : 0
  },

  onPickCategory(event) {
    const categoryIndex = Number(event.detail.value || 0)
    const category = this.data.categories[categoryIndex] || null
    this.setData({
      categoryIndex,
      'form.categoryId': category ? category.id : null
    })
  },

  onInputField(event) {
    const field = event.currentTarget.dataset.field
    this.setData({
      [`form.${field}`]: event.detail.value
    })
  },

  onToggleTag(event) {
    const nextTag = event.currentTarget.dataset.tag || ''
    const selectedTags = this.data.form.tags || []
    const nextSelectedTags = selectedTags.includes(nextTag)
      ? selectedTags.filter((item) => item !== nextTag)
      : selectedTags.concat(nextTag).slice(0, 8)
    this.setForm({ tags: nextSelectedTags })
    this.syncTagOptions(nextSelectedTags)
  },

  syncTagOptions(selectedTags = this.data.form.tags || []) {
    this.setData({
      tagOptions: ARTICLE_TAG_OPTIONS.map((tag) => ({
        value: tag,
        selected: selectedTags.includes(tag)
      }))
    })
  },

  syncFormMetrics(form) {
    const imageBytes = (form.mediaItems || []).reduce((total, item) => {
      if (!item || item.type !== 'image') {
        return total
      }
      return total + Number(item.sizeBytes || 0)
    }, 0)
    this.setData({
      coverLimitText: buildLimitText(Number(form.coverSizeBytes || 0), LIMITS.coverImageMaxBytes),
      submissionImageLimitText: buildLimitText(imageBytes, LIMITS.submissionImageTotalBytes)
    })
  },

  setForm(formPatch, extra = {}) {
    const form = {
      ...this.data.form,
      ...formPatch
    }
    this.setData({
      form,
      ...extra
    })
    this.syncFormMetrics(form)
  },

  async chooseCoverImage() {
    try {
      if (this.data.form.coverPreviewUrl) {
        const confirmed = await this.confirmAction('替换封面', '当前已有封面，确认替换为新图片吗？')
        if (!confirmed) {
          return
        }
      }
      const files = await this.pickMedia('image', 1)
      if (!files.length) {
        return
      }
      const file = files[0]
      if (Number(file.size || 0) > LIMITS.coverImageMaxBytes) {
        wx.showToast({ title: '封面不能超过 5MB', icon: 'none' })
        return
      }
      const response = await this.uploadSingleMedia(file.tempFilePath, 'image')
      this.setForm({
        coverUrl: response.fileUrl,
        coverPreviewUrl: api.resolveUrl(response.fileUrl),
        coverSizeBytes: Number(file.size || 0)
      })
    } catch (error) {
      wx.showToast({ title: error.message || '封面上传失败', icon: 'none' })
    }
  },

  async clearCoverImage() {
    const confirmed = await this.confirmAction('移除封面', '确认移除当前封面图片吗？')
    if (!confirmed) {
      return
    }
    this.setForm({
      coverUrl: '',
      coverPreviewUrl: '',
      coverSizeBytes: 0
    })
  },

  async chooseMediaImages() {
    await this.chooseSubmissionMedia()
  },


  async chooseSubmissionMedia() {
    const current = this.data.form.mediaItems || []
    const remain = LIMITS.maxMediaCount - current.length
    if (remain <= 0) {
      wx.showToast({ title: `最多上传 ${LIMITS.maxMediaCount} 个媒体项`, icon: 'none' })
      return
    }

    try {
      const files = await this.pickMedia(['image', 'video'], remain)
      if (!files.length) {
        return
      }

      const currentImageBytes = current.reduce((total, item) => item.type === 'image' ? total + Number(item.sizeBytes || 0) : total, 0)
      const incomingImageBytes = files.reduce((total, item) => {
        const nextType = this.resolvePickedMediaType(item)
        return nextType === 'image' ? total + Number(item.size || 0) : total
      }, 0)
      if (currentImageBytes + incomingImageBytes > LIMITS.submissionImageTotalBytes) {
        wx.showToast({ title: '投稿图片总量不能超过 20MB', icon: 'none' })
        return
      }

      wx.showLoading({ title: '上传中', mask: true })
      const uploaded = []
      for (const file of files) {
        const mediaType = this.resolvePickedMediaType(file)
        const response = await this.uploadSingleMedia(file.tempFilePath, mediaType)
        uploaded.push({
          type: mediaType,
          rawUrl: response.fileUrl,
          url: api.resolveUrl(response.fileUrl),
          sizeBytes: Number(file.size || 0)
        })
      }
      this.setForm({
        mediaItems: current.concat(uploaded).slice(0, LIMITS.maxMediaCount)
      })
    } catch (error) {
      wx.showToast({ title: error.message || '媒体上传失败', icon: 'none' })
    } finally {
      wx.hideLoading()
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

  resolvePickedMediaType(file) {
    if (file && file.fileType === 'video') {
      return 'video'
    }
    return 'image'
  },

  uploadSingleMedia(filePath, mediaType) {
    return mediaType === 'video' ? api.uploadAppVideo(filePath) : api.uploadAppImage(filePath)
  },

  async removeMedia(event) {
    const index = Number(event.currentTarget.dataset.index)
    const confirmed = await this.confirmAction('移除媒体', '确认移除这项已选媒体吗？')
    if (!confirmed) {
      return
    }
    const mediaItems = (this.data.form.mediaItems || []).slice()
    mediaItems.splice(index, 1)
    this.setForm({ mediaItems })
  },

  previewDraftImage(event) {
    const current = event.currentTarget.dataset.url
    const urls = (this.data.form.mediaItems || []).filter((item) => item.type === 'image').map((item) => item.url)
    if (!urls.length) {
      return
    }
    wx.previewImage({ current, urls })
  },

  async submitForm() {
    const form = this.data.form
    const category = this.data.categories[this.data.categoryIndex]
    if (!form.title.trim()) {
      wx.showToast({ title: '请输入标题', icon: 'none' })
      return
    }
    if (!category) {
      wx.showToast({ title: '请选择分类', icon: 'none' })
      return
    }
    if (!form.contentText.trim()) {
      wx.showToast({ title: '请输入正文内容', icon: 'none' })
      return
    }

    const confirmed = await this.confirmAction(
      '确认发布投稿',
      '确认发布这条投稿吗？'
    )
    if (!confirmed) {
      return
    }

    this.setData({ submitting: true })
    try {
      const payload = {
        categoryId: category.id,
        title: form.title.trim(),
        summary: form.summary.trim(),
        tags: (form.tags || []).join(','),
        contentText: form.contentText.trim(),
        coverUrl: form.coverUrl,
        mediaItems: (form.mediaItems || []).map((item) => ({
          type: item.type,
          url: item.rawUrl || item.url
        }))
      }
      await api.createSubmission(payload)
      wx.showToast({ title: '投稿已发布', icon: 'success' })
      this.setData({ categoryIndex: 0 })
      this.setForm(createDefaultForm())
      this.syncTagOptions([])
      this.setData({ submitting: false })
    } catch (error) {
      this.setData({ submitting: false })
      wx.showToast({ title: error.message || '投稿失败', icon: 'none' })
    }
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

  onPullDownRefresh() {
    this.loadPageData()
  }
})