import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 部门表 实体类型
 */
export interface SysDept extends BaseEntity {
  /** 部门名称 */
  deptName: string
  /** 父部门ID：0表示顶级部门 */
  parentId?: string | null
  /** 部门编码 */
  deptCode?: string
  /** 部门层级：1为顶级 */
  deptLevel?: number
  /** 部门路径：如：1,2,3 */
  deptPath?: string
  /** 部门主管账户ID */
  leaderAccountId?: string | null
  /** 联系电话 */
  phone?: string
  /** 邮箱 */
  email?: string
  /** 状态：1正常，0停用 */
  status?: number
  /** 显示顺序 */
  sortOrder?: number
}

/**
 * 部门表 创建DTO
 */
export interface SysDeptCreateDto {
  /** 部门名称 */
  deptName: string
  /** 父部门ID：0表示顶级部门 */
  parentId?: string | null
  /** 部门编码 */
  deptCode?: string
  /** 部门层级：1为顶级 */
  deptLevel?: number
  /** 部门路径：如：1,2,3 */
  deptPath?: string
  /** 部门主管账户ID */
  leaderAccountId?: string | null
  /** 联系电话 */
  phone?: string
  /** 邮箱 */
  email?: string
  /** 状态：1正常，0停用 */
  status?: number
  /** 显示顺序 */
  sortOrder?: number
}

/**
 * 部门表 更新DTO
 */
export interface SysDeptUpdateDto extends SysDeptCreateDto {
  /** ID */
  id: string
  /** 版本号 */
  version?: number
}

/**
 * 部门表 查询DTO
 */
export interface SysDeptQueryDto extends BaseQuery {
  /** 部门名称 */
  deptName?: string
  /** 部门编码 */
  deptCode?: string
  /** 状态：1正常，0停用 */
  status?: number
}

/**
 * 部门表 树形结构VO
 */
export interface SysDeptTreeVO extends SysDept {
  /** 子节点列表 */
  children?: SysDeptTreeVO[]
}
