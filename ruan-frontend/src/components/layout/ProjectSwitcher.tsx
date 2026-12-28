'use client'

import { useEffect, useMemo } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { Check, ChevronDown, CircleDot } from 'lucide-react'
import { toast } from 'sonner'

import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { projectApi, type PmProjectVO } from '@/modules/pm/project/project.data'
import { usePmProjectStore } from '@/stores/pmProject'
import { usePermission } from '@/hooks/usePermission'
import { cn } from '@/lib/utils'

export const PM_PROJECT_OPTIONS_QUERY_KEY = ['pm', 'project', 'options'] as const

/** 切换项目时保留项目选项本身，失效其余 PM 业务查询 */
export function shouldInvalidatePmQueryOnProjectSwitch(queryKey: unknown): boolean {
  if (!Array.isArray(queryKey)) return false
  const [scope, group, resource] = queryKey
  if (scope === 'pm') {
    return !(group === 'project' && resource === 'options')
  }
  return scope === 'pmProject' || scope === 'pmTask' || scope === 'pmBadCase'
}

/**
 * PM 顶栏项目切换器：独立于左上角应用切换器。
 * 数据来自当前 PM 应用可见项目列表（/api/pm/project），只切换项目上下文。
 */
export function ProjectSwitcher() {
  const queryClient = useQueryClient()
  const { hasPermission } = usePermission()
  const canAccessPm = hasPermission('pm:module:access')
  const currentProjectId = usePmProjectStore((state) => state.currentProjectId)
  const setCurrentProject = usePmProjectStore((state) => state.setCurrentProject)

  const projectQuery = useQuery({
    queryKey: PM_PROJECT_OPTIONS_QUERY_KEY,
    queryFn: () => projectApi.page({ pageNum: 1, pageSize: 100 }),
    enabled: canAccessPm,
  })
  const projects = useMemo(
    () => projectQuery.data?.data?.records ?? [],
    [projectQuery.data],
  )
  const currentProject =
    projects.find((project) => project.id === currentProjectId) ?? projects[0]

  useEffect(() => {
    if (!canAccessPm) return
    if (projects.length === 0) return
    if (!currentProjectId || !projects.some((project) => project.id === currentProjectId)) {
      setCurrentProject(projects[0].id)
    }
  }, [canAccessPm, projects, currentProjectId, setCurrentProject])

  const handleSelect = (project: PmProjectVO) => {
    if (project.id === currentProject?.id) return
    setCurrentProject(project.id)
    toast.success(`已切换到项目「${project.name}」`)
    void queryClient.invalidateQueries({
      predicate: (query) => shouldInvalidatePmQueryOnProjectSwitch(query.queryKey),
    })
  }

  if (!canAccessPm) return null

  if (projectQuery.isLoading) {
    return (
      <div
        className="hidden h-7 w-32 animate-pulse rounded-(--radius-ui-btn) bg-muted sm:block"
        aria-hidden="true"
      />
    )
  }

  if (!currentProject) {
    return (
      <div className="hidden items-center gap-1.5 rounded-(--radius-ui-btn) border border-border/70 bg-muted/30 px-2 py-1.5 text-xs text-muted-foreground sm:flex">
        <CircleDot className="h-3.5 w-3.5" aria-hidden="true" />
        <span>项目：暂无可用项目</span>
      </div>
    )
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <button
          type="button"
          aria-label={`切换项目，当前 ${currentProject.key}`}
          className="hidden items-center gap-1.5 rounded-(--radius-ui-btn) border border-border/70 bg-muted/30 px-2 py-1.5 text-xs transition-colors hover:bg-muted focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring sm:flex"
        >
          <CircleDot className="h-3.5 w-3.5 text-primary" aria-hidden="true" />
          <span className="text-muted-foreground">项目：</span>
          <span className="max-w-36 truncate font-medium text-foreground">
            {currentProject.key || currentProject.name}
          </span>
          <ChevronDown className="h-3.5 w-3.5 text-muted-foreground" aria-hidden="true" />
        </button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-72">
        <DropdownMenuLabel>切换项目</DropdownMenuLabel>
        {projects.map((project) => {
          const isCurrent = project.id === currentProject.id
          return (
            <DropdownMenuItem
              key={project.id}
              onClick={() => handleSelect(project)}
              className={cn(isCurrent && 'bg-muted/50')}
            >
              <span className="shrink-0 rounded bg-primary/10 px-1.5 py-0.5 text-[11px] font-semibold text-primary">
                {project.key}
              </span>
              <span className="min-w-0 flex-1 truncate">{project.name}</span>
              {isCurrent && <Check className="h-4 w-4 shrink-0 text-primary" aria-hidden="true" />}
            </DropdownMenuItem>
          )
        })}
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
