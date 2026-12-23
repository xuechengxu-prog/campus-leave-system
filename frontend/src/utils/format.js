export function formatDateTime(value) {
  if (!value) return '-'
  if (typeof value === 'string' && value.includes('T')) {
    return value.replace('T', ' ').slice(0, 16)
  }
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleString('zh-CN')
}

export function formatDate(value) {
  if (!value) return '-'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return date.toLocaleDateString('zh-CN')
}

export function formatRange(start, end) {
  return `${formatDateTime(start)} — ${formatDateTime(end)}`
}

const STATUS_TEXT = {
  WAIT_AI: '待AI处理',
  AI_RUNNING: 'AI处理中',
  NEED_MATERIAL: '需要补材料',
  WAIT_HUMAN: '待人工审核',
  PASS: '审核通过',
  ON_LEAVE: '请假中',
  REJECT: '审核驳回'
}

const STATUS_CLASS = {
  WAIT_AI: 'badge-default',
  AI_RUNNING: 'badge-info',
  NEED_MATERIAL: 'badge-warning',
  WAIT_HUMAN: 'badge-warning',
  PASS: 'badge-success',
  ON_LEAVE: 'badge-success',
  REJECT: 'badge-danger'
}

export function leaveStatusText(status) {
  return STATUS_TEXT[status] || status
}

export function leaveStatusClass(status) {
  return STATUS_CLASS[status] || 'badge-default'
}
