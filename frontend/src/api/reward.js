import request from './request'

export function getRewardList(params) {
  return request.get('/rewards', { params })
}

export function createReward(data) {
  return request.post('/rewards', data)
}

export function updateReward(id, data) {
  return request.put(`/rewards/${id}`, data)
}

export function deleteReward(id) {
  return request.delete(`/rewards/${id}`)
}
