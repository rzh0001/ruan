/**
 * 数据字典编码的单一事实来源（前端侧）。
 *
 * 约定：凡是「一个字段对应一组码值标签」的场景，都必须使用本文件导出的
 * 常量作为 dictCode，禁止在页面里写死 label 映射（历史遗留的
 * DATA_SCOPE_LABELS / commonStatusOptions / statusBadge 均已废弃）。
 *
 * 字典的实际内容（dict_label / dict_value / tag_color）由后端种子迁移维护：
 *   - V10__seed_common_dicts.sql  账户类型、是否
 *   - V11__seed_status_dicts.sql  账户状态、数据权限、菜单类型、启用状态、角色状态
 *   - V12__add_account_inactive_status.sql  账户状态 0=未激活
 *   - V19__seed_job_exec_status_dict.sql  任务执行状态 0=成功 / 1=失败
 */

export const DICT = {
  /** 账户状态：1 正常 / 0 未激活 / -1 冻结 */
  ACCOUNT_STATUS: 'sys_account_status',
  /** 账户类型：1 管理员 / 2 普通用户 / 3 部门管理员 / 4 审计员 / 5 访客 */
  ACCOUNT_TYPE: 'sys_account_account_type',
  /** 数据权限范围：1 全部 / 2 本部门及下级 / 3 仅本部门 / 4 仅本人 / 5 自定义 */
  DATA_SCOPE: 'sys_account_data_scope',
  /** 角色状态：1 正常 / 0 停用 */
  ROLE_STATUS: 'sys_role_status',
  /** 菜单类型：1 目录 / 2 菜单 / 3 按钮 */
  MENU_TYPE: 'sys_menu_menu_type',
  /** 通用启用状态：1 启用 / 0 停用 */
  ENABLE_STATUS: 'ENABLE_STATUS',
  /** 通用是否：1 是 / 0 否 */
  YES_NO: 'YES_NO',
  /** 任务执行状态：0 成功 / 1 失败 */
  JOB_EXEC_STATUS: 'job_exec_status',
} as const

/** 已登记字典编码的联合类型，用于防漂移：业务字段声明字典时优先使用该类型。 */
export type DictCode = (typeof DICT)[keyof typeof DICT]

/**
 * 业务域 → 应使用的状态字典。
 * 避免同一「状态」字段在不同页面各写一套 dictCode（账户用 sys_account_status、
 * 角色用 sys_role_status、部门/职位用 ENABLE_STATUS）。
 */
export const STATUS_DICT: Record<
  'account' | 'role' | 'dept' | 'position' | 'menu',
  DictCode
> = {
  account: DICT.ACCOUNT_STATUS,
  role: DICT.ROLE_STATUS,
  dept: DICT.ENABLE_STATUS,
  position: DICT.ENABLE_STATUS,
  menu: DICT.ENABLE_STATUS,
}

/** 数据权限范围码值（与后端 DataScopeConstants.java 对齐）。 */
export const DATA_SCOPE_VALUE = {
  ALL: '1',
  DEPT_AND_CHILD: '2',
  DEPT_ONLY: '3',
  SELF_ONLY: '4',
  CUSTOM: '5',
} as const
