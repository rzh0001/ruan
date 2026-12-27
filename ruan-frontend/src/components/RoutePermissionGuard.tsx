'use client'

import type { ReactNode } from 'react'
import { usePathname } from 'next/navigation'
import { ShieldAlert } from 'lucide-react'

import { usePermission } from '@/hooks/usePermission'

export interface RoutePermissionRule {
  prefix: string
  /** 命中任意一个权限码即放行 */
  codes: string[]
  /** 仅超级管理员可访问；普通用户即使持有 codes 也不放行（如 /test 诊断页） */
  superAdminOnly?: boolean
}

/** 路径前缀 → 门禁规则；按 specificity 从高到低排列（find 命中首个） */
export const ROUTE_PERMISSIONS: ReadonlyArray<RoutePermissionRule> = [
  { prefix: '/system/account', codes: ['system:account:view'] },
  { prefix: '/system/role', codes: ['system:role:view'] },
  { prefix: '/system/sysDept', codes: ['system:dept:view'] },
  { prefix: '/system/menu', codes: ['system:menu:view'] },
  { prefix: '/system/sysMenu', codes: ['system:menu:view'] },
  // 字典数据页有独立权限码，不能只凭父级字典查看权限放行
  { prefix: '/system/sysDict/data', codes: ['system:dictData:view'] },
  { prefix: '/system/sysDict', codes: ['system:dict:view'] },
  { prefix: '/system/config', codes: ['system:config:view'] },
  { prefix: '/system/sysPosition', codes: ['system:position:view'] },
  // 文件配置页后端要 file:config:view，必须先于 /file 通配规则命中
  { prefix: '/file/config', codes: ['file:config:view'] },
  { prefix: '/file', codes: ['file:my:view'] },
  // 任务日志与任务管理属于 job 模块的不同资源，各自匹配独立查看权限码
  // 运行日志正文仅超级管理员可查看；权限码只是后端接口门禁，不单独作为前端放行条件
  { prefix: '/job/runtime-log', codes: [], superAdminOnly: true },
  { prefix: '/job/job-log', codes: ['job:jobLog:view'] },
  { prefix: '/job', codes: ['job:jobInfo:view'] },
  // PM 三个菜单：目录准入码 pm:module:access 为系统域码；pm:task:read / pm:badcase:read
  // 与 V28 菜单种子一致，项目域动作权限由后端按 projectId 动态校验。
  { prefix: '/pm/project', codes: ['pm:module:access'] },
  { prefix: '/pm/task', codes: ['pm:module:access', 'pm:task:read'] },
  { prefix: '/pm/bad-case', codes: ['pm:module:access', 'pm:badcase:read'] },
  // 目录入口 /pm 由 page.tsx 重定向到 /pm/project；保留准入码兜底，须排在上面三个规则之后
  { prefix: '/pm', codes: ['pm:module:access'] },
  { prefix: '/dev', codes: ['dev:tableConfig:view'] },
  // 测试/诊断页不对普通登录用户放行，仅超管可见
  { prefix: '/test', codes: [], superAdminOnly: true },
]

/**
 * 路由级前端门禁：按 pathname 映射查看权限码，无权限时只渲染提示，
 * 不渲染页面组件（页面内的查询不会发出），也不依赖后端 403 兜底。超管放行。
 * 未匹配的路径（如 /dashboard）直接放行。
 */
export function RoutePermissionGuard({ children }: { children: ReactNode }) {
  const pathname = usePathname() ?? ''
  const { isSuperAdmin, hasAnyPermission } = usePermission()

  const rule = ROUTE_PERMISSIONS.find(
    ({ prefix }) => pathname === prefix || pathname.startsWith(`${prefix}/`)
  )
  const allowed =
    !rule || isSuperAdmin || (!rule.superAdminOnly && hasAnyPermission(rule.codes))

  if (!allowed) {
    return (
      <div
        role="alert"
        className="flex min-h-64 flex-col items-center justify-center gap-2 text-muted-foreground"
      >
        <ShieldAlert className="size-8" aria-hidden="true" />
        <p className="text-sm font-medium">无权限访问</p>
        <p className="text-xs">你没有访问当前页面的权限，请联系管理员。</p>
      </div>
    )
  }

  return <>{children}</>
}
