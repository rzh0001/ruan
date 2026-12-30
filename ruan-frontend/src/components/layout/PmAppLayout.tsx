'use client'

import React, { useEffect, useMemo, useState } from 'react'
import { usePathname, useRouter } from 'next/navigation'
import { useQuery } from '@tanstack/react-query'
import { Menu, X } from 'lucide-react'

import { useCurrentApp } from '@/app-registry/AppProvider'
import { Button } from '@/components/ui/button'
import { Breadcrumb } from '@/components/Breadcrumb'
import { ErrorBoundary } from '@/components/ErrorBoundary'
import { useAuthStore } from '@/stores/auth'
import { usePmProjectStore } from '@/stores/pmProject'
import { projectApi } from '@/modules/pm/project/project.data'
import { AppSwitcher } from './AppSwitcher'
import { ProfileFooter } from './ProfileFooter'
import { PmSidebar } from './PmSidebar'

const PROJECT_VIEW_LABELS: Record<string, string> = {
  overview: '概览',
  tasks: '任务列表',
  board: '看板',
  plans: '计划',
  members: '成员',
  'join-requests': '申请与邀请',
  statuses: '状态字典',
}

interface PmAppLayoutProps {
  children: React.ReactNode
}

/**
 * PM 独立 App Layout（Linear 风格）：
 * 侧栏为工作区入口 + 动态项目二级菜单；顶栏只保留面包屑，
 * 项目切换器与通知铃铛隐藏（通知入口统一到侧栏「收件箱」）。
 */
export function PmAppLayout({ children }: PmAppLayoutProps) {
  const [mobileSidebarOpen, setMobileSidebarOpen] = useState(false)
  const pathname = usePathname() ?? ''
  const router = useRouter()
  const { user, logout } = useAuthStore()
  const { currentApp } = useCurrentApp()
  const defaultPath = currentApp?.defaultPath
  const setCurrentProject = usePmProjectStore((state) => state.setCurrentProject)

  const projectRouteMatch = useMemo(
    () => /^\/pm\/project\/([^/]+)(?:\/([^/]+))?/.exec(pathname),
    [pathname],
  )
  const routeProjectId = projectRouteMatch && projectRouteMatch[1] !== 'page'
    ? projectRouteMatch[1]
    : null
  const routeView = projectRouteMatch?.[2] ?? null

  useEffect(() => {
    if (routeProjectId) setCurrentProject(routeProjectId)
  }, [routeProjectId, setCurrentProject])

  const projectQuery = useQuery({
    queryKey: ['pm', 'project', 'options'],
    queryFn: () => projectApi.page({ pageNum: 1, pageSize: 100 }),
    enabled: Boolean(routeProjectId),
  })
  const routeProject = useMemo(
    () => (projectQuery.data?.data?.records ?? []).find((item) => item.id === routeProjectId),
    [projectQuery.data, routeProjectId],
  )

  const handleLogout = () => {
    logout()
    router.replace('/login')
  }

  const breadcrumbItems = useMemo(() => {
    if (pathname === '/pm/inbox') return [{ label: '收件箱' }]
    if (pathname === '/pm/my-tasks') return [{ label: '我的任务' }]
    if (pathname === '/pm/bad-case') return [{ label: 'Bad Case' }]
    if (pathname === '/pm/project') return [{ label: '全部项目' }]
    if (/^\/pm\/task\/[^/]+/.test(pathname)) return [{ label: '任务详情' }]
    if (routeProjectId) {
      const projectLabel = routeProject?.key || routeProject?.name || '项目'
      const items: { label: string; href?: string }[] = [
        { label: projectLabel, href: `/pm/project/${routeProjectId}/overview` },
      ]
      const viewLabel = routeView ? PROJECT_VIEW_LABELS[routeView] : undefined
      if (viewLabel) items.push({ label: viewLabel })
      return items
    }
    return []
  }, [pathname, routeProjectId, routeProject, routeView])

  return (
    <div className="h-screen flex bg-background">
      {mobileSidebarOpen && (
        <div
          className="fixed inset-0 z-40 bg-black/50 lg:hidden"
          onClick={() => setMobileSidebarOpen(false)}
        />
      )}

      {/* 紧凑侧栏 */}
      <div
        className={`
          fixed inset-y-0 left-0 z-50 w-[232px] bg-muted/20 border-r border-border/80 transform transition-transform duration-200 ease-out
          lg:translate-x-0 lg:static lg:inset-0
          ${mobileSidebarOpen ? 'translate-x-0' : '-translate-x-full lg:translate-x-0'}
        `}
      >
        <div className="flex flex-col h-full">
          <div className="flex items-center justify-between h-12 px-2.5 border-b border-border/70">
            <AppSwitcher />
            <Button
              variant="ghost"
              size="sm"
              className="lg:hidden h-7 w-7 p-0"
              onClick={() => setMobileSidebarOpen(false)}
              aria-label="关闭侧边栏"
            >
              <X className="h-4 w-4" />
            </Button>
          </div>

          <PmSidebar onNavigate={() => setMobileSidebarOpen(false)} />

          <ProfileFooter
            user={user}
            collapsed={false}
            onOpenSettings={() => {
              setMobileSidebarOpen(false)
              router.push('/system/profile')
            }}
            onLogout={handleLogout}
          />
        </div>
      </div>

      <div className="flex-1 flex flex-col overflow-hidden w-full max-w-full">
        <header className="bg-background/95 border-b border-border/70">
          <div className="flex items-center justify-between h-12 px-3">
            <div className="flex items-center min-w-0">
              <Button
                variant="ghost"
                size="sm"
                className="lg:hidden mr-1 h-7 w-7 p-0"
                onClick={() => setMobileSidebarOpen(true)}
                aria-label="打开侧边栏"
              >
                <Menu className="h-4 w-4" />
              </Button>
              <Breadcrumb items={breadcrumbItems} homeHref={defaultPath ?? '/pm/project'} />
            </div>
          </div>
        </header>

        <main className="flex-1 min-h-0 overflow-hidden bg-background w-full">
          <ErrorBoundary>{children}</ErrorBoundary>
        </main>
      </div>
    </div>
  )
}
