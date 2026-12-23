import request from '@/utils/request'

export function login(data) {
  return request.post('/auth/login', data)
}

export function register(data) {
  return request.post('/auth/register', data)
}

export function sendResetCode(email) {
  return request.post('/auth/password/code', { email })
}

export function resetPassword(data) {
  return request.post('/auth/password/reset', data)
}

export function sendLoginCode(phone) {
  return request.post('/auth/sms/code', { phone })
}

export function loginBySms(data) {
  return request.post('/auth/login/sms', data)
}
