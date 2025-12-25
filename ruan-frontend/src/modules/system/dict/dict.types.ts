import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * 字典实体类型 - 与后端SysDict完全对应
 */
export interface SysDict extends BaseEntity {
  /** 字典ID */
  id: number  /** 字典名称 */
  dictName: string  /** 字典类型标识 */
  dictType: string  /** 字典描述 */
  description?: string  /** 状态 */
  status: number  /** 创建时间 */
  created: string  /** 创建人 */
  createdBy?: string  /** 更新时间 */
  updated: string  /** 更新人 */
  updatedBy?: string  /** 乐观锁 */
  version: number}

/**
 * 字典创建DTO
 */
export interface DictCreateDto {
  /** 字典名称 */
  dictName: string  /** 字典类型标识 */
  dictType: string  /** 字典描述 */
  description?: string  /** 状态 */
  status: number}

/**
 * 字典更新DTO
 */
export interface DictUpdateDto extends DictCreateDto {
  /** ID */
  id: number
  /** 版本号 */
  version?: number
}

/**
 * 字典查询DTO
 */
export interface DictQueryDto extends BaseQuery {
  /** 字典名称 */
  dictName?: string
  /** 状态 */
  status?: number
}

/**
 * 字典视图对象
 */
export interface DictVO extends SysDict {
  // 可以在这里添加额外的显示字段
}