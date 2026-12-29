'use client'

import { useMemo, useState } from 'react'
import Link from 'next/link'
import { usePathname, useRouter } from 'next/navigation'
import { useQuery } from '@tanstack/react-query'
import { ChevronDown, ChevronRight } from 'lucide-react'

import { usePermission } from '@/hooks/usePermission'
import { useUnreadNotificationCount } from '@/modules/notification/notification.data'
import { PM_PERMISSIONS, pmHashColor } from '@/modules/pm/pm.shared'
import {
  projectApi,
  useProjectJoinRequests,
  useProjectPlans,
  useProjectStatuses,
  type PmProjectVO,
} from '@/modules/pm/project/project.data'
import { cn } from '@/lib/utils'

const PROJECT_OPTIONS_KEY = ['pm', 'project', 'options'] as const

interface PmSidebarProps {
  onNavigate?: () => void
}

function isActivePath(pathname: string, href: string, exact = false): boolean {
  if (exact) return pathname === href
  return pathname === href || pathname.startsWith(`${href}/`)
}

const itemClass = (active: boolean) =>
  cn(
    'flex w-full items-center gap-1.5 rounded-(--radius-ui-btn) px-2 py-[5px] text-left text-xs transition-colors',
    active
      ? 'bg-primary/10 font-semibold text-primary'
      : 'text-foreground/80 hover:bg-muted hover:text-primary',
  )

function CountBadge({ value }: { value?: number | string | null }) {
  if (value === undefined || value === null) return null
  return (
    <span className="ml-auto shrink-0 text-[10.5px] tabular-nums text-muted-foreground">
      {value}
    </span>
  )
}

/** 单个项目及其二级菜单：展开时才加载计划/申请/状态字典计数，避免全量 N+1 */
function PmProjectNavItem({
  project,
  expanded,
  activeProjectId,
  pathname,
  onToggle,
  onNavigate,
}: {
  project: PmProjectVO
  expanded: boolean
  activeProjectId: string | null
  pathname: string
  onToggle: () => void
  onNavigate?: () => void
}) {
  const base = `/pm/project/${project.id}`
  const plansQuery = useProjectPlans(expanded ? project.id : null)
  const statusesQuery = useProjectStatuses(expanded ? project.id : null)
  const joinRequestsQuery = useProjectJoinRequests(expanded ? project.id : null)

  const pendingJoinCount = useMemo(
    () => (joinRequestsQuery.data?.data ?? []).filter((item) => item.status === 'pending').length,
    [joinRequestsQuery.data],
  )

  const subItems: { label: string; href: string; count?: number | null; exact?: boolean }[] = [
    { label: '概览', href: `${base}/overview` },
    { label: '任务列表', href: `${base}/tasks`, count: project.taskCount ?? null },
    { label: '计划', href: `${base}/plans`, count: plansQuery.data?.data?.length ?? null },
    { label: '成员', href: `${base}/members`, count: project.memberCount ?? null },
    { label: '申请与邀请', href: `${base}/join-requests`, count: pendingJoinCount },
    { label: '状态字典', href: `${base}/statuses`, count: statusesQuery.data?.data?.length ?? null },
  ]

  const isCurrentProject = activeProjectId === project.id

  return (
    <div>
      <button
        type="button"
        onClick={onToggle}
        aria-expanded={expanded}
        className={cn(
          'mt-0.5 flex w-full items-center gap-1.5 rounded-(--radius-ui-btn) px-2 py-[5px] text-left text-xs transition-colors',
          isCurrentProject
            ? 'bg-primary/5 font-semibold text-primary'
            : 'text-foreground/80 hover:bg-muted hover:text-primary',
        )}
      >
        <span
          className="h-2.5 w-2.5 shrink-0 rounded-[3px]"
          style={{ backgroundColor: pmHashColor(project.key) }}
          aria-hidden="true"
        />
        <span className="min-w-0 flex-1 truncate">{project.key}</span>
        {expanded ? (
          <ChevronDown className="h-3 w-3 shrink-0 text-muted-foreground" aria-hidden="true" />
        ) : (
          <ChevronRight className="h-3 w-3 shrink-0 text-muted-foreground" aria-hidden="true" />
        )}
      </button>
      {expanded && (
        <div className="mt-px space-y-px pl-4">
          {subItems.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              onClick={onNavigate}
              className={cn(
                'flex items-center gap-1.5 rounded-(--radius-ui-btn) px-2 py-1 text-[11.5px] transition-colors',
                isActivePath(pathname, item.href, item.exact)
                  ? 'bg-primary/10 font-semibold text-primary'
                  : 'text-foreground/80 hover:bg-muted hover:text-primary',
              )}
            >
              <span className="min-w-0 flex-1 truncate">{item.label}</span>
              <CountBadge value={item.count} />
            </Link>
          ))}
        </div>
      )}
    </div>
  )
}

/**
 * PM 独立侧栏（Linear 风格）：
 * 工作区固定入口 + 项目动态列表（展开后显示 6 个二级菜单及计数）。
 */
export function PmSidebar({ onNavigate }: PmSidebarProps) {
  const router = useRouter()
  const pathname = usePathname() ?? ''
  const { hasPermission } = usePermission()
  const canAccessPm = hasPermission(PM_PERMISSIONS.MODULE_ACCESS)
  const canReadBadCase = hasPermission(PM_PERMISSIONS.BADCASE_READ)

  const projectQuery = useQuery({
    queryKey: PROJECT_OPTIONS_KEY,
    queryFn: () => projectApi.page({ pageNum: 1, pageSize: 100 }),
    enabled: canAccessPm,
  })
  const projects = useMemo(() => projectQuery.data?.data?.records ?? [], [projectQuery.data])

  const unreadQuery = useUnreadNotificationCount('pm', canAccessPm)
  const unreadCount = unreadQuery.data?.data ?? 0

  const activeProjectId = useMemo(() => {
    const match = /^\/pm\/project\/([^/]+)/.exec(pathname)
    if (!match) return null
    return match[1] === 'page' ? null : match[1]
  }, [pathname])

  // 当前路由所属项目默认展开；用户手动展开/折叠结果记录为显式覆盖，避免在 effect 中同步 state
  const [expandedOverrides, setExpandedOverrides] = useState<Record<string, boolean>>({})
  const isProjectExpanded = (projectId: string) =>
    expandedOverrides[projectId] ?? activeProjectId === projectId
  const toggleProject = (project: PmProjectVO) => {
    const nextExpanded = !(expandedOverrides[project.id] ?? activeProjectId === project.id)
    setExpandedOverrides((prev) => ({ ...prev, [project.id]: nextExpanded }))
    if (nextExpanded && activeProjectId !== project.id) {
      onNavigate?.()
      router.push(`/pm/project/${project.id}/overview`)
    }
  }

  const workspaceItems = [
    {
      key: 'inbox',
      label: '收件箱',
      href: '/pm/inbox',
      count: unreadCount > 0 ? unreadCount : null,
    },
    { key: 'my-tasks', label: '我的任务', href: '/pm/my-tasks', count: null },
    ...(canReadBadCase
      ? [{ key: 'bad-case', label: 'Bad Case', href: '/pm/bad-case', count: null }]
      : []),
  ]

  return (
    <nav className="flex-1 min-h-0 overflow-y-auto px-2 py-2" aria-label="项目管理菜单">
      <div className="mb-2.5">
        <div className="px-2 pb-1 text-[10.5px] font-semibold tracking-wide text-muted-foreground">
          工作区
        </div>
        <div className="space-y-px">
          {workspaceItems.map((item) => (
            <Link
              key={item.key}
              href={item.href}
              onClick={onNavigate}
              className={itemClass(isActivePath(pathname, item.href))}
            >
              <span className="min-w-0 flex-1 truncate">{item.label}</span>
              <CountBadge value={item.count} />
            </Link>
          ))}
        </div>
      </div>

      <div>
        <div className="px-2 pb-1 text-[10.5px] font-semibold tracking-wide text-muted-foreground">
          项目
        </div>
        <Link
          href="/pm/project"
          onClick={onNavigate}
          className={itemClass(pathname === '/pm/project')}
        >
          <span className="min-w-0 flex-1 truncate">全部项目</span>
          <CountBadge value={projects.length} />
        </Link>
        <div className="mt-0.5">
          {projects.map((project) => (
            <PmProjectNavItem
              key={project.id}
              project={project}
              expanded={isProjectExpanded(project.id)}
              activeProjectId={activeProjectId}
              pathname={pathname}
              onToggle={() => toggleProject(project)}
              onNavigate={onNavigate}
            />
          ))}
          {!projectQuery.isLoading && projects.length === 0 && (
            <p className="px-2 py-1 text-[11px] text-muted-foreground">暂无可见项目</p>
          )}
        </div>
      </div>
    </nav>
  )
}
