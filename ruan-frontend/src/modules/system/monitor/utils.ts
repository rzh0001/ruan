/** 把秒数格式化为「N 天 N 小时 N 分钟」；负数按 0 处理。 */
export function formatUptime(seconds: number): string {
  const safe = Number.isFinite(seconds) && seconds > 0 ? Math.floor(seconds) : 0
  const days = Math.floor(safe / 86400)
  const hours = Math.floor((safe % 86400) / 3600)
  const minutes = Math.floor((safe % 3600) / 60)
  const parts: string[] = []
  if (days > 0) parts.push(`${days} 天`)
  if (hours > 0) parts.push(`${hours} 小时`)
  parts.push(`${minutes} 分钟`)
  return parts.join(' ')
}

/** 把百分比（0–100）钳制后保留一位小数；异常值按 0 处理。 */
export function formatPercent(value: number): string {
  const safe = Number.isFinite(value) ? Math.min(100, Math.max(0, value)) : 0
  return `${safe.toFixed(1)}%`
}

/** 把后端返回的 epoch 毫秒格式化为本地日期时间；异常值返回空串。 */
export function formatDateTime(epochMs: number): string {
  if (!Number.isFinite(epochMs) || epochMs <= 0) return ''
  const date = new Date(epochMs)
  if (Number.isNaN(date.getTime())) return ''
  return date.toLocaleString('zh-CN', { hour12: false })
}

/** 把 MB 人类可读化，>=1024 MB 显示为 GB。 */
export function formatMemory(mb: number): string {
  const safe = Number.isFinite(mb) && mb > 0 ? mb : 0
  return safe >= 1024 ? `${(safe / 1024).toFixed(2)} GB` : `${safe.toFixed(0)} MB`
}
