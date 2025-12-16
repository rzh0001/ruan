/**
 * 通用类型定义
 */

/** 统一响应格式 */
export interface ApiResponse<T = any> {
  /** 响应码 */
  code: number
  /** 响应消息 */
  message: string
  /** 响应数据 */
  data: T
  /** 时间戳 */
  timestamp?: number
}

/** 分页请求参数 */
export interface PageRequest {
  /** 页码，从1开始 */
  pageNum: number
  /** 每页大小 */
  pageSize: number
}

/** 分页响应数据 */
export interface PageResponse<T = any> {
  /** 数据列表 */
  records: T[]
  /** 总记录数 */
  total: number
  /** 当前页码 */
  current: number
  /** 每页大小 */
  size: number
  /** 总页数 */
  pages: number
}

/** 树形节点接口 */
export interface TreeNode {
  /** 节点ID */
  id: number | string
  /** 父节点ID */
  parentId?: number | string
  /** 节点标签 */
  label: string
  /** 子节点 */
  children?: TreeNode[]
}

/** 选项接口 */
export interface Option {
  /** 选项值 */
  value: string | number
  /** 选项标签 */
  label: string
  /** 是否禁用 */
  disabled?: boolean
}