/**
 * React Query 通用工具函数
 * 提供标准化的配置，查询键由各个模块自己管理
 */

/**
 * 标准化的查询配置
 */
export const defaultQueryConfig = {
  staleTime: 30 * 1000, // 30秒内不重新获取
  cacheTime: 5 * 60 * 1000, // 5分钟缓存时间
  refetchOnWindowFocus: false, // 窗口聚焦时不自动刷新
  retry: 1, // 失败时重试1次
}