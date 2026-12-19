import type { BaseEntity } from '@/types/api'

/** 文件存储记录 */
export interface SysFile extends BaseEntity {
  fileName: string
  filePath: string
  fileSize: number
  fileMd5: string
  mimeType: string
  extension: string
  storageConfigId: string
  url: string
  refCount: number
  isPublic?: boolean
}

/** 用户文件视图（合并 sys_user_file + sys_file） */
export interface UserFileVO {
  userFileId: string
  fileId: string
  folderId: string | null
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
  fileId: string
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
  /**
   * 是否需要密码：密码分享（shareType=2）未带密码或未通过校验时为 true，
   * 此时 /info 只返回元信息（不含文件内容/下载地址），前端据此展示密码输入框。
   */
  needPassword?: boolean
}

/** 分享列表视图（我的分享列表用 — 比 ShareFileVO 多了 status/created） */
export interface ShareListVO {
  id: string
  fileId: string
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
  userFileId: string
  fileId: string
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
  fileId: string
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
  userId: string
  fileId: string
  folderId: string | null
  fileName: string
  isFavorite: boolean
  deletedAt?: string
}

/** 文件夹 */
export interface SysFileFolder extends BaseEntity {
  name: string
  userId: string
  parentId: string | null
  sortOrder: number
}

/** 上传结果 */
export interface FileUploadResult {
  fileId: string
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
  storageConfigId?: string
  startDate?: string
  endDate?: string
}

/** 文件移动请求 */
export interface FileMoveRequest {
  fileIds: string[]
  targetFolderId: string | null
}

/** 文件夹创建 */
export interface FolderCreate {
  name: string
  parentId?: string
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
  id: string
  status?: number
}
