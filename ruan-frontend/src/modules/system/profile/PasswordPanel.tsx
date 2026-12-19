'use client'

import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { toast } from 'sonner'
import { AlertCircle, Check, Circle, KeyRound, Loader2, LockKeyhole, ShieldCheck } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { PasswordInput } from '@/components/ui/password-input'
import { Label } from '@/components/ui/label'
import { authApi } from '@/lib/auth'
import type { PasswordPolicy } from '@/types/auth'
import { buildPasswordChecks, firstPasswordError, passwordStrength } from '@/utils/password-policy'
import { ProfileSection } from './ProfileSection'

interface PasswordFormState {
  oldPassword: string
  newPassword: string
  confirmPassword: string
}

const emptyForm: PasswordFormState = {
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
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
    () => (policy && form.newPassword ? buildPasswordChecks(form.newPassword, policy) : []),
    [form.newPassword, policy],
  )

  // 强度按已满足规则占比计算（而非写死长度阈值），与后端配置联动
  const strength = !form.newPassword || checks.length === 0 ? 0 : passwordStrength(checks)

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    if (!form.oldPassword || !form.newPassword) {
      toast.error('请填写原密码和新密码')
      return
    }
    if (!policy) {
      toast.error('密码策略加载失败，后端服务可能不可用，请稍后重试')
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
              <PasswordInput
                id="pwd-old"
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
              <PasswordInput
                id="pwd-new"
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
                密码策略加载失败，后端服务可能不可用，请稍后重试
              </p>
            )}
          </div>
          <div className="grid gap-2">
            <Label htmlFor="pwd-confirm">确认新密码</Label>
            <div className="relative">
              <ShieldCheck className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <PasswordInput
                id="pwd-confirm"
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
