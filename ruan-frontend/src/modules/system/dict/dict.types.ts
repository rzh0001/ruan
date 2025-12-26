import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * 字典实体类型 - 与后端SysDict完全对应
 */
export interface SysDict extends BaseEntity {
  /** 字典ID */
  id: number
  /** 字典名称 */
  dictName: string
  /** 字典标识 */
  dictCode: string
  /** 字典描述 */
  description?: string
}

/**
 * 字典创建DTO
 */
export interface DictCreateDto {
  /** 字典名称 */
  dictName: string
  /** 字典标识 */
  dictCode: string
  /** 字典描述 */
  description?: string
}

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

  /** 字典标识 */
  dictCode?: string
}

/**
 * 字典视图对象
 */
export interface DictVO extends SysDict {
  // 可以在这里添加额外的显示字段
}

/**
 * 字典树形视图对象
 */
export interface SysDictTreeVO {
  /** ID */
  id: number
  /** 名称 */
  name: string
  /** 父级ID */
  parentId?: number
  /** 状态 */
  status?: number
  /** 字典名称 */
  dictName?: string  /** 字典标识 */
  dictCode?: string  /** 字典描述 */
  description?: string  /** 子字典列表 */
  children?: SysDictTreeVO[]
}