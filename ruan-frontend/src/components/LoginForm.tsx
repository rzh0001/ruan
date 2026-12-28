'use client'

import { useState } from 'react'
import Link from 'next/link'
import { useRouter } from 'next/navigation'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { LogIn } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { PasswordInput } from '@/components/ui/password-input'
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '@/components/ui/card'
import { Form, FormControl, FormField, FormItem, FormLabel, FormMessage } from '@/components/ui/form'

import { useAuthStore } from '@/stores/auth'
import { authApi } from '@/lib/auth'
import { ButtonLoading } from '@/components/Loading'
import { resolveRedirectTarget } from '@/utils/auth-utils'
import { fetchLandingPath } from '@/app-registry/useApps'

const loginSchema = z.object({
  loginName: z.string().min(3, '登录名至少3个字符').max(20, '登录名最多20个字符'),
  password: z.string().min(6, '密码至少6个字符').max(20, '密码最多20个字符'),
})

type LoginFormData = z.infer<typeof loginSchema>

export function LoginForm() {
  const router = useRouter()
  const login = useAuthStore(state => state.login)
  const [isLoading, setIsLoading] = useState(false)
  const [error, setError] = useState('')

  const form = useForm<LoginFormData>({
    resolver: zodResolver(loginSchema),
    defaultValues: {
      loginName: '',
      password: '',
    },
  })

  const onSubmit = async (data: LoginFormData) => {
    try {
      setIsLoading(true)
      setError('')
      
      const response = await authApi.login(data)
      login(response.data)

      // 首登/重置密码/密码过期：后端返回 mustChangePassword=true 且会话被 MustChangePasswordInterceptor 拦截，
      // 此时不能进入业务页面（菜单等接口会被拒），停留在登录页由全局强制改密弹窗引导改密。
      if (response.data.mustChangePassword === true) {
        return
      }
      
      // 检查是否有重定向参数（站内路径白名单，防止开放重定向）
      const explicit = resolveRedirectTarget(window.location.search, '')
      const safeExplicit =
        explicit && explicit !== '/login' && !explicit.startsWith('/login?') && !explicit.startsWith('/activate/')
          ? explicit
          : ''
      // 无显式目标时按当前用户可见应用的首个可访问 defaultPath 落地
      const redirectTo = safeExplicit || (await fetchLandingPath(response.data.account))

      // 使用replace而不是push，避免用户按返回键回到登录页
      router.replace(redirectTo)
    } catch (err) {
      const message = err instanceof Error ? err.message : '登录失败'
      setError(message)
    } finally {
      setIsLoading(false)
    }
  }

  return (
    <Card className="w-full">
      <CardHeader>
        <CardTitle className="text-2xl font-bold text-center">登录</CardTitle>
        <CardDescription className="text-center">
          请输入您的登录信息
        </CardDescription>
      </CardHeader>
      <CardContent>
        <Form {...form}>
          <form onSubmit={form.handleSubmit(onSubmit)} className="space-y-4">
            <FormField
              control={form.control}
              name="loginName"
              render={({ field }) => (
                <FormItem>
                  <FormLabel>登录名</FormLabel>
                  <FormControl>
                    <Input
                      placeholder="请输入登录名"
                      {...field}
                      disabled={isLoading}
                    />
                  </FormControl>
                  <FormMessage />
                </FormItem>
              )}
            />
            
            <FormField
              control={form.control}
              name="password"
              render={({ field }) => (
                <FormItem>
                  <FormLabel>密码</FormLabel>
                  <FormControl>
                    <PasswordInput
                      placeholder="请输入密码"
                      {...field}
                      disabled={isLoading}
                    />
                  </FormControl>
                  <FormMessage />
                </FormItem>
              )}
            />

            {error && (
              <div className="text-sm text-destructive bg-destructive/10 p-3">
                {error}
              </div>
            )}

            <Button 
              type="submit" 
              className="w-full" 
              disabled={isLoading}
            >
              {isLoading ? (
                <ButtonLoading text="登录中..." />
              ) : (
                <>
                  <LogIn className="h-4 w-4" />
                  登录
                </>
              )}
            </Button>

            <p className="text-center text-sm text-muted-foreground">
              没有账号？
              <Link href="/register" className="ml-1 text-primary underline-offset-4 hover:underline">
                立即注册
              </Link>
            </p>
          </form>
        </Form>
      </CardContent>
    </Card>
  )
}
