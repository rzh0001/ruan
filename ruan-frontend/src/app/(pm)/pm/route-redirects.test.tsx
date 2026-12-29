import { beforeEach, describe, expect, it, jest } from '@jest/globals'

import PmTaskRoute from './task/page'
import PmTaskDetailRoute from './task/[taskId]/page'
import PmProjectWorkspaceIndex from './project/[projectId]/page'

const navigationModule = jest.requireMock<typeof import('next/navigation')>('next/navigation')
const redirectMock = navigationModule.redirect as unknown as ReturnType<typeof jest.fn>

const PROJECT_ID = '018cc251-f450-7000-8000-000000000001'

describe('PM 工作区路由重定向', () => {
  beforeEach(() => {
    redirectMock.mockClear()
  })

  it('旧任务看板 /pm/task 重定向到 /pm/project', () => {
    PmTaskRoute()
    expect(redirectMock).toHaveBeenCalledWith('/pm/project')
  })

  it('任务详情占位 /pm/task/[taskId] 在独立详情页上线前重定向到 /pm/project', () => {
    PmTaskDetailRoute()
    expect(redirectMock).toHaveBeenCalledWith('/pm/project')
  })

  it('项目工作区入口 /pm/project/[projectId] 重定向到概览', async () => {
    await PmProjectWorkspaceIndex({ params: Promise.resolve({ projectId: PROJECT_ID }) })
    expect(redirectMock).toHaveBeenCalledWith(`/pm/project/${PROJECT_ID}/overview`)
  })
})
