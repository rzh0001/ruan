import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * 系统配置实体类型 - 与后端SysConfig完全对应
 */
export interface SysConfig extends BaseEntity {
  /** 主键ID */
  id: number
  /** 模块 */
  module: string
  /** 配置组 */
  group?: string
  /** 键 */
  code: string
  /** 值 */
  value: string
  /** 描述 */
  remark?: string
}

/**
 * 系统配置创建DTO
 */
export interface ConfigCreateDto {
  /** 模块 */
  module: string
  /** 配置组 */
  group?: string
  /** 键 */
  code: string
  /** 值 */
  value: string
  /** 描述 */
  remark?: string
}

/**
 * 系统配置更新DTO
 */
export interface ConfigUpdateDto extends ConfigCreateDto {
  /** ID */
  id: number
  
  /** 版本号 */
  version?: number
}

/**
 * 系统配置查询DTO
 */
export interface ConfigQueryDto extends BaseQuery {
  /** 模块 */
  module?: string
  /** 配置组 */
  group?: string
  /** 键 */
  code?: string
  /** 值 */
  value?: string
  /** 描述 */
  remark?: string
}

/**
 * 系统配置视图对象
 */
export interface ConfigVO extends SysConfig {
  // 可以在这里添加额外的显示字段
}

