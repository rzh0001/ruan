import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 系统配置实体类型 - 与后端SysConfig完全对应
 */
export interface SysConfig extends BaseEntity {
  /** 主键ID */
  id: string
  /** 参数名称 */
  configName: string
  /** 参数键名 */
  configKey: string
  /** 参数键值 */
  configValue: string
  /** 备注 */
  remark?: string
}

/**
 * 系统配置创建DTO
 */
export interface ConfigCreateDto {
  /** 参数名称 */
  configName: string
  /** 参数键名 */
  configKey: string
  /** 参数键值 */
  configValue: string
  /** 备注 */
  remark?: string
}

/**
 * 系统配置更新DTO
 */
export interface ConfigUpdateDto extends ConfigCreateDto {
  /** ID */
  id: string

  /** 版本号 */
  version?: number
}

/**
 * 系统配置查询DTO
 */
export interface ConfigQueryDto extends BaseQuery {
  /** 参数名称 */
  configName?: string
  /** 参数键名 */
  configKey?: string
  /** 参数键值 */
  configValue?: string
  /** 备注 */
  remark?: string
}

/**
 * 系统配置视图对象
 */
export type ConfigVO = SysConfig
