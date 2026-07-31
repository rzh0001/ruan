import { apiClient } from '@/lib/client'
import type { SysAccount, AccountQueryDto, AccountCreateDto, AccountUpdateDto} from './account.types'
import type { Page } from '@/types/api'

export const accountApi = {
  // 分页查询账户列表
  getList: (params: AccountQueryDto) => 
    apiClient.get<Page<SysAccount>>('/api/system/sys-account/page', { params }),
  
  // 根据ID查询账户详情
  getById: (id: number) => 
    apiClient.get<SysAccount>(`/api/system/sys-account/${id}`),
  
  // 创建账户
  create: (data: AccountCreateDto) => 
    apiClient.post<SysAccount>('/api/system/sys-account', data),
  
  // 更新账户
  update: (data: AccountUpdateDto) => 
    apiClient.put<SysAccount>('/api/system/sys-account', data),
  
  // 删除账户
  delete: (id: number) => 
    apiClient.delete<boolean>(`/api/system/sys-account/${id}`),
  
  // 批量删除账户
  batchDelete: (ids: number[]) => 
    apiClient.delete<boolean>('/api/system/sys-account/batch', { data: ids }),

  // 导出账户数据
  export: (params: AccountQueryDto) =>
    apiClient.get('/api/system/sys-account/export', { 
      params, 
      responseType: 'blob' 
    }),

  // 下载导入模板
  downloadTemplate: () =>
    apiClient.get('/api/system/sys-account/template', { 
      responseType: 'blob' 
    }),

  // 导入账户数据
  import: (file: File) => {
    const formData = new FormData()
    formData.append('file', file)
    return apiClient.post<{ successCount: number; failCount: number; errors?: string[] }>(
      '/api/system/sys-account/import', 
      formData,
      {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      }
    )
  },
}