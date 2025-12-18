/**
 * API 响应基础类型
 */
export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
}

/**
 * 分页响应类型
 */
export interface Page<T> {
  records: T[]
  total: number
  current: number
  size: number
  pages: number
}

/**
 * 分页查询参数
 */
export interface PageQuery {
  pageNum?: number
  pageSize?: number
}

/**
 * 通用查询参数
 */
export interface BaseQuery extends PageQuery {
  [key: string]: any
}

/**
 * 通用实体基础字段
 */
export interface BaseEntity {
  id: number
  created?: string
  updated?: string
  createdBy?: string
  updatedBy?: string
}