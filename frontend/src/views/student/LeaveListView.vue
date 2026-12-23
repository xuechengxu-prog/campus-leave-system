<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { getLeavePage } from '@/api/student'
import { formatDateTime, formatRange } from '@/utils/format'

const router = useRouter()

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)

onMounted(fetchData)

async function fetchData() {
  loading.value = true
  try {
    const data = await getLeavePage({ pageNum: pageNum.value, pageSize: pageSize.value })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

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
    NEED_MATERIAL: '需要补材料',
    WAIT_HUMAN: '待人工审核',
    PASS: '审核通过',
    ON_LEAVE: '请假中',
    REJECT: '已驳回'
  }[status] || status
}

const totalPages = computed(() => Math.ceil(total.value / pageSize.value) || 1)

function changePage(p) {
  if (p < 1 || p > totalPages.value) return
  pageNum.value = p
  fetchData()
}
</script>

<template>
  <div class="page-container fade-in">
    <header class="page-header page-header-row">
      <div>
        <span class="index-mark">03 — MY REQUESTS</span>
        <h1 class="page-title">我的请假</h1>
        <p class="page-subtitle">共 {{ total }} 条请假记录，按提交时间倒序排列。</p>
      </div>
      <button class="btn btn-primary" @click="router.push('/student/leave/create')">发起请假</button>
    </header>

    <div class="card">
      <div v-if="loading && list.length === 0" class="empty-state">加载中...</div>
      <div v-else-if="list.length === 0" class="empty-state">
        <div class="empty-state-icon">◇</div>
        <div>暂无请假记录</div>
      </div>
      <div v-else class="table-container">
        <table>
          <thead>
            <tr>
              <th>编号</th>
              <th>请假类型</th>
              <th>请假时间</th>
              <th>时长</th>
              <th>状态</th>
              <th>提交时间</th>
              <th>操作</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="item in list" :key="item.id">
              <td class="mono">#{{ String(item.id).padStart(4, '0') }}</td>
              <td>{{ item.leaveType }}</td>
              <td class="time-cell">{{ formatRange(item.startTime, item.endTime) }}</td>
              <td>{{ item.days }} 天</td>
              <td>
                <span :class="['badge', statusClass(item.status)]">{{ statusText(item.status) }}</span>
              </td>
              <td class="muted">{{ formatDateTime(item.createTime) }}</td>
              <td>
                <button class="btn btn-sm btn-secondary" @click="router.push(`/student/leave/${item.id}`)">
                  查看
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <div v-if="totalPages > 1" class="pagination">
        <button :disabled="pageNum === 1" @click="changePage(pageNum - 1)">‹</button>
        <button
          v-for="p in totalPages"
          :key="p"
          :class="{ active: p === pageNum }"
          @click="changePage(p)"
        >
          {{ p }}
        </button>
        <button :disabled="pageNum === totalPages" @click="changePage(pageNum + 1)">›</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.mono {
  font-family: var(--font-display);
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.02em;
  color: var(--ochre);
}

.time-cell {
  font-size: 14px;
  white-space: nowrap;
}

.muted {
  font-size: 13px;
  color: var(--ochre);
  white-space: nowrap;
}
</style>
