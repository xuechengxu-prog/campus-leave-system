<script setup>
import { ref, onMounted, computed } from 'vue'
import { getUserInfo } from '@/api/user'

const user = ref(null)
const loading = ref(true)

onMounted(async () => {
  try {
    user.value = await getUserInfo()
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
})

function formatDate(date) {
  if (!date) return '-'
  return new Date(date).toLocaleString('zh-CN')
}

function formatShortDate(date) {
  if (!date) return '-'
  return new Date(date).toLocaleDateString('zh-CN')
}

const isAdmin = computed(() => user.value?.role === 'admin')

const infoGroups = computed(() => [
  {
    index: '01',
    title: '账号信息',
    items: [
      { label: '用户 ID', value: user.value?.id },
      { label: '用户名', value: user.value?.username },
      { label: '角色', value: isAdmin.value ? '管理员' : '学生' },
      {
        label: '账号状态',
        badge: user.value?.status === 1
          ? { text: '正常', class: 'badge-success' }
          : { text: '禁用', class: 'badge-danger' }
      }
    ]
  },
  {
    index: '02',
    title: '联系方式',
    items: [
      { label: '手机号', value: user.value?.phone || '-' },
      { label: '邮箱', value: user.value?.email || '-' },
      { label: '性别', value: user.value?.gender || '-' }
    ]
  },
  {
    index: '03',
    title: '时间记录',
    items: [
      { label: '注册时间', value: formatDate(user.value?.createTime) },
      { label: '更新时间', value: formatDate(user.value?.updateTime) }
    ]
  }
])
</script>

<template>
  <div class="page-container fade-in">
    <header class="page-header">
      <span class="index-mark">04 — PROFILE</span>
      <h1 class="page-title">个人中心</h1>
      <p class="page-subtitle">查看账号资料与联系方式</p>
    </header>

    <div v-if="loading" class="card empty-state">加载中...</div>

    <template v-else-if="user">
      <section class="profile-hero">
        <div class="hero-avatar">{{ user.realName?.[0] || user.username?.[0] || 'U' }}</div>
        <div class="hero-info">
          <h2 class="hero-name">{{ user.realName || user.username }}</h2>
          <div class="hero-meta">
            <span :class="['badge', isAdmin ? 'badge-warning' : 'badge-info']">
              {{ isAdmin ? '管理员' : '学生' }}
            </span>
            <span class="hero-joined">加入于 {{ formatShortDate(user.createTime) }}</span>
          </div>
        </div>
      </section>

      <hr class="rule" />

      <section v-for="group in infoGroups" :key="group.title" class="info-section">
        <div class="section-heading">
          <span class="index-mark">{{ group.index }}</span>
          <h3 class="section-title">{{ group.title }}</h3>
        </div>
        <div class="info-grid">
          <div v-for="item in group.items" :key="item.label" class="info-item">
            <div class="info-label">{{ item.label }}</div>
            <div class="info-value">
              <span v-if="item.badge" :class="['badge', item.badge.class]">{{ item.badge.text }}</span>
              <template v-else>{{ item.value }}</template>
            </div>
          </div>
        </div>
      </section>
    </template>
  </div>
</template>

<style scoped>
.profile-hero {
  display: flex;
  align-items: center;
  gap: 28px;
  padding: 24px 26px;
  max-width: 760px;
  border: 2px solid var(--umber);
  background: var(--surface-card);
  box-shadow: 8px 8px 0 var(--ochre);
}

.hero-avatar {
  width: 92px;
  height: 92px;
  border: 2px solid var(--umber);
  background: var(--umber);
  box-shadow: 5px 5px 0 var(--ochre);
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: var(--font-display);
  font-size: 40px;
  font-weight: 900;
  color: var(--cream);
  flex-shrink: 0;
  clip-path: polygon(0 0, calc(100% - 16px) 0, 100% 16px, 100% 100%, 0 100%);
}

.hero-name {
  font-size: 38px;
  font-weight: 900;
  letter-spacing: -0.01em;
  text-transform: uppercase;
  line-height: 1.1;
  margin-bottom: 12px;
  word-break: break-word;
}

.hero-meta {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}

.hero-joined {
  font-size: 13px;
  color: var(--ochre);
  letter-spacing: 0.01em;
}

.info-section {
  margin-bottom: 44px;
}

.section-heading {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 20px;
}

.section-title {
  font-size: 22px;
  font-weight: 900;
  letter-spacing: -0.01em;
  text-transform: uppercase;
}

.info-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 20px 28px;
}

.info-item {
  border-top: 2px solid var(--umber);
  padding-top: 12px;
  min-width: 0;
}

.info-label {
  font-family: var(--font-display);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.06em;
  color: var(--ochre);
  text-transform: uppercase;
  margin-bottom: 8px;
}

.info-value {
  font-size: 16px;
  font-weight: 700;
  color: var(--umber);
  letter-spacing: 0.01em;
  word-break: break-all;
  min-height: 24px;
}

@media (max-width: 900px) {
  .info-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}

@media (max-width: 640px) {
  .profile-hero {
    flex-direction: column;
    align-items: flex-start;
    gap: 18px;
    padding: 20px;
    box-shadow: 6px 6px 0 var(--ochre);
  }

  .hero-avatar {
    width: 76px;
    height: 76px;
    font-size: 32px;
  }

  .hero-name {
    font-size: 28px;
  }

  .info-grid {
    grid-template-columns: 1fr;
    gap: 18px;
  }
}
</style>
