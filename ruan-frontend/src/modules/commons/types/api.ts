/**
 * API 响应基础类型
 */
export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
}

/**
 * 分页响应类型 - 与MyBatis-Flex Page对象字段对应
 */
export interface Page<T> {
  records: T[]
  totalRow: number      // MyBatis-Flex实际使用totalRow
  pageNumber: number    // MyBatis-Flex使用pageNumber  
  pageSize: number      // MyBatis-Flex使用pageSize
  totalPage: number     // MyBatis-Flex使用totalPage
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
  /** 排序字段 */
  orderBy?: string
  /** 排序方向: asc/desc */
  orderDirection?: 'asc' | 'desc'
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
  version?: number  // 乐观锁版本号
}