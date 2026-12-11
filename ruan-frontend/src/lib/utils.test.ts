import { describe, expect, it } from '@jest/globals'
import { cn } from './utils'

describe('cn', () => {
  it('joins conditional class names and drops falsy values', () => {
    expect(cn('foo', false && 'bar', null, undefined, 'baz')).toBe('foo baz')
  })

  it('uses tailwind-merge to drop conflicting earlier utilities', () => {
    expect(cn('px-2', 'px-4')).toBe('px-4')
  })

  it('handles empty input', () => {
    expect(cn()).toBe('')
  })
})
