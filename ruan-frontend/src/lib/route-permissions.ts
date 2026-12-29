import type { LoginAccount } from '@/types/auth'
import { hasAnyPermission, isSuperAdmin } from '@/lib/permission'

export interface RoutePermissionRule {
  prefix: string
  /** 命中任意一个权限码即放行；为空表示仅依赖 superAdminOnly / authenticatedOnly */
  codes: string[]
  /** 仅超级管理员可访问；普通用户即使持有 codes 也不放行（如 /test 诊断页） */
  superAdminOnly?: boolean
  /** 任意已登录用户可访问（无独立权限码的平台页，如 /api-key、/system/profile） */
  authenticatedOnly?: boolean
}

/**
 * 路径前缀 → 门禁规则；按 specificity 从高到低排列（find 命中首个）。
 * 未命中任何规则的路径默认拒绝，新增合法路由必须在此补全规则。
 */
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
  { prefix: '/system/app', codes: ['system:app:view'] },
  { prefix: '/system/profile', codes: [], authenticatedOnly: true },
  { prefix: '/system/monitor', codes: [], superAdminOnly: true },
  // 文件配置页后端要 file:config:view，必须先于 /file 通配规则命中
  { prefix: '/file/config', codes: ['file:config:view'] },
  { prefix: '/file/share', codes: ['file:my:view'] },
  { prefix: '/file', codes: ['file:my:view'] },
  // 运行日志正文仅超级管理员可查看；权限码只是后端接口门禁，不单独作为前端放行条件
  { prefix: '/job/runtime-log', codes: [], superAdminOnly: true },
  { prefix: '/job/job-log', codes: ['job:jobLog:view'] },
  { prefix: '/job/job-info', codes: ['job:jobInfo:view'] },
  // PM 三个菜单：目录准入码 pm:module:access 为系统域码；pm:task:read / pm:badcase:read
  // 与 V1 菜单种子一致，项目域动作权限由后端按 projectId 动态校验。
  // PM 工作区入口：收件箱 / 我的任务 复用模块准入码 pm:module:access；
  // 项目工作区二级路由挂在 /pm/project/{projectId}/... 下，由 /pm/project 前缀规则覆盖。
  { prefix: '/pm/project', codes: ['pm:module:access'] },
  { prefix: '/pm/task', codes: ['pm:module:access', 'pm:task:read'] },
  { prefix: '/pm/bad-case', codes: ['pm:module:access', 'pm:badcase:read'] },
  { prefix: '/pm/inbox', codes: ['pm:module:access'] },
  { prefix: '/pm/my-tasks', codes: ['pm:module:access'] },
  // 目录入口 /pm 由 page.tsx 重定向到 /pm/project；保留准入码兜底，须排在上面规则之后
  { prefix: '/pm', codes: ['pm:module:access'] },
  // 仪表盘菜单自带 dashboard:view；未分配该菜单的用户不应进入
  { prefix: '/dashboard', codes: ['dashboard:view'] },
  { prefix: '/api-key', codes: [], authenticatedOnly: true },
  // 测试/诊断页不对普通登录用户放行，仅超管可见
  { prefix: '/test', codes: [], superAdminOnly: true },
]

/** 按路径前缀匹配规则（未命中返回 undefined） */
export function matchRoutePermission(pathname: string): RoutePermissionRule | undefined {
  const normalized = pathname || '/'
  return ROUTE_PERMISSIONS.find(
    ({ prefix }) => normalized === prefix || normalized.startsWith(`${prefix}/`),
  )
}

/**
 * 判断当前用户是否允许访问某个路由。
 * 默认拒绝：未命中规则、未登录、权限码不满足均返回 false；超管放行所有已登记规则。
 */
export function isRouteAllowed(
  pathname: string,
  user: LoginAccount | null | undefined,
): boolean {
  const rule = matchRoutePermission(pathname)
  if (!rule) return false
  if (isSuperAdmin(user)) return true
  if (!user) return false
  if (rule.authenticatedOnly) return true
  if (rule.superAdminOnly) return false
  return hasAnyPermission(user, rule.codes)
}
