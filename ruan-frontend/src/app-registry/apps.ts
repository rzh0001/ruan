import type { LoginAccount } from '@/types/auth'
import { isRouteAllowed } from '@/lib/route-permissions'

/**
 * 应用元数据（对应后端 SysAppVO）。
 * 不含任何权限码与布局字段：可见性由 /api/system/apps 按统一权限模型过滤，
 * 布局由前端 Next.js 路由组 layout.tsx（App Layout）承载。
 */
export interface SysApp {
  id: string
  appCode: string
  appName: string
  icon?: string | null
  basePath: string
  defaultPath: string
  sortOrder?: number
  status?: number
  created?: string
  updated?: string
  version?: number
}

/** 导航菜单树的最小结构（与 SysMenuTreeVO 兼容，避免平台层依赖业务模块类型） */
export interface MenuPathNode {
  path?: string | null
  isHidden?: number | null
  children?: readonly MenuPathNode[] | null
}

/** 规范化路径：确保以 / 开头并去掉末尾多余斜杠（根 / 除外） */
export function normalizePath(path: string | null | undefined): string {
  const raw = (path ?? '').trim()
  if (!raw) return '/'
  const withLeading = raw.startsWith('/') ? raw : `/${raw}`
  if (withLeading.length > 1) {
    const trimmed = withLeading.replace(/\/+$/, '')
    return trimmed || '/'
  }
  return withLeading
}

/** basePath 与 pathname 是否前缀匹配（按路径边界匹配，避免 /pm 误匹配 /pmx） */
export function matchesBasePath(pathname: string, basePath: string): boolean {
  const path = normalizePath(pathname)
  const base = normalizePath(basePath)
  if (base === '/') return path === '/' || path.startsWith('/')
  return path === base || path.startsWith(`${base}/`)
}

/**
 * 按 base_path 最长前缀匹配解析当前应用。
 * 根 `/` 只作为最后匹配；无匹配返回 undefined（由调用方决定兜底）。
 */
export function resolveAppByPathname<T extends Pick<SysApp, 'appCode' | 'basePath'>>(
  pathname: string,
  apps: readonly T[],
): T | undefined {
  if (!Array.isArray(apps) || apps.length === 0) return undefined
  const path = normalizePath(pathname)
  const nonRoot = apps
    .filter((app) => normalizePath(app.basePath) !== '/')
    .slice()
    .sort((a, b) => normalizePath(b.basePath).length - normalizePath(a.basePath).length)
  const root = apps.filter((app) => normalizePath(app.basePath) === '/')
  for (const app of [...nonRoot, ...root]) {
    if (matchesBasePath(path, app.basePath)) return app
  }
  return undefined
}

/** 无路径匹配时的兜底应用：优先后台应用 ruan-admin，其次列表首个 */
export function resolveFallbackApp<T extends Pick<SysApp, 'appCode'>>(
  apps: readonly T[],
): T | undefined {
  if (!Array.isArray(apps) || apps.length === 0) return undefined
  return apps.find((app) => app.appCode === 'ruan-admin') ?? apps[0]
}

/**
 * 在指定应用的导航菜单树中，按先序遍历找到首个当前用户可访问的菜单 path。
 * 隐藏菜单（is_hidden=1）、目录节点（无 path）以及前端守卫未登记的路径都会被跳过。
 */
export function resolveAccessibleMenuPath(
  menuTree: readonly MenuPathNode[] | null | undefined,
  basePath: string,
  user: LoginAccount | null | undefined,
): string | null {
  if (!Array.isArray(menuTree)) return null
  for (const menu of menuTree) {
    if (!menu || menu.isHidden === 1) continue
    const path = menu.path?.trim()
    if (path && matchesBasePath(path, basePath) && isRouteAllowed(path, user)) {
      return path
    }
    if (menu.children && menu.children.length > 0) {
      const childPath = resolveAccessibleMenuPath(menu.children, basePath, user)
      if (childPath) return childPath
    }
  }
  return null
}

/**
 * 登录后 / 强制改密后的默认落地页：
 * 1) 按可见应用顺序选第一个 defaultPath 在当前路由权限下可访问的应用；
 * 2) 若 defaultPath 均不可访问，可在已知应用菜单树中选首个可访问菜单路径；
 * 3) 无可用项回退首个应用 defaultPath / /dashboard。
 */
export function resolveLandingPath(
  apps: readonly SysApp[],
  user: LoginAccount | null | undefined,
  menuPathsByApp?: Readonly<Record<string, readonly MenuPathNode[] | null | undefined>>,
): string {
  const ordered = Array.isArray(apps)
    ? apps
        .filter((app) => app.status === undefined || app.status === 1)
        .slice()
        .sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0))
    : []
  for (const app of ordered) {
    if (app.defaultPath && isRouteAllowed(app.defaultPath, user)) {
      return app.defaultPath
    }
  }
  if (menuPathsByApp) {
    for (const app of ordered) {
      const menuPath = resolveAccessibleMenuPath(menuPathsByApp[app.appCode], app.basePath, user)
      if (menuPath) return menuPath
    }
  }
  return ordered[0]?.defaultPath || '/dashboard'
}
