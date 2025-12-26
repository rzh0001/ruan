import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * 字典数据实体类型 - 与后端SysDictData完全对应
 */
export interface SysDictData extends BaseEntity {
  /** 字典数据ID */
  id: number
  /** 字典标识 */
  dictCode: string
  /** 字典标签（显示值） */
  dictLabel: string
  /** 字典键值（实际值） */
  dictValue: string
  /** 父级字典ID */
  parentId?: number
  /** 层级路径 */
  levelPath?: string
  /** 显示顺序 */
  sortOrder: number
  /** CSS类名 */
  cssClass?: string
  /** 列表样式类名 */
  listClass?: string
  /** 是否默认 */
  isDefault: number
  /** 状态 */
  status: number
  /** 备注 */
  remark?: string
}

/**
 * 字典数据创建DTO
 */
export interface DictDataCreateDto {
  /** 字典标识 */
  dictCode: string
  /** 字典标签（显示值） */
  dictLabel: string
  /** 字典键值（实际值） */
  dictValue: string
  /** 父级字典ID */
  parentId?: number
  /** 层级路径 */
  levelPath?: string
  /** 显示顺序 */
  sortOrder: number
  /** CSS类名 */
  cssClass?: string
  /** 列表样式类名 */
  listClass?: string
  /** 是否默认 */
  isDefault: number
  /** 状态 */
  status: number
  /** 备注 */
  remark?: string
}

/**
 * 字典数据更新DTO
 */
export interface DictDataUpdateDto extends DictDataCreateDto {
  /** ID */
  id: number
  
  /** 版本号 */
  version?: number
}

/**
 * 字典数据查询DTO
 */
export interface DictDataQueryDto extends BaseQuery {
  /** 父级字典ID */
  parentId?: number
  /** 字典标识 */
  dictCode?: string
  /** 字典标签（显示值） */
  dictLabel?: string
  /** 字典键值（实际值） */
  dictValue?: string
  /** 层级路径 */
  levelPath?: string
  /** 显示顺序 */
  sortOrder?: number
  /** CSS类名 */
  cssClass?: string
  /** 列表样式类名 */
  listClass?: string
  /** 是否默认 */
  isDefault?: number
  /** 状态 */
  status?: number
  /** 备注 */
  remark?: string
}

/**
 * 字典数据视图对象
 */
export interface DictDataVO extends SysDictData {
  // 可以在这里添加额外的显示字段
}

/**
 * 字典数据树形视图对象
 */
export interface SysDictDataTreeVO {
  /** ID */
  id: number
  /** 名称 */
  name: string
  /** 父级ID */
  parentId?: number
  /** 状态 */
  status?: number
  /** 字典标识 */
  dictCode?: string  /** 字典标签（显示值） */
  dictLabel?: string  /** 字典键值（实际值） */
  dictValue?: string  /** 层级路径 */
  levelPath?: string  /** 显示顺序 */
  sortOrder?: number  /** CSS类名 */
  cssClass?: string  /** 列表样式类名 */
  listClass?: string  /** 是否默认 */
  isDefault?: number  /** 备注 */
  remark?: string  /** 子字典数据列表 */
  children?: SysDictDataTreeVO[]
}