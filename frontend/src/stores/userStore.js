import { defineStore } from 'pinia'
import { login as apiLogin, register as apiRegister } from '@/api/auth'
import { TOKEN_KEY } from '@/api/request'
import { ROLE_LABELS, ROLES } from '@/utils/constants'

const USER_KEY = 'archive_user'

function readCachedUser() {
  try {
    return JSON.parse(localStorage.getItem(USER_KEY) || 'null')
  } catch {
    localStorage.removeItem(USER_KEY)
    return null
  }
}

export const useUserStore = defineStore('user', {
  state: () => ({
    token: localStorage.getItem(TOKEN_KEY) || '',
    userInfo: readCachedUser()
  }),

  getters: {
    isLoggedIn: state => !!state.token,
    role: state => state.userInfo?.roleCode,
    roleLabel: state => ROLE_LABELS[state.userInfo?.roleCode] || '',
    isAdmin: state => state.userInfo?.roleCode === ROLES.ADMIN,
    isCounselor: state => state.userInfo?.roleCode === ROLES.COUNSELOR,
    isReviewer: state => state.userInfo?.roleCode === ROLES.REVIEWER,
    isArchivist: state => state.userInfo?.roleCode === ROLES.ARCHIVIST,
    isStudent: state => state.userInfo?.roleCode === ROLES.STUDENT,
    hasRole: state => role => state.userInfo?.roleCode === role,
    hasAnyRole: state => roles => roles.includes(state.userInfo?.roleCode)
  },

  actions: {
    async login(username, password) {
      const res = await apiLogin(username, password)
      if (res.code === 200) {
        this.token = res.data.token
        this.userInfo = res.data.userInfo
        localStorage.setItem(TOKEN_KEY, res.data.token)
        localStorage.setItem(USER_KEY, JSON.stringify(res.data.userInfo))
      }
      return res
    },

    async register(payload) {
      const res = await apiRegister(payload)
      if (res.code === 200) {
        this.token = res.data.token
        this.userInfo = res.data.userInfo
        localStorage.setItem(TOKEN_KEY, res.data.token)
        localStorage.setItem(USER_KEY, JSON.stringify(res.data.userInfo))
      }
      return res
    },

    logout() {
      this.token = ''
      this.userInfo = null
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
    },

    async fetchUserInfo() {
      if (this.token && !this.userInfo) {
        this.userInfo = readCachedUser()
      }
    }
  }
})
