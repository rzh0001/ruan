import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

/**
 * 开发工具表配置实体类型 - 与后端DevTableConfig完全对应
 */
export interface DevTableConfig extends BaseEntity {
  /** 主键ID */
  id: number
  /** 表名 */
  tableName: string
  /** 表注释 */
  tableComment?: string
  /** 模块名称 */
  moduleName: string
  /** 包名 */
  packageName: string
  /** 类名 */
  className: string
  /** 功能名称 */
  functionName: string
  /** 是否树形结构：0-否 1-是 */
  isTree?: number
  /** 树节点字段名 */
  treeNodeField?: string
  /** 树节点名称字段 */
  treeNameField?: string
  /** 树节点编码字段 */
  treeCodeField?: string
}

/**
 * 代码生成选项 - 用于代码生成配置对话框
 */
export interface CodeGenerationOptions {
  /** 是否生成实体类：0-否 1-是 */
  genEntity?: number
  /** 是否生成控制器：0-否 1-是 */
  genController?: number
  /** 是否生成服务层：0-否 1-是 */
  genService?: number
  /** 是否生成Mapper：0-否 1-是 */
  genMapper?: number
  /** 是否生成DTO：0-否 1-是 */
  genDto?: number
  /** 是否生成VO：0-否 1-是 */
  genVo?: number
  /** 是否生成前端代码：0-否 1-是 */
  genFrontend?: number
}

/**
 * 开发工具表配置创建DTO
 */
export interface TableConfigCreateDto {
  /** 表名 */
  tableName: string
  /** 表注释 */
  tableComment?: string
  /** 模块名称 */
  moduleName: string
  /** 包名 */
  packageName: string
  /** 类名 */
  className: string
  /** 功能名称 */
  functionName: string
  /** 是否树形结构：0-否 1-是 */
  isTree?: number
  /** 树节点字段名 */
  treeNodeField?: string
  /** 树节点名称字段 */
  treeNameField?: string
  /** 树节点编码字段 */
  treeCodeField?: string
}

/**
 * 开发工具表配置更新DTO
 */
export interface TableConfigUpdateDto extends TableConfigCreateDto {
  /** ID */
  id: number
  
  /** 版本号 */
  version?: number
}

/**
 * 开发工具表配置查询DTO
 */
export interface TableConfigQueryDto extends BaseQuery {
  /** 表名 */
  tableName?: string
  /** 表注释 */
  tableComment?: string
  /** 模块名称 */
  moduleName?: string
  /** 包名 */
  packageName?: string
  /** 类名 */
  className?: string
  /** 功能名称 */
  functionName?: string
  /** 是否树形结构：0-否 1-是 */
  isTree?: number
  /** 树节点字段名 */
  treeNodeField?: string
  /** 树节点名称字段 */
  treeNameField?: string
  /** 树节点编码字段 */
  treeCodeField?: string
  
  // 代码生成选项 - 用于查询时传递生成配置
  /** 作者 */
  author?: string
  /** 是否生成实体类：0-否 1-是 */
  genEntity?: number
  /** 是否生成控制器：0-否 1-是 */
  genController?: number
  /** 是否生成服务层：0-否 1-是 */
  genService?: number
  /** 是否生成Mapper：0-否 1-是 */
  genMapper?: number
  /** 是否生成DTO：0-否 1-是 */
  genDto?: number
  /** 是否生成VO：0-否 1-是 */
  genVo?: number
  /** 是否生成前端代码：0-否 1-是 */
  genFrontend?: number
  /** 后端代码路径 */
  backendPath?: string
  /** 前端代码路径 */
  frontendPath?: string
  /** 配置状态：0-草稿 1-已完成 */
  configStatus?: number
}

/**
 * 开发工具表配置视图对象 - 与Entity相同，不使用VO
 */
export interface TableConfigVO extends DevTableConfig {
  // 与Entity完全相同，不添加额外字段
}

/**
 * 数据库表信息
 */
export interface TableInfo {
  /** 表名 */
  tableName: string
  /** 表注释 */
  tableComment?: string
  /** 表类型 */
  tableType: string
  /** 数据库名 */
  schemaName: string
}