import request from '@/utils/request'

export function getMyClass() {
  return request.get('/head/class')
}

export function getHeadStudents() {
  return request.get('/head/students')
}

export function getHeadLeaves(params) {
  return request.get('/head/leaves', { params })
}

export function getHeadCourses() {
  return request.get('/head/courses')
}

export function importCourses(file) {
  const form = new FormData()
  form.append('file', file)
  return request.post('/head/course/import', form, {
    headers: { 'Content-Type': 'multipart/form-data' }
  })
}

export function deleteCourse(id) {
  return request.delete(`/head/course/${id}`)
}
