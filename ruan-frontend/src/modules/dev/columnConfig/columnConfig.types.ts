import { BaseQuery, BaseEntity } from '@/modules/commons/types/api'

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
  minValue?: bigdecimal
  /** 最大值 */
  maxValue?: bigdecimal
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
  minValue?: bigdecimal
  /** 最大值 */
  maxValue?: bigdecimal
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
  /** 是否可为空 */
  isNullable?: number
  /** 默认值 */
  columnDefault?: string
  /** 字段注释 */
  columnComment?: string
  /** 是否主键 */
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
  minValue?: bigdecimal
  /** 最大值 */
  maxValue?: bigdecimal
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

/**
 * 开发工具字段配置视图对象
 */
export interface ColumnConfigVO extends DevColumnConfig {
  // 可以在这里添加额外的显示字段
}

