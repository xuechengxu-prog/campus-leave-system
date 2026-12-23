<script setup>
import { computed, onMounted, ref } from 'vue'
import { getHeadLeaves, getMyClass } from '@/api/head'
import { formatDateTime, leaveStatusClass, leaveStatusText } from '@/utils/format'

const classInfo = ref(null)
const list = ref([])
const total = ref(0)
const pageNum = ref(1)
const pageSize = 10
const status = ref('')
const loading = ref(false)

const totalPages = computed(() => Math.ceil(total.value / pageSize) || 1)

onMounted(async () => {
  try {
    classInfo.value = await getMyClass()
  } catch (e) {
    console.error(e)
  }
  fetchData()
})

async function fetchData() {
  loading.value = true
  try {
    const data = await getHeadLeaves({
      pageNum: pageNum.value,
      pageSize,
      status: status.value || undefined
    })
    list.value = data.list || []
    total.value = data.total || 0
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

function changePage(p) {
  if (p < 1 || p > totalPages.value) return
  pageNum.value = p
  fetchData()
}

function applyFilter() {
  pageNum.value = 1
  fetchData()
}
</script>

<template>
  <div class="page-container fade-in">
    <header class="page-header">
      <span class="index-mark">02 — CLASS LEAVES</span>
      <h1 class="page-title">本班请假记录</h1>
      <p class="page-subtitle">
        {{ classInfo?.className || '班级' }} · 审批通过后学生状态变为请假中，并自动通知任课老师
      </p>
    </header>

    <div class="toolbar">
      <select v-model="status" class="input filter-select" @change="applyFilter">
        <option value="">全部状态</option>
        <option value="ON_LEAVE">请假中</option>
        <option value="PASS">审核通过</option>
        <option value="WAIT_HUMAN">待人工审核</option>
        <option value="NEED_MATERIAL">需要补材料</option>
        <option value="REJECT">审核驳回</option>
      </select>
      <span class="count-text">共 {{ total }} 条</span>
    </div>

    <div class="card table-container">
      <table>
        <thead>
          <tr>
            <th>学号</th>
            <th>姓名</th>
            <th>类型</th>
            <th>请假时间</th>
            <th>天数</th>
            <th>状态</th>
            <th>辅导员意见</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in list" :key="item.id">
            <td>{{ item.username }}</td>
            <td>{{ item.studentName }}</td>
            <td>{{ item.leaveType }}</td>
            <td>{{ formatDateTime(item.startTime) }} 至 {{ formatDateTime(item.endTime) }}</td>
            <td>{{ item.days }}</td>
            <td><span :class="['badge', leaveStatusClass(item.status)]">{{ leaveStatusText(item.status) }}</span></td>
            <td>{{ item.adminOpinion || '-' }}</td>
          </tr>
          <tr v-if="!loading && !list.length">
            <td colspan="7" class="empty-cell">暂无请假记录</td>
          </tr>
        </tbody>
      </table>
    </div>

    <div class="pagination">
      <button :disabled="pageNum <= 1" @click="changePage(pageNum - 1)">上一页</button>
      <button class="active">{{ pageNum }} / {{ totalPages }}</button>
      <button :disabled="pageNum >= totalPages" @click="changePage(pageNum + 1)">下一页</button>
    </div>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: center;
  gap: 20px;
  margin-bottom: 20px;
}

.filter-select {
  max-width: 220px;
}

.count-text {
  font-size: 12px;
  color: var(--ochre);
  letter-spacing: 0.06em;
}

.empty-cell {
  text-align: center;
  color: var(--ochre);
  padding: 40px 0;
}
</style>
