'use client'

import type { Page } from '@/types/api'
import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 字典数据表 实体类型
 */
export interface SysDictData extends BaseEntity {
  /** 字典标识 */
  dictCode: string
  /** 字典标签 */
  dictLabel: string
  /** 字典键值 */
  dictValue: string
  /** 上级ID：0表示顶级 */
  parentId?: string | null
  /** 显示顺序 */
  sortOrder: number
  /** 标签颜色 */
  tagColor?: string
  /** 备注 */
  remark?: string
}

/**
 * 字典数据表 创建DTO
 */
export interface SysDictDataCreateDto {
  /** 字典标识 */
  dictCode: string
  /** 字典标签 */
  dictLabel: string
  /** 字典键值 */
  dictValue: string
  /** 上级ID：0表示顶级 */
  parentId?: string | null
  /** 显示顺序 */
  sortOrder: number
  /** 标签颜色 */
  tagColor?: string
  /** 备注 */
  remark?: string
}

/**
 * 字典数据表 更新DTO
 */
export interface SysDictDataUpdateDto extends SysDictDataCreateDto {
  /** ID */
  id: string
  /** 版本号 */
  version?: number
}

/**
 * 字典数据表 查询DTO
 */
export interface SysDictDataQueryDto extends BaseQuery {
  /** 字典标识 */
  dictCode?: string
}

/**
 * 字典数据表 树形结构VO
 */
export interface SysDictDataTreeVO extends SysDictData {
  /** 子节点列表 */
  children?: SysDictDataTreeVO[]
}

/**
 * 字典数据简化版（用于前端字典选择）
 */
export interface SysDictDataSimple {
  /** 字典编码 */
  dictCode: string
  /** 字典标签 */
  dictLabel: string
  /** 字典值 */
  dictValue: string
  /** 排序 */
  sortOrder: number
  /** 标签颜色 */
  tagColor?: string
}

import { apiClient } from '@/lib/client'

/**
 * 字典数据表 API服务
 */
export const sysDictDataApi = {
  /**
   * 分页查询字典数据表列表
   */
  getList: (params: SysDictDataQueryDto) => 
    apiClient.get<Page<SysDictData>>('/api/system/sys-dict-data/page', { params }),
  
  /**
   * 获取字典数据表树形数据
   */
  getTree: () => 
    apiClient.get<SysDictDataTreeVO[]>('/api/system/sys-dict-data/tree'),
  
  /**
   * 根据ID查询字典数据表详情
   */
  getById: (id: string) => 
    apiClient.get<SysDictData>(`/api/system/sys-dict-data/${id}`),
  
  /**
   * 创建字典数据表
   */
  create: (data: SysDictDataCreateDto) => 
    apiClient.post<SysDictData>('/api/system/sys-dict-data', data),
  
  /**
   * 更新字典数据表
   */
  update: (data: SysDictDataUpdateDto) => 
    apiClient.put<SysDictData>('/api/system/sys-dict-data', data),
  
  /**
   * 删除字典数据表
   */
  delete: (id: string) => 
    apiClient.delete<boolean>(`/api/system/sys-dict-data/${id}`),
  
  /**
   * 批量删除字典数据表
   */
  batchDelete: (ids: string[]) => 
    apiClient.delete<boolean>('/api/system/sys-dict-data/batch', { data: ids }),

  /**
   * 导出字典数据表数据
   */
  export: (params: SysDictDataQueryDto) =>
    apiClient.get('/api/system/sys-dict-data/export', { 
      params, 
      responseType: 'blob' 
    }),

  /**
   * 导入字典数据表数据
   */
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/system/sys-dict-data/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },

  /**
   * 获取所有字典数据（按字典编码归类，精简版）
   * 用于前端字典选择组件
   */
  getAllDictData: () =>
    apiClient.get<Record<string, SysDictDataSimple[]>>('/api/system/sys-dict-data/all/grouped/simple'),

  /**
   * 根据字典编码获取字典数据列表
   */
  getListByDictCode: (dictCode: string) =>
    apiClient.get<SysDictData[]>(`/api/system/sys-dict-data/list/${dictCode}`),
}

import { useQuery } from '@tanstack/react-query'
import { defaultQueryConfig } from '@/utils/query-utils'
import { useTableData } from '@/hooks/useTableData'
import {
  useCreateMutation,
  useUpdateMutation,
  useDeleteMutation,
  useBatchDeleteMutation,
  useImportMutation,
} from '@/hooks/useCrudMutations'

export function useSysDictDataTableData(queryParams: SysDictDataQueryDto, forceRefreshTrigger?: number) {
  return useTableData('sysDictData', sysDictDataApi.getList, queryParams, forceRefreshTrigger)
}

/** 字典数据表树形数据管理 */
export function useSysDictDataTree() {
  return useQuery({
    queryKey: ['sysDictData', 'tree'],
    queryFn: async () => {
      const response = await sysDictDataApi.getTree()
      return response.data
    },
    ...defaultQueryConfig,
  })
}

/** 获取单个字典数据表详情 */
export function useGetSysDictData(id: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysDictData', id],
    queryFn: () => sysDictDataApi.getById(id),
    enabled: options?.enabled !== false && id.length > 0,
    ...defaultQueryConfig,
  })
}

export function useCreateSysDictData() {
  return useCreateMutation<SysDictDataCreateDto>('sysDictData', '字典数据表', sysDictDataApi.create, [['sysDictData', 'tree']])
}

export function useUpdateSysDictData() {
  return useUpdateMutation<SysDictDataUpdateDto>('sysDictData', '字典数据表', sysDictDataApi.update, [['sysDictData', 'tree']])
}

export function useDeleteSysDictData() {
  return useDeleteMutation('sysDictData', '字典数据表', sysDictDataApi.delete, [['sysDictData', 'tree']])
}

export function useBatchDeleteSysDictDatas() {
  return useBatchDeleteMutation('sysDictData', '字典数据表', sysDictDataApi.batchDelete, [['sysDictData', 'tree']])
}

export function useImportSysDictDatas() {
  return useImportMutation('sysDictData', sysDictDataApi.import)
}
