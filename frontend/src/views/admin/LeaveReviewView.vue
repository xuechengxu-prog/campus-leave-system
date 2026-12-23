<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { marked } from 'marked'
import { getAdminLeaveDetail, reviewLeave } from '@/api/admin'
import { createSseConnection, getAgentLogs } from '@/api/ai'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const detail = ref(null)
const loading = ref(true)
const reviewing = ref(false)
const error = ref('')
const agentLogs = ref([])
const sseConnected = ref(false)
const logContainer = ref(null)

let eventSource = null

const reviewForm = ref({
  action: 'APPROVE',
  adminOpinion: ''
})

const statusMeta = computed(() => {
  const map = {
    WAIT_AI: { text: '待AI处理', cls: 'badge-default' },
    AI_RUNNING: { text: 'AI处理中', cls: 'badge-info' },
    NEED_MATERIAL: { text: '需要补材料', cls: 'badge-warning' },
    WAIT_HUMAN: { text: '待人工审核', cls: 'badge-warning' },
    PASS: { text: '审核通过', cls: 'badge-success' },
    ON_LEAVE: { text: '请假中', cls: 'badge-success' },
    REJECT: { text: '已驳回', cls: 'badge-danger' }
  }
  return map[detail.value?.status] || { text: detail.value?.status || '未知', cls: 'badge-default' }
})

const renderedReport = computed(() => {
  if (!detail.value?.aiReport) return ''
  try {
    return marked.parse(detail.value.aiReport)
  } catch (e) {
    return detail.value.aiReport
  }
})

onMounted(async () => {
  await fetchDetail()
  connectSseIfRunning()
})

onUnmounted(closeSse)

async function fetchDetail() {
  try {
    detail.value = await getAdminLeaveDetail(route.params.id)
    await fetchLogs()
  } catch (e) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

async function fetchLogs() {
  try {
    agentLogs.value = await getAgentLogs(route.params.id)
    scrollToBottom()
  } catch (e) {
    console.error(e)
  }
}

function connectSseIfRunning() {
  const status = detail.value?.status
  if (status !== 'WAIT_AI' && status !== 'AI_RUNNING') return
  try {
    eventSource = createSseConnection(route.params.id, authStore.token)
    sseConnected.value = true

    eventSource.addEventListener('agent', async () => {
      await fetchLogs()
    })

    eventSource.addEventListener('complete', async () => {
      closeSse()
      await fetchDetail()
    })

    eventSource.onerror = () => {
      closeSse()
    }
  } catch (e) {
    closeSse()
  }
}

function closeSse() {
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
  sseConnected.value = false
}

async function handleReview() {
  if (reviewForm.value.action === 'REJECT' && !reviewForm.value.adminOpinion.trim()) {
    error.value = '驳回时必须填写审核意见'
    return
  }
  error.value = ''
  reviewing.value = true
  try {
    detail.value = await reviewLeave(route.params.id, reviewForm.value)
    await fetchLogs()
    connectSseIfRunning()
  } catch (e) {
    error.value = e.message || '审核失败'
  } finally {
    reviewing.value = false
  }
}

function agentLabel(name) {
  return {
    Supervisor: 'Supervisor 监管',
    ConsultAgent: '规则审核',
    MaterialCheckAgent: '材料核验',
    RiskEvalAgent: '风险评估',
    System: '系统'
  }[name] || name
}

function agentDot(name) {
  return {
    Supervisor: 'supervisor',
    ConsultAgent: 'consult',
    MaterialCheckAgent: 'material',
    RiskEvalAgent: 'risk',
    System: 'system'
  }[name] || 'system'
}

function scrollToBottom() {
  nextTick(() => {
    if (logContainer.value) {
      logContainer.value.scrollTop = logContainer.value.scrollHeight
    }
  })
}
</script>

<template>
  <div class="page-container fade-in">
    <button class="btn-link back-link" @click="router.push('/admin/leaves')">← 返回请假审核</button>

    <div v-if="loading" class="card empty-state">加载中...</div>

    <template v-else-if="detail">
      <header class="page-header">
        <span class="index-mark">02 — REVIEW DETAIL</span>
        <div class="detail-title-row">
          <h1 class="page-title">{{ detail.studentName || '学生' }} · {{ detail.leaveType }}</h1>
          <span :class="['badge', statusMeta.cls]">{{ statusMeta.text }}</span>
          <span v-if="sseConnected" class="agent-processing"><span class="live-dot"></span>AI 实时预检中</span>
        </div>
        <p class="page-subtitle">
          请假单 #{{ String(detail.id).padStart(4, '0') }} · 提交于 {{ formatDateTime(detail.createTime) }}
        </p>
      </header>

      <div class="detail-grid">
        <section class="card">
          <div class="card-header">
            <h3>请假信息</h3>
            <span class="index-mark">APPLICATION</span>
          </div>

          <dl class="info-list">
            <div class="info-row">
              <dt>学生姓名</dt>
              <dd>{{ detail.studentName || '-' }}</dd>
            </div>
            <div class="info-row">
              <dt>请假类型</dt>
              <dd>{{ detail.leaveType }}</dd>
            </div>
            <div class="info-row">
              <dt>开始时间</dt>
              <dd>{{ formatDateTime(detail.startTime) }}</dd>
            </div>
            <div class="info-row">
              <dt>结束时间</dt>
              <dd>{{ formatDateTime(detail.endTime) }}</dd>
            </div>
            <div class="info-row">
              <dt>请假时长</dt>
              <dd>{{ detail.days }} 天</dd>
            </div>
          </dl>

          <div class="text-block">
            <div class="block-label">请假事由</div>
            <p class="block-text">{{ detail.reason }}</p>
          </div>

          <div class="text-block">
            <div class="block-label">证明材料</div>
            <div v-if="detail.attachments && detail.attachments.length" class="attachment-list">
              <a
                v-for="(file, idx) in detail.attachments"
                :key="idx"
                :href="file.fileUrl"
                target="_blank"
                rel="noopener"
                class="attachment-item"
              >
                <span class="attachment-index">0{{ idx + 1 }}</span>
                <span class="attachment-name">{{ file.fileName }}</span>
                <span class="attachment-action">查看</span>
              </a>
            </div>
            <p v-else class="block-text muted">学生未上传证明材料</p>
          </div>
        </section>

        <aside>
          <div v-if="detail.status === 'WAIT_HUMAN'" class="card review-card">
            <div class="card-header">
              <h3>人工审核</h3>
              <span class="index-mark">DECISION</span>
            </div>

            <div class="form-group">
              <label class="label">审核结果</label>
              <div class="choice-group">
                <button
                  class="choice"
                  :class="{ active: reviewForm.action === 'APPROVE' }"
                  @click="reviewForm.action = 'APPROVE'"
                >
                  通过
                </button>
                <button
                  class="choice choice-reject"
                  :class="{ active: reviewForm.action === 'REJECT' }"
                  @click="reviewForm.action = 'REJECT'"
                >
                  驳回
                </button>
              </div>
            </div>

            <div class="form-group">
              <label class="label">意见说明{{ reviewForm.action === 'REJECT' ? '（驳回必填）' : '（可选）' }}</label>
              <textarea
                v-model="reviewForm.adminOpinion"
                class="input"
                :placeholder="reviewForm.action === 'REJECT' ? '请填写驳回原因，学生将看到该意见' : '可不填；填写后 Supervisor 会结合意见生成最终结论'"
                rows="5"
              ></textarea>
            </div>

            <div v-if="error" class="error-line">{{ error }}</div>

            <button class="btn btn-primary btn-block" :disabled="reviewing" @click="handleReview">
              {{ reviewing ? '提交中...' : '提交审核' }}
            </button>
          </div>

          <div v-else class="card review-card">
            <div class="card-header">
              <h3>审核状态</h3>
              <span class="index-mark">RESULT</span>
            </div>
            <span :class="['badge', statusMeta.cls]">{{ statusMeta.text }}</span>
            <div class="text-block">
              <div class="block-label">审核意见</div>
              <p class="block-text">{{ detail.adminOpinion || '暂无' }}</p>
            </div>
            <div v-if="detail.reviewTime" class="review-time">
              审核时间 {{ formatDateTime(detail.reviewTime) }}
            </div>
            <hr class="side-rule" />
            <p class="side-tip">
              <template v-if="detail.status === 'WAIT_AI' || detail.status === 'AI_RUNNING'">
                AI 预检进行中，完成后将自动流转至人工审核。
              </template>
              <template v-else-if="detail.status === 'NEED_MATERIAL'">
                预检发现材料可能不完整，学生补充材料后可重新触发，或由管理员直接驳回。
              </template>
              <template v-else>该请假单已完成审核，不可重复操作。</template>
            </p>
          </div>
        </aside>
      </div>

      <section class="card agent-card">
        <div class="card-header">
          <h3>Agent 执行轨迹</h3>
          <span class="index-mark">AI WORKFLOW</span>
        </div>
        <div ref="logContainer" class="agent-timeline">
          <div v-if="agentLogs.length === 0" class="empty-state">
            <div class="empty-state-icon">◇</div>
            <div>暂无 Agent 执行日志</div>
          </div>
          <div v-for="(log, idx) in agentLogs" :key="idx" class="agent-step">
            <span :class="['agent-dot', agentDot(log.agentName)]"></span>
            <div>
              <div class="agent-meta">
                <span class="agent-tag">{{ agentLabel(log.agentName) }}</span>
                <span class="agent-time">{{ formatDateTime(log.createTime) }}</span>
              </div>
              <div class="agent-content">{{ log.outputContent }}</div>
            </div>
          </div>
        </div>
      </section>

      <section v-if="detail.aiReport" class="card report-card">
        <div class="card-header">
          <h3>AI 预检报告</h3>
          <span class="index-mark">AI REPORT</span>
        </div>
        <div class="ai-report" v-html="renderedReport"></div>
      </section>
    </template>
  </div>
</template>

<style scoped>
.back-link {
  margin-bottom: 32px;
}

.detail-title-row {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
}

.detail-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 360px;
  gap: 28px;
  align-items: start;
}

.info-list {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 0 32px;
}

.info-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 2px solid var(--line-faint);
}

.info-row dt {
  font-family: var(--font-display);
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.02em;
  text-transform: uppercase;
  color: var(--ochre);
}

.info-row dd {
  font-size: 15px;
  font-weight: 700;
  color: var(--umber);
  letter-spacing: 0.01em;
  text-align: right;
  word-break: break-word;
}

.text-block {
  margin-top: 24px;
}

.block-label {
  font-family: var(--font-display);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.06em;
  color: var(--ochre);
  text-transform: uppercase;
  margin-bottom: 8px;
}

.block-text {
  font-size: 16px;
  font-weight: var(--weight-regular);
  line-height: 1.55;
  color: var(--umber);
  white-space: pre-wrap;
  word-break: break-word;
}

.block-text.muted {
  color: var(--ochre);
  font-size: 14px;
}

.attachment-list {
  display: flex;
  flex-direction: column;
}

.attachment-item {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 12px 0;
  border-bottom: 2px solid var(--line-faint);
  text-decoration: none;
  color: var(--umber);
  transition: color 150ms linear;
}

.attachment-item:hover {
  color: var(--brick);
}

.attachment-index {
  font-family: var(--font-display);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.04em;
  color: var(--cream);
  background: var(--umber);
  padding: 2px 5px;
  flex-shrink: 0;
}

.attachment-name {
  flex: 1;
  min-width: 0;
  font-size: 14px;
  letter-spacing: 0.01em;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.attachment-action {
  font-family: var(--font-display);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--ochre);
  flex-shrink: 0;
}

.review-card {
  padding: 32px 26px;
}

.choice-group {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.choice {
  padding: 14px 0;
  background: transparent;
  border: 2px solid var(--umber);
  border-radius: 2px;
  font-family: var(--font-display);
  font-size: 14px;
  font-weight: 700;
  letter-spacing: 0.06em;
  text-transform: uppercase;
  color: var(--umber);
  cursor: pointer;
  transition: background-color 150ms linear, border-color 150ms linear, color 150ms linear,
    transform 150ms linear;
}

.choice:hover {
  border-color: var(--brick);
  color: var(--brick);
}

.choice:active {
  transform: translate(2px, 2px);
}

.choice:focus-visible {
  outline: 3px solid var(--slate);
  outline-offset: 2px;
}

.choice.active {
  background: var(--umber);
  border-color: var(--umber);
  color: var(--cream);
}

.choice-reject:hover {
  border-color: var(--brick);
  color: var(--brick);
}

.choice-reject.active {
  background: var(--brick);
  border-color: var(--brick);
  color: var(--cream);
}

.btn-block {
  width: 100%;
}

.error-line {
  font-size: 13px;
  font-weight: 700;
  color: var(--brick);
  letter-spacing: 0.01em;
  margin-bottom: 16px;
  padding: 8px 0 8px 10px;
  border-left: 6px solid var(--brick);
  background: rgba(155, 61, 37, 0.08);
}

.review-time {
  font-size: 12px;
  color: var(--ochre);
  letter-spacing: 0.02em;
  margin-top: 14px;
}

.side-rule {
  height: 0;
  border: 0;
  border-top: 2px solid var(--line-faint);
  margin: 24px 0;
}

.side-tip {
  font-size: 13px;
  line-height: 1.55;
  color: var(--ochre);
  padding-left: 12px;
  border-left: 6px solid var(--line-soft);
}

.agent-card,
.report-card {
  margin-top: 28px;
}

.agent-timeline {
  max-height: 520px;
  overflow-y: auto;
  overflow-x: hidden;
}

@media (max-width: 1024px) {
  .detail-grid {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 640px) {
  .info-list {
    grid-template-columns: 1fr;
  }

  .review-card {
    padding: 24px 18px;
  }
}
</style>
