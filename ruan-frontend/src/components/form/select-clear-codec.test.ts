import { describe, expect, it } from '@jest/globals'
import {
  CLEAR_NONE_VALUE,
  fromItemValue,
  isClearValue,
  ITEM_VALUE_PREFIX,
  toItemValue,
  type SelectClearOption,
} from './select-clear-codec'

const options: SelectClearOption[] = [
  { label: '顶级节点', value: '' },
  { label: '用户管理', value: 1 },
  { label: '角色管理', value: 'role-add' },
]

describe('toItemValue', () => {
  it('maps empty / null / undefined to the sentinel (never an empty string)', () => {
    expect(toItemValue('')).toBe(CLEAR_NONE_VALUE)
    expect(toItemValue(null)).toBe(CLEAR_NONE_VALUE)
    expect(toItemValue(undefined)).toBe(CLEAR_NONE_VALUE)
    expect(CLEAR_NONE_VALUE).not.toBe('')
  })

  it('namespaces real string and number values with distinct type tags', () => {
    expect(toItemValue('abc')).toBe(ITEM_VALUE_PREFIX + 's:abc')
    expect(toItemValue(123)).toBe(ITEM_VALUE_PREFIX + 'n:123')
    expect(toItemValue('abc')).not.toBe(CLEAR_NONE_VALUE)
  })

  it('encodes a value that literally equals the old sentinel as a namespaced value', () => {
    const encoded = toItemValue(CLEAR_NONE_VALUE)
    expect(encoded).toBe(ITEM_VALUE_PREFIX + 's:' + CLEAR_NONE_VALUE)
    expect(encoded).not.toBe(CLEAR_NONE_VALUE)
    expect(isClearValue(encoded)).toBe(false)
  })

  it('encodes number 1 and string "1" to different values (no key/value collision)', () => {
    expect(toItemValue(1)).not.toBe(toItemValue('1'))
  })
})

describe('fromItemValue', () => {
  it('round-trips string values', () => {
    expect(fromItemValue(toItemValue('role-add'), options)).toBe('role-add')
  })

  it('restores the original number type for numeric options', () => {
    const decoded = fromItemValue(toItemValue(1), options)
    expect(decoded).toBe(1)
    expect(typeof decoded).toBe('number')
  })

  it('round-trips the number 0 (falsy but a valid option)', () => {
    const opts: SelectClearOption[] = [{ label: 'zero', value: 0 }]
    const decoded = fromItemValue(toItemValue(0), opts)
    expect(decoded).toBe(0)
    expect(typeof decoded).toBe('number')
  })

  it('restores a real value that equals the sentinel string instead of treating it as empty', () => {
    const colliding = CLEAR_NONE_VALUE
    const opts: SelectClearOption[] = [{ label: 'collide', value: colliding }]
    expect(fromItemValue(toItemValue(colliding), opts)).toBe(colliding)
  })

  it('returns the decoded raw string when no option matches (stale / unlisted value)', () => {
    expect(fromItemValue(toItemValue('not-in-list'), options)).toBe('not-in-list')
  })

  it('restores the numeric type even when the option is stale (no string fallback)', () => {
    const decoded = fromItemValue(toItemValue(999), options)
    expect(decoded).toBe(999)
    expect(typeof decoded).toBe('number')
  })

  it('distinguishes number 1 from string "1" when both are options (type-safe match)', () => {
    const mixed: SelectClearOption[] = [
      { label: 'num', value: 1 },
      { label: 'str', value: '1' },
    ]
    const fromNum = fromItemValue(toItemValue(1), mixed)
    const fromStr = fromItemValue(toItemValue('1'), mixed)
    expect(fromNum).toBe(1)
    expect(typeof fromNum).toBe('number')
    expect(fromStr).toBe('1')
    expect(typeof fromStr).toBe('string')
  })

  it('does not double-strip a value that itself starts with the prefix', () => {
    const tricky = ITEM_VALUE_PREFIX + 'literal'
    const opts: SelectClearOption[] = [{ label: 'tricky', value: tricky }]
    expect(fromItemValue(toItemValue(tricky), opts)).toBe(tricky)
  })
})

describe('isClearValue', () => {
  it('recognizes the sentinel, empty string and undefined as clear', () => {
    expect(isClearValue(CLEAR_NONE_VALUE)).toBe(true)
    expect(isClearValue('')).toBe(true)
    expect(isClearValue(undefined)).toBe(true)
  })

  it('does not misclassify a namespaced real value as clear', () => {
    expect(isClearValue(toItemValue('role-add'))).toBe(false)
    expect(isClearValue(toItemValue(0))).toBe(false)
  })
})
