/**
 * React Query 通用工具函数
 * 提供标准化的配置，查询键由各个模块自己管理
 */

/**
 * 标准化的查询配置
 */
export const defaultQueryConfig = {
  staleTime: 2 * 60 * 1000, // 2分钟内不重新获取
  gcTime: 10 * 60 * 1000, // 10分钟缓存时间
  refetchOnWindowFocus: false, // 窗口聚焦时不自动刷新
  refetchOnMount: false, // 组件挂载时不自动刷新（如果数据仍然新鲜）
  retry: 1, // 失败时重试1次
}