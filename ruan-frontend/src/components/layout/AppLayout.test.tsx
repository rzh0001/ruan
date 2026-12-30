import { describe, expect, it } from '@jest/globals'

import { render, screen, waitFor } from '@testing-library/react'

import { AppLayout } from '@/components/layout/AppLayout'

declare const jest: typeof import('@jest/globals').jest

jest.mock('next/navigation', () => ({
  usePathname: () => '/dashboard',
  useRouter: () => ({ push: jest.fn(), replace: jest.fn(), prefetch: jest.fn() }),
}))

jest.mock('@/app-registry/AppProvider', () => ({
  useCurrentApp: () => ({
    apps: [{
      id: 'app-ruan-admin',
      appCode: 'ruan-admin',
      appName: 'Ruan 管理后台',
      icon: 'Settings',
      defaultPath: '/dashboard',
    }],
    currentApp: {
      id: 'app-ruan-admin',
      appCode: 'ruan-admin',
      appName: 'Ruan 管理后台',
      icon: 'Settings',
      defaultPath: '/dashboard',
    },
  }),
}))

jest.mock('@/hooks/useTabSync', () => ({ useTabSync: jest.fn() }))

jest.mock('@/hooks/useNavigationMenu', () => ({
  useNavigationMenu: () => ({
    data: [{
      id: 'menu-dashboard',
      menuName: '仪表盘',
      path: '/dashboard',
      icon: 'LayoutDashboard',
      children: [],
    }],
  }),
  getMenuBreadcrumb: () => [],
}))

jest.mock('@/stores/auth', () => ({
  useAuthStore: () => ({ user: { availableDepts: [] }, logout: jest.fn() }),
}))

jest.mock('@/components/layout/ProfileFooter', () => ({ ProfileFooter: () => null }))
jest.mock('@/components/TabBar', () => ({ TabBar: () => null }))
jest.mock('@/components/Breadcrumb', () => ({ Breadcrumb: () => null }))
jest.mock('@/modules/notification/NotificationBell', () => ({ NotificationBell: () => null }))
jest.mock('@/components/DeptSwitcher', () => ({ DeptSwitcher: () => null }))

describe('AppLayout 侧边栏', () => {
  it('应用切换器 header 后直接渲染菜单，不插入空白占位行', async () => {
    render(
      <AppLayout>
        <div>页面内容</div>
      </AppLayout>,
    )

    await waitFor(() => expect(screen.getByText('仪表盘')).toBeTruthy())

    const appName = screen.getByText('Ruan 管理后台')
    const appHeader = appName.closest('.h-14')
    const menuItem = screen.getByText('仪表盘')
    const menuNav = menuItem.closest('nav')

    expect(appHeader).not.toBeNull()
    expect(menuNav).not.toBeNull()
    expect(appHeader?.nextElementSibling?.contains(menuNav!)).toBe(true)
  })
})
