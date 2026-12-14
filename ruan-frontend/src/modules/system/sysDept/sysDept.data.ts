'use client'

import type { Page } from '@/types/api'
import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 部门表 实体类型（树形 VO 对应后端 Dept 树 VO）
 */
export interface SysDept extends BaseEntity {
  /** 部门名称 */
  deptName: string
  /** 父部门ID：0表示顶级部门 */
  parentId?: string | null
  /** 父部门名称（对应后端 VO） */
  parentName?: string
  /** 部门编码 */
  deptCode?: string
  /** 部门层级：1为顶级 */
  deptLevel?: number
  /** 部门路径：如：1,2,3 */
  deptPath?: string
  /** 部门主管账户ID */
  leaderAccountId?: string | null
  /** 部门主管名称（对应后端 VO） */
  leaderName?: string
  /** 联系电话 */
  phone?: string
  /** 邮箱 */
  email?: string
  /** 状态：1正常，0停用 */
  status?: number
  /** 显示顺序 */
  sortOrder?: number
}

/**
 * 部门表 创建DTO
 */
export interface SysDeptCreateDto {
  /** 部门名称 */
  deptName: string
  /** 父部门ID：0表示顶级部门 */
  parentId?: string | null
  /** 部门编码 */
  deptCode?: string
  /** 部门层级：1为顶级 */
  deptLevel?: number
  /** 部门路径：如：1,2,3 */
  deptPath?: string
  /** 部门主管账户ID */
  leaderAccountId?: string | null
  /** 联系电话 */
  phone?: string
  /** 邮箱 */
  email?: string
  /** 状态：1正常，0停用 */
  status?: number
  /** 显示顺序 */
  sortOrder?: number
}

/**
 * 部门表 更新DTO
 */
export interface SysDeptUpdateDto extends SysDeptCreateDto {
  /** ID */
  id: string
  /** 版本号 */
  version?: number
}

/**
 * 部门表 查询DTO
 */
export interface SysDeptQueryDto extends BaseQuery {
  /** 部门名称 */
  deptName?: string
  /** 部门编码 */
  deptCode?: string
  /** 状态：1正常，0停用 */
  status?: number
}

/**
 * 部门表 树形结构VO
 */
export interface SysDeptTreeVO extends SysDept {
  /** 子节点列表 */
  children?: SysDeptTreeVO[]
  /** 上级部门名称（对应后端 VO） */
  parentName?: string
  /** 部门主管名称（对应后端 VO） */
  leaderName?: string
}

import { apiClient } from '@/lib/client'

/**
 * 部门表 API服务
 */
export const sysDeptApi = {
  /**
   * 分页查询部门表列表
   */
  getList: (params: SysDeptQueryDto) => 
    apiClient.get<Page<SysDept>>('/api/system/sys-dept/page', { params }),
  
  /**
   * 获取部门表树形数据
   */
  getTree: () => 
    apiClient.get<SysDept[]>('/api/system/sys-dept/tree'),
  
  /**
   * 根据ID查询部门表详情
   */
  getById: (id: string) => 
    apiClient.get<SysDept>(`/api/system/sys-dept/${id}`),
  
  /**
   * 创建部门表
   */
  create: (data: SysDeptCreateDto) => 
    apiClient.post<SysDept>('/api/system/sys-dept', data),
  
  /**
   * 更新部门表
   */
  update: (data: SysDeptUpdateDto) => 
    apiClient.put<SysDept>('/api/system/sys-dept', data),
  
  /**
   * 删除部门表
   */
  delete: (id: string) => 
    apiClient.delete<boolean>(`/api/system/sys-dept/${id}`),
  
  /**
   * 批量删除部门表
   */
  batchDelete: (ids: string[]) => 
    apiClient.delete<boolean>('/api/system/sys-dept/batch', { data: ids }),

  /**
   * 导出部门表数据
   */
  export: (params: SysDeptQueryDto) =>
    apiClient.get('/api/system/sys-dept/export', { 
      params, 
      responseType: 'blob' 
    }),

  /**
   * 导入部门表数据
   */
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/system/sys-dept/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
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

export function useSysDeptTableData(queryParams: SysDeptQueryDto, forceRefreshTrigger?: number) {
  return useTableData('sysDept', sysDeptApi.getList, queryParams, forceRefreshTrigger)
}

/** 部门表树形数据管理 */
export function useSysDeptTree() {
  return useQuery({
    queryKey: ['sysDept', 'tree'],
    queryFn: async () => {
      const response = await sysDeptApi.getTree()
      return response.data
    },
    ...defaultQueryConfig,
  })
}

/** 获取单个部门表详情 */
export function useGetSysDept(id: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysDept', id],
    queryFn: () => sysDeptApi.getById(id),
    enabled: options?.enabled !== false && id.length > 0,
    ...defaultQueryConfig,
  })
}

export function useCreateSysDept() {
  return useCreateMutation<SysDeptCreateDto>('sysDept', '部门表', sysDeptApi.create, [['sysDept', 'tree']])
}

export function useUpdateSysDept() {
  return useUpdateMutation<SysDeptUpdateDto>('sysDept', '部门表', sysDeptApi.update, [['sysDept', 'tree']])
}

export function useDeleteSysDept() {
  return useDeleteMutation('sysDept', '部门表', sysDeptApi.delete, [['sysDept', 'tree']])
}

export function useBatchDeleteSysDepts() {
  return useBatchDeleteMutation('sysDept', '部门表', sysDeptApi.batchDelete, [['sysDept', 'tree']])
}

export function useImportSysDepts() {
  return useImportMutation('sysDept', sysDeptApi.import)
}
