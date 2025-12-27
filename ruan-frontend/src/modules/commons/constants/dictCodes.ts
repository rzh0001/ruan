/**
 * 字典标识常量
 * 统一管理系统中使用的字典标识
 */

/** 账户相关字典 */
export const ACCOUNT_DICT_CODES = {
  /** 账户类型 */
  ACCOUNT_TYPE: 'sys_account_type',
  /** 账户状态 */
  ACCOUNT_STATUS: 'sys_account_status',
  /** 数据权限范围 */
  DATA_SCOPE: 'sys_account_data_scope',
  /** 是否部门主管 */
  IS_DEPT_LEADER: 'yes_no',
} as const

/** 通用字典 */
export const COMMON_DICT_CODES = {
  /** 是否 */
  YES_NO: 'yes_no',
  /** 启用禁用 */
  ENABLE_DISABLE: 'enable_disable',
  /** 状态 */
  STATUS: 'status',
  /** 性别 */
  GENDER: 'gender',
} as const

/** 系统管理字典 */
export const SYSTEM_DICT_CODES = {
  /** 菜单类型 */
  MENU_TYPE: 'menu_type',
  /** 权限类型 */
  PERMISSION_TYPE: 'permission_type',
  /** 角色状态 */
  ROLE_STATUS: 'role_status',
  /** 部门状态 */
  DEPT_STATUS: 'dept_status',
} as const

/** 业务字典 */
export const BUSINESS_DICT_CODES = {
  /** 订单状态 */
  ORDER_STATUS: 'order_status',
  /** 支付状态 */
  PAYMENT_STATUS: 'payment_status',
  /** 物流状态 */
  LOGISTICS_STATUS: 'logistics_status',
} as const

/** 所有字典标识 */
export const ALL_DICT_CODES = {
  ...ACCOUNT_DICT_CODES,
  ...COMMON_DICT_CODES,
  ...SYSTEM_DICT_CODES,
  ...BUSINESS_DICT_CODES,
} as const

/** 字典标识类型 */
export type DictCode = typeof ALL_DICT_CODES[keyof typeof ALL_DICT_CODES]