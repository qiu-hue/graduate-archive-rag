import request from './request'

export function getDashboardSummary() {
  return request.get('/dashboard/summary')
}

export function getDashboardTodos() {
  return request.get('/dashboard/todos')
}

export function getDashboardAnalytics() {
  return request.get('/dashboard/analytics')
}
