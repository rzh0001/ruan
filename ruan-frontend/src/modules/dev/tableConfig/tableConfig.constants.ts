/**
 * 表配置相关常量
 */

/**
 * 表单类型选项
 */
export const FORM_TYPE_OPTIONS = [
  { label: '文本输入框', value: 'input' },
  { label: '密码输入框', value: 'password' },
  { label: '手机号输入框', value: 'phone' },
  { label: '邮箱输入框', value: 'email' },
  { label: '下拉选择', value: 'select' },
  { label: '树形选择', value: 'tree-select' },
  { label: '多行文本', value: 'textarea' },
  { label: '日期选择', value: 'date' },
  { label: '日期时间选择', value: 'datetime' },
  { label: '数字输入', value: 'number' },
  { label: '开关', value: 'switch' },
  { label: '单选按钮', value: 'radio' },
  { label: '复选框', value: 'checkbox' },
  { label: '图标选择器', value: 'icon' },
  { label: '图片上传', value: 'image' },
  { label: '颜色选择器', value: 'color' },
]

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
  { label: '区间', value: 'between' },
]

/**
 * Java类型选项
 */
export const JAVA_TYPE_OPTIONS = [
  { label: 'String', value: 'String' },
  { label: 'Integer', value: 'Integer' },
  { label: 'Long', value: 'Long' },
  { label: 'BigDecimal', value: 'BigDecimal' },
  { label: 'Boolean', value: 'Boolean' },
  { label: 'LocalDate', value: 'LocalDate' },
  { label: 'LocalDateTime', value: 'LocalDateTime' },
  { label: 'LocalTime', value: 'LocalTime' },
]

/**
 * 数据库字段类型选项
 */
export const COLUMN_TYPE_OPTIONS = [
  { label: 'VARCHAR', value: 'VARCHAR' },
  { label: 'CHAR', value: 'CHAR' },
  { label: 'TEXT', value: 'TEXT' },
  { label: 'LONGTEXT', value: 'LONGTEXT' },
  { label: 'INT', value: 'INT' },
  { label: 'BIGINT', value: 'BIGINT' },
  { label: 'DECIMAL', value: 'DECIMAL' },
  { label: 'DOUBLE', value: 'DOUBLE' },
  { label: 'FLOAT', value: 'FLOAT' },
  { label: 'BOOLEAN', value: 'BOOLEAN' },
  { label: 'TINYINT', value: 'TINYINT' },
  { label: 'DATE', value: 'DATE' },
  { label: 'DATETIME', value: 'DATETIME' },
  { label: 'TIMESTAMP', value: 'TIMESTAMP' },
  { label: 'TIME', value: 'TIME' },
]

/**
 * 是否选项
 */
export const YES_NO_OPTIONS = [
  { label: '否', value: 0 },
  { label: '是', value: 1 },
]