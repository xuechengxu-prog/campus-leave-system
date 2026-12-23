<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

defineProps({
  open: { type: Boolean, default: false }
})
const emit = defineEmits(['close'])

const isActive = (path) => route.path === path || route.path.startsWith(path + '/')

const studentMenus = [
  { path: '/dashboard', index: '01', label: '首页概览' },
  { path: '/student/leave/create', index: '02', label: '发起请假' },
  { path: '/student/leave/list', index: '03', label: '我的请假' },
  { path: '/profile', index: '04', label: '个人中心' }
]

const adminMenus = [
  { path: '/dashboard', index: '01', label: '首页概览' },
  { path: '/admin/leaves', index: '02', label: '请假审核' },
  { path: '/admin/knowledge', index: '03', label: '制度知识库' },
  { path: '/admin/users', index: '04', label: '用户管理' },
  { path: '/profile', index: '05', label: '个人中心' }
]

const headTeacherMenus = [
  { path: '/dashboard', index: '01', label: '首页概览' },
  { path: '/head/leaves', index: '02', label: '本班请假' },
  { path: '/head/students', index: '03', label: '本班学生' },
  { path: '/head/courses', index: '04', label: '班级课表' },
  { path: '/notifications', index: '05', label: '消息通知' },
  { path: '/profile', index: '06', label: '个人中心' }
]

const courseTeacherMenus = [
  { path: '/dashboard', index: '01', label: '首页概览' },
  { path: '/teacher/courses', index: '02', label: '我的课程' },
  { path: '/teacher/leaves', index: '03', label: '请假学生' },
  { path: '/notifications', index: '04', label: '消息通知' },
  { path: '/profile', index: '05', label: '个人中心' }
]

const menus = computed(() => {
  if (authStore.isAdmin) return adminMenus
  if (authStore.isHeadTeacher) return headTeacherMenus
  if (authStore.isCourseTeacher) return courseTeacherMenus
  return studentMenus
})

function navigate(path) {
  router.push(path)
  emit('close')
}

function logout() {
  authStore.logout()
  router.push('/login')
}
</script>

<template>
  <aside :class="['sidebar', { open }]">
    <div class="sidebar-brand" @click="navigate('/dashboard')">
      <div class="brand-mark">假</div>
      <div class="brand-text">
        <div class="brand-title">校园学生请假管理</div>
        <div class="brand-sub">CAMPUS LEAVE · 2026</div>
      </div>
    </div>

    <nav class="sidebar-nav">
      <div
        v-for="menu in menus"
        :key="menu.path"
        class="nav-item"
        :class="{ active: isActive(menu.path) }"
        @click="navigate(menu.path)"
      >
        <span class="nav-index">{{ menu.index }}</span>
        <span class="nav-label">{{ menu.label }}</span>
      </div>
    </nav>

    <div class="sidebar-footer">
      <div class="user-mini">
        <div class="user-avatar">{{ authStore.userName?.[0] || 'U' }}</div>
        <div class="user-info">
          <div class="user-name">{{ authStore.userName || '用户' }}</div>
          <div class="user-role">{{ authStore.roleLabel }}</div>
        </div>
      </div>
      <button class="logout-btn" @click="logout">退出登录</button>
    </div>
  </aside>
</template>

<style scoped>
.sidebar {
  width: var(--sidebar-width);
  height: 100vh;
  background: var(--cream);
  border-right: 2px solid var(--umber);
  display: flex;
  flex-direction: column;
  position: fixed;
  left: 0;
  top: 0;
  z-index: 100;
  padding: 28px 22px 24px;
}

/* 侧边栏碎面装饰 */
.sidebar::before {
  content: '';
  position: absolute;
  top: 0;
  left: 0;
  width: 96px;
  height: 8px;
  background: var(--umber);
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 0 22px;
  border-bottom: 2px solid var(--umber);
  margin-bottom: 20px;
  cursor: pointer;
}

.brand-mark {
  width: 44px;
  height: 44px;
  border: 2px solid var(--umber);
  background: var(--umber);
  box-shadow: 4px 4px 0 var(--ochre);
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-display);
  font-size: 20px;
  font-weight: 900;
  color: var(--cream);
  flex-shrink: 0;
  clip-path: polygon(0 0, calc(100% - 10px) 0, 100% 10px, 100% 100%, 0 100%);
}

.brand-title {
  font-size: 14px;
  font-weight: 700;
  color: var(--umber);
  letter-spacing: 0.02em;
  line-height: 1.4;
}

.brand-sub {
  font-family: var(--font-display);
  font-size: 10px;
  font-weight: 700;
  color: var(--ochre);
  margin-top: 4px;
  letter-spacing: 0.06em;
  text-transform: uppercase;
}

.sidebar-nav {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.nav-item {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 10px;
  border-bottom: 2px solid var(--line-faint);
  cursor: pointer;
  color: var(--ochre);
  font-family: var(--font-display);
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  transition: color 150ms linear, border-color 150ms linear;
}

.nav-item > * {
  position: relative;
  z-index: 1;
}

/* 倾斜色块：作为激活态底，文字保持直立 */
.nav-item::before {
  content: '';
  position: absolute;
  inset: 0;
  background: transparent;
  transform: skewX(-3deg);
  transition: background-color 150ms linear;
}

.nav-item:hover {
  color: var(--umber);
}

.nav-item:hover::before {
  background: var(--wash);
}

.nav-item.active {
  color: var(--cream);
  border-bottom-color: var(--umber);
}

.nav-item.active::before {
  background: var(--umber);
}

.nav-index {
  font-family: var(--font-display);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: var(--ochre);
  min-width: 22px;
}

.nav-item.active .nav-index {
  color: var(--cream);
  opacity: 0.85;
}

.sidebar-footer {
  padding-top: 20px;
  border-top: 2px solid var(--umber);
}

.user-mini {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}

.user-avatar {
  width: 38px;
  height: 38px;
  border: 2px solid var(--umber);
  background: var(--surface-card);
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-display);
  font-size: 16px;
  font-weight: 900;
  color: var(--umber);
  flex-shrink: 0;
  clip-path: polygon(0 0, calc(100% - 9px) 0, 100% 9px, 100% 100%, 0 100%);
}

.user-name {
  font-size: 14px;
  font-weight: 700;
  color: var(--umber);
  letter-spacing: 0.01em;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.user-role {
  font-family: var(--font-display);
  font-size: 10px;
  font-weight: 700;
  color: var(--ochre);
  margin-top: 3px;
  letter-spacing: 0.06em;
  text-transform: uppercase;
}

.logout-btn {
  width: 100%;
  padding: 11px 0;
  background: transparent;
  border: 2px solid var(--umber);
  color: var(--umber);
  font-family: var(--font-display);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  cursor: pointer;
  clip-path: var(--clip-btn);
  transition: background-color 150ms linear, border-color 150ms linear, color 150ms linear,
    transform 150ms linear;
}

.logout-btn:hover {
  background: var(--brick);
  border-color: var(--brick);
  color: var(--cream);
}

.logout-btn:active {
  transform: translate(2px, 2px);
}

.logout-btn:focus-visible {
  outline: none;
  box-shadow: inset 0 0 0 3px var(--slate);
}

@media (max-width: 768px) {
  .sidebar {
    transform: translateX(-100%);
    transition: transform 150ms linear;
    border-right: 2px solid var(--umber);
    overflow-y: auto;
  }

  .sidebar.open {
    transform: translateX(0);
  }
}
</style>
