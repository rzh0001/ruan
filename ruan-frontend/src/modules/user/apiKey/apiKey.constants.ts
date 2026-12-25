/** 接口权限勾选的通用提示（后端只返回账户实际可达码，UI 明示并集上限与来源）。 */
export const CROSS_PROJECT_PERMISSION_HINT = '跨项目并集上限，实际还受目标项目角色权限约束'
export const PERMISSION_SOURCE_HINT = '权限来自账号角色，改权限请走角色管理'

/** 权限域中文标签。 */
export const DOMAIN_LABELS: Record<'system' | 'project', string> = {
  system: '系统域准入',
  project: '项目域动作',
}
