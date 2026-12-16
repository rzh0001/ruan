'use client'

import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { toast } from 'sonner'
import { AlertCircle, Check, Circle, KeyRound, Loader2, LockKeyhole, ShieldCheck } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { authApi } from '@/lib/auth'
import type { PasswordPolicy } from '@/types/auth'
import { ProfileSection } from './ProfileSection'

interface PasswordFormState {
  oldPassword: string
  newPassword: string
  confirmPassword: string
}

interface PasswordCheck {
  label: string
  passed: boolean
}

const emptyForm: PasswordFormState = {
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
}

/** 按启用的规则生成校验项，文案与后端 PasswordPolicyServiceImpl 保持一致 */
function buildChecks(password: string, policy: PasswordPolicy): PasswordCheck[] {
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
function firstPasswordError(password: string, policy: PasswordPolicy): string | null {
  if (!password) return '密码不能为空'
  if (password.length < policy.minLength) return `密码长度不能少于 ${policy.minLength} 个字符`
  if (password.length > policy.maxLength) return `密码长度不能超过 ${policy.maxLength} 个字符`
  if (policy.requireUpper && !/[A-Z]/.test(password)) return '密码必须包含至少一个大写字母'
  if (policy.requireLower && !/[a-z]/.test(password)) return '密码必须包含至少一个小写字母'
  if (policy.requireDigit && !/[0-9]/.test(password)) return '密码必须包含至少一个数字'
  if (policy.requireSpecial && !/[^A-Za-z0-9]/.test(password)) return '密码必须包含至少一个特殊字符'
  return null
}

export function PasswordPanel() {
  const [form, setForm] = useState<PasswordFormState>(emptyForm)
  const [saving, setSaving] = useState(false)
  const [policy, setPolicy] = useState<PasswordPolicy | null>(null)
  const [policyState, setPolicyState] = useState<'loading' | 'ready' | 'error'>('loading')

  useEffect(() => {
    let active = true
    authApi.getPasswordPolicy()
      .then((res) => {
        if (!active) return
        setPolicy(res.data)
        setPolicyState('ready')
      })
      .catch(() => {
        if (active) setPolicyState('error')
      })
    return () => { active = false }
  }, [])

  const setField = (field: keyof PasswordFormState, value: string) => {
    setForm((prev) => ({ ...prev, [field]: value }))
  }

  const checks = useMemo(
    () => (policy && form.newPassword ? buildChecks(form.newPassword, policy) : []),
    [form.newPassword, policy],
  )

  // 强度按已满足规则占比计算（而非写死长度阈值），与后端配置联动
  const strength = !form.newPassword || checks.length === 0
    ? 0
    : Math.max(1, Math.ceil((checks.filter((c) => c.passed).length / checks.length) * 4))

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!form.oldPassword || !form.newPassword) {
      toast.error('请填写原密码和新密码')
      return
    }
    if (!policy) {
      toast.error('密码策略加载失败，请刷新页面重试')
      return
    }
    const passwordError = firstPasswordError(form.newPassword, policy)
    if (passwordError) {
      toast.error(passwordError)
      return
    }
    if (form.newPassword !== form.confirmPassword) {
      toast.error('两次输入的新密码不一致')
      return
    }
    try {
      setSaving(true)
      await authApi.changePassword({
        oldPassword: form.oldPassword,
        newPassword: form.newPassword,
      })
      setForm(emptyForm)
      toast.success('密码修改成功')
    } catch (err) {
      toast.error(err instanceof Error ? err.message : '密码修改失败')
    } finally {
      setSaving(false)
    }
  }

  return (
    <ProfileSection step="02" title="修改密码">
      <form onSubmit={handleSubmit} className="flex flex-col gap-5">
        <div className="grid gap-4">
          <div className="grid gap-2">
            <Label htmlFor="pwd-old">原密码</Label>
            <div className="relative">
              <LockKeyhole className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <Input
                id="pwd-old"
                type="password"
                autoComplete="current-password"
                value={form.oldPassword}
                onChange={(e) => setField('oldPassword', e.target.value)}
                placeholder="请输入原密码"
                className="pl-9"
              />
            </div>
          </div>
          <div className="grid gap-2">
            <Label htmlFor="pwd-new">新密码</Label>
            <div className="relative">
              <KeyRound className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <Input
                id="pwd-new"
                type="password"
                autoComplete="new-password"
                value={form.newPassword}
                onChange={(e) => setField('newPassword', e.target.value)}
                placeholder="请输入新密码"
                className="pl-9"
              />
            </div>
            {/* 按后端下发的配置实时展示规则满足情况；策略未就绪时不写死阈值 */}
            {form.newPassword && policy && (
              <ul className="flex flex-wrap gap-x-4 gap-y-1.5 pt-1">
                {checks.map((check) => (
                  <li
                    key={check.label}
                    className={`inline-flex items-center gap-1 text-xs ${check.passed ? 'text-primary' : 'text-muted-foreground'}`}
                  >
                    {check.passed ? <Check className="size-3.5" /> : <Circle className="size-3.5" />}
                    {check.label}
                  </li>
                ))}
              </ul>
            )}
            {policyState === 'loading' && (
              <p className="flex items-center gap-1.5 pt-1 text-xs text-muted-foreground">
                <Loader2 className="size-3.5 animate-spin" />
                正在加载密码策略…
              </p>
            )}
            {policyState === 'error' && (
              <p className="flex items-center gap-1.5 pt-1 text-xs text-destructive">
                <AlertCircle className="size-3.5" />
                密码策略加载失败，请刷新页面重试
              </p>
            )}
          </div>
          <div className="grid gap-2">
            <Label htmlFor="pwd-confirm">确认新密码</Label>
            <div className="relative">
              <ShieldCheck className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <Input
                id="pwd-confirm"
                type="password"
                autoComplete="new-password"
                value={form.confirmPassword}
                onChange={(e) => setField('confirmPassword', e.target.value)}
                placeholder="请再次输入新密码"
                className="pl-9"
              />
            </div>
          </div>
        </div>
        {policy && (
          <div className="flex items-center gap-2" aria-label={`密码强度：${strength}`}>
            {[1, 2, 3, 4].map((level) => (
              <span
                key={level}
                className={`h-1 flex-1 rounded-full ${level <= strength ? 'bg-primary' : 'bg-muted'}`}
              />
            ))}
            <span className="w-8 text-right text-xs text-muted-foreground">
              {['', '弱', '较弱', '中', '强'][strength]}
            </span>
          </div>
        )}
        <div className="flex justify-end">
          <Button type="submit" disabled={saving || policyState !== 'ready'} className="bg-gradient-to-r from-primary to-primary/80 text-primary-foreground hover:from-primary/90 hover:to-primary/70">
            {saving ? <Loader2 className="size-4 animate-spin" /> : <KeyRound className="size-4" />}
            修改密码
          </Button>
        </div>
      </form>
    </ProfileSection>
  )
}
