<script setup>
import { onMounted, ref } from 'vue'
import {
  getNotifications,
  markAllNotificationsRead,
  markNotificationRead
} from '@/api/notification'

const list = ref([])
const loading = ref(false)

onMounted(fetchData)

async function fetchData() {
  loading.value = true
  try {
    list.value = await getNotifications(100)
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

async function handleRead(item) {
  if (item.isRead === 1) return
  try {
    await markNotificationRead(item.id)
    item.isRead = 1
  } catch (e) {
    console.error(e)
  }
}

async function handleReadAll() {
  try {
    await markAllNotificationsRead()
    list.value = list.value.map((item) => ({ ...item, isRead: 1 }))
  } catch (e) {
    console.error(e)
  }
}
</script>

<template>
  <div class="page-container fade-in">
    <header class="page-header">
      <span class="index-mark">MESSAGE — CENTER</span>
      <h1 class="page-title">消息通知</h1>
      <p class="page-subtitle">学生请假审批通过后，班主任与相关任课老师会在此收到提醒</p>
    </header>

    <div class="toolbar">
      <button class="btn btn-secondary btn-sm" @click="handleReadAll">全部标为已读</button>
    </div>

    <div v-if="!loading && !list.length" class="card empty-state">暂无通知</div>

    <div class="notice-list">
      <article
        v-for="item in list"
        :key="item.id"
        :class="['card', 'notice-item', { unread: item.isRead === 0 }]"
        @click="handleRead(item)"
      >
        <div class="notice-head">
          <span class="notice-title">{{ item.title }}</span>
          <span v-if="item.isRead === 0" class="unread-dot">未读</span>
        </div>
        <p class="notice-content">{{ item.content }}</p>
        <div class="notice-time">{{ item.createTime }}</div>
      </article>
    </div>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 20px;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.notice-item {
  cursor: pointer;
  border-left: 4px solid transparent;
  transition: border-color 150ms linear, background-color 150ms linear;
}

.notice-item.unread {
  border-left-color: var(--brick);
  background: var(--surface-card);
}

.notice-head {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 8px;
}

.notice-title {
  font-family: var(--font-display);
  font-size: 15px;
  font-weight: 700;
  color: var(--umber);
  letter-spacing: 0.02em;
}

.unread-dot {
  font-size: 10px;
  font-weight: 700;
  color: var(--cream);
  background: var(--brick);
  padding: 2px 8px;
  letter-spacing: 0.08em;
}

.notice-content {
  font-size: 13px;
  line-height: 1.9;
  color: var(--umber);
}

.notice-time {
  margin-top: 10px;
  font-size: 11px;
  color: var(--ochre);
  letter-spacing: 0.06em;
}
</style>
