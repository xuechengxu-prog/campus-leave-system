import request from '@/utils/request'

export function getNotifications(limit = 50) {
  return request.get('/notification/list', { params: { limit } })
}

export function getUnreadCount() {
  return request.get('/notification/unread-count')
}

export function markNotificationRead(id) {
  return request.post(`/notification/${id}/read`)
}

export function markAllNotificationsRead() {
  return request.post('/notification/read-all')
}
