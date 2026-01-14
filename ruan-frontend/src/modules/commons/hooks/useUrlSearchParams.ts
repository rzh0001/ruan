import { useState, useCallback } from 'react'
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

  // 更新参数并同步到URL
  const updateParams = useCallback((newParams: any) => {
    setParams((currentParams: any) => {
      // 如果是重置操作（只包含分页参数），则完全替换而不是合并
      const isReset = Object.keys(newParams).length <= 2 && 
                     newParams.pageNum !== undefined && 
                     newParams.pageSize !== undefined
      
      const updatedParams = isReset ? newParams : { ...currentParams, ...newParams }
      
      // 构建URL参数
      const urlParams = new URLSearchParams()
      Object.entries(updatedParams).forEach(([key, value]) => {
        if (value !== undefined && value !== null && value !== '') {
          urlParams.set(key, String(value))
        }
      })

      // 更新URL
      const newUrl = `${window.location.pathname}?${urlParams.toString()}`
      router.replace(newUrl)
      
      return updatedParams
    })
  }, [router])

  // 重置参数
  const resetParams = useCallback(() => {
    setParams((currentParams: any) => {
      // 重置时只保留分页参数
      const resetValues = {
        pageNum: 1,
        pageSize: currentParams.pageSize || 10,
      }
      
      // 清空URL参数，只保留基本的分页
      const urlParams = new URLSearchParams()
      urlParams.set('pageNum', '1')
      urlParams.set('pageSize', String(resetValues.pageSize))
      
      const newUrl = `${window.location.pathname}?${urlParams.toString()}`
      router.replace(newUrl)
      
      return resetValues
    })
  }, [router])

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