/**
 * Quartz Cron 表达式规则：秒 分 时 日 月 周 [年]。
 * 前端输入即时提示与后端 Bean Validation 共用同一字段约束定义。
 */
const FIELD_RANGES = [
  { name: '秒', min: 0, max: 59 },
  { name: '分', min: 0, max: 59 },
  { name: '时', min: 0, max: 23 },
  { name: '日', min: 1, max: 31, allowQuestion: true, allowLastDay: true },
  { name: '月', min: 1, max: 12, names: 'JAN,FEB,MAR,APR,MAY,JUN,JUL,AUG,SEP,OCT,NOV,DEC' },
  { name: '周', min: 1, max: 7, names: 'SUN,MON,TUE,WED,THU,FRI,SAT', allowQuestion: true, allowLastDay: true },
] as const

const YEAR_RANGE = { name: '年', min: 1970, max: 2199 } as const
const MAX_STEP_LENGTH = 5

interface FieldRule {
  readonly name: string
  readonly min: number
  readonly max: number
  readonly names?: string
  readonly allowQuestion?: boolean
  readonly allowLastDay?: boolean
}

/** 校验单个逗号分隔片段；返回 null 表示合法。 */
function validatePart(part: string, rule: FieldRule): string | null {
  if (!part) return '不能为空或包含多余逗号'

  const slashIndex = part.indexOf('/')
  const range = slashIndex >= 0 ? part.slice(0, slashIndex) : part
  if (slashIndex >= 0) {
    const step = part.slice(slashIndex + 1)
    if (step.length > MAX_STEP_LENGTH) return '递增步长最多 5 位'
    if (!/^\d+$/.test(step) || Number(step) <= 0) return '递增步长必须为正整数'
  }
  if (range === '*') return null
  if (range === '?') return rule.allowQuestion ? null : '不支持 ?'

  const dashIndex = range.indexOf('-')
  if (dashIndex > 0) {
    return validateValue(range.slice(0, dashIndex), rule)
      ?? validateValue(range.slice(dashIndex + 1), rule)
  }
  if (dashIndex === 0 || range.indexOf('-', dashIndex + 1) >= 0) return '区间格式错误'

  if (range === 'L') return rule.allowLastDay ? null : '不支持 L'
  if (rule.names && /^[A-Z]{3}#[1-5]$/.test(range)) return validateValue(range.slice(0, -2), rule)
  if (rule.names && /^[A-Z]{3}L[1-7]$/.test(range)) return validateValue(range.slice(0, -2), rule)
  if (/^\d+L$/.test(range)) return validateValue(range.slice(0, -1), rule)
  if (/^\d+W$/.test(range)) return validateValue(range.slice(0, -1), rule)

  return validateValue(range, rule)
}

/** 校验单个字段的全部片段。 */
function validateField(field: string, rule: FieldRule): string | null {
  for (const part of field.split(',')) {
    const error = validatePart(part, rule)
    if (error) return `${rule.name}字段${error}`
  }
  return null
}

function validateValue(value: string, rule: FieldRule): string | null {
  if (!value) return '取值不能为空'
  if (/^\d+$/.test(value)) {
    const number = Number(value)
    if (number < rule.min || number > rule.max) {
      return `取值必须在 ${rule.min}~${rule.max} 之间`
    }
    return null
  }
  if (rule.names?.split(',').includes(value.toUpperCase())) return null
  return '取值非法'
}

/** 返回中文错误提示；合法时返回 null。 */
export function validateCronExpression(value: string): string | null {
  if (!value.trim()) return 'Cron 表达式不能为空'
  const fields = value.trim().split(/\s+/)
  if (fields.length !== 6 && fields.length !== 7) {
    return 'Cron 表达式必须为 6 或 7 位：秒 分 时 日 月 周 [年]'
  }
  for (let index = 0; index < FIELD_RANGES.length; index += 1) {
    const error = validateField(fields[index], FIELD_RANGES[index])
    if (error) return error
  }
  if (fields.length === 7) {
    const error = validateField(fields[6], YEAR_RANGE)
    if (error) return error
  }
  return null
}

export const CRON_EXAMPLES = [
  '0 0/5 * * * ?  每 5 分钟执行一次',
  '0 0 12 ? * MON-FRI  工作日每天 12:00',
  '0 15 10 ? * 6L 2026  2026 年每月最后一个周五 10:15',
]
