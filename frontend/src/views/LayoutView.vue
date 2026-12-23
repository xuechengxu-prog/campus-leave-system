<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import Sidebar from '@/components/Sidebar.vue'
import { getUnreadCount } from '@/api/notification'

const menuOpen = ref(false)
const router = useRouter()
const unread = ref(0)
let timer = null

onMounted(() => {
  refreshUnread()
  timer = setInterval(refreshUnread, 30000)
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})

async function refreshUnread() {
  try {
    unread.value = await getUnreadCount()
  } catch (e) {
    unread.value = 0
  }
}

function goNotifications() {
  router.push('/notifications')
}
</script>

<template>
  <div class="layout">
    <header class="mobile-bar">
      <div class="mobile-brand">校园学生请假管理</div>
      <button class="mobile-menu" @click="menuOpen = !menuOpen">
        {{ menuOpen ? '关闭' : '菜单' }}
      </button>
    </header>

    <button class="notice-bell" title="消息通知" @click="goNotifications">
      通知<span v-if="unread > 0" class="bell-count">{{ unread }}</span>
    </button>

    <div v-if="menuOpen" class="mobile-mask" @click="menuOpen = false"></div>

    <Sidebar :open="menuOpen" @close="menuOpen = false" />

    <main class="main-content">
      <router-view v-slot="{ Component }">
        <transition name="fade" mode="out-in">
          <component :is="Component" />
        </transition>
      </router-view>
    </main>
  </div>
</template>

<style scoped>
.layout {
  display: flex;
  min-height: 100vh;
  background: transparent;
}

.mobile-bar {
  display: none;
}

.mobile-mask {
  display: none;
}

.main-content {
  flex: 1;
  min-width: 0;
  margin-left: var(--sidebar-width);
  min-height: 100vh;
  position: relative;
  z-index: 1;
}

.notice-bell {
  position: fixed;
  top: 22px;
  right: 28px;
  z-index: 85;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px;
  background: var(--cream);
  border: 2px solid var(--umber);
  color: var(--umber);
  font-family: var(--font-display);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.08em;
  cursor: pointer;
  clip-path: var(--clip-btn);
  transition: background-color 150ms linear, color 150ms linear;
}

.notice-bell:hover {
  background: var(--umber);
  color: var(--cream);
}

.bell-count {
  min-width: 18px;
  height: 18px;
  padding: 0 4px;
  background: var(--brick);
  color: var(--cream);
  font-size: 10px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.fade-enter-active,
.fade-leave-active {
  transition: opacity 150ms linear;
}

.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}

@media (max-width: 768px) {
  .layout {
    flex-direction: column;
  }

  .mobile-bar {
    display: flex;
    align-items: center;
    justify-content: space-between;
    gap: 16px;
    position: sticky;
    top: 0;
    z-index: 90;
    padding: 12px 16px;
    background: var(--cream);
    border-bottom: 2px solid var(--umber);
  }

  .mobile-brand {
    font-family: var(--font-display);
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 0.06em;
    text-transform: uppercase;
    color: var(--umber);
  }

  .mobile-menu {
    background: var(--umber);
    border: 2px solid var(--umber);
    color: var(--cream);
    font-family: var(--font-display);
    font-size: 12px;
    font-weight: 700;
    letter-spacing: 0.06em;
    text-transform: uppercase;
    padding: 8px 14px;
    cursor: pointer;
    clip-path: var(--clip-btn);
    transition: background-color 150ms linear, border-color 150ms linear, transform 150ms linear;
  }

  .mobile-menu:hover {
    background: var(--brick);
    border-color: var(--brick);
  }

  .mobile-menu:active {
    transform: translate(2px, 2px);
  }

  .mobile-menu:focus-visible {
    outline: none;
    box-shadow: inset 0 0 0 3px var(--cream);
  }

  .mobile-mask {
    display: block;
    position: fixed;
    inset: 0;
    background: rgba(92, 64, 51, 0.45);
    z-index: 99;
  }

  .main-content {
    margin-left: 0;
  }

  .notice-bell {
    top: 66px;
    right: 16px;
    padding: 6px 12px;
    font-size: 11px;
  }
}
</style>
