import request from './request'

export function getResumeProfile() {
  return request.get('/resume/profile')
}

export function uploadResumeAvatar(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/resume/avatar', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function getResumeAvatar() {
  return request.get('/resume/avatar', { responseType: 'blob' })
}

export function downloadResume() {
  return request.get('/resume/download', { responseType: 'blob' })
}
