/**
 * SelectClearField 的选项值编解码逻辑（纯函数，无 React 依赖）。
 *
 * 背景：Radix Select 规定 <Select.Item value=""> 非法（空串被保留作"清空选择"），
 * 因此表单层的空值（'' / null / undefined，表示"顶级节点/无上级"）需要一个哨兵来渲染。
 *
 * 命名空间约定（消除哨兵与真实值的碰撞）：
 *   - 哨兵 CLEAR_NONE_VALUE 不带前缀，永远与真实值不同名；
 *   - 所有真实选项值编码为 PREFIX + 类型标签 + 值，解码时剥离并按标签还原类型。
 *   类型标签（s:/n:）保证 number 1 与 string '1' 编码为不同值，不再发生 key/选中碰撞；
 *   即使选项发生陈旧（未匹配到），也能靠标签还原原始类型。
 */

/** 通用选择字段选项 */
export interface SelectClearOption {
  label: string
  value: string | number
  disabled?: boolean
}

/** "空值/顶级"选项的内部哨兵值（不带前缀） */
export const CLEAR_NONE_VALUE = '__select_clear_none__'

/** 真实选项值的命名空间前缀 */
export const ITEM_VALUE_PREFIX = '__scf_v__'

/** 类型标签：字符串 / 数字 */
const STRING_TAG = 's:'
const NUMBER_TAG = 'n:'

/** 表单值 → Radix item value */
export function toItemValue(value: string | number | null | undefined): string {
  if (value === '' || value === null || value === undefined) {
    return CLEAR_NONE_VALUE
  }
  return typeof value === 'number'
    ? ITEM_VALUE_PREFIX + NUMBER_TAG + String(value)
    : ITEM_VALUE_PREFIX + STRING_TAG + value
}

/** 判断 Radix 回传值是否代表"空值/清空" */
export function isClearValue(value: string | undefined): boolean {
  return value === '' || value === CLEAR_NONE_VALUE || value === undefined
}

/**
 * Radix item value → 表单值。
 * 剥离前缀与类型标签后按选项精确匹配（含类型），还原原始类型；
 * 无匹配选项时按标签还原原始类型（数字仍是数字），而不是一律退化为字符串。
 */
export function fromItemValue(value: string, options: SelectClearOption[]): string | number {
  // 哨兵或未编码的值：原样返回
  if (!value.startsWith(ITEM_VALUE_PREFIX)) {
    return value
  }

  const tagged = value.slice(ITEM_VALUE_PREFIX.length)
  let expectedType: 'string' | 'number' | undefined
  let raw = tagged

  if (tagged.startsWith(NUMBER_TAG)) {
    expectedType = 'number'
    raw = tagged.slice(NUMBER_TAG.length)
  } else if (tagged.startsWith(STRING_TAG)) {
    expectedType = 'string'
    raw = tagged.slice(STRING_TAG.length)
  }

  const match = options.find(
    opt => opt.value !== '' && opt.value !== null && opt.value !== undefined
      && (expectedType === undefined || typeof opt.value === expectedType)
      && String(opt.value) === raw
  )
  if (match) {
    return match.value
  }

  // 选项陈旧/未列出：靠类型标签还原原始类型，避免数字字段收到字符串
  return expectedType === 'number' ? Number(raw) : raw
}
