import { createRouter, createWebHistory } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/login',
      name: 'Login',
      component: () => import('@/views/LoginView.vue'),
      meta: { public: true }
    },
    {
      path: '/register',
      name: 'Register',
      component: () => import('@/views/RegisterView.vue'),
      meta: { public: true }
    },
    {
      path: '/forgot-password',
      name: 'ForgotPassword',
      component: () => import('@/views/ForgotPasswordView.vue'),
      meta: { public: true }
    },
    {
      path: '/',
      name: 'Layout',
      component: () => import('@/views/LayoutView.vue'),
      redirect: '/dashboard',
      children: [
        {
          path: 'dashboard',
          name: 'Dashboard',
          component: () => import('@/views/DashboardView.vue')
        },
        {
          path: 'profile',
          name: 'Profile',
          component: () => import('@/views/ProfileView.vue')
        },
        {
          path: 'student/leave/create',
          name: 'LeaveCreate',
          component: () => import('@/views/student/LeaveCreateView.vue')
        },
        {
          path: 'student/leave/list',
          name: 'LeaveList',
          component: () => import('@/views/student/LeaveListView.vue')
        },
        {
          path: 'student/leave/:id',
          name: 'LeaveDetail',
          component: () => import('@/views/student/LeaveDetailView.vue')
        },
        {
          path: 'admin/users',
          name: 'AdminUsers',
          component: () => import('@/views/admin/UserListView.vue'),
          meta: { admin: true }
        },
        {
          path: 'admin/leaves',
          name: 'AdminLeaves',
          component: () => import('@/views/admin/LeaveListView.vue'),
          meta: { admin: true }
        },
        {
          path: 'admin/knowledge',
          name: 'AdminKnowledge',
          component: () => import('@/views/admin/KnowledgeView.vue'),
          meta: { admin: true }
        },
        {
          path: 'admin/leaves/:id',
          name: 'AdminLeaveReview',
          component: () => import('@/views/admin/LeaveReviewView.vue'),
          meta: { admin: true }
        },
        {
          path: 'head/leaves',
          name: 'HeadLeaves',
          component: () => import('@/views/head/HeadLeaveListView.vue'),
          meta: { role: 'head_teacher' }
        },
        {
          path: 'head/students',
          name: 'HeadStudents',
          component: () => import('@/views/head/HeadStudentListView.vue'),
          meta: { role: 'head_teacher' }
        },
        {
          path: 'head/courses',
          name: 'HeadCourses',
          component: () => import('@/views/head/HeadCourseView.vue'),
          meta: { role: 'head_teacher' }
        },
        {
          path: 'teacher/courses',
          name: 'TeacherCourses',
          component: () => import('@/views/teacher/TeacherCourseView.vue'),
          meta: { role: 'course_teacher' }
        },
        {
          path: 'teacher/leaves',
          name: 'TeacherLeaves',
          component: () => import('@/views/teacher/TeacherLeaveListView.vue'),
          meta: { role: 'course_teacher' }
        },
        {
          path: 'notifications',
          name: 'Notifications',
          component: () => import('@/views/NotificationView.vue')
        }
      ]
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/'
    }
  ]
})

router.beforeEach(async (to, from, next) => {
  const authStore = useAuthStore()

  if (!to.meta.public && !authStore.isLoggedIn) {
    next('/login')
    return
  }

  if (authStore.isLoggedIn) {
    await authStore.initAuth()
  }

  if (to.meta.admin && !authStore.isAdmin) {
    next('/')
    return
  }

  if (to.meta.role && authStore.user?.role !== to.meta.role) {
    next('/')
    return
  }

  if (to.path === '/dashboard' && authStore.isHeadTeacher) {
    next('/head/leaves')
    return
  }

  if (to.path === '/dashboard' && authStore.isCourseTeacher) {
    next('/teacher/courses')
    return
  }

  next()
})

export default router
