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
  id: string
  /** 创建时间 */
  created?: string
  /** 更新时间 */
  updated?: string
  /** 创建人 */
  createdBy?: string
  /** 更新人 */
  updatedBy?: string
  /** 乐观锁版本号 */
  version?: number
}

/**
 * 分页结果接口 - 与后端实际返回结构保持一致
 */
export interface Page<T> {
  /** 记录列表 */
  records: T[]
  /** 总记录数 */
  totalRow: number
  /** 当前页码 */
  pageNumber: number
  /** 每页大小 */
  pageSize: number
  /** 总页数 */
  totalPage: number
}

/**
 * API 响应结果接口
 */
export interface ApiResponse<T = unknown> {
  /** 响应码 */
  code: number
  /** 响应消息 */
  message: string
  /** 响应数据 */
  data: T
  /** 时间戳 */
  timestamp?: number
  /** 链路追踪编号，后端从 MDC 注入；旧版本后端可能不返回 */
  traceId?: string
}