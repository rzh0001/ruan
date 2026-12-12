import type { LoginAccount } from '@/types/auth'

/**
 * 纯函数权限判定工具（不依赖 React / zustand，便于复用与测试）。
 *
 * 权限码为「三段式」：{module}:{resource}:{action}，例如 system:account:create。
 *
 * 超级管理员的权威来源是后端下发的 `admin` 角色（后端现在只按该角色派生超管）。
 * 以下路径仅为兼容历史数据保留，新逻辑不应依赖它们：
 *   - user.superAdmin === true（历史后端曾按 accountType=1 置位，兼容路径）
 *   - permissions 中包含通配符 '*'（历史 SaTokenStpInterface 为超管下发，兼容路径）
 *
 * fail-closed：空的 code / role / codes 一律返回 false，不允许空输入越权放行。
 */

export function isSuperAdmin(user: LoginAccount | null | undefined): boolean {
  if (!user) return false
  if (user.superAdmin === true) return true
  if (user.roles?.some((role) => role === 'admin')) return true
  if (user.permissions?.includes('*')) return true
  return false
}

/**
 * 判断用户是否拥有某个权限码。
 * 未登录 / 无权限数据一律视为「无权限」，避免越权放行。
 */
export function hasPermission(
  user: LoginAccount | null | undefined,
  code: string
): boolean {
  if (!code) return false
  if (isSuperAdmin(user)) return true
  const permissions = user?.permissions
  if (!Array.isArray(permissions) || permissions.length === 0) return false
  return permissions.includes(code)
}

/**
 * 判断用户是否拥有指定角色。
 */
export function hasRole(
  user: LoginAccount | null | undefined,
  role: string
): boolean {
  if (!role) return false
  if (isSuperAdmin(user)) return true
  const roles = user?.roles
  if (!Array.isArray(roles) || roles.length === 0) return false
  return roles.includes(role)
}

/**
 * 判断用户是否拥有 codes 中的任意一个权限码。
 */
export function hasAnyPermission(
  user: LoginAccount | null | undefined,
  codes: string[]
): boolean {
  if (!Array.isArray(codes) || codes.length === 0) return false
  return codes.some((code) => hasPermission(user, code))
}

/**
 * 判断用户是否拥有 codes 中的全部权限码。
 */
export function hasAllPermissions(
  user: LoginAccount | null | undefined,
  codes: string[]
): boolean {
  if (!Array.isArray(codes) || codes.length === 0) return false
  return codes.every((code) => hasPermission(user, code))
}
