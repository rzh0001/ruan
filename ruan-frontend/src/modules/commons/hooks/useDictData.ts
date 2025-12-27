import { useQuery } from '@tanstack/react-query'
import { dictDataApi } from '@/modules/system/dictData/dictData.api'
import type { SysDictData } from '@/modules/system/dictData/dictData.types'

/**
 * 字典数据Hook
 * 根据字典标识获取字典数据列表
 */
export function useDictData(dictCode: string) {
  return useQuery({
    queryKey: ['dictData', dictCode],
    queryFn: async () => {
      if (!dictCode) {
        return []
      }
      
      // 使用专门的API获取指定字典标识的数据
      const response = await dictDataApi.getListByDictCode(dictCode)
      
      // 按sortOrder排序
      const sortedData = response.data.sort((a, b) => {
        const aOrder = a.sortOrder || 0
        const bOrder = b.sortOrder || 0
        return aOrder - bOrder
      })
      
      return sortedData
    },
    enabled: !!dictCode, // 只有当dictCode存在时才执行查询
    staleTime: 5 * 60 * 1000, // 5分钟内认为数据是新鲜的
    gcTime: 10 * 60 * 1000, // 10分钟后清理缓存
  })
}

/**
 * 字典数据映射Hook
 * 提供字典值到标签的映射功能
 */
export function useDictDataMap(dictCode: string) {
  const { data, isLoading, error } = useDictData(dictCode)
  
  // 创建值到标签的映射
  const valueToLabelMap = new Map<string, string>()
  const labelToValueMap = new Map<string, string>()
  
  if (data) {
    data.forEach(item => {
      valueToLabelMap.set(item.dictValue, item.dictLabel)
      labelToValueMap.set(item.dictLabel, item.dictValue)
    })
  }
  
  // 根据值获取标签
  const getLabel = (value: string | number | undefined | null): string => {
    if (value === undefined || value === null || value === '') {
      return '-'
    }
    return valueToLabelMap.get(String(value)) || String(value)
  }
  
  // 根据标签获取值
  const getValue = (label: string): string | undefined => {
    return labelToValueMap.get(label)
  }
  
  // 获取所有选项
  const getOptions = () => {
    return data?.map(item => ({
      label: item.dictLabel,
      value: item.dictValue,
      data: item
    })) || []
  }
  
  return {
    data,
    loading: isLoading,
    error,
    getLabel,
    getValue,
    getOptions,
    valueToLabelMap,
    labelToValueMap
  }
}

/**
 * 多个字典数据Hook
 * 同时获取多个字典的数据
 */
export function useMultipleDictData(dictCodes: string[]) {
  const results = dictCodes.reduce((acc, dictCode) => {
    const { data, isLoading, error } = useDictData(dictCode)
    acc[dictCode] = { data, loading: isLoading, error }
    return acc
  }, {} as Record<string, { data?: SysDictData[], loading: boolean, error: any }>)
  
  return results
}

/**
 * 字典标签显示Hook
 * 用于在表格或列表中显示字典标签
 */
export function useDictLabel(dictCode: string, value: string | number | undefined | null) {
  const { getLabel, loading } = useDictDataMap(dictCode)
  
  if (loading) {
    return '加载中...'
  }
  
  return getLabel(value)
}