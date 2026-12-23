import request from '@/utils/request'

export function getAgentLogs(leaveId) {
  return request.get(`/sse/logs/${leaveId}`)
}

export function createSseConnection(leaveId, token) {
  return new EventSource(`/api/v1/sse/agent/${leaveId}?token=${encodeURIComponent(token)}`)
}

export function retryAi(leaveId) {
  return request.post(`/student/leave/retry/${leaveId}`)
}

export function getKnowledgeList() {
  return request.get('/admin/knowledge/list')
}

export function uploadKnowledgeDoc(file) {
  const formData = new FormData()
  formData.append('file', file)
  return request.post('/admin/knowledge/upload', formData, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function deleteKnowledgeDoc(docId) {
  return request.delete(`/admin/knowledge/${docId}`)
}
