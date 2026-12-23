<script setup>
import { onMounted, ref } from 'vue'
import { deleteKnowledgeDoc, getKnowledgeList, uploadKnowledgeDoc } from '@/api/ai'
import { formatDateTime } from '@/utils/format'

const list = ref([])
const loading = ref(true)
const uploading = ref(false)
const error = ref('')
const fileInput = ref(null)

onMounted(fetchList)

async function fetchList() {
  loading.value = true
  try {
    list.value = (await getKnowledgeList()) || []
  } catch (e) {
    error.value = e.message || '加载知识库失败'
  } finally {
    loading.value = false
  }
}

function triggerUpload() {
  fileInput.value?.click()
}

async function handleUpload(event) {
  const file = event.target.files[0]
  if (!file) return
  uploading.value = true
  error.value = ''
  try {
    await uploadKnowledgeDoc(file)
    await fetchList()
  } catch (e) {
    error.value = e.message || '上传失败'
  } finally {
    uploading.value = false
    event.target.value = ''
  }
}

async function handleDelete(doc) {
  if (!window.confirm(`确认删除文档「${doc.docName}」？删除后 RAG 索引将同步重建。`)) return
  error.value = ''
  try {
    await deleteKnowledgeDoc(doc.id)
    await fetchList()
  } catch (e) {
    error.value = e.message || '删除失败'
  }
}
</script>

<template>
  <div class="page-container fade-in">
    <header class="page-header page-header-row">
      <div>
        <span class="index-mark">03 — KNOWLEDGE BASE</span>
        <h1 class="page-title">制度知识库</h1>
        <p class="page-subtitle">上传校园请假管理制度文档，为多 Agent 预检提供 RAG 检索依据。</p>
      </div>
      <div class="header-actions">
        <button class="btn btn-primary" :disabled="uploading" @click="triggerUpload">
          {{ uploading ? '上传中...' : '上传制度文档' }}
        </button>
        <input
          ref="fileInput"
          type="file"
          accept=".pdf,.doc,.docx,.txt,.md"
          class="hidden-input"
          @change="handleUpload"
        />
      </div>
    </header>

    <div class="kb-note">
      <span class="kb-note-index">RAG</span>
      <p class="kb-note-text">
        文档上传后会按 300 字分块、80 字重叠建立向量索引与 BM25 关键词索引，并自动完成多信号重排序。
        规则审核 Agent 在预检时会检索相关条款，知识库为空时仍可运行，但合规判断依据会明显减弱。
      </p>
    </div>

    <div v-if="error" class="error-line">{{ error }}</div>

    <div class="card">
      <div class="card-header">
        <h3>文档清单</h3>
        <span class="index-mark">{{ list.length }} FILES</span>
      </div>

      <div v-if="loading" class="empty-state">加载中...</div>
      <div v-else-if="list.length === 0" class="empty-state">
        <div class="empty-state-icon">◇</div>
        <div>暂无知识库文档</div>
        <div class="empty-hint">建议上传《学生请假管理办法》《考勤管理规定》等制度文件</div>
      </div>
      <div v-else class="kb-list">
        <div v-for="(doc, idx) in list" :key="doc.id" class="kb-item">
          <span class="kb-index">{{ String(idx + 1).padStart(2, '0') }}</span>
          <div class="kb-body">
            <div class="kb-name">{{ doc.docName }}</div>
            <div class="kb-meta">{{ formatDateTime(doc.createTime) }} · {{ doc.fileUrl }}</div>
          </div>
          <button class="btn btn-sm btn-danger" @click="handleDelete(doc)">删除</button>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.hidden-input {
  display: none;
}

.kb-note {
  display: flex;
  align-items: flex-start;
  gap: 18px;
  padding: 20px 22px;
  border: 2px solid var(--umber);
  border-left: 10px solid var(--ochre);
  background: var(--surface-card);
  margin-bottom: 32px;
}

.kb-note-index {
  display: inline-block;
  font-family: var(--font-display);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--cream);
  background: var(--umber);
  padding: 3px 7px;
  clip-path: polygon(0 0, calc(100% - 6px) 0, 100% 6px, 100% 100%, 0 100%);
}

.kb-note-text {
  flex: 1;
  min-width: 0;
  font-size: 15px;
  font-weight: var(--weight-regular);
  line-height: 1.55;
  color: var(--ochre);
}

.error-line {
  font-size: 13px;
  font-weight: 700;
  color: var(--brick);
  letter-spacing: 0.01em;
  margin-bottom: 20px;
  padding: 8px 0 8px 10px;
  border-left: 6px solid var(--brick);
  background: rgba(155, 61, 37, 0.08);
}

.kb-list {
  display: flex;
  flex-direction: column;
}

.kb-item {
  display: flex;
  align-items: center;
  gap: 18px;
  padding: 16px 0;
  border-bottom: 2px solid var(--line-faint);
}

.kb-item:last-child {
  border-bottom: 0;
}

.kb-index {
  font-family: var(--font-display);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: var(--cream);
  background: var(--umber);
  padding: 3px 6px;
  min-width: 28px;
  text-align: center;
  clip-path: polygon(0 0, calc(100% - 6px) 0, 100% 6px, 100% 100%, 0 100%);
}

.kb-body {
  flex: 1;
  min-width: 0;
}

.kb-name {
  font-size: 16px;
  font-weight: 700;
  letter-spacing: 0.01em;
  color: var(--umber);
  margin-bottom: 4px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.kb-meta {
  font-size: 12px;
  color: var(--ochre);
  letter-spacing: 0.01em;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.empty-hint {
  margin-top: 10px;
  font-size: 13px;
  color: var(--ochre);
}

@media (max-width: 640px) {
  .kb-item {
    flex-wrap: wrap;
    gap: 12px;
  }

  .kb-body {
    flex-basis: calc(100% - 50px);
  }

  .kb-note {
    padding: 16px;
    gap: 12px;
    border-left-width: 8px;
  }
}
</style>
