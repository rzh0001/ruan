/**
 * 代码生成器相关类型定义
 */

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
}

/**
 * 代码生成配置
 */
export interface CodeGenerationConfig {
  /** 作者 */
  author?: string
  
  // 后端代码生成选项
  /** 是否生成实体类 */
  genEntity?: boolean
  /** 是否生成控制器 */
  genController?: boolean
  /** 是否生成服务层 */
  genService?: boolean
  /** 是否生成Mapper */
  genMapper?: boolean
  /** 是否生成DTO */
  genDto?: boolean
  
  // 前端代码生成选项
  /** 是否生成API服务层 */
  genFrontendApi?: boolean
  /** 是否生成类型定义 */
  genFrontendTypes?: boolean
  /** 是否生成表单组件 */
  genFrontendForm?: boolean
  /** 是否生成页面组件（包含列表、树形、页面） */
  genFrontendPages?: boolean
  /** 是否生成Hooks */
  genFrontendHooks?: boolean
  
  // 通用选项
  /** 是否覆盖已存在的文件 */
  overwrite?: boolean
  /** 输出目录 */
  outputDir?: string
  
  /** 后端代码路径 */
  backendPath?: string
  /** 前端代码路径 */
  frontendPath?: string
}

/**
 * 代码生成选项 - API调用时使用
 */
export interface GenerationOptions {
  /** 作者 */
  author?: string
  
  // 后端代码生成选项
  /** 是否生成实体类 */
  genEntity?: boolean
  /** 是否生成控制器 */
  genController?: boolean
  /** 是否生成服务层 */
  genService?: boolean
  /** 是否生成Mapper */
  genMapper?: boolean
  /** 是否生成DTO */
  genDto?: boolean
  
  // 前端代码生成选项
  /** 是否生成API服务层 */
  genFrontendApi?: boolean
  /** 是否生成类型定义 */
  genFrontendTypes?: boolean
  /** 是否生成表单组件 */
  genFrontendForm?: boolean
  /** 是否生成页面组件（包含列表、树形、页面） */
  genFrontendPages?: boolean
  /** 是否生成Hooks */
  genFrontendHooks?: boolean
  
  // 通用选项
  /** 是否覆盖已存在的文件 */
  overwrite?: boolean
  /** 输出目录 */
  outputDir?: string
  
  /** 后端代码路径 */
  backendPath?: string
  /** 前端代码路径 */
  frontendPath?: string
}

/**
 * 代码生成结果
 */
export interface GenerationResult {
  /** 是否成功 */
  success: boolean
  /** 消息 */
  message: string
  /** 生成的文件列表 */
  files?: GeneratedFile[]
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
 * 批量生成结果
 */
export interface BatchGenerationResult {
  /** 是否成功 */
  success: boolean
  /** 消息 */
  message: string
  /** 成功的配置ID列表 */
  successIds?: number[]
  /** 失败的配置ID列表 */
  failedIds?: number[]
  /** 生成的文件列表 */
  files?: GeneratedFile[]
}

/**
 * 代码生成结果 - 兼容旧版本
 */
export interface CodeGenerationResult extends GenerationResult {}