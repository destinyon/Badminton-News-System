const api = require('../../utils/api')
const auth = require('../../utils/auth')
const { formatDate } = require('../../utils/format')
const { LIMITS, buildLimitText } = require('../../utils/media')

Page({
  data: {
    articleId: null,
    article: null,
    rawComments: [],
    comments: [],
    commentContent: '',
    commentMediaItems: [],
    replyContent: '',
    replyMediaItems: [],
    replyingComment: null,
    isFavorited: false,
    loading: true,
    commentsLoading: false,
    commentPageNum: 1,
    commentPageSize: 10,
    commentTotal: 0,
    commentFinished: false,
    currentUserId: null,
    expandedMediaMap: {},
    commentImageLimitText: buildLimitText(0, LIMITS.commentImageTotalBytes),
    replyImageLimitText: buildLimitText(0, LIMITS.commentImageTotalBytes),
    hasLiked: false,
    articleLikeCount: 0,
    articleShareCount: 0,
    sortBy: 'latest',
    onlyMainComments: false,
    composerVisible: false,
    articleTagsExpanded: false
  },

  onLoad(options) {
    this.setData({ articleId: Number(options.id) })
  },

  onShow() {
    if (this.data.articleId) {
      this.loadPageData()
    }
  },

  async loadPageData() {
    this.setData({ loading: true })
    try {
      const currentUserId = getApp().globalData.userId || null
      const [article, comments] = await Promise.all([
        api.getArticleDetail(this.data.articleId),
        api.getComments(this.data.articleId, 1, this.data.commentPageSize, { sortBy: this.data.sortBy }),
        api.recordArticleView(this.data.articleId).catch(() => null)
      ])
      const isFavorited = await this.tryLoadFavoriteStatus()
      const rawComments = comments.records || []
      this.setData({
        article: this.decorateArticle(article),
        rawComments,
        commentTotal: comments.total || rawComments.length,
        commentPageNum: 2,
        commentFinished: rawComments.length >= (comments.total || 0),
        isFavorited,
        loading: false,
        currentUserId,
        articleLikeCount: Number(article.likeCount || 0),
        articleShareCount: Number(article.shareCount || 0),
        hasLiked: !!article.liked,
        articleTagsExpanded: false
      })
      this.syncVisibleArticleTags(false)
      this.refreshCommentView(currentUserId)
    } catch (error) {
      this.setData({ loading: false })
      wx.showToast({ title: error.message || '详情加载失败', icon: 'none' })
    } finally {
      wx.stopPullDownRefresh()
    }
  },

  decorateArticle(article) {
    const tags = this.parseTags(article.tags)
    return {
      ...article,
      coverUrl: api.resolveUrl(article.coverUrl),
      authorAvatar: api.resolveUrl(article.authorAvatar),
      publishTimeText: formatDate(article.publishTime),
      contentText: article.contentText || '',
      authorAvatarText: this.getAvatarText(article.authorName),
      contentNodes: this.buildRichTextNodes(article),
      likeCount: Number(article.likeCount || 0),
      shareCount: Number(article.shareCount || 0),
      liked: !!article.liked,
      tagList: tags,
      visibleTagList: tags.slice(0, 3),
      hasMoreTags: tags.length >= 3
    }
  },

  parseTags(rawTags) {
    return String(rawTags || '')
      .split(',')
      .map((item) => item.trim())
      .filter(Boolean)
  },

  buildRichTextNodes(article) {
    const html = (article.contentHtml || '').trim()
    if (html) {
      return html
        .replace(/<img/gi, '<img style="max-width:100%;height:auto;display:block;margin:24rpx 0;border-radius:24rpx;"')
        .replace(/<p/gi, '<p style="line-height:1.9;color:#1e293b;font-size:30rpx;margin:0 0 20rpx;"')
        .replace(/<h1/gi, '<h1 style="font-size:38rpx;font-weight:700;color:#0f172a;margin:24rpx 0 16rpx;"')
        .replace(/<h2/gi, '<h2 style="font-size:34rpx;font-weight:700;color:#0f172a;margin:24rpx 0 16rpx;"')
        .replace(/<li/gi, '<li style="line-height:1.9;color:#1e293b;font-size:30rpx;margin:8rpx 0;"')
        .replace(/<blockquote/gi, '<blockquote style="margin:24rpx 0;padding:20rpx;border-left:8rpx solid #14b8a6;background:#f0fdfa;color:#134e4a;"')
    }

    return (article.contentText || '')
      .split('\n')
      .filter((segment) => segment.trim())
      .map((segment) => `<p style="line-height:1.9;color:#1e293b;font-size:30rpx;margin:0 0 20rpx;">${segment}</p>`)
      .join('')
  },

  getAvatarText(name) {
    return (name || '羽').slice(0, 1)
  },

  refreshCommentView(currentUserId = this.data.currentUserId) {
    const tree = this.buildCommentTree(this.data.rawComments, currentUserId)
    const ownerName = this.data.article && this.data.article.authorName
    const comments = this.data.onlyMainComments && ownerName
      ? tree.filter((item) => item.userNickname === ownerName)
      : tree
    this.setData({ comments, currentUserId })
  },

  buildCommentTree(records, currentUserId, expandedMediaMap = this.data.expandedMediaMap) {
    const commentMap = {}
    const roots = []

    records.forEach((item) => {
      commentMap[item.id] = this.decorateComment(item, currentUserId, expandedMediaMap)
    })

    records.forEach((item) => {
      const current = commentMap[item.id]
      const parentId = Number(item.parentId || 0)
      if (!parentId) {
        roots.push(current)
        return
      }

      const rootComment = commentMap[item.rootId] || commentMap[parentId]
      const parentComment = commentMap[parentId]
      current.replyTargetNickname = parentComment ? parentComment.userNickname : ''
      if (rootComment) {
        rootComment.replies.push(current)
      } else {
        roots.push(current)
      }
    })

    roots.forEach((item, index) => {
      item.floorText = `第 ${index + 1} 楼`
    })
    return roots
  },

  decorateComment(item, currentUserId, expandedMediaMap) {
    const mediaItems = (item.mediaItems || []).map((mediaItem) => ({
      ...mediaItem,
      url: api.resolveUrl(mediaItem.url)
    }))
    const expanded = !!expandedMediaMap[item.id]
    const previewMediaItems = expanded ? mediaItems : mediaItems.slice(0, 3)

    return {
      ...item,
      userAvatar: api.resolveUrl(item.userAvatar),
      createdAtText: formatDate(item.createdAt),
      isMine: !!currentUserId && currentUserId === item.userId,
      avatarText: this.getAvatarText(item.userNickname),
      mediaItems,
      previewMediaItems,
      hiddenMediaCount: Math.max(0, mediaItems.length - previewMediaItems.length),
      mediaExpanded: expanded,
      replies: [],
      likeCount: Number(item.likeCount || 0),
      liked: !!item.liked,
      isAuthorComment: !!this.data.article && item.userNickname === this.data.article.authorName
    }
  },

  async loadMoreComments() {
    if (this.data.commentsLoading || this.data.commentFinished) {
      return
    }

    this.setData({ commentsLoading: true })
    try {
      const comments = await api.getComments(this.data.articleId, this.data.commentPageNum, this.data.commentPageSize, { sortBy: this.data.sortBy })
      const merged = this.mergeComments(this.data.rawComments, comments.records || [])
      this.setData({
        rawComments: merged,
        commentTotal: comments.total || merged.length,
        commentPageNum: this.data.commentPageNum + 1,
        commentFinished: merged.length >= (comments.total || 0),
        commentsLoading: false
      })
      this.refreshCommentView()
    } catch (error) {
      this.setData({ commentsLoading: false })
      wx.showToast({ title: error.message || '评论加载失败', icon: 'none' })
    }
  },

  mergeComments(source, incoming) {
    const result = source.slice()
    const existingIds = {}
    result.forEach((item) => {
      existingIds[item.id] = true
    })
    incoming.forEach((item) => {
      if (!existingIds[item.id]) {
        result.push(item)
      }
    })
    return result
  },

  async tryLoadFavoriteStatus() {
    const app = getApp()
    if (!app.globalData.userId) {
      return false
    }

    try {
      return await api.getFavoriteStatus(this.data.articleId)
    } catch (error) {
      return false
    }
  },

  onInputComment(event) {
    this.setData({ commentContent: event.detail.value })
  },

  onInputReply(event) {
    this.setData({ replyContent: event.detail.value })
  },

  onChangeCommentSort(event) {
    const sortBy = event.currentTarget.dataset.sort
    if (sortBy === this.data.sortBy) {
      return
    }
    this.setData({ sortBy })
    this.reloadComments()
  },

  toggleOnlyMainComments() {
    this.setData({ onlyMainComments: !this.data.onlyMainComments })
    this.refreshCommentView()
  },

  toggleArticleTags() {
    const nextExpanded = !this.data.articleTagsExpanded
    this.setData({ articleTagsExpanded: nextExpanded })
    this.syncVisibleArticleTags(nextExpanded)
  },

  syncVisibleArticleTags(expanded = this.data.articleTagsExpanded) {
    if (!this.data.article) {
      return
    }
    const tagList = this.data.article.tagList || []
    this.setData({
      article: {
        ...this.data.article,
        visibleTagList: expanded ? tagList : tagList.slice(0, 3)
      }
    })
  },

  goAuthorProfile() {
    if (!this.data.article) {
      return
    }

    wx.navigateTo({
      url: `/pages/profile/index?type=author&name=${encodeURIComponent(this.data.article.authorName || '')}&sourceName=${encodeURIComponent(this.data.article.sourceName || '')}`
    })
  },

  goUserProfile(event) {
    const comment = event.currentTarget.dataset.comment
    if (!comment) {
      return
    }

    wx.navigateTo({
      url: `/pages/profile/index?type=user&userId=${comment.userId || ''}&name=${encodeURIComponent(comment.userNickname || '')}&avatar=${encodeURIComponent(comment.userAvatar || '')}`
    })
  },

  onChooseReply(event) {
    this.setData({
      replyingComment: event.currentTarget.dataset.comment,
      replyContent: '',
      replyMediaItems: [],
      replyImageLimitText: buildLimitText(0, LIMITS.commentImageTotalBytes),
      composerVisible: true
    })
  },

  async onDeleteComment(event) {
    const id = event.currentTarget.dataset.id
    const confirmed = await this.confirmAction('删除评论', '删除后不可恢复，确认继续吗？')
    if (!confirmed) {
      return
    }
    try {
      await auth.ensureLogin()
      await api.deleteComment(id)
      wx.showToast({ title: '评论已删除', icon: 'success' })
      this.bumpArticleCommentCount(-1)
      await this.reloadComments()
    } catch (error) {
      wx.showToast({ title: error.message || '删除失败', icon: 'none' })
    }
  },

  async toggleCommentLike(event) {
    const { id, liked } = event.currentTarget.dataset
    try {
      await auth.ensureLogin()
      const nextCount = liked ? await api.unlikeComment(id) : await api.likeComment(id)
      this.updateRawCommentLikeState(id, Number(nextCount || 0), !liked)
      this.refreshCommentView()
    } catch (error) {
      wx.showToast({ title: error.message || '评论点赞失败', icon: 'none' })
    }
  },

  updateRawCommentLikeState(commentId, nextCount, liked) {
    const rawComments = (this.data.rawComments || []).map((item) => {
      if (Number(item.id) !== Number(commentId)) {
        return item
      }
      return {
        ...item,
        likeCount: nextCount,
        liked
      }
    })
    this.setData({ rawComments })
  },

  cancelReply() {
    this.setData({
      replyingComment: null,
      replyContent: '',
      replyMediaItems: [],
      replyImageLimitText: buildLimitText(0, LIMITS.commentImageTotalBytes),
      composerVisible: false
    })
  },

  async submitComment() {
    if (!this.data.commentContent.trim()) {
      wx.showToast({ title: '请输入评论内容', icon: 'none' })
      return
    }

    try {
      await auth.ensureLogin()
      await api.createComment(this.data.articleId, this.data.commentContent.trim(), this.serializeMediaItems(this.data.commentMediaItems))
      wx.showToast({ title: '评论成功', icon: 'success' })
      this.setData({
        commentContent: '',
        commentMediaItems: [],
        commentImageLimitText: buildLimitText(0, LIMITS.commentImageTotalBytes),
        composerVisible: false
      })
      this.bumpArticleCommentCount(1)
      await this.reloadComments()
    } catch (error) {
      wx.showToast({ title: error.message || '评论失败', icon: 'none' })
    }
  },

  async submitReply() {
    const target = this.data.replyingComment
    if (!target) {
      return
    }
    if (!this.data.replyContent.trim()) {
      wx.showToast({ title: '请输入回复内容', icon: 'none' })
      return
    }

    try {
      await auth.ensureLogin()
      await api.createReply(
        this.data.articleId,
        target.id,
        target.rootId || target.id,
        this.data.replyContent.trim(),
        this.serializeMediaItems(this.data.replyMediaItems)
      )
      wx.showToast({ title: '回复成功', icon: 'success' })
      this.cancelReply()
      this.bumpArticleCommentCount(1)
      await this.reloadComments()
    } catch (error) {
      wx.showToast({ title: error.message || '回复失败', icon: 'none' })
    }
  },

  async reloadComments() {
    this.setData({ commentsLoading: true, commentPageNum: 1, commentFinished: false, rawComments: [] })
    try {
      const comments = await api.getComments(this.data.articleId, 1, this.data.commentPageSize, { sortBy: this.data.sortBy })
      const rawComments = comments.records || []
      const currentUserId = getApp().globalData.userId || null
      this.setData({
        rawComments,
        commentTotal: comments.total || rawComments.length,
        commentPageNum: 2,
        commentFinished: rawComments.length >= (comments.total || 0),
        commentsLoading: false,
        currentUserId
      })
      this.refreshCommentView(currentUserId)
    } catch (error) {
      this.setData({ commentsLoading: false })
    }
  },

  async toggleFavorite() {
    try {
      await auth.ensureLogin()
      if (this.data.isFavorited) {
        await api.deleteFavorite(this.data.articleId)
        wx.showToast({ title: '已取消收藏', icon: 'success' })
        this.bumpArticleFavoriteCount(-1)
      } else {
        await api.createFavorite(this.data.articleId)
        wx.showToast({ title: '收藏成功', icon: 'success' })
        this.bumpArticleFavoriteCount(1)
      }
      this.setData({ isFavorited: !this.data.isFavorited })
    } catch (error) {
      wx.showToast({ title: error.message || '操作失败', icon: 'none' })
    }
  },

  openCommentComposer() {
    this.setData({
      composerVisible: true,
      replyingComment: null,
      replyContent: '',
      replyMediaItems: [],
      replyImageLimitText: buildLimitText(0, LIMITS.commentImageTotalBytes)
    })
  },

  closeCommentComposer() {
    if (this.data.replyingComment) {
      this.cancelReply()
      return
    }
    this.setData({ composerVisible: false })
  },

  noop() {
  },

  scrollToCommentComposer() {
    wx.pageScrollTo({
      selector: '#comment-section',
      duration: 280
    })
  },

  async toggleLike() {
    try {
      await auth.ensureLogin()
      let nextCount = 0
      let nextLiked = false
      if (this.data.hasLiked) {
        nextCount = await api.unlikeArticle(this.data.articleId)
        nextLiked = false
      } else {
        nextCount = await api.likeArticle(this.data.articleId)
        nextLiked = true
      }
      this.setData({
        hasLiked: nextLiked,
        articleLikeCount: Number(nextCount || 0)
      })
    } catch (error) {
      wx.showToast({ title: error.message || '点赞操作失败', icon: 'none' })
    }
  },

  bumpArticleCommentCount(delta) {
    if (!this.data.article) {
      return
    }

    const nextCount = Math.max(0, Number(this.data.article.commentCount || 0) + delta)
    this.setData({
      article: {
        ...this.data.article,
        commentCount: nextCount
      },
      commentTotal: Math.max(0, Number(this.data.commentTotal || 0) + delta)
    })
  },

  bumpArticleFavoriteCount(delta) {
    if (!this.data.article) {
      return
    }

    const nextCount = Math.max(0, Number(this.data.article.favoriteCount || 0) + delta)
    this.setData({
      article: {
        ...this.data.article,
        favoriteCount: nextCount
      }
    })
  },

  async recordShareAction() {
    if (!this.data.articleId) {
      return
    }
    try {
      const nextCount = await api.recordArticleShare(this.data.articleId)
      this.setData({
        articleShareCount: Number(nextCount || 0),
        article: this.data.article ? {
          ...this.data.article,
          shareCount: Number(nextCount || 0)
        } : null
      })
    } catch (error) {
    }
  },

  serializeMediaItems(items) {
    return (items || []).map((item) => ({
      type: item.type,
      url: item.rawUrl || item.url
    }))
  },

  async chooseCommentImages() {
    await this.chooseDraftMedia('commentMediaItems', 'image')
  },

  async chooseCommentVideo() {
    await this.chooseDraftMedia('commentMediaItems', 'video')
  },

  async chooseReplyImages() {
    await this.chooseDraftMedia('replyMediaItems', 'image')
  },

  async chooseReplyVideo() {
    await this.chooseDraftMedia('replyMediaItems', 'video')
  },

  async chooseDraftMedia(targetKey, mediaType) {
    const current = this.data[targetKey] || []
    const remain = LIMITS.maxMediaCount - current.length
    if (remain <= 0) {
      wx.showToast({ title: `最多上传 ${LIMITS.maxMediaCount} 个媒体项`, icon: 'none' })
      return
    }

    try {
      const tempFiles = await this.pickMedia(mediaType, mediaType === 'video' ? Math.min(remain, 3) : remain)
      if (!tempFiles.length) {
        return
      }
      if (mediaType === 'image') {
        const currentImageBytes = current.reduce((total, item) => item.type === 'image' ? total + Number(item.sizeBytes || 0) : total, 0)
        const nextImageBytes = tempFiles.reduce((total, item) => total + Number(item.size || 0), 0)
        if (currentImageBytes + nextImageBytes > LIMITS.commentImageTotalBytes) {
          wx.showToast({ title: '评论图片总量不能超过 9MB', icon: 'none' })
          return
        }
      }
      const uploaded = await this.uploadDraftMedia(tempFiles, mediaType)
      const nextList = current.concat(uploaded).slice(0, LIMITS.maxMediaCount)
      this.updateDraftMedia(targetKey, nextList)
    } catch (error) {
      if (error && error.message) {
        wx.showToast({ title: error.message, icon: 'none' })
      }
    }
  },

  pickMedia(mediaType, count) {
    return new Promise((resolve, reject) => {
      wx.chooseMedia({
        count,
        mediaType: [mediaType],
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

  async uploadDraftMedia(tempFiles, mediaType) {
    wx.showLoading({ title: '上传中', mask: true })
    try {
      const result = []
      for (const file of tempFiles) {
        const response = mediaType === 'video'
          ? await api.uploadAppVideo(file.tempFilePath)
          : await api.uploadAppImage(file.tempFilePath)
        result.push({
          type: mediaType,
          rawUrl: response.fileUrl,
          url: api.resolveUrl(response.fileUrl),
          sizeBytes: Number(file.size || 0)
        })
      }
      return result
    } finally {
      wx.hideLoading()
    }
  },

  async removeDraftMedia(event) {
    const targetKey = event.currentTarget.dataset.target
    const index = event.currentTarget.dataset.index
    const confirmed = await this.confirmAction('移除媒体', '确认移除当前已选媒体吗？')
    if (!confirmed) {
      return
    }
    const nextList = (this.data[targetKey] || []).slice()
    nextList.splice(index, 1)
    this.updateDraftMedia(targetKey, nextList)
  },

  updateDraftMedia(targetKey, nextList) {
    const patch = {
      [targetKey]: nextList
    }
    if (targetKey === 'commentMediaItems') {
      const imageBytes = nextList.reduce((total, item) => item.type === 'image' ? total + Number(item.sizeBytes || 0) : total, 0)
      patch.commentImageLimitText = buildLimitText(imageBytes, LIMITS.commentImageTotalBytes)
    }
    if (targetKey === 'replyMediaItems') {
      const imageBytes = nextList.reduce((total, item) => item.type === 'image' ? total + Number(item.sizeBytes || 0) : total, 0)
      patch.replyImageLimitText = buildLimitText(imageBytes, LIMITS.commentImageTotalBytes)
    }
    this.setData(patch)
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

  toggleCommentMedia(event) {
    const id = event.currentTarget.dataset.id
    const expandedMediaMap = {
      ...this.data.expandedMediaMap,
      [id]: !this.data.expandedMediaMap[id]
    }
    this.setData({ expandedMediaMap })
    this.refreshCommentView()
  },

  previewDraftImage(event) {
    const targetKey = event.currentTarget.dataset.target
    const current = event.currentTarget.dataset.url
    const urls = (this.data[targetKey] || []).filter((item) => item.type === 'image').map((item) => item.url)
    if (!urls.length) {
      return
    }
    wx.previewImage({ current, urls })
  },

  previewCommentImage(event) {
    const commentId = Number(event.currentTarget.dataset.id)
    const current = event.currentTarget.dataset.url
    const comment = this.findCommentById(commentId)
    const urls = (comment && comment.mediaItems ? comment.mediaItems : [])
      .filter((item) => item.type === 'image')
      .map((item) => item.url)
    if (!urls.length) {
      return
    }

    wx.previewImage({
      current,
      urls
    })
  },

  findCommentById(commentId) {
    const targetId = Number(commentId)
    const source = this.buildCommentTree(this.data.rawComments, this.data.currentUserId)
    for (let index = 0; index < source.length; index += 1) {
      const comment = source[index]
      if (Number(comment.id) === targetId) {
        return comment
      }
      const reply = (comment.replies || []).find((item) => Number(item.id) === targetId)
      if (reply) {
        return reply
      }
    }
    return null
  },

  onPullDownRefresh() {
    this.loadPageData()
  },

  onShareAppMessage() {
    const article = this.data.article || {}
    this.recordShareAction()
    return {
      title: article.title || '羽毛球行业资讯',
      path: `/pages/detail/index?id=${this.data.articleId}`
    }
  },

  onShareTimeline() {
    const article = this.data.article || {}
    this.recordShareAction()
    return {
      title: article.title || '羽毛球行业资讯',
      query: `id=${this.data.articleId}`
    }
  },

  onReachBottom() {
    this.loadMoreComments()
  }
})
