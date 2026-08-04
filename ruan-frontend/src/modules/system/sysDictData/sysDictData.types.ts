import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 字典数据表 实体类型
 */
export interface SysDictData extends BaseEntity {
  /** 字典标识 */
  dictCode: string
  /** 字典标签 */
  dictLabel: string
  /** 字典键值 */
  dictValue: string
  /** 上级ID：0表示顶级 */
  parentId?: string | null
  /** 显示顺序 */
  sortOrder: number
  /** 标签颜色 */
  tagColor?: string
  /** 备注 */
  remark?: string
}

/**
 * 字典数据表 创建DTO
 */
export interface SysDictDataCreateDto {
  /** 字典标识 */
  dictCode: string
  /** 字典标签 */
  dictLabel: string
  /** 字典键值 */
  dictValue: string
  /** 上级ID：0表示顶级 */
  parentId?: string | null
  /** 显示顺序 */
  sortOrder: number
  /** 标签颜色 */
  tagColor?: string
  /** 备注 */
  remark?: string
}

/**
 * 字典数据表 更新DTO
 */
export interface SysDictDataUpdateDto extends SysDictDataCreateDto {
  /** ID */
  id: string
  /** 版本号 */
  version?: number
}

/**
 * 字典数据表 查询DTO
 */
export interface SysDictDataQueryDto extends BaseQuery {
  /** 字典标识 */
  dictCode?: string
}

/**
 * 字典数据表 树形结构VO
 */
export interface SysDictDataTreeVO extends SysDictData {
  /** 子节点列表 */
  children?: SysDictDataTreeVO[]
}

/**
 * 字典数据简化版（用于前端字典选择）
 */
export interface SysDictDataSimple {
  /** 字典编码 */
  dictCode: string
  /** 字典标签 */
  dictLabel: string
  /** 字典值 */
  dictValue: string
  /** 排序 */
  sortOrder: number
  /** 标签颜色 */
  tagColor?: string
}
