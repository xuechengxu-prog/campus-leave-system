import request from '@/utils/request'

export function getTeacherCourses() {
  return request.get('/teacher/courses')
}

export function getTeacherLeaves() {
  return request.get('/teacher/leaves')
}
