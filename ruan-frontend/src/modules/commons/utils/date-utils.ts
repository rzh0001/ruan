/**
 * 前端日期工具类
 *
 * 统一封装 date-fns 的日期格式化操作，匹配后端 DateTimeFormatterUtil 的格式约定。
 * 所有前端模块必须通过此类处理日期格式化，禁止直接调用 toLocaleDateString / toLocaleString。
 *
 * 默认格式（与后端一致）：
 *   - 日期时间：yyyy-MM-dd HH:mm:ss
 *   - 日期：     yyyy-MM-dd
 *   - 时间：     HH:mm:ss
 */

import { format as dfFormat } from 'date-fns'

// ==================== 格式常量（与后端 DateTimeConstants 对应） ====================

export const DATE_TIME_PATTERN = 'yyyy-MM-dd HH:mm:ss'
export const DATE_PATTERN = 'yyyy-MM-dd'
export const TIME_PATTERN = 'HH:mm:ss'
export const DATE_TIME_SHORT_PATTERN = 'yyyy-MM-dd HH:mm'

// ==================== 内部工具 ====================

/**
 * 将多种输入类型统一转为 Date 对象
 * @returns Date 对象，无效输入返回 null
 */
function toDate(date: Date | string | number | null | undefined): Date | null {
  if (date == null) return null
  if (date instanceof Date) return isNaN(date.getTime()) ? null : date
  if (typeof date === 'string' || typeof date === 'number') {
    const d = new Date(date)
    return isNaN(d.getTime()) ? null : d
  }
  return null
}

// ==================== 公开方法 ====================

/**
 * 按指定 pattern 格式化日期
 * @param date   日期（Date / ISO 字符串 / 时间戳 / null / undefined）
 * @param pattern date-fns 格式字符串，默认 yyyy-MM-dd
 * @returns 格式化后的字符串，无效或空返回 '-'
 */
export function formatDate(
  date: Date | string | number | null | undefined,
  pattern: string = DATE_PATTERN,
): string {
  const d = toDate(date)
  if (!d) return '-'
  return dfFormat(d, pattern)
}

/**
 * 格式化为 yyyy-MM-dd HH:mm:ss（匹配后端 Jackson 默认日期格式）
 * 用于需要与后端交互的日期时间字段。
 */
export function formatDateTime(
  date: Date | string | number | null | undefined,
): string {
  return formatDate(date, DATE_TIME_PATTERN)
}

/**
 * 格式化为 yyyy-MM-dd（仅日期，无时间）
 * 用于列表/表格中的日期列展示。
 */
export function formatDateOnly(
  date: Date | string | number | null | undefined,
): string {
  return formatDate(date, DATE_PATTERN)
}

/**
 * 格式化为 yyyy-MM-dd HH:mm（不包含秒）
 * 用于需要简洁展示日期时间的场景。
 */
export function formatDateTimeShort(
  date: Date | string | number | null | undefined,
): string {
  return formatDate(date, DATE_TIME_SHORT_PATTERN)
}

/**
 * 获取当前时间的格式化字符串
 * @param pattern 格式字符串，默认 yyyy-MM-dd HH:mm:ss
 */
export function now(pattern: string = DATE_TIME_PATTERN): string {
  return dfFormat(new Date(), pattern)
}

/**
 * 获取当前日期的格式化字符串
 * @param pattern 格式字符串，默认 yyyy-MM-dd
 */
export function today(pattern: string = DATE_PATTERN): string {
  return dfFormat(new Date(), pattern)
}

/**
 * datetime-local 输入值 → 后端 LocalDateTime 接受的 yyyy-MM-dd HH:mm:ss。
 * 空值返回 undefined，由调用方决定是否转为 null（永不过期）。
 */
export function toApiDateTime(value?: string): string | undefined {
  if (!value) return undefined
  const normalized = value.replace('T', ' ')
  return normalized.length === 16 ? `${normalized}:00` : normalized
}

/** 后端 yyyy-MM-dd HH:mm:ss → datetime-local 输入值 */
export function toLocalDateTime(value?: string | null): string {
  if (!value) return ''
  return value.replace(' ', 'T').slice(0, 16)
}
