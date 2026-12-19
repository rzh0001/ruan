'use client'

import { useEffect, useMemo, useState, type FormEvent } from 'react'
import Link from 'next/link'
import { AlertCircle, Check, Circle, KeyRound, Loader2, LockKeyhole, Mail, User, UserRound } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { PasswordInput } from '@/components/ui/password-input'
import { Alert, AlertDescription } from '@/components/ui/alert'
import { ButtonLoading } from '@/components/Loading'
import { authApi } from '@/lib/auth'
import type { PasswordPolicy } from '@/types/auth'
import { buildPasswordChecks, firstPasswordError, passwordStrength } from '@/utils/password-policy'

interface RegisterFormState {
  loginName: string
  nickname: string
  email: string
  password: string
  confirmPassword: string
}

const emptyForm: RegisterFormState = {
  loginName: '',
  nickname: '',
  email: '',
  password: '',
  confirmPassword: '',
}

/** 与后端 RegisterReq 校验规则保持一致 */
const LOGIN_NAME_PATTERN = /^[A-Za-z0-9_\-.]+$/
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

/** 提交前的本地校验，返回第一条错误；通过返回 null */
export function validateRegisterForm(form: RegisterFormState): string | null {
  const loginName = form.loginName.trim()
  if (!loginName) return '请输入登录名'
  if (loginName.length < 3 || loginName.length > 20) return '登录名长度必须在 3-20 个字符之间'
  if (!LOGIN_NAME_PATTERN.test(loginName)) return '登录名只能包含字母、数字、下划线、点和短横线'
  const nickname = form.nickname.trim()
  if (nickname.length > 50) return '昵称长度不能超过 50 个字符'
  const email = form.email.trim()
  if (!email) return '请输入邮箱'
  if (!EMAIL_PATTERN.test(email)) return '邮箱格式不正确'
  if (!form.password) return '请输入密码'
  if (form.password !== form.confirmPassword) return '两次输入的密码不一致'
  return null
}

export interface RegisterFormProps {
  /**
   * 注册成功后的回调（由注册页处理：展示「查收激活邮件」结果或跳转登录）。
   * 未传时仅展示成功提示。
   */
  onRegistered?: (loginName: string) => void
}

/**
 * 注册表单。
 *
 * 交互与登录页一致：登录名 / 昵称 / 邮箱 / 密码（PasswordInput + 强度提示）/ 确认密码。
 * 密码强度规则来自公开接口 /api/public/password-policy，与后端校验联动，不写死阈值。
 * 注册成功后不直接登录：后端 auto-activate 决定「直接激活」或「邮件激活」，
 * 前端无法感知该配置，因此统一以「查收激活邮件 + 可尝试直接登录」的文案收尾。
 */
export function RegisterForm({ onRegistered }: RegisterFormProps) {
  const [form, setForm] = useState<RegisterFormState>(emptyForm)
  const [policy, setPolicy] = useState<PasswordPolicy | null>(null)
  const [policyState, setPolicyState] = useState<'loading' | 'ready' | 'error'>('loading')
  const [submitting, setSubmitting] = useState(false)
  const [error, setError] = useState('')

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

  const setField = (field: keyof RegisterFormState, value: string) => {
    setForm((prev) => ({ ...prev, [field]: value }))
  }

  const checks = useMemo(
    () => (policy && form.password ? buildPasswordChecks(form.password, policy) : []),
    [form.password, policy],
  )
  const strength = !form.password || checks.length === 0 ? 0 : passwordStrength(checks)

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault()
    setError('')
    const localError = validateRegisterForm(form)
    if (localError) {
      setError(localError)
      return
    }
    if (!policy) {
      setError('密码策略加载失败，后端服务可能不可用，请稍后重试')
      return
    }
    // 强度的最终判定以服务端策略为准（文案与后端一致）
    const passwordError = firstPasswordError(form.password, policy)
    if (passwordError) {
      setError(passwordError)
      return
    }
    try {
      setSubmitting(true)
      await authApi.register({
        loginName: form.loginName.trim(),
        password: form.password,
        email: form.email.trim(),
        nickname: form.nickname.trim() || undefined,
      })
      onRegistered?.(form.loginName.trim())
    } catch (err) {
      setError(err instanceof Error ? err.message : '注册失败，请稍后重试')
    } finally {
      setSubmitting(false)
    }
  }

  // 注册通道开关（security.register.enabled）：关闭时后端会拒绝，前端直接提示而不是让用户白填
  if (policyState === 'ready' && policy && policy.registerEnabled === false) {
    return (
      <div className="flex flex-col items-center gap-3 py-4 text-center">
        <AlertCircle className="size-8 text-muted-foreground" aria-hidden="true" />
        <p className="text-sm text-muted-foreground">
          注册通道已关闭，请联系管理员创建账户。
        </p>
        <Link href="/login" className="text-sm text-primary underline-offset-4 hover:underline">
          返回登录
        </Link>
      </div>
    )
  }

  return (
    <form onSubmit={handleSubmit} className="space-y-4" noValidate>
      <div className="grid gap-2">
        <Label htmlFor="register-login-name">登录名</Label>
        <div className="relative">
          <UserRound className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
          <Input
            id="register-login-name"
            name="loginName"
            autoComplete="username"
            value={form.loginName}
            onChange={(e) => setField('loginName', e.target.value)}
            placeholder="3-20 个字符，用于登录"
            className="pl-9"
            disabled={submitting}
          />
        </div>
      </div>

      <div className="grid gap-2">
        <Label htmlFor="register-nickname">昵称（选填）</Label>
        <div className="relative">
          <User className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
          <Input
            id="register-nickname"
            name="nickname"
            autoComplete="nickname"
            value={form.nickname}
            onChange={(e) => setField('nickname', e.target.value)}
            placeholder="显示名称，最多 50 个字符"
            className="pl-9"
            disabled={submitting}
          />
        </div>
      </div>

      <div className="grid gap-2">
        <Label htmlFor="register-email">邮箱</Label>
        <div className="relative">
          <Mail className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
          <Input
            id="register-email"
            name="email"
            type="email"
            autoComplete="email"
            value={form.email}
            onChange={(e) => setField('email', e.target.value)}
            placeholder="用于激活账户与找回密码"
            className="pl-9"
            disabled={submitting}
          />
        </div>
      </div>

      <div className="grid gap-2">
        <Label htmlFor="register-password">密码</Label>
        <div className="relative">
          <KeyRound className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
          <PasswordInput
            id="register-password"
            name="password"
            autoComplete="new-password"
            value={form.password}
            onChange={(e) => setField('password', e.target.value)}
            placeholder="请输入密码"
            className="pl-9"
            disabled={submitting}
          />
        </div>
        {form.password && policy && (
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

      {policy && form.password && (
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

      <div className="grid gap-2">
        <Label htmlFor="register-confirm-password">确认密码</Label>
        <div className="relative">
          <LockKeyhole className="pointer-events-none absolute left-3 top-1/2 size-4 -translate-y-1/2 text-muted-foreground" aria-hidden="true" />
          <PasswordInput
            id="register-confirm-password"
            name="confirmPassword"
            autoComplete="new-password"
            value={form.confirmPassword}
            onChange={(e) => setField('confirmPassword', e.target.value)}
            placeholder="请再次输入密码"
            className="pl-9"
            disabled={submitting}
          />
        </div>
      </div>

      {error && (
        <Alert variant="destructive">
          <AlertCircle className="size-4" />
          <AlertDescription>{error}</AlertDescription>
        </Alert>
      )}

      <Button type="submit" className="w-full" disabled={submitting || policyState !== 'ready'}>
        {submitting ? (
          <ButtonLoading text="注册中..." />
        ) : (
          <>
            <UserRound className="h-4 w-4" />
            注册
          </>
        )}
      </Button>

      <p className="text-center text-sm text-muted-foreground">
        已有账号？
        <Link href="/login" className="ml-1 text-primary underline-offset-4 hover:underline">
          立即登录
        </Link>
      </p>
    </form>
  )
}
