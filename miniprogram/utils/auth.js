const api = require('./api')

function buildGuestProfile() {
  return {
    openid: 'demo-openid-2001',
    nickname: '林场边的高远球',
    avatar: ''
  }
}

function ensureLogin() {
  const app = getApp()
  if (app.globalData.userId) {
    return Promise.resolve(app.globalData.userProfile)
  }

  return new Promise((resolve, reject) => {
    wx.showModal({
      title: '登录提示',
      content: '当前后端使用演示登录，确认后将创建一个测试用户用于评论、收藏与我的页面。',
      success: async (res) => {
        if (!res.confirm) {
          reject(new Error('已取消登录'))
          return
        }

        try {
          const profile = await api.wxLogin(buildGuestProfile())
          app.setUserProfile(profile)
          resolve(profile)
        } catch (error) {
          reject(error)
        }
      },
      fail: reject
    })
  })
}

module.exports = {
  ensureLogin
}