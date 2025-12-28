import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * 开发工具全局配置实体类型 - 与后端DevGlobalConfig完全对应
 */
export interface DevGlobalConfig extends BaseEntity {
  /** 主键ID */
  id: number
  /** 默认作者 */
  defaultAuthor: string
  /** 默认版本 */
  defaultVersion: string
  /** 后端基础包名 */
  backendBasePackage: string
  /** 后端基础实体类 */
  backendBaseEntity?: string
  /** 后端基础控制器类 */
  backendBaseController?: string
  /** 后端基础服务类 */
  backendBaseService?: string
  /** 启用后端代码生成 */
  backendEnable: number
  /** 后端使用Lombok */
  backendUseLombok: number
  /** 后端使用Swagger注解 */
  backendUseSwagger: number
  /** 后端使用验证注解 */
  backendUseValidation: number
  /** 后端使用Record作为DTO（而非传统Class） */
  backendUseRecordDto: number
  /** 后端模块输出路径 */
  backendModulesPath?: string
  /** 启用前端代码生成 */
  frontendEnable: number
  /** 前端模块输出路径 */
  frontendModulesPath?: string
  /** 前端排除字段列表（不参与表单生成的字段，多个用逗号分隔） */
  frontendExcludeColumns?: string
}

/**
 * 开发工具全局配置创建DTO
 */
export interface GlobalConfigCreateDto {
  /** 默认作者 */
  defaultAuthor: string
  /** 默认版本 */
  defaultVersion: string
  /** 后端基础包名 */
  backendBasePackage: string
  /** 后端基础实体类 */
  backendBaseEntity?: string
  /** 后端基础控制器类 */
  backendBaseController?: string
  /** 后端基础服务类 */
  backendBaseService?: string
  /** 启用后端代码生成 */
  backendEnable: number
  /** 后端使用Lombok */
  backendUseLombok: number
  /** 后端使用Swagger注解 */
  backendUseSwagger: number
  /** 后端使用验证注解 */
  backendUseValidation: number
  /** 后端使用Record作为DTO（而非传统Class） */
  backendUseRecordDto: number
  /** 后端模块输出路径 */
  backendModulesPath?: string
  /** 启用前端代码生成 */
  frontendEnable: number
  /** 前端模块输出路径 */
  frontendModulesPath?: string
  /** 前端排除字段列表（不参与表单生成的字段，多个用逗号分隔） */
  frontendExcludeColumns?: string
}

/**
 * 开发工具全局配置更新DTO
 */
export interface GlobalConfigUpdateDto extends GlobalConfigCreateDto {
  /** ID */
  id: number
  
  /** 版本号 */
  version?: number
}

/**
 * 开发工具全局配置查询DTO
 */
export interface GlobalConfigQueryDto extends BaseQuery {
  /** 默认作者 */
  defaultAuthor?: string
  /** 默认版本 */
  defaultVersion?: string
  /** 后端基础包名 */
  backendBasePackage?: string
  /** 后端基础实体类 */
  backendBaseEntity?: string
  /** 后端基础控制器类 */
  backendBaseController?: string
  /** 后端基础服务类 */
  backendBaseService?: string
  /** 启用后端代码生成 */
  backendEnable?: number
  /** 后端使用Lombok */
  backendUseLombok?: number
  /** 后端使用Swagger注解 */
  backendUseSwagger?: number
  /** 后端使用验证注解 */
  backendUseValidation?: number
  /** 后端使用Record作为DTO（而非传统Class） */
  backendUseRecordDto?: number
  /** 后端模块输出路径 */
  backendModulesPath?: string
  /** 启用前端代码生成 */
  frontendEnable?: number
  /** 前端模块输出路径 */
  frontendModulesPath?: string
  /** 前端排除字段列表（不参与表单生成的字段，多个用逗号分隔） */
  frontendExcludeColumns?: string
}

/**
 * 开发工具全局配置视图对象
 */
export interface GlobalConfigVO extends DevGlobalConfig {
  // 可以在这里添加额外的显示字段
}

