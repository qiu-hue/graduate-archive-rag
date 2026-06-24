import axios from 'axios'

const TOKEN_KEY = 'archive_token'
const USER_KEY = 'archive_user'

const request = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' }
})

request.interceptors.request.use(
  config => {
    const token = localStorage.getItem(TOKEN_KEY)
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  error => Promise.reject(error)
)

request.interceptors.response.use(
  res => res.data,
  error => {
    const status = error.response?.status
    const message = error.response?.data?.message
    const shouldRelogin = status === 401 || (status === 403 && (!message || message === 'Forbidden'))
    if (shouldRelogin) {
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      if (window.location.pathname !== '/login') {
        window.location.href = '/login'
      }
    }
    return Promise.reject(error)
  }
)

export { TOKEN_KEY }
export default request
