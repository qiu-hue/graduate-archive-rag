import request from './request'

export function getKnowledgeDocuments(params) {
  return request.get('/system/knowledge', { params })
}

export function uploadKnowledgeDocument(formData) {
  return request.post('/system/knowledge', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    timeout: 60000
  })
}

export function updateKnowledgeDocument(id, data) {
  return request.put(`/system/knowledge/${id}`, data)
}

export function updateKnowledgeDocumentStatus(id, enabled) {
  return request.put(`/system/knowledge/${id}/status`, { enabled })
}

export function reindexKnowledgeDocuments() {
  return request.post('/system/knowledge/reindex', null, { timeout: 60000 })
}

export function downloadKnowledgeDocument(id) {
  return request.get(`/system/knowledge/${id}/file`, {
    responseType: 'blob',
    timeout: 60000
  })
}
