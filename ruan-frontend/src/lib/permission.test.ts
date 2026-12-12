import { describe, expect, it } from '@jest/globals'

import {
  hasAllPermissions,
  hasAnyPermission,
  hasPermission,
  hasRole,
  isSuperAdmin,
} from '@/lib/permission'
import type { LoginAccount } from '@/types/auth'

const makeUser = (overrides: Partial<LoginAccount> = {}): LoginAccount => ({
  id: 'u-1',
  loginName: 'zhangsan',
  nickname: '张三',
  email: 'zhangsan@example.com',
  permissions: [],
  roles: [],
  ...overrides,
})

describe('权限判定 fail-closed', () => {
  const admin = makeUser({ roles: ['admin'] })

  it('空权限码返回 false，即使当前用户是超管', () => {
    expect(hasPermission(null, '')).toBe(false)
    expect(hasPermission(admin, '')).toBe(false)
  })

  it('空/缺失 codes 数组对 hasAnyPermission 与 hasAllPermissions 都返回 false', () => {
    expect(hasAnyPermission(admin, [])).toBe(false)
    expect(hasAllPermissions(admin, [])).toBe(false)
    expect(hasAnyPermission(admin, undefined as unknown as string[])).toBe(false)
    expect(hasAllPermissions(admin, undefined as unknown as string[])).toBe(false)
  })

  it('空角色返回 false', () => {
    expect(hasRole(admin, '')).toBe(false)
  })

  it('兼容路径保留：superAdmin=true 与通配符 *', () => {
    expect(isSuperAdmin(makeUser({ superAdmin: true }))).toBe(true)
    expect(isSuperAdmin(makeUser({ permissions: ['*'] }))).toBe(true)
    expect(hasPermission(makeUser({ permissions: ['*'] }), 'any:code')).toBe(true)
  })

  it('超管权威来源是 admin 角色，accountType=1 不再单独放行', () => {
    expect(isSuperAdmin(admin)).toBe(true)
    expect(isSuperAdmin(makeUser({ accountType: 1 }))).toBe(false)
  })

  it('普通用户按权限码/角色精确匹配', () => {
    const user = makeUser({
      permissions: ['system:account:view'],
      roles: ['user'],
    })
    expect(hasPermission(user, 'system:account:view')).toBe(true)
    expect(hasPermission(user, 'system:account:create')).toBe(false)
    expect(hasRole(user, 'user')).toBe(true)
    expect(hasAnyPermission(user, ['system:account:create', 'system:account:view'])).toBe(true)
    expect(hasAllPermissions(user, ['system:account:view', 'system:account:create'])).toBe(false)
  })
})
