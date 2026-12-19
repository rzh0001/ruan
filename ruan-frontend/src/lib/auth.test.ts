import { beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest

import { authApi } from '@/lib/auth'
import { apiClient } from '@/lib/client'

jest.mock('@/lib/client', () => ({
  apiClient: {
    get: jest.fn(),
    post: jest.fn(),
    put: jest.fn(),
  },
}))

const getMock = apiClient.get as unknown as ReturnType<typeof jest.fn>
const postMock = apiClient.post as unknown as ReturnType<typeof jest.fn>

describe('authApi 注册/激活接口', () => {
  beforeEach(() => {
    jest.clearAllMocks()
  })

  it('register 调用 POST /api/auth/register 并提交 loginName/password/email/nickname', () => {
    authApi.register({ loginName: 'lisi', password: 'Abcd1234', email: 'lisi@example.com', nickname: '李四' })

    expect(postMock).toHaveBeenCalledWith('/api/auth/register', {
      loginName: 'lisi',
      password: 'Abcd1234',
      email: 'lisi@example.com',
      nickname: '李四',
    })
  })

  it('activate 调用 GET /api/auth/activate/{token}（含 /api 前缀）', () => {
    authApi.activate('abc123')

    expect(getMock).toHaveBeenCalledWith('/api/auth/activate/abc123')
  })

  it('activate 对 token 做 URL 编码，避免特殊字符破坏路径', () => {
    authApi.activate('a/b+c==')

    expect(getMock).toHaveBeenCalledWith('/api/auth/activate/a%2Fb%2Bc%3D%3D')
  })
})
