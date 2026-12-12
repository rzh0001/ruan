import { describe, expect, it } from '@jest/globals'
import { formatMemory, formatPercent, formatUptime } from './utils'

describe('monitor utils', () => {
  it('formats uptime into days, hours and minutes', () => {
    expect(formatUptime(90061)).toBe('1 天 1 小时 1 分钟')
    expect(formatUptime(3600)).toBe('1 小时 0 分钟')
    expect(formatUptime(-10)).toBe('0 分钟')
  })

  it('clamps percentages to 0–100 with one decimal', () => {
    expect(formatPercent(12.34)).toBe('12.3%')
    expect(formatPercent(150)).toBe('100.0%')
    expect(formatPercent(-3)).toBe('0.0%')
    expect(formatPercent(Number.NaN)).toBe('0.0%')
  })

  it('formats memory with GB above 1024 MB', () => {
    expect(formatMemory(512)).toBe('512 MB')
    expect(formatMemory(2048)).toBe('2.00 GB')
    expect(formatMemory(Number.POSITIVE_INFINITY)).toBe('0 MB')
  })
})
