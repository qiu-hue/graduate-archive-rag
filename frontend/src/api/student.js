import request from './request'

export function getStudentList(params) {
  return request.get('/students', { params })
}

export function getStudentDetail(id) {
  return request.get(`/students/${id}`)
}

export function deleteStudent(id) {
  return request.delete(`/students/${id}`)
}
