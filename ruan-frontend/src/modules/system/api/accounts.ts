import { apiClient } from '@/modules/commons/lib/api/client'
import type { Page } from '@/modules/commons/types/api'
import type { 
  SysAccountVO,
  SysAccountCreateDto, 
  SysAccountUpdateDto, 
  SysAccountQueryDto 
} from '../types/account'

export const accountsApi = {
  /**
   * 分页查询账户列表
   */
  getList: (params: SysAccountQueryDto) => 
    apiClient.get<Page<SysAccountVO>>('/api/sysAccount/page', { params }),
  
  /**
   * 根据ID获取账户详情
   */
  getById: (id: number) => 
    apiClient.get<SysAccountVO>(`/api/sysAccount/${id}`),
  
  /**
   * 创建账户
   */
  create: (data: SysAccountCreateDto) => 
    apiClient.post<boolean>('/api/sysAccount', data),
  
  /**
   * 更新账户
   */
  update: (data: SysAccountUpdateDto) => 
    apiClient.put<boolean>('/api/sysAccount', data),
  
  /**
   * 删除账户
   */
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/sysAccount/${id}`),
  
  /**
   * 批量删除账户
   */
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/sysAccount/batch', { data: { ids } }),
  
  /**
   * 重置密码
   */
  resetPassword: (id: number, newPassword: string) => 
    apiClient.post<boolean>(`/api/sysAccount/${id}/reset-password`, { password: newPassword }),
  
  /**
   * 启用/禁用账户
   */
  updateStatus: (id: number, status: number) => 
    apiClient.post<boolean>(`/api/sysAccount/${id}/status`, { status }),
}