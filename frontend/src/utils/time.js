export function timeAgo(value) {
  if (!value) return ''
  const target = new Date(String(value).replace(' ', 'T')).getTime()
  const diff = Date.now() - target
  if (diff < 60_000) return '刚刚'
  if (diff < 3_600_000) return `${Math.floor(diff / 60_000)} 分钟前`
  if (diff < 86_400_000) return `${Math.floor(diff / 3_600_000)} 小时前`
  if (diff < 7 * 86_400_000) return `${Math.floor(diff / 86_400_000)} 天前`
  return String(value).replace('T', ' ').slice(0, 10)
}
