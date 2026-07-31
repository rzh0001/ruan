import type { BaseEntity } from '@/types/api'

/** 文件存储记录 */
export interface SysFile extends BaseEntity {
  fileName: string
  filePath: string
  fileSize: number
  fileMd5: string
  mimeType: string
  extension: string
  storageConfigId: number
  url: string
  refCount: number
  isPublic?: boolean
}

/** 用户文件视图（合并 sys_user_file + sys_file） */
export interface UserFileVO {
  userFileId: number
  fileId: number
  folderId: number
  fileName: string
  fileSize: number
  extension: string
  mimeType: string
  isFavorite: boolean
  isPublic: boolean
  isShared: boolean
  created: string
}

/** 分享文件视图（公开预览页用 — 合并 SysFile + SysUserFileShare） */
export interface ShareFileVO {
  fileId: number
  fileName: string
  fileSize: number
  extension: string
  mimeType: string
  shareType: number   // 1公开 2密码
  shareCode: string
  expireAt?: string
  downloadLimit: number
  downloadCount: number
  sharerNickname?: string
  remark?: string
}

/** 分享列表视图（我的分享列表用 — 比 ShareFileVO 多了 status/created） */
export interface ShareListVO {
  id: number
  fileId: number
  fileName: string
  fileSize: number
  extension: string
  mimeType: string
  shareType: number
  shareCode: string
  expireAt?: string
  downloadLimit: number
  downloadCount: number
  sharerNickname?: string
  remark?: string
  status: number
  created?: string
}

/** 用户文件分享 */
export interface SysUserFileShare extends BaseEntity {
  userFileId: number
  fileId: number
  shareCode: string
  shareType: number // 1公开 2密码
  password?: string
  expireAt?: string
  downloadLimit: number
  downloadCount: number
  status: number
}

/** 创建分享请求（前端传 fileId，后端自动解析用户文件关联） */
export interface ShareCreateRequest {
  fileId: number
  shareType?: number
  password?: string
  expireAt?: string
  downloadLimit?: number
  remark?: string
}

/** 存储配置 */
export interface SysFileConfig extends BaseEntity {
  configName: string
  storageType: 'local' | 'minio' | 'oss'
  isDefault: boolean
  status: number
  basePath?: string
  endpoint?: string
  accessKey?: string
  secretKey?: string
  bucket?: string
  region?: string
  maxFileSize: number
  allowedExtensions?: string
  enableThumbnail: boolean
  thumbnailWidth: number
  thumbnailHeight: number
}

/** 用户文件关联 */
export interface SysUserFile extends BaseEntity {
  userId: number
  fileId: number
  folderId: number
  fileName: string
  isFavorite: boolean
  deletedAt?: string
}

/** 文件夹 */
export interface SysFileFolder extends BaseEntity {
  name: string
  userId: number
  parentId: number
  sortOrder: number
}

/** 上传结果 */
export interface FileUploadResult {
  fileId: number
  fileName: string
  fileSize: number
  mimeType: string
  extension: string
  url: string
  fileMd5: string
}

/** 文件查询参数 */
export interface FileQuery {
  pageNum?: number
  pageSize?: number
  fileName?: string
  extension?: string
  storageConfigId?: number
  startDate?: string
  endDate?: string
}

/** 文件移动请求 */
export interface FileMoveRequest {
  fileIds: number[]
  targetFolderId: number
}

/** 文件夹创建 */
export interface FolderCreate {
  name: string
  parentId?: number
}

/** 存储配置查询 */
export interface FileConfigQuery {
  pageNum?: number
  pageSize?: number
  configName?: string
  storageType?: string
  status?: number
}

/** 存储配置创建 */
export interface FileConfigCreate {
  configName: string
  storageType: string
  isDefault?: boolean
  basePath?: string
  endpoint?: string
  accessKey?: string
  secretKey?: string
  bucket?: string
  region?: string
  maxFileSize?: number
  allowedExtensions?: string
  enableThumbnail?: boolean
  thumbnailWidth?: number
  thumbnailHeight?: number
}

/** 存储配置更新 */
export interface FileConfigUpdate extends FileConfigCreate {
  id: number
  status?: number
}
