import request from './request'

export function getNotifications(params) {
  return request.get('/notifications', { params })
}

export function unreadCount() {
  return request.get('/notifications/unread-count')
}

export function markRead(id) {
  return request.put(`/notifications/${id}/mark-read`)
}

export function markAllRead() {
  return request.put('/notifications/mark-all-read')
}
