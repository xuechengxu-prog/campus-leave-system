<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '@/stores/auth'
import { getLeavePage, getLeaveStats } from '@/api/student'
import { getAdminLeavePage, getAdminLeaveStats } from '@/api/admin'
import { formatRange } from '@/utils/format'

const authStore = useAuthStore()
const router = useRouter()

const isAdmin = computed(() => authStore.isAdmin)
const stats = ref({ total: 0, pending: 0, waitHuman: 0, passed: 0, rejected: 0, needMaterial: 0, today: 0, totalDays: 0 })
const recent = ref([])
const loading = ref(true)

const statItems = computed(() => {
  if (isAdmin.value) {
    return [
      { label: '请假总数', value: stats.value.total, desc: '全部学生请假单' },
      { label: '待处理', value: stats.value.pending, desc: 'AI 预检与待审核' },
      { label: '待人工审核', value: stats.value.waitHuman, desc: '需辅导员处理' },
      { label: '今日提交', value: stats.value.today, desc: '今日新增' }
    ]
  }
  return [
    { label: '累计请假', value: stats.value.total, desc: '全部提交记录' },
    { label: '处理中', value: stats.value.pending, desc: 'AI 预检与审核中' },
    { label: '已通过', value: stats.value.passed, desc: '审核通过' },
    { label: '累计天数', value: stats.value.totalDays, desc: '请假时长合计' }
  ]
})

const quickActions = computed(() => {
  if (isAdmin.value) {
    return [
      { index: '01', label: '请假审核', desc: '查看 AI 预检结果并人工审核', path: '/admin/leaves' },
      { index: '02', label: '制度知识库', desc: '上传校规制度，支撑 RAG 检索', path: '/admin/knowledge' },
      { index: '03', label: '用户管理', desc: '维护账号与角色权限', path: '/admin/users' }
    ]
  }
  return [
    { index: '01', label: '发起请假', desc: '填写请假类型、时间与事由', path: '/student/leave/create' },
    { index: '02', label: '我的请假', desc: '查看全部请假记录与 AI 预检进度', path: '/student/leave/list' }
  ]
})

onMounted(async () => {
  try {
    if (isAdmin.value) {
      stats.value = await getAdminLeaveStats()
      const data = await getAdminLeavePage({ pageNum: 1, pageSize: 3 })
      recent.value = data.list || []
    } else {
      stats.value = await getLeaveStats()
      const data = await getLeavePage({ pageNum: 1, pageSize: 3 })
      recent.value = data.list || []
    }
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
})

function statusClass(status) {
  return {
    WAIT_AI: 'badge-default',
    AI_RUNNING: 'badge-info',
    NEED_MATERIAL: 'badge-warning',
    WAIT_HUMAN: 'badge-warning',
    PASS: 'badge-success',
    ON_LEAVE: 'badge-success',
    REJECT: 'badge-danger'
  }[status] || 'badge-default'
}

function statusText(status) {
  return {
    WAIT_AI: '待AI处理',
    AI_RUNNING: 'AI处理中',
    NEED_MATERIAL: '需补材料',
    WAIT_HUMAN: '待人工审核',
    PASS: '审核通过',
    ON_LEAVE: '请假中',
    REJECT: '已驳回'
  }[status] || status
}

function formatDate(date) {
  if (!date) return '-'
  return new Date(date).toLocaleDateString('zh-CN')
}

function goDetail(item) {
  router.push(isAdmin.value ? `/admin/leaves/${item.id}` : `/student/leave/${item.id}`)
}
</script>

<template>
  <div class="page-container fade-in">
    <header class="page-header">
      <span class="index-mark">01 — OVERVIEW</span>
      <h1 class="page-title">{{ isAdmin ? '请假管理概览' : '学生请假概览' }}</h1>
      <p class="page-subtitle">
        欢迎回来，{{ authStore.userName }}。{{ isAdmin ? '这里汇总全校学生请假与审核情况。' : '这里记录您的每一次请假申请与审核结果。' }}
      </p>
    </header>

    <section class="stats-grid">
      <div v-for="(stat, idx) in statItems" :key="stat.label" class="stat-item">
        <span class="stat-index">0{{ idx + 1 }}</span>
        <div class="stat-value">{{ loading ? '—' : stat.value }}</div>
        <div class="stat-label">{{ stat.label }}</div>
        <div class="stat-desc">{{ stat.desc }}</div>
      </div>
    </section>

    <hr class="rule" />

    <section class="dashboard-row">
      <div class="card quick-card">
        <div class="card-header">
          <h3>快捷入口</h3>
          <span class="index-mark">02 — ACTIONS</span>
        </div>
        <div class="quick-actions">
          <div
            v-for="action in quickActions"
            :key="action.path"
            class="quick-action"
            @click="router.push(action.path)"
          >
            <span class="quick-index">{{ action.index }}</span>
            <div class="quick-body">
              <div class="quick-label">{{ action.label }}</div>
              <div class="quick-desc">{{ action.desc }}</div>
            </div>
            <span class="quick-arrow">→</span>
          </div>
        </div>
      </div>

      <div class="card recent-card">
        <div class="card-header">
          <h3>最近请假</h3>
          <span class="index-mark">03 — RECENT</span>
        </div>
        <div v-if="loading" class="empty-state">加载中...</div>
        <div v-else-if="recent.length === 0" class="empty-state">
          <div class="empty-state-icon">◇</div>
          <div>暂无请假记录</div>
        </div>
        <div v-else class="recent-list">
          <div
            v-for="item in recent"
            :key="item.id"
            class="recent-item"
            @click="goDetail(item)"
          >
            <div class="recent-info">
              <div class="recent-title">{{ item.leaveType }} · {{ item.reason }}</div>
              <div class="recent-meta">
                {{ formatRange(item.startTime, item.endTime) }}
                <template v-if="isAdmin && item.studentName"> · {{ item.studentName }}</template>
                · {{ formatDate(item.createTime) }}
              </div>
            </div>
            <span :class="['badge', statusClass(item.status)]">{{ statusText(item.status) }}</span>
          </div>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.stats-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 28px;
  align-items: stretch;
}

/* 倾斜碎面统计块：装饰块倾斜，文字保持直立 */
.stat-item {
  position: relative;
  isolation: isolate;
  min-width: 0;
  padding: 26px 20px 24px;
}

.stat-item::before {
  content: '';
  position: absolute;
  inset: 0;
  z-index: -1;
  background: var(--surface-card);
  border: 2px solid var(--umber);
  border-radius: 4px;
  clip-path: polygon(0 0, 100% 0, 100% calc(100% - 18px), calc(100% - 18px) 100%, 0 100%);
  transform: rotate(-1.5deg);
}

.stat-item::after {
  content: '';
  position: absolute;
  top: -7px;
  left: 4px;
  width: 42px;
  height: 7px;
  background: var(--ochre);
  transform: skewX(-24deg);
}

.stat-item:nth-child(1)::before {
  transform: rotate(-3deg);
}

.stat-item:nth-child(2)::before {
  transform: rotate(1.5deg);
}

.stat-item:nth-child(4)::before {
  transform: rotate(2deg);
}

.stat-item:nth-child(2)::after {
  background: var(--slate);
}

.stat-item:nth-child(3)::after {
  background: var(--brick);
}

.stat-item:nth-child(4)::after {
  background: var(--moss);
}

.stat-index {
  align-self: flex-start;
  display: inline-block;
  font-family: var(--font-display);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.06em;
  color: var(--cream);
  background: var(--umber);
  padding: 2px 6px;
  clip-path: polygon(0 0, calc(100% - 6px) 0, 100% 6px, 100% 100%, 0 100%);
}

.stat-value {
  font-family: var(--font-display);
  font-size: 56px;
  font-weight: 900;
  font-variant-numeric: lining-nums tabular-nums;
  line-height: 1;
  letter-spacing: -0.02em;
  color: var(--umber);
  margin: 16px 0 6px;
}

.stat-label {
  font-family: var(--font-display);
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--umber);
}

.stat-desc {
  font-size: 13px;
  color: var(--ochre);
  margin-top: 6px;
  letter-spacing: 0.01em;
}

.dashboard-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(0, 1fr);
  gap: 28px;
}

.quick-actions {
  display: flex;
  flex-direction: column;
}

.quick-action {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 18px 8px;
  border-bottom: 2px solid var(--line-faint);
  cursor: pointer;
  transition: background-color 150ms linear, color 150ms linear;
}

.quick-action:last-child {
  border-bottom: 0;
}

.quick-action:hover {
  background: var(--wash);
}

.quick-index {
  font-family: var(--font-display);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: var(--cream);
  background: var(--umber);
  padding: 3px 6px;
  min-width: 26px;
  text-align: center;
  clip-path: polygon(0 0, calc(100% - 6px) 0, 100% 6px, 100% 100%, 0 100%);
}

.quick-body {
  flex: 1;
  min-width: 0;
}

.quick-label {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.02em;
  color: var(--umber);
}

.quick-desc {
  font-size: 13px;
  color: var(--ochre);
  margin-top: 4px;
}

.quick-arrow {
  font-size: 18px;
  font-weight: 900;
  color: var(--umber);
  transition: transform 150ms linear, color 150ms linear;
}

.quick-action:hover .quick-arrow {
  transform: translateX(6px);
  color: var(--brick);
}

.recent-list {
  display: flex;
  flex-direction: column;
}

.recent-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 16px 0;
  border-bottom: 2px solid var(--line-faint);
  cursor: pointer;
  transition: background-color 150ms linear;
}

.recent-item:last-child {
  border-bottom: 0;
}

.recent-item:hover {
  background: var(--wash);
}

.recent-info {
  min-width: 0;
}

.recent-title {
  font-size: 15px;
  font-weight: 700;
  color: var(--umber);
  letter-spacing: 0.01em;
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.recent-meta {
  font-size: 12px;
  color: var(--ochre);
  letter-spacing: 0.01em;
  line-height: 1.55;
}

@media (max-width: 1024px) {
  .stats-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 24px;
  }

  .dashboard-row {
    grid-template-columns: minmax(0, 1fr);
  }
}

@media (max-width: 640px) {
  .stats-grid {
    grid-template-columns: 1fr;
    gap: 20px;
  }

  .stat-item {
    padding: 22px 18px 20px;
  }

  .stat-value {
    font-size: 44px;
  }
}
</style>
