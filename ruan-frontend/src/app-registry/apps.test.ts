import { describe, expect, it } from '@jest/globals'

import type { LoginAccount } from '@/types/auth'
import {
  matchesBasePath,
  normalizePath,
  resolveAccessibleMenuPath,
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

function makeUser(permissions: string[], roles: string[] = ['user']): LoginAccount {
  return {
    id: 'u-1',
    loginName: 'tester',
    nickname: '测试',
    email: 'tester@example.com',
    permissions,
    roles,
  }
}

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
  it('超管优先落到首个可见应用的 defaultPath', () => {
    expect(resolveLandingPath(apps, makeUser([], ['admin']))).toBe('/dashboard')
  })

  it('仅 PM 权限的用户跳过无权访问的 /dashboard，落到 /pm/project', () => {
    const user = makeUser(['pm:module:access'])
    expect(resolveLandingPath(apps, user)).toBe('/pm/project')
  })

  it('无可用应用时回退 /dashboard', () => {
    expect(resolveLandingPath([], makeUser([]))).toBe('/dashboard')
  })

  it('忽略停用应用', () => {
    const withDisabled: SysApp[] = [
      { ...apps[0], status: 0 },
      apps[1],
    ]
    expect(resolveLandingPath(withDisabled, makeUser(['pm:module:access']))).toBe('/pm/project')
  })

  it('defaultPath 均不可访问时按菜单树回退到首个可访问菜单路径', () => {
    const user = makeUser(['system:account:view'])
    const menuPathsByApp = {
      'ruan-admin': [
        { path: '/dashboard', isHidden: 0 },
        {
          path: null,
          isHidden: 0,
          children: [
            { path: '/system/account', isHidden: 0 },
            { path: '/system/role', isHidden: 0 },
          ],
        },
      ],
    }
    expect(resolveLandingPath(apps, user, menuPathsByApp)).toBe('/system/account')
  })
})

describe('resolveAccessibleMenuPath', () => {
  it('按先序返回首个应用内且路由守卫放行的可见菜单', () => {
    const user = makeUser(['system:account:view', 'system:role:view'])
    const tree = [
      { path: '/dashboard', isHidden: 1 },
      {
        path: null,
        children: [
          { path: '/system/account', isHidden: 0 },
          { path: '/system/role', isHidden: 0 },
        ],
      },
    ]
    expect(resolveAccessibleMenuPath(tree, '/', user)).toBe('/system/account')
  })

  it('跳过不在当前应用 basePath 内或未登记守卫规则的路径', () => {
    const user = makeUser(['system:account:view'])
    const tree = [
      { path: '/pm/project', isHidden: 0 },
      { path: '/unknown/page', isHidden: 0 },
    ]
    expect(resolveAccessibleMenuPath(tree, '/', user)).toBeNull()
    expect(resolveAccessibleMenuPath(tree, '/pm', user)).toBeNull()
  })
})
