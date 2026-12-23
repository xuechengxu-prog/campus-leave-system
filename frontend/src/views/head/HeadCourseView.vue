<script setup>
import { computed, onMounted, ref } from 'vue'
import { deleteCourse, getHeadCourses, getMyClass, importCourses } from '@/api/head'

const classInfo = ref(null)
const courses = ref([])
const loading = ref(false)
const importing = ref(false)
const message = ref('')
const errors = ref([])
const fileInput = ref(null)

const weekdayText = ['', '周一', '周二', '周三', '周四', '周五', '周六', '周日']

const grouped = computed(() => courses.value)

onMounted(async () => {
  loading.value = true
  try {
    classInfo.value = await getMyClass()
    courses.value = await getHeadCourses()
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
})

async function reload() {
  courses.value = await getHeadCourses()
}

function pickFile() {
  fileInput.value?.click()
}

async function handleFile(event) {
  const file = event.target.files?.[0]
  if (!file) return
  importing.value = true
  message.value = ''
  errors.value = []
  try {
    const result = await importCourses(file)
    message.value = `导入完成：${classInfo.value?.className || ''} 新增 ${result.imported} 门课程`
    errors.value = result.errors || []
    await reload()
  } catch (e) {
    message.value = e.message || '导入失败'
  } finally {
    importing.value = false
    if (fileInput.value) fileInput.value.value = ''
  }
}

async function handleDelete(course) {
  if (!window.confirm(`确认删除课程《${course.courseName}》？`)) return
  try {
    await deleteCourse(course.id)
    await reload()
  } catch (e) {
    window.alert(e.message || '删除失败')
  }
}
</script>

<template>
  <div class="page-container fade-in">
    <header class="page-header">
      <span class="index-mark">04 — TIMETABLE</span>
      <h1 class="page-title">班级课表</h1>
      <p class="page-subtitle">
        {{ classInfo?.className || '班级' }} · 导入教务系统导出的课表后，系统按课程时间自动通知任课老师
      </p>
    </header>

    <section class="card import-card">
      <div class="card-header">
        <h3>导入课表</h3>
        <span class="index-mark">IMPORT</span>
      </div>
      <p class="hint">
        支持 CSV 与 Excel（xlsx/xls），列顺序：课程名称、任课教师账号、星期(1-7)、开始节次、结束节次、起始周、结束周、上课地点。
      </p>
      <div class="import-actions">
        <input ref="fileInput" type="file" accept=".csv,.xlsx,.xls" class="file-input" @change="handleFile" />
        <button class="btn btn-primary" :disabled="importing" @click="pickFile">
          {{ importing ? '导入中...' : '选择课表文件' }}
        </button>
      </div>
      <p v-if="message" class="result-line">{{ message }}</p>
      <ul v-if="errors.length" class="error-list">
        <li v-for="(item, index) in errors" :key="index">{{ item }}</li>
      </ul>
    </section>

    <div class="card table-container">
      <table>
        <thead>
          <tr>
            <th>课程</th>
            <th>任课教师</th>
            <th>时间</th>
            <th>周次</th>
            <th>地点</th>
            <th>操作</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="item in grouped" :key="item.id">
            <td>{{ item.courseName }}</td>
            <td>{{ item.teacherName || '-' }}</td>
            <td>{{ weekdayText[item.weekday] }} 第{{ item.startSection }}-{{ item.endSection }}节</td>
            <td>第{{ item.startWeek }}-{{ item.endWeek }}周</td>
            <td>{{ item.location || '-' }}</td>
            <td>
              <button class="btn btn-link btn-sm" @click="handleDelete(item)">删除</button>
            </td>
          </tr>
          <tr v-if="!loading && !grouped.length">
            <td colspan="6" class="empty-cell">还没有课程，请先导入课表</td>
          </tr>
        </tbody>
      </table>
    </div>
  </div>
</template>

<style scoped>
.import-card {
  margin-bottom: 28px;
}

.hint {
  font-size: 12px;
  line-height: 1.9;
  color: var(--ochre);
  margin-bottom: 18px;
}

.import-actions {
  display: flex;
  gap: 16px;
  align-items: center;
}

.file-input {
  display: none;
}

.result-line {
  margin-top: 16px;
  font-size: 13px;
  color: var(--umber);
}

.error-list {
  margin-top: 12px;
  padding-left: 18px;
  color: var(--brick);
  font-size: 12px;
  line-height: 1.8;
}

.empty-cell {
  text-align: center;
  color: var(--ochre);
  padding: 40px 0;
}
</style>
