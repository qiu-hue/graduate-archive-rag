import request from './request'

export function getGradeList(params) {
  return request.get('/grades', { params })
}

export function batchImportGrades(grades) {
  return request.post('/grades/import', grades)
}

export function deleteGrade(id) {
  return request.delete(`/grades/${id}`)
}
