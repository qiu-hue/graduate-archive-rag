import request from './request'

export function getMaterialList(params) {
  return request.get('/materials', { params })
}

export function getMaterialDetail(id) {
  return request.get(`/materials/${id}`)
}

export function reviewMaterial(id, action, comment) {
  return request.put(`/materials/${id}/review`, { action, comment })
}

export function batchReviewMaterials(ids, action, comment) {
  return request.put('/materials/batch-review', { ids, action, comment })
}

export function uploadMaterial(formData) {
  return request.post('/materials/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function deleteMaterial(id) {
  return request.delete(`/materials/${id}`)
}

export function downloadMaterial(id, preview = false) {
  return request.get(`/materials/${id}/download`, { params: { preview }, responseType: 'blob' })
}

export function batchUploadMaterials(formData) {
  return request.post('/materials/batch-upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}
