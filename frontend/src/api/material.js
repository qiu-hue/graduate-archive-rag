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
