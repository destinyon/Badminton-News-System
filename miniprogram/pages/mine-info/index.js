const api = require('../../utils/api')
const auth = require('../../utils/auth')

const GENDER_OPTIONS = ['保密', '男', '女']

Page({
  data: {
    loading: true,
    profile: null,
    avatarPreviewUrl: '',
    pendingAvatarUrl: '',
    nicknameInput: '',
    phoneInput: '',
    genderOptions: GENDER_OPTIONS,
    genderIndex: 0,
    ageInput: '',
    playYearsInput: '',
    hometownInput: '',
    savingProfile: false
  },

  async onShow() {
    try {
      await auth.ensureLogin()
      await this.loadProfile()
    } catch (error) {
      this.setData({ loading: false })
    }
  },

  async loadProfile() {
    this.setData({ loading: true })
    try {
      const profile = await api.getMyProfile()
      const avatarPreviewUrl = api.resolveUrl(profile.avatar)
      this.setData({
        profile,
        avatarPreviewUrl,
        pendingAvatarUrl: '',
        nicknameInput: profile.nickname || '',
        phoneInput: profile.phone || '',
        genderIndex: this.resolveGenderIndex(profile.gender),
        ageInput: this.stringifyNumber(profile.age),
        playYearsInput: this.stringifyNumber(profile.playYears),
        hometownInput: profile.hometown || '',
        loading: false
      })
      getApp().setUserProfile(profile)
    } catch (error) {
      this.setData({ loading: false })
      wx.showToast({ title: error.message || '信息加载失败', icon: 'none' })
    } finally {
      wx.stopPullDownRefresh()
    }
  },

  onInputNickname(event) {
    this.setData({ nicknameInput: event.detail.value })
  },

  onInputPhone(event) {
    this.setData({ phoneInput: event.detail.value })
  },

  onPickGender(event) {
    this.setData({ genderIndex: Number(event.detail.value || 0) })
  },

  onInputAge(event) {
    this.setData({ ageInput: event.detail.value })
  },

  onInputPlayYears(event) {
    this.setData({ playYearsInput: event.detail.value })
  },

  onInputHometown(event) {
    this.setData({ hometownInput: event.detail.value })
  },

  async chooseAvatar() {
    try {
      const files = await this.pickMedia('image', 1)
      if (!files.length) {
        return
      }
      const file = files[0]
      if (Number(file.size || 0) > 5 * 1024 * 1024) {
        wx.showToast({ title: '头像不能超过 5MB', icon: 'none' })
        return
      }
      wx.showLoading({ title: '上传中', mask: true })
      const uploaded = await api.uploadAppImage(file.tempFilePath)
      this.setData({
        pendingAvatarUrl: uploaded.fileUrl,
        avatarPreviewUrl: api.resolveUrl(uploaded.fileUrl)
      })
      wx.showToast({ title: '头像已更新预览', icon: 'success' })
    } catch (error) {
      wx.showToast({ title: error.message || '头像上传失败', icon: 'none' })
    } finally {
      wx.hideLoading()
    }
  },

  previewAvatar() {
    if (!this.data.avatarPreviewUrl) {
      return
    }
    wx.previewImage({
      current: this.data.avatarPreviewUrl,
      urls: [this.data.avatarPreviewUrl]
    })
  },

  async saveProfile() {
    if (!String(this.data.nicknameInput || '').trim()) {
      wx.showToast({ title: '昵称不能为空', icon: 'none' })
      return
    }

    const age = this.parseOptionalNumber(this.data.ageInput, '年龄')
    if (age === null && String(this.data.ageInput || '').trim()) {
      return
    }
    const playYears = this.parseOptionalNumber(this.data.playYearsInput, '球龄')
    if (playYears === null && String(this.data.playYearsInput || '').trim()) {
      return
    }

    try {
      this.setData({ savingProfile: true })
      await api.updateMyProfile({
        nickname: String(this.data.nicknameInput || '').trim(),
        avatar: this.data.pendingAvatarUrl || (this.data.profile && this.data.profile.avatar),
        phone: String(this.data.phoneInput || '').trim(),
        gender: this.data.genderOptions[this.data.genderIndex] || '保密',
        age,
        playYears,
        hometown: String(this.data.hometownInput || '').trim()
      })
      wx.showToast({ title: '资料已保存', icon: 'success' })
      await this.loadProfile()
    } catch (error) {
      wx.showToast({ title: error.message || '保存失败', icon: 'none' })
    } finally {
      this.setData({ savingProfile: false })
    }
  },

  resolveGenderIndex(gender) {
    const index = GENDER_OPTIONS.findIndex((item) => item === gender)
    return index >= 0 ? index : 0
  },

  stringifyNumber(value) {
    return value === null || typeof value === 'undefined' ? '' : String(value)
  },

  parseOptionalNumber(value, label) {
    const trimmed = String(value || '').trim()
    if (!trimmed) {
      return null
    }
    const numberValue = Number(trimmed)
    if (!Number.isInteger(numberValue) || numberValue < 0) {
      wx.showToast({ title: `${label}需为非负整数`, icon: 'none' })
      return null
    }
    return numberValue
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
          reject(new Error('选择图片失败'))
        }
      })
    })
  },

  onPullDownRefresh() {
    this.loadProfile()
  }
})