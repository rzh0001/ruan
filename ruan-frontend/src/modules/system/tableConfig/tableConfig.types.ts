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
  /** 作者 */
  author?: string
  /** 是否生成实体类 */
  genEntity?: number
  /** 是否生成控制器 */
  genController?: number
  /** 是否生成服务层 */
  genService?: number
  /** 是否生成Mapper */
  genMapper?: number
  /** 是否生成DTO */
  genDto?: number
  /** 是否生成VO */
  genVo?: number
  /** 是否生成前端代码 */
  genFrontend?: number
  /** 后端代码路径 */
  backendPath?: string
  /** 前端代码路径 */
  frontendPath?: string
  /** 是否树形结构 */
  isTreeStructure?: number
  /** 父ID字段名 */
  parentIdField?: string
  /** 树节点名称字段 */
  treeNameField?: string
  /** 树节点编码字段 */
  treeCodeField?: string
  /** 树节点排序字段 */
  treeSortField?: string
  /** 树层级字段 */
  treeLevelField?: string
  /** 树路径字段 */
  treePathField?: string
  /** 配置状态 */
  configStatus?: number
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
  /** 作者 */
  author?: string
  /** 是否生成实体类 */
  genEntity?: number
  /** 是否生成控制器 */
  genController?: number
  /** 是否生成服务层 */
  genService?: number
  /** 是否生成Mapper */
  genMapper?: number
  /** 是否生成DTO */
  genDto?: number
  /** 是否生成VO */
  genVo?: number
  /** 是否生成前端代码 */
  genFrontend?: number
  /** 后端代码路径 */
  backendPath?: string
  /** 前端代码路径 */
  frontendPath?: string
  /** 是否树形结构 */
  isTreeStructure?: number
  /** 父ID字段名 */
  parentIdField?: string
  /** 树节点名称字段 */
  treeNameField?: string
  /** 树节点编码字段 */
  treeCodeField?: string
  /** 树节点排序字段 */
  treeSortField?: string
  /** 树层级字段 */
  treeLevelField?: string
  /** 树路径字段 */
  treePathField?: string
  /** 配置状态 */
  configStatus?: number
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
  /** 作者 */
  author?: string
  /** 是否生成实体类 */
  genEntity?: number
  /** 是否生成控制器 */
  genController?: number
  /** 是否生成服务层 */
  genService?: number
  /** 是否生成Mapper */
  genMapper?: number
  /** 是否生成DTO */
  genDto?: number
  /** 是否生成VO */
  genVo?: number
  /** 是否生成前端代码 */
  genFrontend?: number
  /** 后端代码路径 */
  backendPath?: string
  /** 前端代码路径 */
  frontendPath?: string
  /** 是否树形结构 */
  isTreeStructure?: number
  /** 父ID字段名 */
  parentIdField?: string
  /** 树节点名称字段 */
  treeNameField?: string
  /** 树节点编码字段 */
  treeCodeField?: string
  /** 树节点排序字段 */
  treeSortField?: string
  /** 树层级字段 */
  treeLevelField?: string
  /** 树路径字段 */
  treePathField?: string
  /** 配置状态 */
  configStatus?: number
}

/**
 * 开发工具表配置视图对象
 */
export interface TableConfigVO extends DevTableConfig {
  // 可以在这里添加额外的显示字段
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

/**
 * 数据库表结构信息
 */
export interface TableStructure {
  /** 表名 */
  tableName: string
  /** 表注释 */
  tableComment?: string
  /** 表类型 */
  tableType: string
  /** 数据库名 */
  schemaName: string
  /** 字段列表 */
  columns: ColumnInfo[]
}

/**
 * 数据库字段信息
 */
export interface ColumnInfo {
  /** 字段名 */
  columnName: string
  /** 字段类型 */
  columnType: string
  /** 字段长度 */
  columnLength?: number
  /** 是否可为空 */
  nullable: boolean
  /** 默认值 */
  columnDefault?: string
  /** 字段注释 */
  columnComment?: string
  /** 是否主键 */
  primaryKey: boolean
  /** 是否自增 */
  autoIncrement: boolean
  /** 字段位置 */
  ordinalPosition?: number
}

