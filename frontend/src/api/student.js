import request from './request'

export function getStudentList(params) {
  return request.get('/students', { params })
}

export function getStudentDetail(id) {
  return request.get(`/students/${id}`)
}

export function importStudents(students) {
  return request.post('/students/import', students)
}

export function deleteStudent(id) {
  return request.delete(`/students/${id}`)
}
