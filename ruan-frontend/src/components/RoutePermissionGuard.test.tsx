import { afterEach, beforeEach, describe, expect, it, jest } from '@jest/globals'
import { render, screen } from '@testing-library/react'

import {
  ROUTE_PERMISSIONS,
  RoutePermissionGuard,
  type RoutePermissionRule,
} from '@/components/RoutePermissionGuard'
import { useAuthStore } from '@/stores/auth'
import type { LoginAccount } from '@/types/auth'

// jest.setup.js 已 mock next/navigation 且 usePathname 固定返回 '/'；
// 用 requireMock 取到真实 mock 模块对象（import * as 会生成副本，spy 不到组件），
// 再 spyOn 覆盖其实现，让每条规则都能按 prefix 构造 pathname
let mockPathname = '/'
const navigationModule = jest.requireMock<typeof import('next/navigation')>(
  'next/navigation'
)

const makeUser = (
  permissions: string[],
  roles: string[] = ['user']
): LoginAccount => ({
  id: 'u-1',
  loginName: 'zhangsan',
  nickname: '张三',
  email: 'zhangsan@example.com',
  permissions,
  roles,
})

const setUser = (permissions: string[], roles?: string[]) => {
  useAuthStore.setState({ user: makeUser(permissions, roles) })
}

const renderGuard = (pathname: string) => {
  mockPathname = pathname
  return render(
    <RoutePermissionGuard>
      <div data-testid="route-children">受保护页面内容</div>
    </RoutePermissionGuard>
  )
}

describe('RoutePermissionGuard 路由权限映射', () => {
  beforeEach(() => {
    mockPathname = '/'
    jest
      .spyOn(navigationModule, 'usePathname')
      .mockImplementation(() => mockPathname)
    useAuthStore.setState({ user: null })
  })

  afterEach(() => {
    jest.restoreAllMocks()
  })

  // 表驱动：对 ROUTE_PERMISSIONS 每条规则构造其 prefix 作为 pathname
  describe.each(ROUTE_PERMISSIONS)('路由 $prefix', (rule: RoutePermissionRule) => {
    if (rule.authenticatedOnly) {
      it('已登录用户即使无权限码也放行', () => {
        setUser([])
        renderGuard(rule.prefix)
        expect(screen.getByTestId('route-children')).not.toBeNull()
        expect(screen.queryByRole('alert')).toBeNull()
      })

      it('未登录时不放行', () => {
        useAuthStore.setState({ user: null })
        renderGuard(rule.prefix)
        expect(screen.queryByTestId('route-children')).toBeNull()
        expect(screen.getByText('未授权访问')).not.toBeNull()
      })
    } else if (rule.superAdminOnly) {
      it('普通用户即使持有其它权限码也不放行', () => {
        setUser(['system:config:view', 'file:my:view'])
        renderGuard(rule.prefix)
        expect(screen.queryByTestId('route-children')).toBeNull()
        expect(screen.getByText('未授权访问')).not.toBeNull()
      })
    } else {
      it('无权限时不渲染 children 并显示提示', () => {
        setUser([])
        renderGuard(rule.prefix)
        expect(screen.queryByTestId('route-children')).toBeNull()
        expect(screen.getByText('未授权访问')).not.toBeNull()
      })

      it('持有所需权限码时渲染 children', () => {
        setUser(rule.codes)
        renderGuard(rule.prefix)
        expect(screen.getByTestId('route-children')).not.toBeNull()
        expect(screen.queryByRole('alert')).toBeNull()
      })
    }

    it('超管放行', () => {
      setUser([], ['admin'])
      renderGuard(rule.prefix)
      expect(screen.getByTestId('route-children')).not.toBeNull()
      expect(screen.queryByRole('alert')).toBeNull()
    })
  })

  describe('关键路由回归', () => {
    it('/file/config 需要 file:config:view，仅有 file:my:view 不能越权进入', () => {
      setUser(['file:my:view'])
      renderGuard('/file/config')
      expect(screen.queryByTestId('route-children')).toBeNull()
      expect(screen.getByText('未授权访问')).not.toBeNull()
    })

    it('/file/config 持有 file:config:view 时放行', () => {
      setUser(['file:config:view'])
      renderGuard('/file/config')
      expect(screen.getByTestId('route-children')).not.toBeNull()
    })

    it('/system/sysDict/data 需要 system:dictData:view，仅有父级 system:dict:view 不能越权进入', () => {
      setUser(['system:dict:view'])
      renderGuard('/system/sysDict/data')
      expect(screen.queryByTestId('route-children')).toBeNull()
      expect(screen.getByText('未授权访问')).not.toBeNull()
    })

    it('/system/sysDict/data 持有 system:dictData:view 时放行', () => {
      setUser(['system:dictData:view'])
      renderGuard('/system/sysDict/data')
      expect(screen.getByTestId('route-children')).not.toBeNull()
    })

    it('/job/runtime-log 仅超管可见，持有 logView 的普通用户不能进入', () => {
      setUser(['job:jobLog:logView'])
      renderGuard('/job/runtime-log')
      expect(screen.queryByTestId('route-children')).toBeNull()
      expect(screen.getByText('未授权访问')).not.toBeNull()
    })

    it('/test 诊断页仅超管可见', () => {
      setUser(['system:config:view', 'file:my:view'])
      renderGuard('/test/icon-picker')
      expect(screen.queryByTestId('route-children')).toBeNull()
      expect(screen.getByText('未授权访问')).not.toBeNull()
    })

    it('/dashboard 需要 dashboard:view，未分配仪表盘菜单的用户不能进入', () => {
      setUser([])
      renderGuard('/dashboard')
      expect(screen.queryByTestId('route-children')).toBeNull()
      expect(screen.getByText('未授权访问')).not.toBeNull()
    })

    it('/dashboard 持有 dashboard:view 时放行', () => {
      setUser(['dashboard:view'])
      renderGuard('/dashboard')
      expect(screen.getByTestId('route-children')).not.toBeNull()
      expect(screen.queryByRole('alert')).toBeNull()
    })

    it('/system/app 需要 system:app:view', () => {
      setUser(['system:menu:view'])
      renderGuard('/system/app')
      expect(screen.queryByTestId('route-children')).toBeNull()
      expect(screen.getByText('未授权访问')).not.toBeNull()
    })

    it('未匹配任何规则的路径默认拒绝（超管也不例外）', () => {
      setUser([], ['admin'])
      renderGuard('/unknown/path')
      expect(screen.queryByTestId('route-children')).toBeNull()
      expect(screen.getByText('未授权访问')).not.toBeNull()
    })
  })
})
