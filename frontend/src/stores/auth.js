import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login, register, loginBySms } from '@/api/auth'
import { getUserInfo } from '@/api/user'

export const useAuthStore = defineStore('auth', () => {
  const token = ref(localStorage.getItem('token') || '')
  const user = ref(null)
  let initPromise = null

  const isLoggedIn = computed(() => !!token.value)
  const isAdmin = computed(() => user.value?.role === 'admin')
  const isHeadTeacher = computed(() => user.value?.role === 'head_teacher')
  const isCourseTeacher = computed(() => user.value?.role === 'course_teacher')
  const roleLabel = computed(() => {
    const map = {
      admin: '管理员 · ADMIN',
      student: '学生 · STUDENT',
      head_teacher: '班主任 · HEAD TEACHER',
      course_teacher: '任课老师 · TEACHER'
    }
    return map[user.value?.role] || '用户'
  })
  const userName = computed(() => user.value?.realName || user.value?.username || '')

  async function doLogin(credentials) {
    const data = await login(credentials)
    token.value = data.token
    localStorage.setItem('token', data.token)
    user.value = {
      id: data.userId,
      role: data.role,
      realName: data.realName
    }
    await fetchUserInfo()
    return data
  }

  async function doRegister(data) {
    return await register(data)
  }

  async function doLoginBySms(payload) {
    const data = await loginBySms(payload)
    token.value = data.token
    localStorage.setItem('token', data.token)
    user.value = {
      id: data.userId,
      role: data.role,
      realName: data.realName
    }
    await fetchUserInfo()
    return data
  }

  async function fetchUserInfo() {
    try {
      const data = await getUserInfo()
      user.value = data
      return data
    } catch (e) {
      logout()
      throw e
    }
  }

  function logout() {
    token.value = ''
    user.value = null
    localStorage.removeItem('token')
  }

  function initAuth() {
    if (!initPromise && token.value) {
      initPromise = fetchUserInfo().catch(() => {
        logout()
      })
    }
    return initPromise || Promise.resolve()
  }

  return {
    token,
    user,
    isLoggedIn,
    isAdmin,
    isHeadTeacher,
    isCourseTeacher,
    roleLabel,
    userName,
    doLogin,
    doLoginBySms,
    doRegister,
    fetchUserInfo,
    logout,
    initAuth
  }
})
