import { useEffect, useRef } from 'react'

/**
 * 树节点选择 Hook
 * 处理树节点选择时的参数更新逻辑
 */
export function useTreeNodeSelection(
  selectedNodeId: string | null | undefined,
  updateParams: (params: Record<string, unknown>) => void,
  parentIdField: string = 'parentId'
) {
  // 使用 ref 来跟踪上一次的 selectedNodeId，避免不必要的更新
  const prevSelectedNodeIdRef = useRef<string | null | undefined>(selectedNodeId)
  
  useEffect(() => {
    // 只在 selectedNodeId 真正变化时才更新，但不触发强制刷新（让缓存机制处理）
    if (prevSelectedNodeIdRef.current !== selectedNodeId) {
      prevSelectedNodeIdRef.current = selectedNodeId
      
      if (selectedNodeId !== undefined) {
        const newParams = {
          pageNum: 1, // 重置到第一页
          [parentIdField]: selectedNodeId || undefined,
        }
        // 使用系统参数更新，不触发强制刷新
        updateParams(newParams)
      }
    }
  }, [selectedNodeId, updateParams, parentIdField])
}