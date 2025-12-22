'use client'

import { useTableData } from '@/modules/commons/hooks/useTableData'
import { useMutation, useQueryClient } from '@tanstack/react-query'
import { #(entityName)Api } from './#(entityName).api'
import type { #(entityClassName), #(entityClassName)QueryDto, #(entityClassName)CreateDto, #(entityClassName)UpdateDto } from './#(entityName).types'
import { toast } from 'sonner'

/**
 * #(tableComment)表格数据管理
 */
export function use#(entityClassName)TableData(defaultParams: #(entityClassName)QueryDto) {
  return useTableData<#(entityClassName)>(
    (params) => #(entityName)Api.getList(params),
    defaultParams
  )
}

/**
 * 创建#(tableComment)
 */
export function useCreate#(entityClassName)() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: #(entityClassName)CreateDto) => #(entityName)Api.create(data),
    onSuccess: () => {
      toast.success('创建#(tableComment)成功')
      queryClient.invalidateQueries({ queryKey: ['#(entityName)s'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '创建#(tableComment)失败')
    },
  })
}

/**
 * 更新#(tableComment)
 */
export function useUpdate#(entityClassName)() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (data: #(entityClassName)UpdateDto) => #(entityName)Api.update(data),
    onSuccess: () => {
      toast.success('更新#(tableComment)成功')
      queryClient.invalidateQueries({ queryKey: ['#(entityName)s'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '更新#(tableComment)失败')
    },
  })
}

/**
 * 删除#(tableComment)
 */
export function useDelete#(entityClassName)() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (id: number) => #(entityName)Api.delete(id),
    onSuccess: () => {
      toast.success('删除#(tableComment)成功')
      queryClient.invalidateQueries({ queryKey: ['#(entityName)s'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '删除#(tableComment)失败')
    },
  })
}

/**
 * 批量删除#(tableComment)
 */
export function useBatchDelete#(entityClassName)s() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (ids: number[]) => #(entityName)Api.batchDelete(ids),
    onSuccess: (_, variables) => {
      toast.success(`成功删除 ${variables.length} 个#(tableComment)`)
      queryClient.invalidateQueries({ queryKey: ['#(entityName)s'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '批量删除失败')
    },
  })
}

/**
 * 导入#(tableComment)
 */
export function useImport#(entityClassName)s() {
  const queryClient = useQueryClient()
  
  return useMutation({
    mutationFn: (file: File) => #(entityName)Api.import(file),
    onSuccess: (result) => {
      const data = result.data
      if (data.failCount > 0) {
        toast.warning(`导入完成：成功 ${data.successCount} 条，失败 ${data.failCount} 条`)
      } else {
        toast.success(`导入成功：${data.successCount} 条数据`)
      }
      queryClient.invalidateQueries({ queryKey: ['#(entityName)s'] })
    },
    onError: (error: Error) => {
      toast.error(error.message || '导入失败')
    },
  })
}
