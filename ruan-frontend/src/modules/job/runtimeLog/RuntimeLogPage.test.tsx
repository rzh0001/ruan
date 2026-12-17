import { describe, expect, it } from '@jest/globals'

import { hasIncrementalUpdate } from './useRuntimeLogStream'

describe('运行日志实时增量判定', () => {
  it('归档增量返回空内容且 offset 不变时不追加', () => {
    expect(hasIncrementalUpdate('', 10, false, 10)).toBe(false)
  })

  it('有新内容、offset 前进或还有更多时继续轮询', () => {
    expect(hasIncrementalUpdate('新日志', 10, false, 10)).toBe(true)
    expect(hasIncrementalUpdate('', 20, false, 10)).toBe(true)
    expect(hasIncrementalUpdate('', 10, true, 10)).toBe(true)
  })
})
