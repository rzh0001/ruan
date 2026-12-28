'use client'

import type { Page } from '@/types/api'
import { BaseQuery, BaseEntity } from '@/types/api'

/**
 * 菜单表 实体类型（树形 VO 对应后端 Menu 树 VO）
 */
export interface SysMenu extends BaseEntity {
  /** 归属应用ID */
  appId?: string
  /** 菜单名称 */
  menuName: string
  /** 菜单编码 */
  menuCode?: string
  /** 父菜单ID:0表示顶级菜单 */
  parentId?: string | null
  /** 父菜单名称（对应后端 VO） */
  parentName?: string
  /** 菜单类型：1目录，2菜单，3按钮 */
  menuType?: number
  /** 路由路径 */
  path?: string
  /** 组件路径 */
  component?: string
  /** 重定向路径 */
  redirect?: string
  /** 图标 */
  icon?: string
  /** 是否隐藏：1隐藏，0显示 */
  isHidden?: number
  /** 是否缓存：1缓存，0不缓存 */
  isCache?: number
  /** 权限标识 */
  permissionCode?: string
  /** 显示顺序 */
  sortOrder?: number
}

/**
 * 菜单表 创建DTO
 */
export interface SysMenuCreateDto {
  /** 归属应用ID */
  appId: string
  /** 菜单名称 */
  menuName: string
  /** 菜单编码 */
  menuCode?: string
  /** 父菜单ID:0表示顶级菜单 */
  parentId?: string | null
  /** 菜单类型：1目录，2菜单，3按钮 */
  menuType: number
  /** 路由路径 */
  path?: string
  /** 组件路径 */
  component?: string
  /** 重定向路径 */
  redirect?: string
  /** 图标 */
  icon: string
  /** 是否隐藏：1隐藏，0显示 */
  isHidden?: number
  /** 是否缓存：1缓存，0不缓存 */
  isCache?: number
  /** 权限标识 */
  permissionCode?: string
  /** 显示顺序 */
  sortOrder?: number
}

/**
 * 菜单表 更新DTO
 */
export interface SysMenuUpdateDto extends SysMenuCreateDto {
  /** ID */
  id: string
  /** 版本号 */
  version?: number
}

/**
 * 菜单表 查询DTO
 */
export interface SysMenuQueryDto extends BaseQuery {
  /** 归属应用ID */
  appId?: string
  /** 菜单名称 */
  menuName?: string
  /** 菜单编码 */
  menuCode?: string
  /** 父菜单ID:0表示顶级菜单 */
  parentId?: string | null
  /** 菜单类型：1目录，2菜单，3按钮 */
  menuType?: number
  /** 权限标识 */
  permissionCode?: string
}

/**
 * 菜单表 树形结构VO
 */
export interface SysMenuTreeVO extends SysMenu {
  /** 子节点列表 */
  children?: SysMenuTreeVO[]
  /** 上级菜单名称（对应后端 VO） */
  parentName?: string
}

import { apiClient } from '@/lib/client'

/**
 * 菜单表 API服务
 */
export const sysMenuApi = {
  /**
   * 分页查询菜单表列表
   */
  getList: (params: SysMenuQueryDto) => 
    apiClient.get<Page<SysMenu>>('/api/system/sys-menu/page', { params }),
  
  /**
   * 获取菜单表树形数据
   */
  getTree: (appId?: string) =>
    apiClient.get<SysMenu[]>('/api/system/sys-menu/tree', appId ? { params: { appId } } : undefined),
  
  /**
   * 获取导航菜单树形数据（前端导航用）
   */
  getNavigationTree: (appCode?: string) =>
    apiClient.get<SysMenu[]>(
      '/api/system/sys-menu/navigation',
      appCode ? { params: { appCode } } : undefined,
    ),
  
  /**
   * 根据ID查询菜单表详情
   */
  getById: (id: string) => 
    apiClient.get<SysMenu>(`/api/system/sys-menu/${id}`),
  
  /**
   * 创建菜单表
   */
  create: (data: SysMenuCreateDto) => 
    apiClient.post<SysMenu>('/api/system/sys-menu', data),
  
  /**
   * 更新菜单表
   */
  update: (data: SysMenuUpdateDto) => 
    apiClient.put<SysMenu>('/api/system/sys-menu', data),
  
  /**
   * 删除菜单表
   */
  delete: (id: string) => 
    apiClient.delete<boolean>(`/api/system/sys-menu/${id}`),
  
  /**
   * 批量删除菜单表
   */
  batchDelete: (ids: string[]) => 
    apiClient.delete<boolean>('/api/system/sys-menu/batch', { data: ids }),

  /**
   * 导出菜单表数据
   */
  export: (params: SysMenuQueryDto) =>
    apiClient.get('/api/system/sys-menu/export', { 
      params, 
      responseType: 'blob' 
    }),

  /**
   * 导入菜单表数据
   */
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/system/sys-menu/import', 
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

export function useSysMenuTableData(queryParams: SysMenuQueryDto, forceRefreshTrigger?: number) {
  return useTableData('sysMenu', sysMenuApi.getList, queryParams, forceRefreshTrigger)
}

/** 菜单表树形数据管理 */
export function useSysMenuTree(appId?: string) {
  return useQuery({
    queryKey: ['sysMenu', 'tree', appId ?? ''],
    queryFn: async () => {
      const response = await sysMenuApi.getTree(appId)
      return response.data
    },
    enabled: Boolean(appId),
    ...defaultQueryConfig,
  })
}

/** 获取单个菜单表详情 */
export function useGetSysMenu(id: string, options?: { enabled?: boolean }) {
  return useQuery({
    queryKey: ['sysMenu', id],
    queryFn: () => sysMenuApi.getById(id),
    enabled: options?.enabled !== false && id.length > 0,
    ...defaultQueryConfig,
  })
}

export function useCreateSysMenu() {
  return useCreateMutation<SysMenuCreateDto>('sysMenu', '菜单表', sysMenuApi.create, [
    ['sysMenu', 'tree'],
    ['navigation-menu'],
  ])
}

export function useUpdateSysMenu() {
  return useUpdateMutation<SysMenuUpdateDto>('sysMenu', '菜单表', sysMenuApi.update, [
    ['sysMenu', 'tree'],
    ['navigation-menu'],
  ])
}

export function useDeleteSysMenu() {
  return useDeleteMutation('sysMenu', '菜单表', sysMenuApi.delete, [
    ['sysMenu', 'tree'],
    ['navigation-menu'],
  ])
}

export function useBatchDeleteSysMenus() {
  return useBatchDeleteMutation('sysMenu', '菜单表', sysMenuApi.batchDelete, [
    ['sysMenu', 'tree'],
    ['navigation-menu'],
  ])
}

export function useImportSysMenus() {
  return useImportMutation('sysMenu', sysMenuApi.import)
}
