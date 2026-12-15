const WEEKDAYS = ['周日', '周一', '周二', '周三', '周四', '周五', '周六']

export function parseDate(value) {
  if (!value) return null
  if (value instanceof Date) return value
  const [y, m, d] = String(value).slice(0, 10).split('-').map(Number)
  return new Date(y, m - 1, d)
}

export function toDateStr(date) {
  const d = parseDate(date)
  if (!d) return ''
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

export function todayStr() {
  return toDateStr(new Date())
}

export function addDays(base, days) {
  const d = parseDate(base) || new Date()
  d.setDate(d.getDate() + days)
  return toDateStr(d)
}

export function formatMoney(value) {
  const n = Number(value || 0)
  return `¥${n.toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
}

export function formatNumber(value) {
  return Number(value || 0).toLocaleString('zh-CN')
}

export function formatDateTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 16)
}

export function formatFullDateTime(value) {
  if (!value) return '—'
  return String(value).replace('T', ' ').slice(0, 19)
}

export function formatDate(value) {
  if (!value) return '—'
  return String(value).slice(0, 10)
}

export function formatTime(value) {
  if (!value) return '—'
  const s = String(value)
  if (s.includes('T')) return s.slice(11, 16)
  return s.slice(0, 5)
}

export function formatMonthDay(value) {
  if (!value) return '—'
  const d = parseDate(value)
  return `${d.getMonth() + 1}月${d.getDate()}日`
}

export function weekday(value) {
  const d = parseDate(value)
  return d ? WEEKDAYS[d.getDay()] : ''
}

export function formatDateCn(value) {
  if (!value) return '—'
  const d = parseDate(value)
  return `${d.getFullYear()}年${d.getMonth() + 1}月${d.getDate()}日 ${WEEKDAYS[d.getDay()]}`
}

export function formatDuration(minutes) {
  const total = Number(minutes || 0)
  if (total <= 0) return '—'
  const h = Math.floor(total / 60)
  const m = total % 60
  if (h === 0) return `${m}分`
  if (m === 0) return `${h}时`
  return `${h}时${m}分`
}

export function arrivalOffset(depart, arrive) {
  const a = parseDate(depart)
  const b = parseDate(arrive)
  if (!a || !b) return 0
  return Math.round((b - a) / 86400000)
}

export function relativeToNow(value) {
  if (!value) return ''
  const target = new Date(String(value).replace(' ', 'T'))
  const diff = target.getTime() - Date.now()
  if (diff <= 0) return '已过期'
  const totalMinutes = Math.floor(diff / 60000)
  const days = Math.floor(totalMinutes / 1440)
  const hours = Math.floor((totalMinutes % 1440) / 60)
  const minutes = totalMinutes % 60
  if (days > 0) return `${days}天${hours}小时后发车`
  if (hours > 0) return `${hours}小时${minutes}分后发车`
  return `${minutes}分钟后发车`
}

export function maskIdCard(value) {
  const s = String(value || '')
  if (s.length < 10) return s
  return `${s.slice(0, 4)}**********${s.slice(-4)}`
}
