const { request, upload, resolveUrl } = require('./request')

function getHomeData() {
  return Promise.all([
    request({ url: '/api/app/home/banners' }),
    request({ url: '/api/app/home/categories' }),
    request({ url: '/api/app/home/hot-articles?limit=3' }),
    request({ url: '/api/app/home/latest-articles?limit=8' })
  ]).then(([banners, categories, hotArticles, latestArticles]) => ({
    banners,
    categories,
    hotArticles,
    latestArticles
  }))
}

function getCategories() {
  return request({ url: '/api/app/home/categories' })
}

function normalizeTagParam(tag, tags) {
  if (Array.isArray(tags) && tags.length) {
    return tags.join(',')
  }
  return tag || ''
}

function getArticlesByCategory(params) {
  const { categoryId, pageNum = 1, pageSize = 10, keyword = '', tag = '', tags = [] } = params
  const query = []
  if (categoryId) {
    query.push(`categoryId=${categoryId}`)
  }
  if (keyword) {
    query.push(`keyword=${encodeURIComponent(keyword)}`)
  }
  const tagParam = normalizeTagParam(tag, tags)
  if (tagParam) {
    query.push(`tag=${encodeURIComponent(tagParam)}`)
  }
  query.push(`pageNum=${pageNum}`)
  query.push(`pageSize=${pageSize}`)
  return request({ url: `/api/app/articles/by-category?${query.join('&')}` })
}

function searchArticles(params) {
  const { keyword = '', authorName = '', categoryId = '', tag = '', tags = [], pageNum = 1, pageSize = 10 } = params
  const query = [`pageNum=${pageNum}`, `pageSize=${pageSize}`]
  if (keyword) {
    query.push(`keyword=${encodeURIComponent(keyword)}`)
  }
  if (categoryId) {
    query.push(`categoryId=${categoryId}`)
  }
  const tagParam = normalizeTagParam(tag, tags)
  if (tagParam) {
    query.push(`tag=${encodeURIComponent(tagParam)}`)
  }
  if (authorName) {
    query.push(`authorName=${encodeURIComponent(authorName)}`)
  }
  return request({
    url: `/api/app/articles/search?${query.join('&')}`
  })
}

function getArticlesByAuthor(authorName, pageNum = 1, pageSize = 10) {
  return searchArticles({ authorName, pageNum, pageSize })
}

function getArticleDetail(articleId) {
  return request({ url: `/api/app/articles/${articleId}` })
}

function recordArticleView(articleId) {
  return request({ url: `/api/app/articles/${articleId}/view`, method: 'POST' })
}

function recordArticleShare(articleId) {
  return request({ url: `/api/app/articles/${articleId}/share`, method: 'POST' })
}

function likeArticle(articleId) {
  return request({ url: `/api/app/articles/${articleId}/like`, method: 'POST' })
}

function unlikeArticle(articleId) {
  return request({ url: `/api/app/articles/${articleId}/like`, method: 'DELETE' })
}

function getArticleLikeStatus(articleId) {
  return request({ url: `/api/app/articles/${articleId}/like` })
}

function getComments(articleId, pageNum = 1, pageSize = 20, options = {}) {
  const query = [`articleId=${articleId}`, `pageNum=${pageNum}`, `pageSize=${pageSize}`]
  if (options.sortBy) {
    query.push(`sortBy=${encodeURIComponent(options.sortBy)}`)
  }
  return request({
    url: `/api/app/comments?${query.join('&')}`
  })
}

function likeComment(commentId) {
  return request({ url: `/api/app/comments/${commentId}/like`, method: 'POST' })
}

function unlikeComment(commentId) {
  return request({ url: `/api/app/comments/${commentId}/like`, method: 'DELETE' })
}

function createComment(articleId, content, mediaItems = []) {
  return request({
    url: '/api/app/comments',
    method: 'POST',
    data: { articleId, content, mediaItems }
  })
}

function createReply(articleId, parentId, rootId, content, mediaItems = []) {
  return request({
    url: '/api/app/comments/reply',
    method: 'POST',
    data: { articleId, parentId, rootId, content, mediaItems }
  })
}

function deleteComment(id) {
  return request({
    url: `/api/app/comments/${id}`,
    method: 'DELETE'
  })
}

function updateComment(id, data) {
  return request({
    url: `/api/app/comments/${id}`,
    method: 'PUT',
    data
  })
}

function getMyComments(pageNum = 1, pageSize = 20) {
  return request({
    url: `/api/app/comments/my?pageNum=${pageNum}&pageSize=${pageSize}`
  })
}

function getFavoriteStatus(articleId) {
  return request({
    url: `/api/app/favorites/check?articleId=${articleId}`
  })
}

function createFavorite(articleId) {
  return request({
    url: '/api/app/favorites',
    method: 'POST',
    data: { articleId }
  })
}

function deleteFavorite(articleId) {
  return request({
    url: `/api/app/favorites/${articleId}`,
    method: 'DELETE'
  })
}

function getMyFavorites(pageNum = 1, pageSize = 20) {
  return request({
    url: `/api/app/favorites/my?pageNum=${pageNum}&pageSize=${pageSize}`
  })
}

function wxLogin(data) {
  return request({
    url: '/api/app/auth/wx-login',
    method: 'POST',
    data
  })
}

function getMyProfile() {
  return request({ url: '/api/app/user/profile' })
}

function updateMyProfile(data) {
  return request({
    url: '/api/app/user/profile',
    method: 'PUT',
    data
  })
}

function uploadAppImage(filePath) {
  return upload({
    url: '/api/app/files/upload-image',
    filePath
  })
}

function uploadAppVideo(filePath) {
  return upload({
    url: '/api/app/files/upload-video',
    filePath
  })
}

function createSubmission(data) {
  return request({
    url: '/api/app/submissions',
    method: 'POST',
    data
  })
}

function updateSubmission(id, data) {
  return request({
    url: `/api/app/submissions/${id}`,
    method: 'PUT',
    data
  })
}

function deleteSubmission(id) {
  return request({
    url: `/api/app/submissions/${id}`,
    method: 'DELETE'
  })
}

function getMySubmissions(pageNum = 1, pageSize = 10) {
  return request({
    url: `/api/app/submissions/my?pageNum=${pageNum}&pageSize=${pageSize}`
  })
}

function getMyNotifications(pageNum = 1, pageSize = 20) {
  return request({
    url: `/api/app/notifications?pageNum=${pageNum}&pageSize=${pageSize}`
  })
}

function getNotificationUnreadCountCached() {
  try {
    const app = getApp()
    if (app && app.globalData && typeof app.globalData.notificationUnreadCount === 'number') {
      return Promise.resolve(app.globalData.notificationUnreadCount)
    }
  } catch (error) {
  }
  const cached = wx.getStorageSync('notificationUnreadCount')
  if (typeof cached === 'number') {
    return Promise.resolve(cached)
  }
  return getNotificationUnreadCount().catch(() => 0)
}

function getNotificationUnreadCount() {
  return request({
    url: '/api/app/notifications/unread-count'
  })
}

function markNotificationRead(id) {
  return request({
    url: `/api/app/notifications/${id}/read`,
    method: 'PUT'
  })
}

function markAllNotificationsRead() {
  return request({
    url: '/api/app/notifications/read-all',
    method: 'PUT'
  })
}

function createAiConversation(title = '') {
  return request({
    url: '/api/app/ai/conversations',
    method: 'POST',
    data: title ? { title } : {}
  })
}

function getAiConversations(pageNum = 1, pageSize = 20) {
  return request({
    url: `/api/app/ai/conversations?pageNum=${pageNum}&pageSize=${pageSize}`
  })
}

function getAiMessages(conversationId, pageNum = 1, pageSize = 100) {
  return request({
    url: `/api/app/ai/conversations/${conversationId}/messages?pageNum=${pageNum}&pageSize=${pageSize}`
  })
}

function sendAiMessage(conversationId, content) {
  return request({
    url: '/api/app/ai/chat',
    method: 'POST',
    data: {
      conversationId,
      content
    }
  })
}

module.exports = {
  getHomeData,
  getCategories,
  getArticlesByCategory,
  searchArticles,
  getArticlesByAuthor,
  getArticleDetail,
  recordArticleView,
  recordArticleShare,
  likeArticle,
  unlikeArticle,
  getArticleLikeStatus,
  getComments,
  likeComment,
  unlikeComment,
  createComment,
  createReply,
  deleteComment,
  updateComment,
  getMyComments,
  getFavoriteStatus,
  createFavorite,
  deleteFavorite,
  getMyFavorites,
  wxLogin,
  getMyProfile,
  updateMyProfile,
  uploadAppImage,
  uploadAppVideo,
  createSubmission,
  updateSubmission,
  deleteSubmission,
  getMySubmissions,
  getMyNotifications,
  getNotificationUnreadCount,
  getNotificationUnreadCountCached,
  markNotificationRead,
  markAllNotificationsRead,
  createAiConversation,
  getAiConversations,
  getAiMessages,
  sendAiMessage,
  resolveUrl
}