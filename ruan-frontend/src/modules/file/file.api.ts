import { apiClient } from '@/lib/client'
import type { Page } from '@/types/api'
import type {
  SysFile,
  SysFileConfig,
  SysFileFolder,
  SysUserFileShare,
  UserFileVO,
  ShareCreateRequest,
  FileUploadResult,
  FileQuery,
  FileMoveRequest,
  FolderCreate,
  FileConfigQuery,
  FileConfigCreate,
  FileConfigUpdate,
  ShareFileVO,
  ShareListVO,
} from './file.types'

/** 文件上传 API */
export const fileApi = {
  /** 上传文件 */
  upload: (file: File, configId?: string, folderId?: string) => {
    const formData = new FormData()
    formData.append('file', file)
    if (configId) formData.append('configId', String(configId))
    if (folderId) formData.append('folderId', String(folderId))
    return apiClient.post<FileUploadResult>('/api/file/sys-file/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },

  /** 批量上传 */
  uploadBatch: (files: File[], configId?: string) => {
    const formData = new FormData()
    files.forEach(f => formData.append('files', f))
    if (configId) formData.append('configId', String(configId))
    return apiClient.post<FileUploadResult[]>('/api/file/sys-file/upload/batch', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    })
  },

  /** 文件列表（管理端） */
  getPage: (params: FileQuery) =>
    apiClient.get<Page<SysFile>>('/api/file/sys-file/page', { params }),

  /** 文件详情 */
  getById: (id: string) =>
    apiClient.get<SysFile>(`/api/file/sys-file/${id}`),

  /** 删除文件 */
  delete: (id: string) =>
    apiClient.delete(`/api/file/sys-file/${id}`),

  /** 下载文件（需登录） */
  getDownloadUrl: (id: string) => `/api/file/sys-file/${id}/download`,

  /** 预览文件（需登录） */
  getPreviewUrl: (id: string) => `/api/file/sys-file/${id}/preview`,

  /** 预览文件（获取 Blob，需登录） */
  getPreviewBlob: (id: string) =>
    apiClient.get(`/api/file/sys-file/${id}/preview`, { responseType: 'blob' }),

  /** 公开下载 URL（免登录） */
  getPublicDownloadUrl: (id: string) => `/api/public/file-share/${id}/download`,

  /** 公开预览 URL（免登录） */
  getPublicPreviewUrl: (id: string) => `/api/public/file-share/${id}/preview`,
}

/** 用户文件 API */
export const userFileApi = {
  /** 我的文件列表 */
  getPage: (params: { pageNum?: number; pageSize?: number; folderId?: string; fileName?: string; isFavorite?: boolean }) =>
    apiClient.get<Page<UserFileVO>>('/api/file/sys-file/user/page', { params }),

  /** 文件夹列表 */
  listFolders: () =>
    apiClient.get<SysFileFolder[]>('/api/file/sys-file/user/folder/list'),

  /** 创建文件夹 */
  createFolder: (data: FolderCreate) =>
    apiClient.post('/api/file/sys-file/user/folder', data),

  /** 重命名文件 */
  rename: (userFileId: string, name: string) =>
    apiClient.put('/api/file/sys-file/user/rename', null, { params: { userFileId, name } }),

  /** 移动文件 */
  move: (data: FileMoveRequest) =>
    apiClient.post('/api/file/sys-file/user/move', data),

  /** 切换收藏 */
  toggleFavorite: (userFileId: string) =>
    apiClient.post(`/api/file/sys-file/user/favorite/${userFileId}`),

  /** 删除文件 */
  removeUserFile: (userFileId: string) =>
    apiClient.delete(`/api/file/sys-file/user/${userFileId}`),

  /** 批量删除 */
  batchRemoveUserFile: (ids: number[]) =>
    apiClient.post('/api/file/sys-file/user/batch-delete', ids),
}

/** 文件分享 API */
export const fileShareApi = {
  /** 创建分享 */
  create: (data: ShareCreateRequest) =>
    apiClient.post<SysUserFileShare>('/api/file/sys-file/share', data),

  /** 撤销分享 */
  revoke: (shareId: string) =>
    apiClient.delete(`/api/file/sys-file/share/${shareId}`),

  /** 我的分享列表 */
  getPage: (params: { pageNum?: number; pageSize?: number }) =>
    apiClient.get<Page<ShareListVO>>('/api/file/sys-file/share/list', { params }),
}

/** 存储配置 API */
export const fileConfigApi = {
  /** 分页查询 */
  getPage: (params: FileConfigQuery) =>
    apiClient.get<Page<SysFileConfig>>('/api/file/sys-file-config/page', { params }),

  /** 配置详情 */
  getById: (id: string) =>
    apiClient.get<SysFileConfig>(`/api/file/sys-file-config/${id}`),

  /** 新增配置 */
  create: (data: FileConfigCreate) =>
    apiClient.post<SysFileConfig>('/api/file-config', data),

  /** 更新配置 */
  update: (data: FileConfigUpdate) =>
    apiClient.put<SysFileConfig>('/api/file-config', data),

  /** 删除配置 */
  delete: (id: string) =>
    apiClient.delete(`/api/file/sys-file-config/${id}`),
}

/** 公开分享 API */
export const publicShareApi = {
  /** 获取分享文件信息 */
  /** 获取分享文件信息（可选密码验证） */
  getInfo: (shareCode: string, password?: string) =>
    apiClient.get<ShareFileVO>(`/api/public/file-share/share/${shareCode}/info`, {
      params: password ? { password } : undefined,
    }),
}
