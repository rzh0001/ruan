import { beforeEach, describe, expect, it } from '@jest/globals'
declare const jest: typeof import('@jest/globals').jest

import { apiClient } from '@/lib/client'
import { notificationApi } from './notification.data'

jest.mock('@/lib/client', () => ({
  apiClient: {
    get: jest.fn(),
    put: jest.fn(),
    delete: jest.fn(),
  },
}))

const mockedGet = apiClient.get as unknown as ReturnType<typeof jest.fn>
const mockedPut = apiClient.put as unknown as ReturnType<typeof jest.fn>
const mockedDelete = apiClient.delete as unknown as ReturnType<typeof jest.fn>

describe('notificationApi 请求契约', () => {
  beforeEach(() => {
    jest.clearAllMocks()
  })

  it('分页默认 pageNum=1/pageSize=10，带 category 与 readStatus', async () => {
    mockedGet.mockResolvedValue({ data: { records: [], totalRow: 0 } } as never)
    await notificationApi.getPage({ category: 'pm', readStatus: 0 })
    expect(mockedGet).toHaveBeenCalledWith('/api/notification', {
      params: { pageNum: 1, pageSize: 10, category: 'pm', readStatus: 0 },
    })

    await notificationApi.getPage({})
    expect(mockedGet).toHaveBeenLastCalledWith('/api/notification', {
      params: { pageNum: 1, pageSize: 10 },
    })
  })

  it('未读数、标记已读、全部已读、删除路径与乐观锁参数正确', async () => {
    mockedGet.mockResolvedValue({ data: 3 } as never)
    await notificationApi.getUnreadCount('system')
    expect(mockedGet).toHaveBeenCalledWith('/api/notification/unread-count', {
      params: { category: 'system' },
    })

    await notificationApi.markRead('id-1', 2)
    expect(mockedPut).toHaveBeenCalledWith('/api/notification/id-1/read', undefined, {
      params: { version: 2 },
    })

    await notificationApi.markAllRead('pm')
    expect(mockedPut).toHaveBeenCalledWith('/api/notification/read-all', undefined, {
      params: { category: 'pm' },
    })

    await notificationApi.remove('id-2', 4)
    expect(mockedDelete).toHaveBeenCalledWith('/api/notification/id-2', {
      params: { version: 4 },
    })
  })
})
