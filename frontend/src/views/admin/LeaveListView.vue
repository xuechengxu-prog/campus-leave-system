<script setup>
import { ref, onMounted, computed } from 'vue'
import { useRouter } from 'vue-router'
import { getAdminLeavePage } from '@/api/admin'
import { formatDateTime, formatRange } from '@/utils/format'

const router = useRouter()

const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = ref(10)
const loading = ref(false)

const filters = ref({
  status: '',
  leaveType: '',
  studentName: ''
})

const leaveTypes = ['病假', '事假', '公假']
const statuses = [
  { value: 'WAIT_AI', label: '待AI处理' },
  { value: 'AI_RUNNING', label: 'AI处理中' },
  { value: 'NEED_MATERIAL', label: '需要补材料' },
  { value: 'WAIT_HUMAN', label: '待人工审核' },
  { value: 'PASS', label: '审核通过' },
  { value: 'REJECT', label: '已驳回' }
]

onMounted(fetchData)

async function fetchData() {
  loading.value = true
  try {
    const params = {
      pageNum: pageNum.value,
      pageSize: pageSize.value,
      ...Object.fromEntries(Object.entries(filters.value).filter(([, v]) => v !== ''))
    }
    const data = await getAdminLeavePage(params)
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

function search() {
  pageNum.value = 1
  fetchData()
}

function resetFilters() {
  filters.value = { status: '', leaveType: '', studentName: '' }
  search()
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
    <header class="page-header">
      <span class="index-mark">02 — REVIEW QUEUE</span>
      <h1 class="page-title">请假审核</h1>
      <p class="page-subtitle">共 {{ total }} 条请假单，可按状态、类型与学号姓名筛选。</p>
    </header>

    <div class="filter-bar">
      <input
        v-model="filters.studentName"
        class="input filter-input"
        placeholder="学生姓名 / 用户名"
        @keyup.enter="search"
      />
      <select v-model="filters.leaveType" class="input filter-input">
        <option value="">全部类型</option>
        <option v-for="type in leaveTypes" :key="type" :value="type">{{ type }}</option>
      </select>
      <select v-model="filters.status" class="input filter-input">
        <option value="">全部状态</option>
        <option v-for="s in statuses" :key="s.value" :value="s.value">{{ s.label }}</option>
      </select>
      <button class="btn btn-primary btn-sm" @click="search">查询</button>
      <button class="btn btn-secondary btn-sm" @click="resetFilters">重置</button>
    </div>

    <div class="card">
      <div v-if="loading && list.length === 0" class="empty-state">加载中...</div>
      <div v-else-if="list.length === 0" class="empty-state">
        <div class="empty-state-icon">◇</div>
        <div>暂无请假数据</div>
      </div>
      <div v-else class="table-container">
        <table>
          <thead>
            <tr>
              <th>编号</th>
              <th>学生</th>
              <th>类型</th>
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
              <td>{{ item.studentName || '-' }}</td>
              <td>{{ item.leaveType }}</td>
              <td class="time-cell">{{ formatRange(item.startTime, item.endTime) }}</td>
              <td>{{ item.days }} 天</td>
              <td>
                <span :class="['badge', statusClass(item.status)]">{{ statusText(item.status) }}</span>
              </td>
              <td class="muted">{{ formatDateTime(item.createTime) }}</td>
              <td>
                <button class="btn btn-sm btn-secondary" @click="router.push(`/admin/leaves/${item.id}`)">
                  {{ item.status === 'WAIT_HUMAN' ? '审核' : '查看' }}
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
.filter-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  padding: 16px;
  margin-bottom: 28px;
  border: 2px solid var(--umber);
  background: var(--surface-card);
}

.filter-input {
  width: auto;
  min-width: 156px;
}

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
