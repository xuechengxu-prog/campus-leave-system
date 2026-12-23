<script setup>
import { onMounted, ref } from 'vue'
import { getTeacherLeaves } from '@/api/teacher'
import { formatDateTime, leaveStatusClass, leaveStatusText } from '@/utils/format'

const list = ref([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    list.value = await getTeacherLeaves()
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div class="page-container fade-in">
    <header class="page-header">
      <span class="index-mark">03 — LEAVE STUDENTS</span>
      <h1 class="page-title">请假学生</h1>
      <p class="page-subtitle">以下学生请假时间与您的课程重叠，已审批通过 · 共 {{ list.length }} 条</p>
    </header>

    <div class="card table-container">
      <table>
        <thead>
          <tr>
            <th>学号</th>
            <th>姓名</th>
            <th>课程</th>
            <th>上课时间</th>
            <th>请假时间</th>
            <th>状态</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(item, index) in list" :key="index">
            <td>{{ item.username }}</td>
            <td>{{ item.studentName }}</td>
            <td>{{ item.courseName }}</td>
            <td>{{ item.courseTime }}</td>
            <td>{{ formatDateTime(item.startTime) }} 至 {{ formatDateTime(item.endTime) }}</td>
            <td><span :class="['badge', leaveStatusClass(item.status)]">{{ leaveStatusText(item.status) }}</span></td>
          </tr>
          <tr v-if="!loading && !list.length">
            <td colspan="6" class="empty-cell">暂无与您课程重叠的请假记录</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.empty-cell {
  text-align: center;
  color: var(--ochre);
  padding: 40px 0;
}
</style>
