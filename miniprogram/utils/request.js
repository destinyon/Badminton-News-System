function getSafeApp() {
  try {
    const app = getApp()
    return app && app.globalData ? app : null
  } catch (error) {
    return null
  }
}

function getBaseUrl() {
  const app = getSafeApp()
  if (app && app.globalData && app.globalData.baseUrl) {
    return app.globalData.baseUrl
  }
  return wx.getStorageSync('baseUrl') || 'http://127.0.0.1:8081'
}

function buildUrl(url) {
  return `${getBaseUrl()}${url}`
}

function resolveUrl(url) {
  if (!url) {
    return ''
  }
  if (/^https?:\/\//i.test(url)) {
    return url
  }
  if (/^\/\//.test(url)) {
    return `https:${url}`
  }

  const baseUrl = getBaseUrl()
  return url.startsWith('/') ? `${baseUrl}${url}` : `${baseUrl}/${url}`
}

function request({ url, method = 'GET', data, header = {} }) {
  return new Promise((resolve, reject) => {
    const app = getSafeApp()
    const headers = { ...header }
    const userId = (app && app.globalData ? app.globalData.userId : null) || wx.getStorageSync('userProfile')?.id

    if (userId) {
      headers['X-User-Id'] = userId
    }

    wx.request({
      url: buildUrl(url),
      method,
      data,
      header: {
        'content-type': 'application/json',
        ...headers
      },
      success: (res) => {
        const payload = res.data || {}
        if (res.statusCode >= 200 && res.statusCode < 300 && (typeof payload.code === 'undefined' || payload.code === 200)) {
          resolve(typeof payload.data === 'undefined' ? payload : payload.data)
          return
        }

        reject(new Error(payload.message || '请求失败'))
      },
      fail: (error) => {
        reject(error)
      }
    })
  })
}

function upload({ url, filePath, name = 'file', formData = {}, header = {} }) {
  return new Promise((resolve, reject) => {
    const app = getSafeApp()
    const headers = { ...header }
    const userId = (app && app.globalData ? app.globalData.userId : null) || wx.getStorageSync('userProfile')?.id

    if (userId) {
      headers['X-User-Id'] = userId
    }

    wx.uploadFile({
      url: buildUrl(url),
      filePath,
      name,
      formData,
      header: headers,
      success: (res) => {
        let payload = {}

        try {
          payload = JSON.parse(res.data || '{}')
        } catch (error) {
          reject(new Error('上传响应解析失败'))
          return
        }

        if (res.statusCode >= 200 && res.statusCode < 300 && (typeof payload.code === 'undefined' || payload.code === 200)) {
          resolve(typeof payload.data === 'undefined' ? payload : payload.data)
          return
        }

        reject(new Error(payload.message || '上传失败'))
      },
      fail: reject
    })
  })
}

module.exports = {
  request,
  upload,
  resolveUrl
}