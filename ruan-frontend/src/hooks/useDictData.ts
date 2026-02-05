import { useQuery } from '@tanstack/react-query'
import { sysDictDataApi } from '@/modules/system/sysDictData/sysDictData.api'
import type { SysDictDataSimple } from '@/modules/system/sysDictData/sysDictData.types'

// 全局字典数据存储
let globalDictStore: Record<string, SysDictDataSimple[]> = {}
let isGlobalDictLoaded = false
let globalDictPromise: Promise<void> | null = null

/**
 * 初始化全局字典数据
 * 页面加载时一次性获取所有字典数据
 */
async function initGlobalDictData(): Promise<void> {
  if (isGlobalDictLoaded || globalDictPromise) {
    return globalDictPromise || Promise.resolve()
  }

  globalDictPromise = (async () => {
    try {
      console.log('🚀 开始加载全局字典数据...')
      
      // 获取所有字典数据（后端已按字典编码归类）
      const response = await sysDictDataApi.getAllDictData()
      globalDictStore = response.data
      
      // 对每个字典的数据进行排序
      Object.keys(globalDictStore).forEach(dictCode => {
        globalDictStore[dictCode] = globalDictStore[dictCode].sort(
          (a, b) => (a.sortOrder || 0) - (b.sortOrder || 0)
        )
      })
      
      console.log(`✅ 全局字典数据加载成功: ${Object.keys(globalDictStore).length} 个字典`)
      console.log(`📋 字典列表:`, Object.keys(globalDictStore))
      
      isGlobalDictLoaded = true
      console.log('🎉 全局字典数据加载完成')
    } catch (error) {
      console.error('❌ 全局字典数据加载失败:', error)
      isGlobalDictLoaded = true // 即使失败也标记为已加载，避免重复尝试
    }
  })()

  return globalDictPromise
}

/**
 * 字典数据Hook
 * 从全局存储中获取字典数据，如果未加载则先初始化
 */
export function useDictData(dictCode: string) {
  return useQuery({
    queryKey: ['dictData', dictCode],
    queryFn: async () => {
      if (!dictCode) {
        return []
      }
      
      // 确保全局字典数据已加载
      await initGlobalDictData()
      
      // 从全局存储中获取数据
      const data = globalDictStore[dictCode] || []
      
      if (data.length === 0 && isGlobalDictLoaded) {
        console.warn(`⚠️ 字典 ${dictCode} 未找到数据`)
      }
      
      return data
    },
    enabled: !!dictCode,
    staleTime: Infinity, // 数据永不过期
    gcTime: Infinity, // 缓存永不清理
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

/**
 * 获取全局字典存储状态
 */
export function getGlobalDictStatus() {
  return {
    isLoaded: isGlobalDictLoaded,
    dictCount: Object.keys(globalDictStore).length,
    dictCodes: Object.keys(globalDictStore),
  }
}

/**
 * 手动刷新全局字典数据
 * 用于管理员更新字典后刷新前端缓存
 */
export function refreshGlobalDictData() {
  globalDictStore = {}
  isGlobalDictLoaded = false
  globalDictPromise = null
  return initGlobalDictData()
}