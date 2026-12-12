'use client'

import { useEffect, useId } from 'react'
import { Building2, Check, Loader2 } from 'lucide-react'
import { useQueryClient, type QueryClient } from '@tanstack/react-query'
import { toast } from 'sonner'

import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuLabel,
  DropdownMenuSeparator,
  DropdownMenuSub,
  DropdownMenuSubContent,
  DropdownMenuSubTrigger,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'
import { Button } from '@/components/ui/button'
import { applyAuthStorageChange, useAuthStore } from '@/stores/auth'
import { redirectToLogin } from '@/utils/auth-utils'
import type { DeptScopeOption, LoginAccount } from '@/types/auth'

/** 切部门时保留的静态数据 queryKey 前缀（导航菜单/字典不随部门变化） */
const PRESERVED_QUERY_PREFIXES = new Set([
  'navigation-menu',
  'sysDict',
  'sysDictData',
  'dictData',
  'sysMenu',
])

/** 纯函数：判断某个 queryKey 是否需要在切部门后失效（便于单测） */
export function shouldInvalidateQuery(queryKey: unknown): boolean {
  const first = Array.isArray(queryKey) ? queryKey[0] : queryKey
  return !PRESERVED_QUERY_PREFIXES.has(String(first))
}

/** 失效部门相关的业务查询，保留导航菜单/字典缓存，避免整体 loading 抖动 */
export function invalidateDeptScopedQueries(queryClient: QueryClient) {
  return queryClient.invalidateQueries({
    predicate: (query) => shouldInvalidateQuery(query.queryKey),
  })
}

/** 解析当前部门：优先后端 current 标记，其次按 currentDeptId 匹配 */
export function resolveCurrentDept(
  depts: DeptScopeOption[],
  currentDeptId?: string
): DeptScopeOption | undefined {
  return depts.find((d) => d.current) ?? depts.find((d) => d.deptId === currentDeptId)
}

interface DeptSwitcherProps {
  /** chip: 顶部栏独立入口；submenu: 嵌入用户下拉菜单的子菜单 */
  variant?: 'chip' | 'submenu'
}

/** 已挂载实例 -> QueryClient；多窗口监听只挂一次，按实例卸载，避免共享 QueryClient 时被提前摘掉 */
const activeQueryClients = new Map<string, QueryClient>()
let detachStorageListener: (() => void) | null = null

/**
 * 会话级部门切换器。
 *
 * 切部门后核心动作是失效部门相关的 Query 缓存——否则 TanStack Query 的
 * staleTime 会让用户继续看到上一个部门的数据。
 */
export function DeptSwitcher({ variant = 'chip' }: DeptSwitcherProps) {
  const queryClient = useQueryClient()
  const instanceId = useId()
  // 细粒度订阅，避免无关 store 字段变化导致重渲染
  const user = useAuthStore((s) => s.user)
  const switchDept = useAuthStore((s) => s.switchDept)
  // busy 状态由 store 单一来源提供，两个实例共享，避免各自维护一份导致状态不一致
  const switchingDeptId = useAuthStore((s) => s.switchingDeptId)
  const switching = switchingDeptId !== null

  const depts: DeptScopeOption[] = user?.availableDepts ?? []
  const current = resolveCurrentDept(depts, user?.currentDeptId)
  const currentLabel = current?.deptName ?? user?.deptName ?? '切换部门'

  // 多窗口一致性：监听 zustand persist 的唯一会话源 auth-storage。
  // 其他标签页切部门/登录后同步本窗口并重新取数；其他标签页登出则同步登出。
  // applyAuthStorageChange 会抑制 persist 回写，避免事件自激/级联。
  useEffect(() => {
    activeQueryClients.set(instanceId, queryClient)
    if (!detachStorageListener) {
      const onStorage = (e: StorageEvent) => {
        if (e.key !== 'auth-storage') return
        const accepted = applyAuthStorageChange(e.newValue)
        if (!accepted) return
        if (!useAuthStore.getState().isAuthenticated) {
          toast.info('账户已在其他窗口退出登录')
          redirectToLogin()
          return
        }
        // 两个实例可能共用同一个 QueryClient（Providers 单例），去重后每个 client 只失效一次
        new Set(activeQueryClients.values()).forEach((client) => {
          void invalidateDeptScopedQueries(client)
        })
      }
      window.addEventListener('storage', onStorage)
      detachStorageListener = () => {
        window.removeEventListener('storage', onStorage)
        detachStorageListener = null
      }
    }
    return () => {
      activeQueryClients.delete(instanceId)
      // 仅当最后一个实例卸载时才摘监听；按实例 ID 判断可避免共享 QueryClient 时被提前摘掉
      if (activeQueryClients.size === 0 && detachStorageListener) {
        detachStorageListener()
      }
    }
  }, [queryClient, instanceId])

  const handleSwitch = async (dept: DeptScopeOption) => {
    if (switching || dept.deptId === current?.deptId) return
    try {
      // beginSwitch / endSwitch 在 store 的 switchDept 内完成，两个实例共享 busy 状态
      const account = await switchDept(dept.deptId)
      // 已有更新的切换请求或会话已登出：丢弃过期响应，不刷新缓存、不提示成功
      if (!account || !useAuthStore.getState().isAuthenticated) return
      await invalidateDeptScopedQueries(queryClient)
      toast.success(`已切换到「${dept.deptName ?? '该部门'}」，数据权限已更新`)
    } catch (error: unknown) {
      const message = error instanceof Error ? error.message : '切换部门失败'
      toast.error(message)
    }
  }

  // 单部门 / 无列表：不展示切换入口
  if (depts.length <= 1) return null

  const items = (
    <>
      <DropdownMenuLabel>切换当前部门</DropdownMenuLabel>
      <DropdownMenuLabel className="text-xs font-normal text-muted-foreground">
        当前：{currentLabel}
      </DropdownMenuLabel>
      <DropdownMenuSeparator />
      {depts.map((dept) => (
        <DropdownMenuItem
          key={dept.deptId}
          onSelect={() => void handleSwitch(dept)}
        >
          <div className="flex flex-col flex-1 min-w-0">
            <span className="truncate">{dept.deptName ?? '未命名部门'}</span>
            {dept.positionName && (
              <span className="text-xs text-muted-foreground truncate">
                {dept.positionName}
              </span>
            )}
          </div>
          {dept.deptId === current?.deptId && (
            <Check className="h-4 w-4 ml-2 shrink-0" />
          )}
        </DropdownMenuItem>
      ))}
    </>
  )

  if (variant === 'submenu') {
    return (
      <DropdownMenuSub>
        <DropdownMenuSubTrigger>
          {switching ? (
            <Loader2 className="h-4 w-4 animate-spin" />
          ) : (
            <Building2 className="h-4 w-4" />
          )}
          <span>当前部门：{currentLabel}</span>
        </DropdownMenuSubTrigger>
        <DropdownMenuSubContent className="w-56">
          {items}
        </DropdownMenuSubContent>
      </DropdownMenuSub>
    )
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button
          variant="ghost"
          size="sm"
          className="flex items-center space-x-1 max-w-48"
          disabled={switching}
        >
          {switching ? (
            <Loader2 className="h-4 w-4 animate-spin" />
          ) : (
            <Building2 className="h-4 w-4" />
          )}
          <span className="hidden sm:inline-block truncate">{currentLabel}</span>
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-56">
        {items}
      </DropdownMenuContent>
    </DropdownMenu>
  )
}
