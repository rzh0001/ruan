import type { ColumnInfo, CodeGenFieldConfig, FormControlType, QueryType } from '../types'

/**
 * 根据数据库字段类型推断Java类型
 */
export function mapToJavaType(columnType: string): string {
  const type = columnType.toLowerCase()
  
  if (type.includes('varchar') || type.includes('char') || type.includes('text')) {
    return 'String'
  }
  if (type.includes('int') && !type.includes('bigint')) {
    return 'Integer'
  }
  if (type.includes('bigint')) {
    return 'Long'
  }
  if (type.includes('decimal') || type.includes('numeric')) {
    return 'BigDecimal'
  }
  if (type.includes('float')) {
    return 'Float'
  }
  if (type.includes('double')) {
    return 'Double'
  }
  if (type.includes('datetime') || type.includes('timestamp')) {
    return 'LocalDateTime'
  }
  if (type.includes('date')) {
    return 'LocalDate'
  }
  if (type.includes('time')) {
    return 'LocalTime'
  }
  if (type.includes('tinyint')) {
    return 'Integer'
  }
  if (type.includes('bit') || type.includes('boolean')) {
    return 'Boolean'
  }
  
  return 'String' // 默认类型
}

/**
 * 将数据库字段名转换为Java字段名
 */
export function convertToJavaFieldName(columnName: string): string {
  return columnName.replace(/_([a-z])/g, (_, letter) => letter.toUpperCase())
}

/**
 * 将数据库表名转换为Java类名
 */
export function convertToClassName(tableName: string): string {
  // 移除表前缀（如sys_、dev_等）
  const nameWithoutPrefix = tableName.replace(/^[a-z]+_/, '')
  
  // 转换为PascalCase
  return nameWithoutPrefix
    .split('_')
    .map(word => word.charAt(0).toUpperCase() + word.slice(1).toLowerCase())
    .join('')
}

/**
 * 根据表名推断模块名
 */
export function inferModuleName(tableName: string): string {
  if (tableName.startsWith('sys_')) {
    return 'system'
  }
  if (tableName.startsWith('dev_')) {
    return 'dev'
  }
  if (tableName.startsWith('job_')) {
    return 'job'
  }
  
  return 'common'
}

/**
 * 根据表注释推断功能名称
 */
export function inferFunctionName(tableComment?: string): string {
  if (!tableComment) {
    return '数据管理'
  }
  
  // 移除常见的后缀
  return tableComment
    .replace(/表$/, '')
    .replace(/管理$/, '')
    .replace(/信息$/, '')
    + '管理'
}

/**
 * 推断表单控件类型
 */
export function inferFormType(column: ColumnInfo): FormControlType {
  const columnType = column.columnType.toLowerCase()
  const columnName = column.columnName.toLowerCase()
  
  // 根据字段类型推断
  if (columnType.includes('text')) return 'textarea'
  if (columnType.includes('date')) return 'date'
  if (columnType.includes('datetime') || columnType.includes('timestamp')) return 'datetime'
  if (columnType.includes('int') || columnType.includes('decimal')) return 'number'
  if (columnType.includes('tinyint') && column.columnLength === 1) return 'switch'
  
  // 根据字段名推断
  if (columnName.includes('password')) return 'password'
  if (columnName.includes('email')) return 'email'
  if (columnName.includes('phone') || columnName.includes('mobile')) return 'tel'
  if (columnName.includes('url')) return 'url'
  if (columnName.includes('description') || columnName.includes('remark') || columnName.includes('content')) {
    return 'textarea'
  }
  
  return 'input'
}

/**
 * 推断查询类型
 */
export function inferQueryType(column: ColumnInfo): QueryType {
  const columnType = column.columnType.toLowerCase()
  const columnName = column.columnName.toLowerCase()
  
  // 状态、类型等枚举字段使用等于查询
  if (columnName.includes('status') || columnName.includes('type') || columnName.includes('level')) {
    return 'eq'
  }
  
  // 文本字段使用模糊查询
  if (columnType.includes('varchar') || columnType.includes('text')) {
    return 'like'
  }
  
  // 数值字段使用等于查询
  if (columnType.includes('int') || columnType.includes('decimal')) {
    return 'eq'
  }
  
  // 日期字段使用区间查询
  if (columnType.includes('date') || columnType.includes('time')) {
    return 'between'
  }
  
  return 'eq'
}

/**
 * 判断是否为查询字段
 */
export function isQueryField(column: ColumnInfo): boolean {
  const columnName = column.columnName.toLowerCase()
  const columnType = column.columnType.toLowerCase()
  
  // 主键不作为查询字段
  if (column.primaryKey) return false
  
  // 审计字段不作为查询字段
  if (isAuditField(columnName)) return false
  
  // 文本类型且长度适中的字段作为查询字段
  if (columnType.includes('varchar') && (column.columnLength || 0) <= 200) return true
  
  // 状态、类型等枚举字段作为查询字段
  if (columnName.includes('status') || columnName.includes('type') || columnName.includes('level')) {
    return true
  }
  
  // 外键字段作为查询字段
  if (columnName.endsWith('_id') && columnName !== 'id') return true
  
  return false
}

/**
 * 判断是否在列表中显示
 */
export function isListShow(column: ColumnInfo): boolean {
  const columnName = column.columnName.toLowerCase()
  
  // 主键显示
  if (column.primaryKey) return true
  
  // 审计字段中只显示创建时间
  if (columnName === 'created') return true
  if (isAuditField(columnName) && columnName !== 'created') return false
  
  // 密码字段不显示
  if (columnName.includes('password')) return false
  
  // 长文本字段不显示
  if (column.columnType.toLowerCase().includes('text')) return false
  
  // 其他字段默认显示
  return true
}

/**
 * 判断是否为审计字段
 */
export function isAuditField(columnName: string): boolean {
  const auditFields = ['created', 'created_by', 'updated', 'updated_by', 'version']
  return auditFields.includes(columnName.toLowerCase())
}

/**
 * 推断数据字典编码
 */
export function inferDictCode(columnName: string): string | null {
  const name = columnName.toLowerCase()
  
  // 根据字段名推断字典编码
  if (name === 'status') return 'sys_status'
  if (name === 'gender') return 'sys_gender'
  if (name === 'type') return 'sys_type'
  if (name.endsWith('_type')) return 'sys_' + name
  if (name.endsWith('_status')) return 'sys_' + name
  if (name.endsWith('_level')) return 'sys_' + name
  
  return null
}

/**
 * 生成字段标签
 */
export function generateFieldLabel(column: ColumnInfo): string {
  if (column.columnComment) {
    // 移除注释中的冒号及后面的内容
    return column.columnComment.split('：')[0].split(':')[0]
  }
  
  // 根据字段名生成标签
  const fieldName = convertToJavaFieldName(column.columnName)
  
  // 常见字段名映射
  const fieldLabelMap: Record<string, string> = {
    id: 'ID',
    name: '名称',
    code: '编码',
    title: '标题',
    description: '描述',
    remark: '备注',
    status: '状态',
    type: '类型',
    level: '级别',
    sort: '排序',
    sortOrder: '排序',
    parentId: '父级ID',
    createTime: '创建时间',
    updateTime: '更新时间',
    created: '创建时间',
    updated: '更新时间',
    createdBy: '创建人',
    updatedBy: '更新人',
    version: '版本号',
  }
  
  return fieldLabelMap[fieldName] || fieldName
}

/**
 * 生成占位符
 */
export function generatePlaceholder(column: ColumnInfo): string {
  const label = generateFieldLabel(column)
  const formType = inferFormType(column)
  
  if (formType === 'select') {
    return `请选择${label}`
  }
  
  return `请输入${label}`
}

/**
 * 生成排序顺序
 */
export function generateSortOrder(column: ColumnInfo): number {
  const columnName = column.columnName.toLowerCase()
  
  // 主键排在最前面
  if (column.primaryKey) return 1
  
  // 常见字段的排序
  if (columnName === 'name' || columnName.includes('name')) return 10
  if (columnName === 'code') return 20
  if (columnName === 'title') return 30
  if (columnName === 'type') return 40
  if (columnName === 'status') return 50
  if (columnName === 'sort_order' || columnName === 'sort') return 60
  if (columnName === 'description' || columnName === 'remark') return 70
  
  // 审计字段排在最后
  if (isAuditField(columnName)) return 1000
  
  // 其他字段按位置排序
  return (column.ordinalPosition || 0) * 10
}

/**
 * 生成验证规则
 */
export function generateValidationRules(column: ColumnInfo) {
  const rules: Partial<CodeGenFieldConfig> = {}
  
  // 长度限制
  if (column.columnType.toLowerCase().includes('varchar') && column.columnLength) {
    rules.maxLength = column.columnLength
  }
  
  // 数值范围（根据数据类型设置合理范围）
  const columnType = column.columnType.toLowerCase()
  if (columnType.includes('tinyint')) {
    rules.minValue = 0
    rules.maxValue = 255
  } else if (columnType.includes('smallint')) {
    rules.minValue = -32768
    rules.maxValue = 32767
  } else if (columnType.includes('int') && !columnType.includes('bigint')) {
    rules.minValue = -2147483648
    rules.maxValue = 2147483647
  }
  
  // 特殊字段的验证规则
  const columnName = column.columnName.toLowerCase()
  if (columnName.includes('email')) {
    rules.regexPattern = '^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$'
    rules.validationMessage = '请输入有效的邮箱地址'
  } else if (columnName.includes('phone') || columnName.includes('mobile')) {
    rules.regexPattern = '^1[3-9]\\d{9}$'
    rules.validationMessage = '请输入有效的手机号码'
  } else if (columnName.includes('url')) {
    rules.regexPattern = '^https?://[\\w\\-]+(\\.[\\w\\-]+)+([\\w\\-\\.,@?^=%&:/~\\+#]*[\\w\\-\\@?^=%&/~\\+#])?$'
    rules.validationMessage = '请输入有效的URL地址'
  }
  
  return rules
}