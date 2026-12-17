'use client'

import { useQuery } from '@tanstack/react-query'
import { apiClient } from '@/lib/client'

/** 可查看的日志文件摘要。 */
export interface RuntimeLogFile {
  fileName: string
  size: number
  lastModified: number
  active: boolean
}

/** 日志读取结果。 */
export interface RuntimeLogResult {
  content: string
  nextOffset: number
  fileName: string
  bytesRead: number
  hasMore: boolean
}

/** 日志查询参数。 */
export interface RuntimeLogQuery {
  fileName?: string
  keyword?: string
  jobName?: string
  traceId?: string
  lineLimit?: number
  offset?: number
}

/** 运行日志 API：文件列表与正文读取（历史/实时共用）。 */
export const runtimeLogApi = {
  listFiles: async (): Promise<RuntimeLogFile[]> => {
    const response = await apiClient.get<RuntimeLogFile[]>('/api/job/runtime-log/files')
    return response.data ?? []
  },
  read: async (query: RuntimeLogQuery): Promise<RuntimeLogResult> => {
    const params: Record<string, string | number> = {}
    if (query.fileName) params.fileName = query.fileName
    if (query.keyword) params.keyword = query.keyword
    if (query.jobName) params.jobName = query.jobName
    if (query.traceId) params.traceId = query.traceId
    if (query.lineLimit != null) params.lineLimit = query.lineLimit
    if (query.offset != null) params.offset = query.offset
    const response = await apiClient.get<RuntimeLogResult>('/api/job/runtime-log', { params })
    return response.data
  },
}

/** 文件列表查询（仅登录且具备权限时由页面守卫控制）。 */
export function useRuntimeLogFiles() {
  return useQuery({
    queryKey: ['runtimeLogFiles'],
    queryFn: runtimeLogApi.listFiles,
    staleTime: 5000,
  })
}
