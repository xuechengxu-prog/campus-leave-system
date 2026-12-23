<script setup>
import { onMounted, ref } from 'vue'
import { getHeadStudents, getMyClass } from '@/api/head'

const classInfo = ref(null)
const students = ref([])
const loading = ref(false)

onMounted(async () => {
  loading.value = true
  try {
    classInfo.value = await getMyClass()
    students.value = await getHeadStudents()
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
      <span class="index-mark">03 — CLASS STUDENTS</span>
      <h1 class="page-title">本班学生</h1>
      <p class="page-subtitle">
        {{ classInfo?.className || '班级' }} · 共 {{ students.length }} 人 · 每位学生请假审批通过后都会通知班主任
      </p>
    </header>

    <div class="card table-container">
      <table>
        <thead>
          <tr>
            <th>序号</th>
            <th>学号</th>
            <th>姓名</th>
            <th>性别</th>
            <th>账号状态</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(item, index) in students" :key="item.id">
            <td>{{ String(index + 1).padStart(2, '0') }}</td>
            <td>{{ item.username }}</td>
            <td>{{ item.realName || '-' }}</td>
            <td>{{ item.gender || '-' }}</td>
            <td>
              <span :class="['badge', item.status === 1 ? 'badge-success' : 'badge-danger']">
                {{ item.status === 1 ? '正常' : '已禁用' }}
              </span>
            </td>
          </tr>
          <tr v-if="!loading && !students.length">
            <td colspan="5" class="empty-cell">暂无学生</td>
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
