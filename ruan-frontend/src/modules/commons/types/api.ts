/**
 * 基础查询参数接口
 */
export interface BaseQuery {
  /** 页码 */
  pageNum?: number
  /** 每页大小 */
  pageSize?: number
}

/**
 * 基础实体接口
 */
export interface BaseEntity {
  /** 主键 */
  id: number
  /** 创建时间 */
  created?: string
  /** 更新时间 */
  updated?: string
  /** 创建人 */
  createdBy?: number
  /** 更新人 */
  updatedBy?: number
  /** 乐观锁版本号 */
  version?: number
}

/**
 * 分页结果接口 - 与 MyBatis-Flex Page 类保持一致
 */
export interface Page<T> {
  /** 记录列表 */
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

/**
 * API 响应结果接口
 */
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