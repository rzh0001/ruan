import { beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest
import { apiClient } from '@/lib/client'
import { API_KEY_QUERY_KEY, API_SCOPES_QUERY_KEY, apiKeyApi } from './apiKey.data'

jest.mock('@/lib/client', () => ({
  apiClient: {
    get: jest.fn(),
    post: jest.fn(),
    put: jest.fn(),
    delete: jest.fn(),
  },
}))

type MockFn = ReturnType<typeof jest.fn>
const mockedClient = {
  get: apiClient.get as MockFn,
  post: apiClient.post as MockFn,
  put: apiClient.put as MockFn,
  delete: apiClient.delete as MockFn,
}

describe('用户 API Key API 封装', () => {
  beforeEach(() => {
    jest.clearAllMocks()
  })

  it('查询键常量：列表与可达接口权限列表各自稳定', () => {
    expect(API_KEY_QUERY_KEY).toBe('userApiKeys')
    expect(API_SCOPES_QUERY_KEY).toBe('userApiKeyScopes')
  })

  it('列表走 GET /api/user/apikey 并透传分页与名称', async () => {
    mockedClient.get.mockResolvedValue({ data: { records: [], totalRow: 0 } } as never)
    await apiKeyApi.getPage({ pageNum: 2, pageSize: 20, name: 'agent' })
    expect(mockedClient.get).toHaveBeenCalledWith('/api/user/apikey', {
      params: { pageNum: 2, pageSize: 20, name: 'agent' },
    })
  })

  it('创建走 POST /api/user/apikey，body 仅含 name/allowedPermissionCodes/expiresAt（无 accountId）', async () => {
    mockedClient.post.mockResolvedValue({ data: {} } as never)
    await apiKeyApi.create({
      name: 'agent',
      allowedPermissionCodes: ['pm:module:access'],
      expiresAt: '2026-01-01 00:00:00',
    })
    expect(mockedClient.post).toHaveBeenCalledWith('/api/user/apikey', {
      name: 'agent',
      allowedPermissionCodes: ['pm:module:access'],
      expiresAt: '2026-01-01 00:00:00',
    })
  })

  it('吊销走 DELETE /api/user/apikey/{id}', async () => {
    mockedClient.delete.mockResolvedValue({ data: undefined } as never)
    await apiKeyApi.revoke('k-1')
    expect(mockedClient.delete).toHaveBeenCalledWith('/api/user/apikey/k-1')
  })

  it('轮换走 POST /api/user/apikey/{id}/rotate', async () => {
    mockedClient.post.mockResolvedValue({ data: {} } as never)
    await apiKeyApi.rotate('k-1')
    expect(mockedClient.post).toHaveBeenCalledWith('/api/user/apikey/k-1/rotate')
  })

  it('改接口权限走 PUT /api/user/apikey/{id}/scopes，body {allowedPermissionCodes}', async () => {
    mockedClient.put.mockResolvedValue({ data: {} } as never)
    await apiKeyApi.updateAllowedPermissionCodes('k-1', ['pm:task:read'])
    expect(mockedClient.put).toHaveBeenCalledWith('/api/user/apikey/k-1/scopes', {
      allowedPermissionCodes: ['pm:task:read'],
    })
  })

  it('账户可达接口权限列表走 GET /api/user/apikey/scopes（含中文元数据）', async () => {
    mockedClient.get.mockResolvedValue({ data: [] } as never)
    await apiKeyApi.getAvailablePermissions()
    expect(mockedClient.get).toHaveBeenCalledWith('/api/user/apikey/scopes')
  })
})
