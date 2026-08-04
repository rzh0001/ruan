import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 职位表 实体类型
 */
export interface SysPosition extends BaseEntity {
  /** 职位名称 */
  positionName: string
  /** 职位编码 */
  positionCode?: string
  /** 职位级别，数字越大级别越高 */
  positionLevel?: number
  /** 职位描述 */
  description?: string
  /** 状态：1正常，0停用 */
  status?: number
}

/**
 * 职位表 创建DTO
 */
export interface SysPositionCreateDto {
  /** 职位名称 */
  positionName: string
  /** 职位编码 */
  positionCode?: string
  /** 职位级别，数字越大级别越高 */
  positionLevel?: number
  /** 职位描述 */
  description?: string
  /** 状态：1正常，0停用 */
  status?: number
}

/**
 * 职位表 更新DTO
 */
export interface SysPositionUpdateDto extends SysPositionCreateDto {
  /** ID */
  id: string
  /** 版本号 */
  version?: number
}

/**
 * 职位表 查询DTO
 */
export interface SysPositionQueryDto extends BaseQuery {
  /** 职位名称 */
  positionName?: string
  /** 职位编码 */
  positionCode?: string
  /** 状态：1正常，0停用 */
  status?: number
}

