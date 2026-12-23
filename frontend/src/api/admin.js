import request from '@/utils/request'

export function getUserPage(params) {
  return request.get('/admin/user/page', { params })
}

export function getUserById(id) {
  return request.get(`/admin/user/${id}`)
}

export function updateUser(data) {
  return request.put('/admin/user/update', data)
}

export function toggleUserStatus(id) {
  return request.put(`/admin/user/status/${id}`)
}

export function deleteUser(id) {
  return request.delete(`/admin/user/${id}`)
}

export function getAdminLeavePage(params) {
  return request.get('/admin/leave/page', { params })
}

export function getAdminLeaveDetail(id) {
  return request.get(`/admin/leave/${id}`)
}

export function reviewLeave(leaveId, data) {
  return request.post(`/admin/leave/review/${leaveId}`, data)
}

export function getAdminLeaveStats() {
  return request.get('/admin/leave/stats')
}
