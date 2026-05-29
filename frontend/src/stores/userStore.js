import { defineStore } from 'pinia'
import { login as apiLogin } from '@/api/auth'
import { TOKEN_KEY } from '@/api/request'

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
      const res = await apiLogin(username, password)
      if (res.code === 200) {
        this.token = res.data.token
        this.userInfo = res.data.userInfo
        localStorage.setItem(TOKEN_KEY, res.data.token)
        localStorage.setItem('archive_user', JSON.stringify(res.data.userInfo))
      }
      return res
    },

    logout() {
      this.token = ''
      this.userInfo = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem('archive_user')
    },

    async fetchUserInfo() {
      // Token 已含用户信息，无需额外请求
      if (this.token && !this.userInfo) {
        const cached = localStorage.getItem('archive_user')
        if (cached) this.userInfo = JSON.parse(cached)
      }
    }
  }
})
