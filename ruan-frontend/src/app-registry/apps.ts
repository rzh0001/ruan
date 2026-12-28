/**
 * 应用元数据（对应后端 SysAppVO）。
 * 不含任何权限码与布局字段：/api/system/apps 返回全部启用应用，
 * 无权限进入由 RoutePermissionGuard 显示未授权页面；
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
 * 登录后 / 强制改密后的默认落地页：
 * 取 sortOrder 最小的启用应用的 defaultPath，不做权限筛选、不做首个可达菜单兜底；
 * 当前用户无权访问时由 RoutePermissionGuard 显示未授权页面。
 */
export function resolveLandingPath(apps: readonly SysApp[]): string {
  const ordered = Array.isArray(apps)
    ? apps
        .filter((app) => app.status === undefined || app.status === 1)
        .slice()
        .sort((a, b) => (a.sortOrder ?? 0) - (b.sortOrder ?? 0))
    : []
  return ordered[0]?.defaultPath || '/dashboard'
}
