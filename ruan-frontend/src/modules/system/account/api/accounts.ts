import { apiClient } from '@/modules/commons/lib/api/client'
import type { SysAccount, SysAccountQueryDto, SysAccountCreateDto, SysAccountUpdateDto } from '../types/account'
import type { Page } from '@/modules/commons/types/api'

export const accountsApi = {
  // 分页查询账户列表
  getList: (params: SysAccountQueryDto) => 
    apiClient.get<Page<SysAccount>>('/api/sysAccount/page', { params }),
  
  // 根据ID查询账户详情
  getById: (id: number) => 
    apiClient.get<SysAccount>(`/api/sysAccount/${id}`),
  
  // 创建账户
  create: (data: SysAccountCreateDto) => 
    apiClient.post<SysAccount>('/api/sysAccount', data),
  
  // 更新账户
  update: (data: SysAccountUpdateDto) => 
    apiClient.put<SysAccount>('/api/sysAccount', data),
  
  // 删除账户
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/sysAccount/${id}`),
  
  // 批量删除账户
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/sysAccount/batch', { data: ids }),
}