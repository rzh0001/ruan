import type { PasswordPolicy } from '@/types/auth'

/** 密码规则校验项（文案与后端 PasswordPolicyServiceImpl 保持一致） */
export interface PasswordCheck {
  label: string
  passed: boolean
}

/**
 * 按启用的规则生成校验项，文案与后端 PasswordPolicyServiceImpl 保持一致。
 * 供个人设置改密面板与首登强制改密弹窗共用。
 */
export function buildPasswordChecks(password: string, policy: PasswordPolicy): PasswordCheck[] {
  const checks: PasswordCheck[] = [
    {
      label: `长度 ${policy.minLength}-${policy.maxLength} 位`,
      passed: password.length >= policy.minLength && password.length <= policy.maxLength,
    },
  ]
  if (policy.requireUpper) {
    checks.push({ label: '大写字母', passed: /[A-Z]/.test(password) })
  }
  if (policy.requireLower) {
    checks.push({ label: '小写字母', passed: /[a-z]/.test(password) })
  }
  if (policy.requireDigit) {
    checks.push({ label: '数字', passed: /[0-9]/.test(password) })
  }
  if (policy.requireSpecial) {
    checks.push({ label: '特殊字符', passed: /[^A-Za-z0-9]/.test(password) })
  }
  return checks
}

/** 返回第一个不满足的规则文案（与后端校验错误一致），全部满足返回 null */
export function firstPasswordError(password: string, policy: PasswordPolicy): string | null {
  if (!password) return '密码不能为空'
  if (password.length < policy.minLength) return `密码长度不能少于 ${policy.minLength} 个字符`
  if (password.length > policy.maxLength) return `密码长度不能超过 ${policy.maxLength} 个字符`
  if (policy.requireUpper && !/[A-Z]/.test(password)) return '密码必须包含至少一个大写字母'
  if (policy.requireLower && !/[a-z]/.test(password)) return '密码必须包含至少一个小写字母'
  if (policy.requireDigit && !/[0-9]/.test(password)) return '密码必须包含至少一个数字'
  if (policy.requireSpecial && !/[^A-Za-z0-9]/.test(password)) return '密码必须包含至少一个特殊字符'
  return null
}

/**
 * 按已满足规则占比计算密码强度（1-4），未输入或规则为空返回 0。
 * 强度随后端策略配置联动，不写死长度阈值。
 */
export function passwordStrength(checks: PasswordCheck[]): number {
  if (checks.length === 0) return 0
  const passed = checks.filter((c) => c.passed).length
  if (passed === 0) return 0
  return Math.max(1, Math.ceil((passed / checks.length) * 4))
}
