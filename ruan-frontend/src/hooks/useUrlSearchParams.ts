import { useState, useCallback, useEffect, useMemo, useRef } from 'react'
import { useRouter, useSearchParams } from 'next/navigation'
import type { SearchField } from '../components/SearchForm'

/**
 * URL 查询参数管理 Hook
 * 支持查询参数的持久化和同步
 */
export function useUrlSearchParams<T extends Record<string, any>>(
  defaultParams: T
): {
  params: T
  updateParams: (newParams: Partial<T>) => void
  resetParams: () => void
}

export function useUrlSearchParams(
  searchFields: SearchField[]
): {
  params: Record<string, any>
  updateParams: (newParams: Record<string, any>) => void
  resetParams: () => void
}

export function useUrlSearchParams(
  input: any
): {
  params: any
  updateParams: (newParams: any) => void
  resetParams: () => void
} {
  const router = useRouter()
  const searchParams = useSearchParams()
  
  // 生成默认参数
  const defaultParams = Array.isArray(input) 
    ? generateDefaultParamsFromFields(input)
    : input

  // 直接在初始化时读取URL参数
  const [params, setParams] = useState(() => {
    const result = { ...defaultParams } as any
    
    // 从URL中读取参数并转换类型
    for (const key of Object.keys(defaultParams)) {
      const urlValue = searchParams.get(key)
      if (urlValue !== null) {
        const defaultValue = defaultParams[key]
        
        if (typeof defaultValue === 'number') {
          const numValue = Number(urlValue)
          if (!isNaN(numValue)) {
            result[key] = numValue
          }
        } else if (typeof defaultValue === 'boolean') {
          result[key] = urlValue === 'true'
        } else {
          result[key] = urlValue
        }
      }
    }
    
    return result
  })

  // 使用 ref 来避免 syncUrl 函数的重复创建
  const syncUrlRef = useRef<((newParams: any) => void) | undefined>(undefined)
  
  // 同步URL的函数，使用防抖来避免频繁更新
  syncUrlRef.current = useCallback((newParams: any) => {
    // 构建URL参数
    const urlParams = new URLSearchParams()
    Object.entries(newParams).forEach(([key, value]) => {
      if (value !== undefined && value !== null && value !== '') {
        urlParams.set(key, String(value))
      }
    })

    // 更新URL
    const newUrl = `${window.location.pathname}?${urlParams.toString()}`
    router.replace(newUrl)
  }, [router])

  // 稳定的 updateParams 函数引用
  const updateParams = useMemo(() => {
    return (newParams: any) => {
      setParams((currentParams: any) => {
        // 检查参数是否真的发生了变化
        const hasChanges = Object.keys(newParams).some(key => 
          currentParams[key] !== newParams[key]
        )
        
        if (!hasChanges) {
          return currentParams // 没有变化，返回原对象避免重新渲染
        }
        
        // 如果是重置操作（只包含分页参数），则完全替换而不是合并
        const isReset = Object.keys(newParams).length <= 2 && 
                       newParams.pageNum !== undefined && 
                       newParams.pageSize !== undefined
        
        const updatedParams = isReset ? newParams : { ...currentParams, ...newParams }
        
        // 异步更新URL，避免在渲染过程中调用
        setTimeout(() => syncUrlRef.current?.(updatedParams), 0)
        
        return updatedParams
      })
    }
  }, []) // 空依赖数组，确保函数引用稳定

  // 稳定的 resetParams 函数引用
  const resetParams = useMemo(() => {
    return () => {
      setParams((currentParams: any) => {
        // 重置时只保留分页参数
        const resetValues = {
          pageNum: 1,
          pageSize: currentParams.pageSize || 10,
        }
        
        // 异步更新URL
        setTimeout(() => syncUrlRef.current?.(resetValues), 0)
        
        return resetValues
      })
    }
  }, []) // 空依赖数组，确保函数引用稳定

  return {
    params,
    updateParams,
    resetParams,
  }
}

/**
 * 从搜索字段生成默认参数
 */
function generateDefaultParamsFromFields(fields: SearchField[]) {
  const defaultParams: Record<string, any> = {
    pageNum: 1,
    pageSize: 10,
  }
  
  fields.forEach(field => {
    switch (field.type) {
      case 'number':
        defaultParams[field.key] = undefined
        break
      case 'select':
        defaultParams[field.key] = undefined
        break
      default:
        defaultParams[field.key] = ''
        break
    }
  })
  
  return defaultParams
}