import { beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest
import { apiClient } from '@/lib/client'
import { clearJobLogs, JOB_LOG_STATUS } from './jobLog/jobLog.data'
import { jobInfoApi, runJobNow, JOB_STATUS } from './jobInfo/jobInfo.data'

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

describe('定时任务 API 封装', () => {
  beforeEach(() => {
    jest.clearAllMocks()
  })

  it('任务列表走 /page 并透传查询参数', async () => {
    mockedClient.get.mockResolvedValue({ data: { records: [], totalRow: 0 } } as never)
    await jobInfoApi.getList({ jobName: 'sync', pageNum: 2, pageSize: 20 })
    expect(mockedClient.get).toHaveBeenCalledWith('/api/job/job-info/page', {
      params: { jobName: 'sync', pageNum: 2, pageSize: 20 },
    })
  })

  it('状态更新走 PUT 且只传 id/status', async () => {
    mockedClient.put.mockResolvedValue({ data: {} } as never)
    await jobInfoApi.patch({ id: 'job-1', status: JOB_STATUS.PAUSED })
    expect(mockedClient.put).toHaveBeenCalledWith('/api/job/job-info', {
      id: 'job-1',
      status: JOB_STATUS.PAUSED,
    })
  })

  it('批量删除使用 DELETE /batch + data 数组', async () => {
    mockedClient.delete.mockResolvedValue({ data: true } as never)
    await jobInfoApi.batchDelete(['a', 'b'])
    expect(mockedClient.delete).toHaveBeenCalledWith('/api/job/job-info/batch', {
      data: ['a', 'b'],
    })
  })

  it('运行日志查询透传 traceId 过滤器', async () => {
    mockedClient.get.mockResolvedValue({ data: { content: '', nextOffset: 0, fileName: 'x', bytesRead: 0, hasMore: false } } as never)
    const { runtimeLogApi } = await import('./runtimeLog/runtimeLog.data')
    await runtimeLogApi.read({ jobName: '任务名', traceId: 'abc123', lineLimit: 200 })
    expect(mockedClient.get).toHaveBeenCalledWith('/api/job/runtime-log', {
      params: { jobName: '任务名', traceId: 'abc123', lineLimit: 200 },
    })
  })

  it('日志清空先查询列表再批量删除', async () => {
    mockedClient.get.mockResolvedValue({
      data: [
        { id: 'log-1', status: JOB_LOG_STATUS.SUCCESS },
        { id: 'log-2', status: JOB_LOG_STATUS.FAILED },
      ],
    } as never)
    mockedClient.delete.mockResolvedValue({ data: true } as never)

    await clearJobLogs()

    expect(mockedClient.get).toHaveBeenCalledWith('/api/job/job-log/list', { params: {} })
    expect(mockedClient.delete).toHaveBeenCalledWith('/api/job/job-log/batch', {
      data: ['log-1', 'log-2'],
    })
  })

  it('日志为空时不调用批量删除', async () => {
    mockedClient.get.mockResolvedValue({ data: [] } as never)
    await clearJobLogs()
    expect(mockedClient.delete).not.toHaveBeenCalled()
  })

  it('立即执行适配层调用后端 run 端点', async () => {
    mockedClient.post.mockResolvedValue({ data: true } as never)
    await runJobNow('job-1')
    expect(mockedClient.post).toHaveBeenCalledWith('/api/job/job-info/job-1/run')
  })
})
