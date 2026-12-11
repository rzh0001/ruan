import { describe, expect, it } from '@jest/globals'
import { getIcon, getAvailableIconNames, isValidIconName } from './icon-mapper'
import { FileText, Home } from 'lucide-react'

describe('icon-mapper', () => {
  it('getIcon returns the default icon for empty or unknown names', () => {
    expect(getIcon()).toBe(FileText)
    expect(getIcon('')).toBe(FileText)
    expect(getIcon('__definitely_not_an_icon__')).toBe(FileText)
  })

  it('getIcon resolves a known icon name', () => {
    expect(getIcon('Home')).toBe(Home)
  })

  it('isValidIconName matches getIcon resolution', () => {
    expect(isValidIconName('Home')).toBe(true)
    expect(isValidIconName('NotAnIcon')).toBe(false)
  })

  it('getAvailableIconNames returns a non-empty deduplicated list', () => {
    const names = getAvailableIconNames()
    expect(names.length).toBeGreaterThan(0)
    expect(new Set(names).size).toBe(names.length)
  })
})
