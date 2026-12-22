'use client'

import { useEffect, useMemo, useState, type FormEvent } from 'react'
import { AlertCircle, Check, Circle, KeyRound, Loader2, LockKeyhole, ShieldCheck } from 'lucide-react'
import { toast } from 'sonner'

import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import { Button } from '@/components/ui/button'
import { Label } from '@/components/ui/label'
import { PasswordInput } from '@/components/ui/password-input'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { authApi } from '@/lib/auth'
import { useAuthStore } from '@/stores/auth'
import type { PasswordPolicy } from '@/types/auth'
import { buildPasswordChecks, firstPasswordError, passwordStrength } from '@/utils/password-policy'

interface ForceChangePasswordDialogProps {
  /** 是否显示（由 auth store 的 mustChangePassword 驱动，改密成功后自动关闭） */
  open: boolean
  /** 改密成功后的回调（通常用于跳转目标页/刷新菜单） */
  onSuccess?: () => void
  /** 用户主动退出登录（强制改密期间唯一可做的另一件事） */
  onLogout?: () => void
}

interface ForcePasswordForm {
  oldPassword: string
  newPassword: string
  confirmPassword: string
}

const emptyForm: ForcePasswordForm = {
  oldPassword: '',
  newPassword: '',
  confirmPassword: '',
}

/**
 * 强制修改密码弹窗。
 *
 * 触发来源：
 * 1. 登录响应 mustChangePassword=true（首登/重置密码/密码过期）；
 * 2. 任意接口被 MustChangePasswordInterceptor 拦截（业务异常文案含「必须先修改密码」）。
 *
 * 弹窗不可通过点击遮罩/ESC 关闭（Dialog 默认 onInteractOutside 已 preventDefault），
 * 只能改密成功后关闭，或退出登录。
 */
export function ForceChangePasswordDialog({ open, onSuccess, onLogout }: ForceChangePasswordDialogProps) {
  const [form, setForm] = useState<ForcePasswordForm>(emptyForm)
  const [saving, setSaving] = useState(false)
  const [policy, setPolicy] = useState<PasswordPolicy | null>(null)
  const [policyState, setPolicyState] = useState<'loading' | 'ready' | 'error'>('loading')
  const [error, setError] = useState('')

  // 每次重新打开（open 由 false → true）时重置表单/错误与策略加载态。
  // 用「渲染期状态调整」而不是在 useEffect 里 setState：避免 react-hooks/set-state-in-effect
  // 的级联渲染问题（React 官方 recommended：「调整 state 当 prop 变化」）。
  const [prevOpen, setPrevOpen] = useState(open)
  if (prevOpen !== open) {
    setPrevOpen(open)
    if (open) {
      setForm(emptyForm)
      setError('')
      setPolicyState('loading')
    }
  }

  useEffect(() => {
    if (!open) return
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
  }, [open])

  const setField = (field: keyof ForcePasswordForm, value: string) => {
    setForm((prev) => ({ ...prev, [field]: value }))
  }

  const checks = useMemo(
    () => (policy && form.newPassword ? buildPasswordChecks(form.newPassword, policy) : []),
    [form.newPassword, policy],
  )
  const strength = !form.newPassword || checks.length === 0 ? 0 : passwordStrength(checks)

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    if (!form.oldPassword || !form.newPassword) {
      setError('请填写原密码和新密码')
      return
    }
    if (!policy) {
      setError('密码策略加载失败，请稍后重试')
      return
    }
    const passwordError = firstPasswordError(form.newPassword, policy)
    if (passwordError) {
      setError(passwordError)
      return
    }
    if (form.newPassword !== form.confirmPassword) {
      setError('两次输入的新密码不一致')
      return
    }
    try {
      setSaving(true)
      await authApi.changePassword({
        oldPassword: form.oldPassword,
        newPassword: form.newPassword,
      })
      // 后端 changePassword 成功后 afterCommit 已清除会话级强制改密标记，
      // 这里同步清前端状态，放行后续菜单等请求。
      useAuthStore.getState().setMustChangePassword(false)
      setForm(emptyForm)
      toast.success('密码修改成功')
      onSuccess?.()
    } catch (err) {
      setError(err instanceof Error ? err.message : '密码修改失败')
    } finally {
      setSaving(false)
    }
  }

  return (
    <Dialog open={open} onOpenChange={() => { /* 强制改密期间禁止通过遮罩/ESC 关闭 */ }}>
      <DialogContent
        showCloseButton={false}
        className="sm:max-w-md"
        onEscapeKeyDown={(e) => e.preventDefault()}
      >
        <DialogHeader>
          <DialogTitle className="flex items-center gap-2">
            <ShieldCheck className="size-5 text-primary" aria-hidden="true" />
            请先修改密码
          </DialogTitle>
          <DialogDescription>
            首次登录或密码已过期，必须先修改密码才能使用系统其他功能。
          </DialogDescription>
        </DialogHeader>

        <form onSubmit={handleSubmit} className="flex flex-col gap-4">
          <div className="grid gap-2">
            <Label htmlFor="force-pwd-old">原密码</Label>
            <div className="relative">
              <LockKeyhole className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <PasswordInput
                id="force-pwd-old"
                autoComplete="current-password"
                value={form.oldPassword}
                onChange={(e) => setField('oldPassword', e.target.value)}
                placeholder="请输入原密码"
                className="pl-9"
                disabled={saving}
              />
            </div>
          </div>

          <div className="grid gap-2">
            <Label htmlFor="force-pwd-new">新密码</Label>
            <div className="relative">
              <KeyRound className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <PasswordInput
                id="force-pwd-new"
                autoComplete="new-password"
                value={form.newPassword}
                onChange={(e) => setField('newPassword', e.target.value)}
                placeholder="请输入新密码"
                className="pl-9"
                disabled={saving}
              />
            </div>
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
                密码策略加载失败，请重试
              </p>
            )}
          </div>

          <div className="grid gap-2">
            <Label htmlFor="force-pwd-confirm">确认新密码</Label>
            <div className="relative">
              <ShieldCheck className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
              <PasswordInput
                id="force-pwd-confirm"
                autoComplete="new-password"
                value={form.confirmPassword}
                onChange={(e) => setField('confirmPassword', e.target.value)}
                placeholder="请再次输入新密码"
                className="pl-9"
                disabled={saving}
              />
            </div>
          </div>

          {policy && form.newPassword && (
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

          {error && (
            <Alert variant="destructive">
              <AlertCircle className="size-4" />
              <AlertDescription>{error}</AlertDescription>
            </Alert>
          )}

          <div className="flex flex-col gap-2 sm:flex-row sm:justify-end">
            {onLogout && (
              <Button type="button" variant="outline" onClick={onLogout} disabled={saving}>
                退出登录
              </Button>
            )}
            <Button type="submit" disabled={saving || policyState !== 'ready'}>
              {saving ? <Loader2 className="size-4 animate-spin" /> : <KeyRound className="size-4" />}
              修改密码
            </Button>
          </div>
        </form>
      </DialogContent>
    </Dialog>
  )
}
