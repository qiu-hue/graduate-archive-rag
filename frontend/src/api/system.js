import request from './request'

export function getUsers(params) {
  return request.get('/system/users', { params })
}

export function createUser(data) {
  return request.post('/system/users', data)
}

export function updateUserStatus(id, status) {
  return request.put(`/system/users/${id}/status`, { status })
}

export function resetPassword(id) {
  return request.post(`/system/users/${id}/reset-password`)
}

export function getRoles() {
  return request.get('/system/roles')
}

export function getLogs(params) {
  return request.get('/system/logs', { params })
}
