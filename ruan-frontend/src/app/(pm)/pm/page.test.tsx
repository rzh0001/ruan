import { beforeEach, describe, expect, it, jest } from '@jest/globals'

import PmParentRoute from './page'

const navigationModule = jest.requireMock<typeof import('next/navigation')>('next/navigation')
const redirectMock = navigationModule.redirect as unknown as ReturnType<typeof jest.fn>

describe('/pm 父路由入口', () => {
  beforeEach(() => {
    redirectMock.mockClear()
  })

  it('重定向到 /pm/project，避免 /pm 与 RSC 预取 404', () => {
    PmParentRoute()
    expect(redirectMock).toHaveBeenCalledWith('/pm/project')
  })
})
