import request from './request'

export function getTransferList(params) {
  return request.get('/transfer', { params })
}

export function getTransferDetail(id) {
  return request.get(`/transfer/${id}`)
}

export function applyTransfer(data) {
  if (data instanceof FormData) {
    return request.post('/transfer/apply', data, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
  }
  return request.post('/transfer/apply', data)
}

export function reviewTransfer(id, action) {
  return request.put(`/transfer/${id}/review`, { action })
}

export function organizeTransfer(id) {
  return request.put(`/transfer/${id}/organize`)
}

export function shipTransfer(id, company, expressNo) {
  return request.put(`/transfer/${id}/ship`, { company, expressNo })
}

export function confirmReceive(id) {
  return request.post(`/transfer/${id}/confirm-receive`)
}

export function printLetter(id) {
  return request.get(`/transfer/${id}/print-letter`)
}

export function downloadTransferProof(id) {
  return request.get(`/transfer/${id}/proof`, { responseType: 'blob' })
}
