App({
  globalData: {
    baseUrl: 'http://10.27.248.95:8081',
    userProfile: null,
    userId: null,
    pendingCategoryId: null
  },

  onLaunch() {
    let userProfile = wx.getStorageSync('userProfile') || null
    if (userProfile && /^demo-openid-\d+$/.test(userProfile.openid || '') && userProfile.openid !== 'demo-openid-2001') {
      wx.removeStorageSync('userProfile')
      userProfile = null
    }
    this.globalData.userProfile = userProfile
    this.globalData.userId = userProfile ? userProfile.id : null
  },

  setUserProfile(userProfile) {
    this.globalData.userProfile = userProfile
    this.globalData.userId = userProfile ? userProfile.id : null
    if (userProfile) {
      wx.setStorageSync('userProfile', userProfile)
    } else {
      wx.removeStorageSync('userProfile')
    }
  }
})