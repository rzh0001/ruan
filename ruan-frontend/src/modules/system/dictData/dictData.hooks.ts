'use client'

import { useTableData } from '@/modules/commons/hooks/useTableData'
import { useMutation, useQueryClient, useQuery } from '@tanstack/react-query'
import { dictDataApi } from './dictData.api'
import type { SysDictData, DictDataQueryDto, DictDataCreateDto, DictDataUpdateDto, SysDictDataTreeVO } from './dictData.types'
import { toast } from 'sonner'

/**
 * 字典数据表格数据管理
 */
export function useDictDataTableData(defaultParams: DictDataQueryDto) {
  return useTableData<SysDictData>(
    (params) => dictDataApi.getList(params),
    defaultParams
  )
}

/**
 * 获取字典数据树形结构
 */
export function useDictDataTree(dictType?: string | null) {
  return useQuery({
    queryKey: dictType ? ['dictData-tree', dictType] : ['dictData-tree'],
    queryFn: () => dictType ? dictDataApi.getTreeByDictType(dictType) : dictDataApi.getTree(),
    staleTime: 5 * 60 * 1000, // 5分钟内不重新获取
    enabled: true, // 始终启用查询
  })
}

/**
 * 根据字典类型获取字典数据列表
 */
export function useDictDataByType(dictType: string) {
  return useQuery({
    queryKey: ['dictData-by-type', dictType],
    queryFn: () => dictDataApi.getListByDictType(dictType),
    staleTime: 5 * 60 * 1000, // 5分钟内不重新获取
    enabled: !!dictType, // 只有当dictType存在时才启用查询
  })
}

/**
 * 创建字典数据
 */
export function useCreateDictData() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: DictDataCreateDto) => dictDataApi.create(data),
    onSuccess: () => {
      toast.success('创建字典数据成功')
      queryClient.invalidateQueries({ queryKey: ['dictDatas'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建字典数据失败')
    },
  })
}

/**
 * 更新字典数据
 */
export function useUpdateDictData() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: DictDataUpdateDto) => dictDataApi.update(data),
    onSuccess: () => {
      toast.success('更新字典数据成功')
      queryClient.invalidateQueries({ queryKey: ['dictDatas'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新字典数据失败')
    },
  })
}

/**
 * 删除字典数据
 */
export function useDeleteDictData() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => dictDataApi.delete(id),
    onSuccess: () => {
      toast.success('删除字典数据成功')
      queryClient.invalidateQueries({ queryKey: ['dictDatas'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除字典数据失败')
    },
  })
}

/**
 * 批量删除字典数据
 */
export function useBatchDeleteDictDatas() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => dictDataApi.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个字典数据`)
      queryClient.invalidateQueries({ queryKey: ['dictDatas'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入字典数据
 */
export function useImportDictDatas() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => dictDataApi.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['dictDatas'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
