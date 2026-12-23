<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { marked } from 'marked'
import { getLeaveById } from '@/api/student'
import { createSseConnection, getAgentLogs, retryAi } from '@/api/ai'
import { useAuthStore } from '@/stores/auth'
import { formatDateTime } from '@/utils/format'

const route = useRoute()
const router = useRouter()
const authStore = useAuthStore()

const detail = ref(null)
const loading = ref(true)
const agentLogs = ref([])
const thinking = ref(false)
const sseConnected = ref(false)
const aiError = ref(false)
const errorMessage = ref('')
const logContainer = ref(null)

let eventSource = null
let pollTimer = null
let pollCount = 0
let sseRetryCount = 0
const MAX_SSE_RETRY = 2
const MAX_POLL = 6

const renderedReport = computed(() => {
  if (!detail.value?.aiReport) return ''
  try {
    return marked.parse(detail.value.aiReport)
  } catch (e) {
    return detail.value.aiReport
  }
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

const steps = computed(() => {
  const status = detail.value?.status
  const aiDone = ['NEED_MATERIAL', 'WAIT_HUMAN', 'PASS', 'ON_LEAVE', 'REJECT'].includes(status)
  const humanDone = ['PASS', 'ON_LEAVE', 'REJECT'].includes(status)
  return [
    { index: '01', label: '提交请假', state: 'done' },
    { index: '02', label: 'AI 预检', state: aiDone ? 'done' : 'current' },
    { index: '03', label: '人工审核', state: humanDone ? 'done' : aiDone ? 'current' : 'pending' },
    { index: '04', label: '结果反馈', state: humanDone ? 'done' : 'pending' }
  ]
})

onMounted(() => {
  fetchDetail(false)
})

onUnmounted(() => {
  closeSse()
  stopPolling()
})

async function fetchDetail(skipSse) {
  try {
    detail.value = await getLeaveById(route.params.id)
    await fetchLogs()
    if (!skipSse) {
      const status = detail.value.status
      if (status === 'WAIT_AI' || status === 'AI_RUNNING') {
        sseRetryCount = 0
        connectSse()
      }
    }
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

function connectSse() {
  closeSse()
  if (sseRetryCount >= MAX_SSE_RETRY) {
    aiError.value = true
    errorMessage.value = 'AI 处理连接超时，可能服务暂时不可用。'
    return
  }
  sseRetryCount++

  try {
    eventSource = createSseConnection(route.params.id, authStore.token)
    sseConnected.value = true
    thinking.value = true

    eventSource.addEventListener('agent', (event) => {
      const data = JSON.parse(event.data)
      thinking.value = false
      const existIdx = agentLogs.value.findIndex(
        (l) => l.step === data.step && l.agentName === data.agent
      )
      const logEntry = {
        agentName: data.agent,
        outputContent: data.content,
        step: data.step,
        time: data.time || ''
      }
      if (existIdx >= 0) {
        agentLogs.value[existIdx] = logEntry
      } else {
        agentLogs.value.push(logEntry)
      }
      scrollToBottom()
    })

    eventSource.addEventListener('processing', () => {
      thinking.value = true
      scrollToBottom()
    })

    eventSource.addEventListener('complete', (event) => {
      const data = JSON.parse(event.data)
      thinking.value = false
      sseConnected.value = false
      closeSse()
      if (detail.value) {
        detail.value.status = data.status
      }
      fetchDetail(true)
      if (data.status === 'NEED_MATERIAL') {
        const lastLog = agentLogs.value[agentLogs.value.length - 1]
        if (lastLog && lastLog.agentName === 'System') {
          aiError.value = true
          errorMessage.value = 'AI 预检过程中出现异常，您可以重试或联系管理员。'
        }
      }
    })

    eventSource.onerror = () => {
      sseConnected.value = false
      thinking.value = false
      closeSse()
      if (sseRetryCount < MAX_SSE_RETRY) {
        startPolling()
      } else {
        aiError.value = true
        errorMessage.value = 'AI 处理连接中断，请稍后刷新页面重试。'
      }
    }
  } catch (e) {
    sseConnected.value = false
    thinking.value = false
    startPolling()
  }
}

function startPolling() {
  stopPolling()
  pollCount = 0
  pollTimer = setInterval(async () => {
    pollCount++
    if (pollCount > MAX_POLL) {
      stopPolling()
      aiError.value = true
      errorMessage.value = 'AI 处理超时，请稍后刷新页面重试。'
      return
    }
    try {
      detail.value = await getLeaveById(route.params.id)
      await fetchLogs()
      const status = detail.value.status
      if (status !== 'AI_RUNNING' && status !== 'WAIT_AI') {
        stopPolling()
      }
    } catch (e) {
      // ignore
    }
  }, 5000)
}

function stopPolling() {
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

function closeSse() {
  if (eventSource) {
    eventSource.close()
    eventSource = null
  }
  sseConnected.value = false
}

function manualRetry() {
  aiError.value = false
  errorMessage.value = ''
  sseRetryCount = 0
  pollCount = 0
  fetchDetail(false)
}

async function retryAiWorkflow() {
  try {
    await retryAi(route.params.id)
    aiError.value = false
    errorMessage.value = ''
    sseRetryCount = 0
    pollCount = 0
    agentLogs.value = []
    await fetchDetail(false)
  } catch (e) {
    errorMessage.value = e.message || '重试失败'
  }
}

function scrollToBottom() {
  nextTick(() => {
    if (logContainer.value) {
      logContainer.value.scrollTop = logContainer.value.scrollHeight
    }
  })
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

function downloadReport() {
  if (!detail.value?.aiReport) return
  const blob = new Blob([detail.value.aiReport], { type: 'text/markdown;charset=utf-8' })
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = `AI预检报告_请假单${detail.value.id}.md`
  a.click()
  URL.revokeObjectURL(url)
}
</script>

<template>
  <div class="page-container fade-in">
    <button class="btn-link back-link" @click="router.push('/student/leave/list')">← 返回我的请假</button>

    <div v-if="loading" class="card empty-state">加载中...</div>

    <template v-else-if="detail">
      <header class="page-header">
        <span class="index-mark">03 — REQUEST DETAIL</span>
        <div class="detail-title-row">
          <h1 class="page-title">{{ detail.leaveType }}申请</h1>
          <span :class="['badge', statusMeta.cls]">{{ statusMeta.text }}</span>
          <span v-if="sseConnected || thinking" class="agent-processing">
            <span class="live-dot"></span>AI 实时预检中
          </span>
        </div>
        <p class="page-subtitle">
          请假单编号 #{{ String(detail.id).padStart(4, '0') }} · 提交于 {{ formatDateTime(detail.createTime) }}
        </p>
      </header>

      <section class="progress-track">
        <div v-for="step in steps" :key="step.index" class="progress-step" :class="step.state">
          <span class="progress-index">{{ step.index }}</span>
          <span class="progress-label">{{ step.label }}</span>
        </div>
      </section>

      <hr class="rule" />

      <div v-if="aiError" class="ai-alert">
        <div class="ai-alert-body">
          <div class="ai-alert-title">AI 预检异常</div>
          <div class="ai-alert-text">{{ errorMessage }}</div>
        </div>
        <button class="btn btn-sm btn-secondary" @click="manualRetry">刷新</button>
        <button class="btn btn-sm btn-primary" @click="retryAiWorkflow">重新触发 AI 预检</button>
      </div>

      <div class="detail-grid">
        <section class="card info-card">
          <div class="card-header">
            <h3>请假信息</h3>
            <span class="index-mark">DETAIL</span>
          </div>

          <dl class="info-list">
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
            <div class="info-row">
              <dt>当前状态</dt>
              <dd>{{ statusMeta.text }}</dd>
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
            <p v-else class="block-text muted">未上传证明材料</p>
          </div>
        </section>

        <aside class="card result-card">
          <div class="card-header">
            <h3>审核结果</h3>
            <span class="index-mark">REVIEW</span>
          </div>

          <div class="result-status">
            <span :class="['badge', statusMeta.cls]">{{ statusMeta.text }}</span>
          </div>

          <template v-if="detail.adminOpinion">
            <div class="block-label">辅导员意见</div>
            <p class="block-text">{{ detail.adminOpinion }}</p>
            <div class="review-time">审核时间 {{ formatDateTime(detail.reviewTime) }}</div>
          </template>
          <p v-else class="block-text muted">辅导员尚未给出审核意见，请耐心等待。</p>

          <hr class="side-rule" />

          <p class="side-tip">
            <template v-if="detail.status === 'WAIT_AI' || detail.status === 'AI_RUNNING'">
              AI 正在对请假事由、证明材料与校规进行预检，请稍候。
            </template>
            <template v-else-if="detail.status === 'NEED_MATERIAL'">
              预检发现证明材料可能不完整，请按 AI 报告提示补充材料或联系辅导员。
            </template>
            <template v-else-if="detail.status === 'WAIT_HUMAN'">
              预检已完成，请假单已转交辅导员人工审核。
            </template>
            <template v-else-if="detail.status === 'ON_LEAVE'">请假已生效，当前处于请假中，班主任与任课老师已收到通知。</template>
            <template v-else-if="detail.status === 'PASS'">请假已通过，请按时返校并注意安全。</template>
            <template v-else>请假被驳回，可补充材料后重新发起申请。</template>
          </p>
        </aside>
      </div>

      <section class="card agent-card">
        <div class="card-header">
          <h3>Agent 执行轨迹</h3>
          <span class="index-mark">AI WORKFLOW</span>
        </div>

        <div ref="logContainer" class="agent-timeline">
          <div v-if="agentLogs.length === 0 && !thinking" class="empty-state">
            <div class="empty-state-icon">◇</div>
            <div>暂无 Agent 执行日志</div>
          </div>

          <div v-for="(log, idx) in agentLogs" :key="idx" class="agent-step">
            <span :class="['agent-dot', agentDot(log.agentName)]"></span>
            <div>
              <div class="agent-meta">
                <span class="agent-tag">{{ agentLabel(log.agentName) }}</span>
                <span class="agent-time">{{ log.time || formatDateTime(log.createTime) }}</span>
              </div>
              <div class="agent-content">{{ log.outputContent }}</div>
            </div>
          </div>

          <div v-if="thinking" class="agent-step">
            <span class="agent-dot thinking"></span>
            <div>
              <div class="agent-meta">
                <span class="agent-tag">AI 正在思考</span>
              </div>
              <div class="agent-processing">正在调度 Agent 分析中，请稍候…</div>
            </div>
          </div>
        </div>
      </section>

      <section v-if="detail.aiReport" class="card report-card">
        <div class="card-header">
          <h3>AI 预检报告</h3>
          <button class="btn btn-sm btn-secondary" @click="downloadReport">下载报告</button>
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

.progress-track {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  border: 2px solid var(--umber);
  background: var(--surface-card);
  margin-bottom: 8px;
}

.progress-step {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 12px;
  border-right: 2px solid var(--line-soft);
  color: var(--ochre);
}

.progress-step:last-child {
  border-right: 0;
}

.progress-index {
  font-family: var(--font-display);
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.02em;
  color: var(--cream);
  background: var(--ochre);
  padding: 2px 5px;
  flex-shrink: 0;
}

.progress-label {
  font-size: 13px;
  font-weight: 700;
  letter-spacing: 0.01em;
}

.progress-step.done {
  color: var(--umber);
  background: var(--wash);
}

.progress-step.done .progress-index {
  background: var(--umber);
}

.progress-step.current {
  color: var(--umber);
  box-shadow: inset 0 -5px 0 var(--brick);
}

.progress-step.current .progress-index {
  background: var(--brick);
}

.ai-alert {
  display: flex;
  align-items: center;
  gap: 14px;
  flex-wrap: wrap;
  padding: 16px 18px;
  border: 2px solid var(--brick);
  background: rgba(155, 61, 37, 0.06);
  margin-bottom: 28px;
}

.ai-alert-body {
  flex: 1;
  min-width: 200px;
}

.ai-alert-title {
  font-family: var(--font-display);
  font-size: 14px;
  font-weight: 900;
  letter-spacing: 0.02em;
  text-transform: uppercase;
  color: var(--brick);
  margin-bottom: 4px;
}

.ai-alert-text {
  font-size: 13px;
  color: var(--umber);
  line-height: 1.55;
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

.result-card {
  padding: 32px 26px;
}

.result-status {
  margin-bottom: 22px;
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
  letter-spacing: 0.01em;
  padding-left: 12px;
  border-left: 6px solid var(--line-soft);
}

.review-time {
  font-size: 12px;
  color: var(--ochre);
  letter-spacing: 0.02em;
  margin-top: 12px;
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

  .progress-track {
    grid-template-columns: repeat(2, 1fr);
  }

  .progress-step:nth-child(2) {
    border-right: 0;
  }

  .progress-step:nth-child(-n + 2) {
    border-bottom: 2px solid var(--line-soft);
  }
}

@media (max-width: 640px) {
  .info-list {
    grid-template-columns: 1fr;
  }

  .progress-track {
    grid-template-columns: 1fr;
  }

  .progress-step {
    border-right: 0;
    border-bottom: 2px solid var(--line-faint);
  }

  .progress-step:last-child {
    border-bottom: 0;
  }

  .result-card {
    padding: 24px 18px;
  }
}
</style>
