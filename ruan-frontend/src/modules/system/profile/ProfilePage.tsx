'use client'

import { KeyRound, Palette, UserRound } from 'lucide-react'

import { Tabs, TabsContent, TabsList, TabsTrigger } from '@/components/ui/tabs'
import { ProfileInfoPanel } from './ProfileInfoPanel'
import { PasswordPanel } from './PasswordPanel'
import { ThemePanel } from './ThemePanel'

/** 个人设置页：个人资料、修改密码、外观主题分 Tab 展示 */
export function ProfilePage() {
  return (
    <div className="flex h-full flex-col">
      <div className="border-b border-border px-4 py-3">
        <h1 className="whitespace-nowrap text-xl font-bold text-foreground">个人设置</h1>
      </div>

      <div className="flex-1 overflow-auto p-4">
        <Tabs defaultValue="profile" className="mx-auto w-full max-w-4xl">
          <TabsList className="grid h-11 w-full grid-cols-3 rounded-(--radius-ui-card) border border-border bg-background p-1">
            <TabsTrigger
              value="profile"
              className="gap-2 data-[state=active]:bg-teal-50 data-[state=active]:text-teal-700 dark:data-[state=active]:bg-teal-950/40 dark:data-[state=active]:text-teal-300"
            >
              <UserRound className="size-4" aria-hidden="true" />
              个人资料
            </TabsTrigger>
            <TabsTrigger
              value="password"
              className="gap-2 data-[state=active]:bg-teal-50 data-[state=active]:text-teal-700 dark:data-[state=active]:bg-teal-950/40 dark:data-[state=active]:text-teal-300"
            >
              <KeyRound className="size-4" aria-hidden="true" />
              修改密码
            </TabsTrigger>
            <TabsTrigger
              value="theme"
              className="gap-2 data-[state=active]:bg-teal-50 data-[state=active]:text-teal-700 dark:data-[state=active]:bg-teal-950/40 dark:data-[state=active]:text-teal-300"
            >
              <Palette className="size-4" aria-hidden="true" />
              外观主题
            </TabsTrigger>
          </TabsList>

          <TabsContent value="profile" className="mt-4">
            <ProfileInfoPanel />
          </TabsContent>
          <TabsContent value="password" className="mt-4">
            <PasswordPanel />
          </TabsContent>
          <TabsContent value="theme" className="mt-4">
            <ThemePanel />
          </TabsContent>
        </Tabs>
      </div>
    </div>
  )
}
