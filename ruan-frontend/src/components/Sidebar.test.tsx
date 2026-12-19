import { beforeEach, describe, expect, it } from '@jest/globals'

import { render, screen } from '@testing-library/react'

import { Sidebar } from '@/components/Sidebar'

jest.mock('@/hooks/useNavigationMenu', () => ({
  useNavigationMenu: jest.fn(),
}))

declare const jest: typeof import('@jest/globals').jest

const navigationModule = jest.requireMock<{ useNavigationMenu: ReturnType<typeof jest.fn> }>(
  '@/hooks/useNavigationMenu'
)

describe('Sidebar 菜单加载失败提示', () => {
  beforeEach(() => {
    navigationModule.useNavigationMenu.mockReturnValue({
      data: undefined,
      isLoading: false,
      error: new Error('后端服务不可用，请确认服务已启动（http://localhost:8000）'),
    })
  })

  it('加载失败时提示后端服务不可用或菜单加载失败，而不是只让用户刷新', () => {
    render(<Sidebar currentPath="/dashboard" />)

    expect(screen.getByText('菜单加载失败')).not.toBeNull()
    expect(
      screen.getByText('后端服务不可用或菜单加载失败，请检查服务并刷新')
    ).not.toBeNull()
    expect(screen.queryByText('请刷新页面重试')).toBeNull()
  })
})
