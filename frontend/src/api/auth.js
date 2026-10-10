import request from './request'

export function login(username, password) {
  return request.post('/auth/login', { username, password })
}

export function register(payload) {
  return request.post('/auth/register', payload)
}

export function logout() {
  return request.post('/auth/logout')
}

export function changePassword(oldPassword, newPassword) {
  return request.post('/auth/change-password', { oldPassword, newPassword })
}
