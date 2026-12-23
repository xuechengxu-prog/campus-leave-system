<script setup>
import { onMounted, ref } from 'vue'
import { getTeacherCourses } from '@/api/teacher'

const courses = ref([])
const loading = ref(false)
const weekdayText = ['', '周一', '周二', '周三', '周四', '周五', '周六', '周日']

onMounted(async () => {
  loading.value = true
  try {
    courses.value = await getTeacherCourses()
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
      <span class="index-mark">02 — MY COURSES</span>
      <h1 class="page-title">我的课程</h1>
      <p class="page-subtitle">共 {{ courses.length }} 门课程 · 学生请假涉及以下课程时会自动收到通知</p>
    </header>

    <div class="card table-container">
      <table>
        <thead>
          <tr>
            <th>课程</th>
            <th>时间</th>
            <th>周次</th>
            <th>地点</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in courses" :key="item.id">
            <td>{{ item.courseName }}</td>
            <td>{{ weekdayText[item.weekday] }} 第{{ item.startSection }}-{{ item.endSection }}节</td>
            <td>第{{ item.startWeek }}-{{ item.endWeek }}周</td>
            <td>{{ item.location || '-' }}</td>
          </tr>
          <tr v-if="!loading && !courses.length">
            <td colspan="4" class="empty-cell">暂无课程</td>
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
