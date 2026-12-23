import request from '@/utils/request'

export function createLeave(data) {
  return request.post('/student/leave', data)
}

export function getLeavePage(params) {
  return request.get('/student/leave/page', { params })
}

export function getLeaveById(id) {
  return request.get(`/student/leave/${id}`)
}

export function getLeaveStats() {
  return request.get('/student/leave/stats')
}
