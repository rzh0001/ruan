import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 字典表 实体类型
 */
export interface SysDict extends BaseEntity {
  /** 字典名称 */
  dictName: string
  /** 字典标识 */
  dictCode: string
  /** 字典描述 */
  description?: string
}

/**
 * 字典表 创建DTO
 */
export interface SysDictCreateDto {
  /** 字典名称 */
  dictName: string
  /** 字典标识 */
  dictCode: string
  /** 字典描述 */
  description?: string
}

/**
 * 字典表 更新DTO
 */
export interface SysDictUpdateDto extends SysDictCreateDto {
  /** ID */
  id: string
  /** 版本号 */
  version?: number
}

/**
 * 字典表 查询DTO
 */
export interface SysDictQueryDto extends BaseQuery {
  /** 字典名称 */
  dictName?: string
  /** 字典标识 */
  dictCode?: string
}

