/**
 * 代码生成器相关类型定义
 */

/**
 * 生成选项
 */
export interface GenerationOptions {
  /** 是否生成实体类 */
  genEntity: boolean
  /** 是否生成控制器 */
  genController: boolean
  /** 是否生成服务层 */
  genService: boolean
  /** 是否生成Mapper */
  genMapper: boolean
  /** 是否生成DTO */
  genDto: boolean
  /** 是否生成前端代码 */
  genFrontend: boolean
  /** 是否覆盖已存在的文件 */
  overwrite: boolean
  /** 输出目录 */
  outputDir?: string
}

/**
 * 生成的文件信息
 */
export interface GeneratedFile {
  /** 文件名 */
  fileName: string
  /** 文件路径 */
  filePath: string
  /** 文件内容 */
  content: string
  /** 文件类型 */
  fileType: string
  /** 文件大小 */
  fileSize?: number
}

/**
 * 代码生成结果
 */
export interface GenerationResult {
  /** 是否成功 */
  success: boolean
  /** 结果消息 */
  message: string
  /** 表名 */
  tableName?: string
  /** 模块名 */
  moduleName?: string
  /** 生成的文件列表 */
  files: GeneratedFile[]
  /** 生成时间 */
  generatedAt: string
  /** 生成耗时（毫秒） */
  duration?: number
  /** 错误详情 */
  errorDetail?: string
}

/**
 * 批量生成结果
 */
export interface BatchGenerationResult {
  /** 是否成功 */
  success: boolean
  /** 结果消息 */
  message: string
  /** 成功的表数量 */
  successCount: number
  /** 失败的表数量 */
  failureCount: number
  /** 总文件数量 */
  totalFiles: number
  /** 详细结果 */
  results: GenerationResult[]
  /** 生成时间 */
  generatedAt: string
  /** 总耗时（毫秒） */
  totalDuration?: number
}

/**
 * 生成进度信息
 */
export interface GenerationProgress {
  /** 当前处理的表名 */
  currentTable: string
  /** 已完成的表数量 */
  completedCount: number
  /** 总表数量 */
  totalCount: number
  /** 进度百分比 */
  percentage: number
  /** 当前状态 */
  status: 'preparing' | 'generating' | 'completed' | 'failed'
  /** 状态消息 */
  message: string
}

/**
 * 预览请求
 */
export interface PreviewRequest {
  /** 配置ID */
  configId: number
  /** 生成选项 */
  options: GenerationOptions
}

/**
 * 生成请求
 */
export interface GenerateRequest {
  /** 配置ID */
  configId: number
  /** 生成选项 */
  options: GenerationOptions
}

/**
 * 批量生成请求
 */
export interface BatchGenerateRequest {
  /** 配置ID列表 */
  configIds: number[]
  /** 生成选项 */
  options: GenerationOptions
}

/**
 * 默认生成选项
 */
export const DEFAULT_GENERATION_OPTIONS: GenerationOptions = {
  genEntity: true,
  genController: true,
  genService: true,
  genMapper: true,
  genDto: true,
  genFrontend: false,
  overwrite: false,
}

/**
 * 后端代码生成选项
 */
export const BACKEND_ONLY_OPTIONS: GenerationOptions = {
  genEntity: true,
  genController: true,
  genService: true,
  genMapper: true,
  genDto: true,
  genFrontend: false,
  overwrite: false,
}

/**
 * 前端代码生成选项
 */
export const FRONTEND_ONLY_OPTIONS: GenerationOptions = {
  genEntity: false,
  genController: false,
  genService: false,
  genMapper: false,
  genDto: false,
  genFrontend: true,
  overwrite: false,
}

/**
 * 全部代码生成选项
 */
export const ALL_CODE_OPTIONS: GenerationOptions = {
  genEntity: true,
  genController: true,
  genService: true,
  genMapper: true,
  genDto: true,
  genFrontend: true,
  overwrite: false,
}