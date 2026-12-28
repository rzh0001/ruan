'use client'

import { useEffect, useState } from 'react'
import Link from 'next/link'
import { useRouter } from 'next/navigation'
import { CheckCircle2, MailCheck } from 'lucide-react'
import { toast } from 'sonner'

import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Button } from '@/components/ui/button'
import { RegisterForm } from '@/components/RegisterForm'
import { useAuthStore } from '@/stores/auth'
import { fetchLandingPath } from '@/app-registry/useApps'

/**
 * 注册成功后的落点。
 *
 * 后端 app.register.auto-activate 决定账户是否直接激活（dev=true）或走邮件激活（生产默认 false），
 * 但注册接口只返回 boolean，前端无法区分。因此统一展示「注册成功 + 请查收激活邮件」，
 * 并同时提供「直接登录」入口：auto-activate=true 时可立即登录；
 * auto-activate=false 时登录会得到「账户未激活，请先激活账户」的明确提示。
 */
function RegisterSuccess({ loginName }: { loginName: string }) {
  return (
    <div className="space-y-4">
      <div className="flex flex-col items-center gap-2 text-center">
        <CheckCircle2 className="size-10 text-primary" aria-hidden="true" />
        <p className="text-base font-medium">注册成功</p>
        <p className="text-sm text-muted-foreground">
          账户 <span className="font-medium text-foreground">{loginName}</span> 已创建。
        </p>
      </div>
      <div className="flex items-start gap-2 rounded-(--radius-ui-alert) border border-border bg-muted/50 p-3 text-sm">
        <MailCheck className="mt-0.5 size-4 shrink-0 text-primary" aria-hidden="true" />
        <p className="text-muted-foreground">
          请查收注册邮箱中的激活邮件并点击激活链接完成激活；若邮箱未收到，请检查垃圾邮件。
          本地开发环境已开启自动激活时，可直接登录。
        </p>
      </div>
      <Button asChild className="w-full">
        <Link href="/login">前往登录</Link>
      </Button>
    </div>
  )
}

export default function RegisterPage() {
  const router = useRouter()
  const { token, isAuthenticated, user, mustChangePassword } = useAuthStore()
  const [registeredLoginName, setRegisteredLoginName] = useState<string | null>(null)

  // 已登录用户直接进入系统（与登录页一致：处于「必须先修改密码」时停留登录页由全局弹窗引导）
  useEffect(() => {
    if (token && isAuthenticated && user && !mustChangePassword) {
      let active = true
      void fetchLandingPath(user).then((target) => {
        if (active) router.replace(target)
      })
      return () => {
        active = false
      }
    }
  }, [token, isAuthenticated, user, mustChangePassword, router])

  const handleRegistered = (loginName: string) => {
    setRegisteredLoginName(loginName)
    toast.success('注册成功')
  }

  return (
    <div className="min-h-screen flex items-center justify-center bg-muted/50 py-12 px-4 sm:px-6 lg:px-8">
      <div className="max-w-md w-full space-y-8">
        <div>
          <h2 className="mt-6 text-center text-3xl font-extrabold text-foreground">
            创建账号
          </h2>
          <p className="mt-2 text-center text-sm text-muted-foreground">
            填写以下信息完成注册
          </p>
        </div>
        <Card className="w-full">
          <CardHeader>
            <CardTitle className="text-2xl font-bold text-center">注册</CardTitle>
            <CardDescription className="text-center">
              {registeredLoginName ? '请查收激活邮件' : '注册后请按提示激活账户'}
            </CardDescription>
          </CardHeader>
          <CardContent>
            {registeredLoginName ? (
              <RegisterSuccess loginName={registeredLoginName} />
            ) : (
              <RegisterForm onRegistered={handleRegistered} />
            )}
          </CardContent>
        </Card>
      </div>
    </div>
  )
}
