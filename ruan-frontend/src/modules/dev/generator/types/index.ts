import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

// ==================== 数据库元数据相关类型 ====================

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
  ordinalPosition: number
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

// ==================== 代码生成配置相关类型 ====================

/**
 * 代码生成表配置
 */
export interface CodeGenConfig extends BaseEntity {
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
 * 代码生成字段配置
 */
export interface CodeGenFieldConfig extends BaseEntity {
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
  /** 是否可为空 */
  isNullable: number
  /** 默认值 */
  columnDefault?: string
  /** 字段注释 */
  columnComment?: string
  /** 是否主键 */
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
  /** 表单类型 */
  formType?: string
  /** 是否必填 */
  isRequired?: number
  /** 是否只读 */
  isReadonly?: number
  /** 占位符 */
  placeholder?: string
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
  /** 是否查询字段 */
  isQueryField?: number
  /** 查询类型 */
  queryType?: string
  /** 是否在列表显示 */
  isListShow?: number
  /** 列表列宽度 */
  listWidth?: number
  /** 是否可排序 */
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
}

// ==================== DTO类型 ====================

/**
 * 表配置创建DTO
 */
export interface CodeGenConfigCreateDto {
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
 * 表配置更新DTO
 */
export interface CodeGenConfigUpdateDto extends CodeGenConfigCreateDto {
  /** ID */
  id: number
  /** 版本号 */
  version?: number
}

/**
 * 表配置查询DTO
 */
export interface CodeGenConfigQueryDto extends BaseQuery {
  /** 表名 */
  tableName?: string
  /** 模块名称 */
  moduleName?: string
  /** 类名 */
  className?: string
  /** 功能名称 */
  functionName?: string
  /** 作者 */
  author?: string
  /** 配置状态 */
  configStatus?: number
}

/**
 * 字段配置更新DTO
 */
export interface CodeGenFieldConfigUpdateDto {
  /** ID */
  id: number
  /** 配置ID */
  configId: number
  /** 字段显示名称 */
  fieldLabel: string
  /** 字段描述 */
  fieldDescription?: string
  /** 排序 */
  sortOrder?: number
  /** 表单类型 */
  formType?: string
  /** 是否必填 */
  isRequired?: number
  /** 是否只读 */
  isReadonly?: number
  /** 占位符 */
  placeholder?: string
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
  /** 是否查询字段 */
  isQueryField?: number
  /** 查询类型 */
  queryType?: string
  /** 是否在列表显示 */
  isListShow?: number
  /** 列表列宽度 */
  listWidth?: number
  /** 是否可排序 */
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
  /** 版本号 */
  version?: number
}

// ==================== VO类型 ====================

/**
 * 表配置视图对象
 */
export interface CodeGenConfigVO extends CodeGenConfig {
  // 可以在这里添加额外的显示字段
}

/**
 * 字段配置视图对象
 */
export interface CodeGenFieldConfigVO extends CodeGenFieldConfig {
  // 可以在这里添加额外的显示字段
}

/**
 * 完整的表配置信息（包含字段配置）
 */
export interface TableConfigDetail {
  /** 表配置 */
  config: CodeGenConfig
  /** 字段配置列表 */
  fieldConfigs: CodeGenFieldConfig[]
}

// ==================== 代码生成相关类型 ====================

/**
 * 代码生成选项
 */
export interface GenerationOptions {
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
  /** 是否生成VO */
  genVo?: boolean
  /** 是否生成前端代码 */
  genFrontend?: boolean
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
}

/**
 * 代码生成结果
 */
export interface GenerationResult {
  /** 生成的文件列表 */
  files: GeneratedFile[]
  /** 生成是否成功 */
  success: boolean
  /** 错误信息 */
  message?: string
}

// ==================== 表单控件类型枚举 ====================

/**
 * 表单控件类型
 */
export type FormControlType = 
  | 'input'      // 输入框
  | 'textarea'   // 文本域
  | 'select'     // 选择框
  | 'radio'      // 单选框
  | 'checkbox'   // 复选框
  | 'switch'     // 开关
  | 'date'       // 日期选择
  | 'datetime'   // 日期时间选择
  | 'number'     // 数字输入
  | 'password'   // 密码输入
  | 'email'      // 邮箱输入
  | 'tel'        // 电话输入
  | 'url'        // URL输入

/**
 * 查询类型
 */
export type QueryType = 
  | 'eq'         // 等于
  | 'ne'         // 不等于
  | 'like'       // 模糊查询
  | 'gt'         // 大于
  | 'ge'         // 大于等于
  | 'lt'         // 小于
  | 'le'         // 小于等于
  | 'in'         // 包含
  | 'between'    // 区间查询

/**
 * 配置状态
 */
export type ConfigStatus = 
  | 0            // 草稿
  | 1            // 已完成

// ==================== 常量定义 ====================

/**
 * 表单控件类型选项
 */
export const FORM_CONTROL_OPTIONS = [
  { label: '输入框', value: 'input' },
  { label: '文本域', value: 'textarea' },
  { label: '选择框', value: 'select' },
  { label: '单选框', value: 'radio' },
  { label: '复选框', value: 'checkbox' },
  { label: '开关', value: 'switch' },
  { label: '日期选择', value: 'date' },
  { label: '日期时间选择', value: 'datetime' },
  { label: '数字输入', value: 'number' },
  { label: '密码输入', value: 'password' },
  { label: '邮箱输入', value: 'email' },
  { label: '电话输入', value: 'tel' },
  { label: 'URL输入', value: 'url' },
] as const

/**
 * 查询类型选项
 */
export const QUERY_TYPE_OPTIONS = [
  { label: '等于', value: 'eq' },
  { label: '不等于', value: 'ne' },
  { label: '模糊查询', value: 'like' },
  { label: '大于', value: 'gt' },
  { label: '大于等于', value: 'ge' },
  { label: '小于', value: 'lt' },
  { label: '小于等于', value: 'le' },
  { label: '包含', value: 'in' },
  { label: '区间查询', value: 'between' },
] as const

/**
 * 配置状态选项
 */
export const CONFIG_STATUS_OPTIONS = [
  { label: '草稿', value: 0 },
  { label: '已完成', value: 1 },
] as const