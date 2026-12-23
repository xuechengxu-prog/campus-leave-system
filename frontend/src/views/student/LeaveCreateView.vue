<script setup>
import { computed, ref } from 'vue'
import { useRouter } from 'vue-router'
import { createLeave } from '@/api/student'
import { uploadFile } from '@/api/file'

const router = useRouter()

const form = ref({
  leaveType: '',
  startTime: '',
  endTime: '',
  reason: ''
})

const files = ref([])
const loading = ref(false)
const error = ref('')
const success = ref(false)
const fileInput = ref(null)

const leaveTypes = [
  { value: '病假', label: '病假 · 需附医院证明' },
  { value: '事假', label: '事假 · 需说明具体事由' },
  { value: '公假', label: '公假 · 需附活动通知' }
]

const duration = computed(() => {
  if (!form.value.startTime || !form.value.endTime) return ''
  const start = new Date(form.value.startTime)
  const end = new Date(form.value.endTime)
  if (Number.isNaN(start.getTime()) || Number.isNaN(end.getTime()) || end <= start) return ''
  const hours = (end - start) / 1000 / 3600
  return `${Math.round(hours / 24 * 10) / 10} 天`
})

function triggerFileUpload() {
  fileInput.value?.click()
}

async function handleFileChange(event) {
  const selected = Array.from(event.target.files)
  for (const file of selected) {
    try {
      const res = await uploadFile(file)
      files.value.push({
        name: res.fileName,
        url: res.fileUrl,
        fileId: res.fileId
      })
    } catch (e) {
      error.value = `文件 ${file.name} 上传失败`
    }
  }
  event.target.value = ''
}

function removeFile(idx) {
  files.value.splice(idx, 1)
}

async function handleSubmit() {
  if (!form.value.leaveType || !form.value.startTime || !form.value.endTime || !form.value.reason) {
    error.value = '请填写请假类型、时间与事由'
    return
  }
  if (new Date(form.value.endTime) <= new Date(form.value.startTime)) {
    error.value = '结束时间必须晚于开始时间'
    return
  }
  error.value = ''
  loading.value = true
  try {
    const data = await createLeave({
      ...form.value,
      attachments: files.value.map(f => ({ fileName: f.name, fileUrl: f.url }))
    })
    success.value = true
    setTimeout(() => {
      router.push(`/student/leave/${data.id}`)
    }, 600)
  } catch (e) {
    error.value = e.message || '提交失败'
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="page-container fade-in">
    <button class="btn-link back-link" @click="router.push('/student/leave/list')">← 返回我的请假</button>

    <header class="page-header">
      <span class="index-mark">02 — NEW REQUEST</span>
      <h1 class="page-title">发起请假</h1>
      <p class="page-subtitle">请如实填写请假信息并上传证明材料，提交后进入人工审核。</p>
    </header>

    <div class="form-layout">
      <div class="card form-card">
        <div v-if="success" class="notice notice-success">
          <span class="notice-index">✓</span>
          <span>请假申请已提交，正在跳转到详情页。</span>
        </div>
        <div v-if="error" class="notice notice-error">
          <span class="notice-index">!</span>
          <span>{{ error }}</span>
        </div>

        <div class="form-group">
          <label class="label"><span class="required">*</span>请假类型</label>
          <select v-model="form.leaveType" class="input">
            <option value="">请选择请假类型</option>
            <option v-for="t in leaveTypes" :key="t.value" :value="t.value">{{ t.label }}</option>
          </select>
        </div>

        <div class="form-row">
          <div class="form-group">
            <label class="label"><span class="required">*</span>开始时间</label>
            <input v-model="form.startTime" type="datetime-local" class="input" />
          </div>
          <div class="form-group">
            <label class="label"><span class="required">*</span>结束时间</label>
            <input v-model="form.endTime" type="datetime-local" class="input" />
          </div>
        </div>

        <div v-if="duration" class="duration-line">
          请假时长 <span>{{ duration }}</span>
        </div>

        <div class="form-group">
          <label class="label"><span class="required">*</span>请假事由</label>
          <textarea
            v-model="form.reason"
            class="input"
            placeholder="请详细说明请假事由，便于辅导员审核"
            rows="5"
          ></textarea>
        </div>

        <div class="form-group">
          <label class="label">证明材料</label>
          <div class="upload-area">
            <button type="button" class="btn btn-secondary btn-sm" @click="triggerFileUpload">
              上传附件
            </button>
            <input
              ref="fileInput"
              type="file"
              multiple
              class="file-input"
              @change="handleFileChange"
            />
            <span class="upload-hint">支持 PDF / DOCX / 图片，单个文件不超过 50MB</span>
          </div>
          <div v-if="files.length > 0" class="file-list">
            <div v-for="(f, idx) in files" :key="idx" class="file-item">
              <span class="file-name">{{ f.name }}</span>
              <button class="file-remove" @click="removeFile(idx)">移除</button>
            </div>
          </div>
        </div>

        <div class="form-actions">
          <button class="btn btn-secondary" :disabled="loading" @click="router.back()">取消</button>
          <button class="btn btn-primary" :disabled="loading || success" @click="handleSubmit">
            {{ loading ? '提交中...' : '提交请假' }}
          </button>
        </div>
      </div>

      <aside class="side-note">
        <span class="index-mark">NOTE — 材料要求</span>
        <hr class="note-rule" />
        <ul class="note-list">
          <li><span>01</span>病假需附校医院或二级以上医院证明。</li>
          <li><span>02</span>事假需说明具体事由与去向。</li>
          <li><span>03</span>公假需附活动通知或学院证明。</li>
          <li><span>04</span>材料不全会影响审核进度，请一次提交完整。</li>
        </ul>
      </aside>
    </div>
  </div>
</template>

<style scoped>
.back-link {
  margin-bottom: 32px;
}

.form-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 40px;
  align-items: start;
}

.form-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

.duration-line {
  margin: -8px 0 24px;
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.02em;
  text-transform: uppercase;
  color: var(--ochre);
}

.duration-line span {
  display: inline-block;
  margin-left: 8px;
  padding: 2px 8px;
  background: var(--umber);
  color: var(--cream);
  font-weight: 700;
}

.upload-area {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}

.file-input {
  display: none;
}

.upload-hint {
  font-size: 12px;
  color: var(--ochre);
  letter-spacing: 0.01em;
}

.file-list {
  margin-top: 16px;
  display: flex;
  flex-direction: column;
}

.file-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 2px solid var(--line-faint);
}

.file-name {
  font-size: 14px;
  color: var(--umber);
  letter-spacing: 0.01em;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.file-remove {
  background: none;
  border: none;
  color: var(--ochre);
  font-family: var(--font-display);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  cursor: pointer;
  flex-shrink: 0;
}

.file-remove:hover {
  color: var(--brick);
  text-decoration: underline;
  text-underline-offset: 3px;
}

.form-actions {
  display: flex;
  gap: 12px;
  justify-content: flex-end;
  margin-top: 8px;
  flex-wrap: wrap;
}

.notice {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 14px;
  border: 2px solid;
  margin-bottom: 24px;
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.01em;
}

.notice-success {
  border-color: var(--moss);
  color: var(--moss);
  background: rgba(100, 127, 83, 0.12);
}

.notice-error {
  border-color: var(--brick);
  color: var(--brick);
  background: rgba(155, 61, 37, 0.08);
}

.notice-index {
  font-family: var(--font-display);
  font-size: 18px;
  font-weight: 900;
  line-height: 1;
}

.side-note {
  padding: 20px 18px;
  border: 2px solid var(--umber);
  background: var(--surface-card);
  box-shadow: 8px 8px 0 var(--ochre);
}

.note-rule {
  height: 8px;
  width: 56px;
  border: 0;
  background: var(--umber);
  transform: skewX(-24deg);
  margin: 16px 0 20px;
}

.note-list {
  list-style: none;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.note-list li {
  font-size: 13px;
  line-height: 1.55;
  color: var(--ochre);
  letter-spacing: 0.01em;
}

.note-list li span {
  font-family: var(--font-display);
  font-size: 11px;
  font-weight: 700;
  color: var(--cream);
  background: var(--umber);
  padding: 1px 5px;
  margin-right: 6px;
}

@media (max-width: 1024px) {
  .form-layout {
    grid-template-columns: 1fr;
    gap: 32px;
  }

  .side-note {
    box-shadow: 6px 6px 0 var(--ochre);
  }
}

@media (max-width: 640px) {
  .form-row {
    grid-template-columns: 1fr;
    gap: 0;
  }

  .form-actions {
    flex-direction: column-reverse;
  }

  .form-actions .btn {
    width: 100%;
  }
}
</style>
