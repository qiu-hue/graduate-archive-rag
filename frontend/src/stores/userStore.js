import { defineStore } from 'pinia'
import { mockLogin, mockGetUserInfo } from '@/mock/auth'
import { TOKEN_KEY } from '@/api/request'
import { USE_MOCK } from '@/mock'

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    userInfo: JSON.parse(localStorage.getItem('archive_user') || 'null')
  }),

  getters: {
    isLoggedIn: (state) => !!state.token,
    role: (state) => state.userInfo?.roleCode,
    roleLabel: (state) => {
      const labels = { ADMIN: '教务处管理员', COUNSELOR: '辅导员', REVIEWER: '学院审核人员', ARCHIVIST: '档案馆工作人员', STUDENT: '毕业生' }
      return labels[state.userInfo?.roleCode] || ''
    },
    isAdmin: (state) => state.userInfo?.roleCode === 'ADMIN',
    isCounselor: (state) => state.userInfo?.roleCode === 'COUNSELOR',
    isReviewer: (state) => state.userInfo?.roleCode === 'REVIEWER',
    isArchivist: (state) => state.userInfo?.roleCode === 'ARCHIVIST',
    isStudent: (state) => state.userInfo?.roleCode === 'STUDENT'
  },

  actions: {
    async login(username, password) {
      if (USE_MOCK) {
        const res = await mockLogin(username, password)
        if (res.code === 200) {
          this.token = res.data.token
          this.userInfo = res.data.userInfo
        }
        return res
      }
    },

    logout() {
      this.token = ''
      this.userInfo = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem('archive_user')
    },

    async fetchUserInfo() {
      if (USE_MOCK) {
        const res = await mockGetUserInfo()
        if (res.code === 200) {
          this.userInfo = res.data
        }
        return res
      }
    }
  }
})
