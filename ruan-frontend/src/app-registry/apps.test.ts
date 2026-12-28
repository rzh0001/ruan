import { describe, expect, it } from '@jest/globals'

import {
  matchesBasePath,
  normalizePath,
  resolveAppByPathname,
  resolveLandingPath,
  type SysApp,
} from './apps'

const apps: SysApp[] = [
  {
    id: 'app-admin',
    appCode: 'ruan-admin',
    appName: 'Ruan 管理后台',
    basePath: '/',
    defaultPath: '/dashboard',
    sortOrder: 10,
    status: 1,
  },
  {
    id: 'app-pm',
    appCode: 'pm-workspace',
    appName: '项目管理',
    basePath: '/pm',
    defaultPath: '/pm/project',
    sortOrder: 20,
    status: 1,
  },
]

describe('app-registry 路径解析', () => {
  it('normalizePath 补前导斜杠并去掉末尾多余斜杠', () => {
    expect(normalizePath('pm')).toBe('/pm')
    expect(normalizePath('/pm/')).toBe('/pm')
    expect(normalizePath('/')).toBe('/')
    expect(normalizePath('')).toBe('/')
  })

  it('matchesBasePath 按路径边界匹配，避免 /pm 误命中 /pmx', () => {
    expect(matchesBasePath('/pm', '/pm')).toBe(true)
    expect(matchesBasePath('/pm/task', '/pm')).toBe(true)
    expect(matchesBasePath('/pmx', '/pm')).toBe(false)
    expect(matchesBasePath('/dashboard', '/')).toBe(true)
  })

  it('按最长前缀解析当前应用（根 / 最后匹配）', () => {
    expect(resolveAppByPathname('/pm', apps)?.appCode).toBe('pm-workspace')
    expect(resolveAppByPathname('/pm/task', apps)?.appCode).toBe('pm-workspace')
    expect(resolveAppByPathname('/pm/task/123', apps)?.appCode).toBe('pm-workspace')
    expect(resolveAppByPathname('/pmx', apps)?.appCode).toBe('ruan-admin')
    expect(resolveAppByPathname('/dashboard', apps)?.appCode).toBe('ruan-admin')
    expect(resolveAppByPathname('/', apps)?.appCode).toBe('ruan-admin')
  })

  it('没有根应用且路径不匹配时返回 undefined', () => {
    const onlyPm = apps.filter((app) => app.appCode === 'pm-workspace')
    expect(resolveAppByPathname('/dashboard', onlyPm)).toBeUndefined()
  })
})

describe('resolveLandingPath 登录后默认落地', () => {
  it('一律落到 sortOrder 最小启用应用的 defaultPath，不按权限筛选', () => {
    expect(resolveLandingPath(apps)).toBe('/dashboard')
  })

  it('不做首个可达菜单兜底：defaultPath 不可达仍返回该 defaultPath', () => {
    expect(resolveLandingPath(apps)).toBe('/dashboard')
  })

  it('无可用应用时回退 /dashboard', () => {
    expect(resolveLandingPath([])).toBe('/dashboard')
  })

  it('忽略停用应用', () => {
    const withDisabled: SysApp[] = [
      { ...apps[0], status: 0 },
      apps[1],
    ]
    expect(resolveLandingPath(withDisabled)).toBe('/pm/project')
  })
})
