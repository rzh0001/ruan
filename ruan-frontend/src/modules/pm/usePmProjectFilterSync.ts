'use client'

import { useEffect, useRef } from 'react'
import { usePmProjectStore } from '@/stores/pmProject'

/**
 * 将顶栏项目切换器的当前项目同步到列表页 URL 筛选。
 *
 * - 首次进入且 URL 已显式带 projectId 时保留显式筛选；
 * - 项目切换器切换项目后，把筛选切到新项目并回到第 1 页；
 * - 用户在搜索表单手动修改/清空 projectId 后不再强行覆盖，直到切换器再次切换。
 */
export function usePmProjectFilterSync(
  updateParams: (params: Record<string, unknown>) => void,
  urlProjectId?: string,
): void {
  const currentProjectId = usePmProjectStore((state) => state.currentProjectId)
  const lastSyncedRef = useRef<string | null>(null)

  useEffect(() => {
    if (!currentProjectId) return
    if (lastSyncedRef.current === currentProjectId) return
    const isFirstSync = lastSyncedRef.current === null
    lastSyncedRef.current = currentProjectId
    if (isFirstSync && urlProjectId) return
    updateParams({ projectId: currentProjectId, pageNum: 1 })
  }, [currentProjectId, urlProjectId, updateParams])
}
