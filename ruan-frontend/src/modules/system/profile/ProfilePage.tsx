'use client'

import { KeyRound, Palette, UserRound } from 'lucide-react'

import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { cn } from '@/lib/utils'
import { useAuthStore } from '@/stores/auth'
import { PasswordPanel } from './PasswordPanel'
import { ProfileInfoPanel } from './ProfileInfoPanel'
import { ThemePanel } from './ThemePanel'

const navItems = [
  { value: 'profile', label: '个人资料', desc: '昵称、联系方式与头像', icon: UserRound },
  { value: 'password', label: '修改密码', desc: '登录安全与密码强度', icon: KeyRound },
  { value: 'theme', label: '外观主题', desc: '主题风格与明暗模式', icon: Palette },
] as const

/** 个人设置页：左侧账户卡导航，右侧展示对应的设置面板；强调色走主题 primary token */
export function ProfilePage() {
  const user = useAuthStore((s) => s.user)
  const displayName = user?.nickname || user?.loginName || '当前用户'
  const initialLetter = displayName.trim().charAt(0).toUpperCase() || '?'

  const triggerClass =
    'group relative justify-start gap-3 rounded-(--radius-ui-btn) px-2.5 py-2 text-left before:absolute before:inset-y-2 before:left-0 before:w-0.5 before:rounded-full before:bg-transparent before:content-[""] data-[state=active]:bg-primary/5 data-[state=active]:text-primary data-[state=active]:before:bg-primary hover:bg-muted/60'

  return (
    <div className="flex h-full flex-col">
      <div className="flex items-baseline gap-3 border-b border-border px-5 py-2.5 md:px-6">
        <h1 className="text-lg font-semibold text-foreground">个人设置</h1>
        <span className="text-xs text-muted-foreground">管理账户资料、登录安全与界面偏好</span>
      </div>

      <div className="flex-1 overflow-auto p-4 md:p-5">
        <Tabs
          defaultValue="profile"
          orientation="vertical"
          className="mx-auto flex w-full max-w-5xl items-start gap-4"
        >
          <aside className="w-full shrink-0 sm:w-56">
            <div className="overflow-hidden rounded-(--radius-ui-card) border border-border bg-card shadow-sm">
              {/* 身份区：头像 + 昵称 + 角色，紧凑排布，强调色跟随主题 */}
              <div className="px-4 pb-3 pt-4">
                <div className="flex items-center gap-3">
                  <div
                    role="img"
                    aria-label={`${displayName} 的头像`}
                    className={cn(
                      'flex size-11 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-primary to-primary/70 text-base font-semibold text-primary-foreground shadow-sm',
                      user?.avatar && 'bg-cover bg-center'
                    )}
                    style={user?.avatar ? { backgroundImage: `url("${user.avatar}")` } : undefined}
                  >
                    {!user?.avatar && initialLetter}
                  </div>
                  <div className="min-w-0">
                    <p className="truncate text-sm font-semibold text-foreground">{displayName}</p>
                    <p className="truncate text-xs text-muted-foreground">@{user?.loginName || 'admin'}</p>
                  </div>
                </div>
                <span className="mt-3 inline-flex items-center gap-1.5 rounded-full border border-primary/20 bg-primary/5 px-2.5 py-0.5 text-[11px] font-semibold text-primary">
                  <span className="size-1.5 rounded-full bg-primary" />
                  系统管理员
                </span>
              </div>

              <div className="mx-4 border-t border-border" />
              <TabsList className="flex h-auto w-full flex-col items-stretch justify-start gap-1 bg-transparent p-2">
                {navItems.map(({ value, label, desc, icon: Icon }) => (
                  <TabsTrigger key={value} value={value} className={triggerClass}>
                    <span className="flex size-9 shrink-0 items-center justify-center rounded-(--radius-ui-btn) bg-muted text-muted-foreground transition-colors group-data-[state=active]:bg-primary group-data-[state=active]:text-primary-foreground">
                      <Icon className="size-4" aria-hidden="true" />
                    </span>
                    <span className="flex min-w-0 flex-col items-start gap-0.5">
                      <span className="text-sm font-medium">{label}</span>
                      <span className="text-[11px] font-normal text-muted-foreground">{desc}</span>
                    </span>
                  </TabsTrigger>
                ))}
              </TabsList>

              <div className="flex items-center gap-2 border-t border-border px-4 py-2.5 text-[11px] text-muted-foreground">
                <span className="size-1.5 rounded-full bg-emerald-500 ring-4 ring-emerald-500/15" />
                账户状态正常
              </div>
            </div>
          </aside>

          <TabsContent value="profile" className="mt-0 min-w-0 flex-1">
            <ProfileInfoPanel />
          </TabsContent>
          <TabsContent value="password" className="mt-0 min-w-0 flex-1">
            <PasswordPanel />
          </TabsContent>
          <TabsContent value="theme" className="mt-0 min-w-0 flex-1">
            <ThemePanel />
          </TabsContent>
        </Tabs>
      </div>
    </div>
  )
}
