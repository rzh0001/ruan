import { describe, expect, it } from '@jest/globals'
import { z } from 'zod'
import { validateCronExpression, CRON_EXAMPLES } from './cronValidation'

describe('Cron 表达式校验', () => {
  it('接受合法的 6/7 位 Quartz 表达式', () => {
    expect(validateCronExpression('0 0/5 * * * ?')).toBeNull()
    expect(validateCronExpression('0 0 12 ? * MON-FRI')).toBeNull()
    expect(validateCronExpression('0 0 0 L * ?')).toBeNull()
    expect(validateCronExpression('0 15 10 ? * 6L 2026')).toBeNull()
  })

  it('拒绝字段越界、位数错误和非法特殊字符', () => {
    expect(validateCronExpression('0 60 * * * ?')).toContain('分字段')
    expect(validateCronExpression('0 0 24 * * ?')).toContain('时字段')
    expect(validateCronExpression('*/5 * * * *')).toContain('6 或 7 位')
    expect(validateCronExpression('0 0 0 60 * ?')).toContain('日字段')
    expect(validateCronExpression(`0 0/${'9'.repeat(21)} * * * ?`)).toContain('最多 5 位')
  })

  it('格式示例均可通过校验', () => {
    for (const example of CRON_EXAMPLES) {
      const expression = example.split(/\s{2,}/)[0]
      expect(validateCronExpression(expression)).toBeNull()
    }
  })
})

describe('任务表单 Cron 必填契约', () => {
  const schema = z.object({
    cronExpression: z
      .string()
      .min(1, 'Cron 表达式不能为空')
      .refine((value) => validateCronExpression(value) === null, {
        message: 'Cron 表达式格式非法',
      }),
  })

  it('空字符串被前端必填规则拦截', () => {
    const result = schema.safeParse({ cronExpression: '' })
    expect(result.success).toBe(false)
    if (!result.success) {
      expect(result.error.issues[0].message).toBe('Cron 表达式不能为空')
    }
  })
})
