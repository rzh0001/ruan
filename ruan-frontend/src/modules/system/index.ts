/**
 * System 模块统一导出
 * 包含系统管理相关的所有功能模块
 */

// Account 账户管理模块
export * from './account'

// Role 角色管理模块
export * from './role'

// SysDept 部门管理模块
export * from './sysDept'

// SysMenu 菜单管理模块
export * from './sysMenu'

// 显式解析 ExpandSignal 在 sysMenu / sysDept 中的重复导出歧义
export type { ExpandSignal } from './sysMenu'

// SysDict 字典管理模块
export * from './sysDict'

// SysDictData 字典数据管理模块
export * from './sysDictData'