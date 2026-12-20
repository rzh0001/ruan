'use client'

import { useCallback, useEffect, useRef, useState } from 'react'
import Link from 'next/link'
import { useParams } from 'next/navigation'
import { AlertCircle, CheckCircle2, Loader2, RotateCcw } from 'lucide-react'

import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { authApi } from '@/lib/auth'

type ActivateState = 'loading' | 'success' | 'error'

/**
 * 把激活接口的错误文案整理成用户可读的提示。
 * 后端未找到令牌 / 令牌过期时抛 BusinessException（转发后为 HTTP 200 + 业务码非 200），
 * 常见文案：「激活链接错误」「激活链接失效」「激活链接已失效」。
 */
export function activateErrorMessage(message?: string): string {
  if (!message) return '激活失败，请稍后重试'
  if (message.includes('失效') || message.includes('过期')) {
    return '激活链接已失效或已过期，请重新注册或联系管理员重新发送激活邮件。'
  }
  if (message.includes('激活链接')) {
    return '激活链接无效，请确认链接是否完整或联系管理员。'
  }
  return message
}

interface ActivateResult {
  /** 该结果对应的 token，用于在 token 变化时忽略旧结果 */
  token: string
  state: 'success' | 'error'
  errorMessage: string
}

export default function ActivatePage() {
  const params = useParams()
  const token = (params?.token as string | undefined) ?? ''
  const [result, setResult] = useState<ActivateResult | null>(null)
  // 重试计数：仅用于让自动激活 effect 在同一 token 下也能重新发请求（0 表示正常自动激活）
  const [attempt, setAttempt] = useState(0)
  // 记录最近一次已发起请求的 token（以及请求轮次）：
  // - StrictMode 下 effect 重复触发同一个 token 时不重复请求（第二次可能因令牌已被消费而误报失败）；
  // - 同一个组件实例内 token 变化时要重新激活；
  // - 重试按钮让同一个 token 也能重新发请求（轮次变化）。
  const requestedTokenRef = useRef<string | null>(null)
  const requestedAttemptRef = useRef(0)
  // 组件卸载后忽略回调，避免在已卸载组件上 setState
  const mountedRef = useRef(true)

  useEffect(() => {
    mountedRef.current = true
    return () => {
      mountedRef.current = false
    }
  }, [])

  useEffect(() => {
    if (!token) return
    // 同一个 token 的同一轮次只请求一次（真 StrictMode 下 effect 的两次执行也只会发出一次）
    if (requestedTokenRef.current === token && requestedAttemptRef.current === attempt) return
    requestedTokenRef.current = token
    requestedAttemptRef.current = attempt

    authApi.activate(token)
      .then(() => {
        if (!mountedRef.current) return
        setResult({ token, state: 'success', errorMessage: '' })
      })
      .catch((err) => {
        if (!mountedRef.current) return
        setResult({
          token,
          state: 'error',
          errorMessage: activateErrorMessage(err instanceof Error ? err.message : undefined),
        })
      })
  }, [token, attempt])

  const handleRetry = useCallback(() => {
    if (!token) return
    // 清空旧结果回到 loading，并递增重试轮次触发 effect 重新请求同一个 token
    setResult(null)
    setAttempt((n) => n + 1)
  }, [token])

  // 结果必须属于当前 token，否则视为仍在 loading（token 切换后的首次渲染）
  const currentResult = result && result.token === token ? result : null
  // 重试中：attempt 变化后旧结果已清空，等待新结果期间保持 loading
  const effectiveState: ActivateState = !token
    ? 'error'
    : currentResult
      ? currentResult.state
      : 'loading'
  const effectiveErrorMessage = !token
    ? '激活链接无效，请确认链接是否完整。'
    : currentResult?.errorMessage ?? ''

  return (
    <div className="min-h-screen flex items-center justify-center bg-muted/50 py-12 px-4 sm:px-6 lg:px-8">
      <div className="max-w-md w-full space-y-8">
        <div>
          <h2 className="mt-6 text-center text-3xl font-extrabold text-foreground">
            账户激活
          </h2>
          <p className="mt-2 text-center text-sm text-muted-foreground">
            通过注册邮件中的激活链接激活账户
          </p>
        </div>
        <Card className="w-full">
          <CardHeader>
            <CardTitle className="text-2xl font-bold text-center">
              {effectiveState === 'loading' ? '正在激活...' : effectiveState === 'success' ? '激活成功' : '激活失败'}
            </CardTitle>
            <CardDescription className="text-center">
              {effectiveState === 'loading' && '正在校验激活链接，请稍候'}
              {effectiveState === 'success' && '您的账户已激活，现在可以登录系统'}
              {effectiveState === 'error' && '激活链接无法使用'}
            </CardDescription>
          </CardHeader>
          <CardContent className="space-y-4">
            {effectiveState === 'loading' && (
              <div className="flex flex-col items-center gap-2 py-4 text-muted-foreground">
                <Loader2 className="size-8 animate-spin text-primary" aria-hidden="true" />
                <p className="text-sm">正在校验激活链接…</p>
              </div>
            )}

            {effectiveState === 'success' && (
              <>
                <div className="flex flex-col items-center gap-2 py-2 text-center">
                  <CheckCircle2 className="size-10 text-primary" aria-hidden="true" />
                  <p className="text-sm text-muted-foreground">账户激活成功，请登录。</p>
                </div>
                <Button asChild className="w-full">
                  <Link href="/login">前往登录</Link>
                </Button>
              </>
            )}

            {effectiveState === 'error' && (
              <>
                <div className="flex flex-col items-center gap-2 py-2 text-center">
                  <AlertCircle className="size-10 text-destructive" aria-hidden="true" />
                  <p className="text-sm text-muted-foreground">{effectiveErrorMessage}</p>
                </div>
                <div className="flex flex-col gap-2">
                  {token && (
                    <Button type="button" variant="secondary" className="w-full" onClick={handleRetry}>
                      <RotateCcw className="size-4" aria-hidden="true" />
                      重试激活
                    </Button>
                  )}
                  <Button asChild className="w-full">
                    <Link href="/login">返回登录</Link>
                  </Button>
                  <Button asChild variant="outline" className="w-full">
                    <Link href="/register">重新注册</Link>
                  </Button>
                </div>
              </>
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  )
}
