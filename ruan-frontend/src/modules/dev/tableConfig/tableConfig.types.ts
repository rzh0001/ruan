import { BaseQuery, BaseEntity } from '@/types/api'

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
  /** 生成模式：1-普通CRUD 2-树形结构 3-母子表模式 */
  generationMode?: number
  /** 是否树形结构：0-否 1-是（兼容字段） */
  isTree?: number
  /** 树节点字段名 */
  treeNodeField?: string
  /** 树节点名称字段 */
  treeNameField?: string
  /** 树节点编码字段 */
  treeCodeField?: string
  /** 母子表模式-子表名称 */
  childTable?: string
  /** 母子表模式-母表关联字段名 */
  parentRelationField?: string
  /** 母子表模式-子表关联字段名 */
  childRelationField?: string
}

/**
 * 开发工具字段配置实体类型 - 与后端DevColumnConfig完全对应
 */
export interface DevColumnConfig extends BaseEntity {
  /** 主键ID */
  id: number
  /** 配置ID */
  configId: number
  /** 数据库字段名 */
  columnName: string
  /** 数据库字段类型 */
  columnType: string
  /** 字段长度 */
  columnLength?: number
  /** 是否可为空：0-否 1-是 */
  isNullable: number
  /** 默认值 */
  columnDefault?: string
  /** 字段注释 */
  columnComment?: string
  /** 是否主键：0-否 1-是 */
  isPrimaryKey?: number
  /** Java字段名 */
  javaFieldName: string
  /** Java类型 */
  javaType: string
  /** 字段显示名称 */
  fieldLabel: string
  /** 字段描述 */
  fieldDescription?: string
  /** 排序 */
  sortOrder?: number
  /** 表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox,icon,image */
  formType?: string
  /** 是否必填：0-否 1-是 */
  isRequired?: number
  /** 是否可编辑：0-不可编辑（创建时不显示，查看时显示，编辑时不可编辑） 1-可编辑 */
  isEditable?: number
  /** 最小长度 */
  minLength?: number
  /** 最大长度 */
  maxLength?: number
  /** 最小值 */
  minValue?: number
  /** 最大值 */
  maxValue?: number
  /** 正则表达式 */
  regexPattern?: string
  /** 验证失败消息 */
  validationMessage?: string
  /** 是否查询字段：0-否 1-是 */
  isQueryField?: number
  /** 查询类型：eq,ne,like,gt,ge,lt,le,in,between */
  queryType?: string
  /** 是否在列表显示：0-否 1-是 */
  isListShow?: number
  /** 默认显示配置：0-否 1-是 */
  isDefaultShow?: number
  /** 列表列宽度 */
  listWidth?: number
  /** 是否可排序：0-否 1-是 */
  isSortable?: number
  /** 数据字典编码 */
  dictCode?: string
  /** 自定义选项JSON */
  customOptions?: string
  /** 选项数据API地址 */
  optionsApiUrl?: string
  /** 选项标签字段 */
  optionLabelField?: string
  /** 选项值字段 */
  optionValueField?: string
  /** 是否忽略：0-否 1-是（用于@JsonIgnore） */
  isIgnored?: number
}

/**
 * 开发工具字段配置创建DTO
 */
export interface ColumnConfigCreateDto {
  /** 配置ID */
  configId: number
  /** 数据库字段名 */
  columnName: string
  /** 数据库字段类型 */
  columnType: string
  /** 字段长度 */
  columnLength?: number
  /** 是否可为空：0-否 1-是 */
  isNullable: number
  /** 默认值 */
  columnDefault?: string
  /** 字段注释 */
  columnComment?: string
  /** 是否主键：0-否 1-是 */
  isPrimaryKey?: number
  /** Java字段名 */
  javaFieldName: string
  /** Java类型 */
  javaType: string
  /** 字段显示名称 */
  fieldLabel: string
  /** 字段描述 */
  fieldDescription?: string
  /** 排序 */
  sortOrder?: number
  /** 表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox,icon,image */
  formType?: string
  /** 是否必填：0-否 1-是 */
  isRequired?: number
  /** 是否可编辑：0-不可编辑（创建时不显示，查看时显示，编辑时不可编辑） 1-可编辑 */
  isEditable?: number
  /** 最小长度 */
  minLength?: number
  /** 最大长度 */
  maxLength?: number
  /** 最小值 */
  minValue?: number
  /** 最大值 */
  maxValue?: number
  /** 正则表达式 */
  regexPattern?: string
  /** 验证失败消息 */
  validationMessage?: string
  /** 是否查询字段：0-否 1-是 */
  isQueryField?: number
  /** 查询类型：eq,ne,like,gt,ge,lt,le,in,between */
  queryType?: string
  /** 是否在列表显示：0-否 1-是 */
  isListShow?: number
  /** 默认显示配置：0-否 1-是 */
  isDefaultShow?: number
  /** 列表列宽度 */
  listWidth?: number
  /** 是否可排序：0-否 1-是 */
  isSortable?: number
  /** 数据字典编码 */
  dictCode?: string
  /** 自定义选项JSON */
  customOptions?: string
  /** 选项数据API地址 */
  optionsApiUrl?: string
  /** 选项标签字段 */
  optionLabelField?: string
  /** 选项值字段 */
  optionValueField?: string
  /** 是否忽略：0-否 1-是（用于@JsonIgnore） */
  isIgnored?: number
}

/**
 * 开发工具字段配置更新DTO
 */
export interface ColumnConfigUpdateDto extends ColumnConfigCreateDto {
  /** ID */
  id: number
  
  /** 版本号 */
  version?: number
}

/**
 * 开发工具字段配置查询DTO
 */
export interface ColumnConfigQueryDto extends BaseQuery {
  /** 配置ID */
  configId?: number
  /** 数据库字段名 */
  columnName?: string
  /** 数据库字段类型 */
  columnType?: string
  /** 字段长度 */
  columnLength?: number
  /** 是否可为空：0-否 1-是 */
  isNullable?: number
  /** 默认值 */
  columnDefault?: string
  /** 字段注释 */
  columnComment?: string
  /** 是否主键：0-否 1-是 */
  isPrimaryKey?: number
  /** Java字段名 */
  javaFieldName?: string
  /** Java类型 */
  javaType?: string
  /** 字段显示名称 */
  fieldLabel?: string
  /** 字段描述 */
  fieldDescription?: string
  /** 排序 */
  sortOrder?: number
  /** 表单类型：input,select,textarea,date,datetime,number,switch,radio,checkbox,icon,image */
  formType?: string
  /** 是否必填：0-否 1-是 */
  isRequired?: number
  /** 是否可编辑：0-不可编辑（创建时不显示，查看时显示，编辑时不可编辑） 1-可编辑 */
  isEditable?: number
  /** 最小长度 */
  minLength?: number
  /** 最大长度 */
  maxLength?: number
  /** 最小值 */
  minValue?: number
  /** 最大值 */
  maxValue?: number
  /** 正则表达式 */
  regexPattern?: string
  /** 验证失败消息 */
  validationMessage?: string
  /** 是否查询字段：0-否 1-是 */
  isQueryField?: number
  /** 查询类型：eq,ne,like,gt,ge,lt,le,in,between */
  queryType?: string
  /** 是否在列表显示：0-否 1-是 */
  isListShow?: number
  /** 默认显示配置：0-否 1-是 */
  isDefaultShow?: number
  /** 列表列宽度 */
  listWidth?: number
  /** 是否可排序：0-否 1-是 */
  isSortable?: number
  /** 数据字典编码 */
  dictCode?: string
  /** 自定义选项JSON */
  customOptions?: string
  /** 选项数据API地址 */
  optionsApiUrl?: string
  /** 选项标签字段 */
  optionLabelField?: string
  /** 选项值字段 */
  optionValueField?: string
  /** 是否忽略：0-否 1-是（用于@JsonIgnore） */
  isIgnored?: number
}

/**
 * 开发工具字段配置视图对象 - 与Entity相同，不使用VO
 */
export interface ColumnConfigVO extends DevColumnConfig {
  // 与Entity完全相同，不添加额外字段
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
  /** 生成模式：1-普通CRUD 2-树形结构 3-母子表模式 */
  generationMode?: number
  /** 是否树形结构：0-否 1-是（兼容字段） */
  isTree?: number
  /** 树节点字段名 */
  treeNodeField?: string
  /** 树节点名称字段 */
  treeNameField?: string
  /** 树节点编码字段 */
  treeCodeField?: string
  /** 母子表模式-子表名称 */
  childTable?: string
  /** 母子表模式-母表关联字段名 */
  parentRelationField?: string
  /** 母子表模式-子表关联字段名 */
  childRelationField?: string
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
  /** 生成模式：1-普通CRUD 2-树形结构 3-母子表模式 */
  generationMode?: number
  /** 是否树形结构：0-否 1-是（兼容字段） */
  isTree?: number
  /** 树节点字段名 */
  treeNodeField?: string
  /** 树节点名称字段 */
  treeNameField?: string
  /** 树节点编码字段 */
  treeCodeField?: string
  /** 母子表模式-子表名称 */
  childTable?: string
  /** 母子表模式-母表关联字段名 */
  parentRelationField?: string
  /** 母子表模式-子表关联字段名 */
  childRelationField?: string
  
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