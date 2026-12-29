'use client'

import { ReactNode } from 'react'
import { MoreHorizontal, Edit, Trash2, Eye } from 'lucide-react'
import { Button } from '@/components/ui/button'
import { usePermission } from '@/hooks/usePermission'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuSeparator,
  DropdownMenuTrigger,
} from '@/components/ui/dropdown-menu'

/**
 * 通用操作下拉菜单组件
 * 
 * 封装常见的行操作：
 * - 查看详情
 * - 编辑
 * - 删除
 * - 自定义操作
 *
 * 默认操作项权限码缺省时不渲染（fail-closed），避免未来调用点漏传导致越权显示。
 */

export interface ActionMenuItem {
  key: string
  label: string
  icon?: ReactNode
  onClick: () => void
  danger?: boolean
  disabled?: boolean
  hidden?: boolean
}

export interface ActionMenuProps<T> {
  record: T
  onView?: (record: T) => void
  onEdit?: (record: T) => void
  onDelete?: (record: T) => void
  customActions?: ActionMenuItem[]
  showView?: boolean
  showEdit?: boolean
  showDelete?: boolean
  /** 查看权限码，如 system:account:view */
  viewPermission?: string
  /** 编辑权限码，如 system:account:update */
  editPermission?: string
  /** 删除权限码，如 system:account:delete */
  deletePermission?: string
}

/**
 * 把一份操作配置解析为当前用户可见的操作项（含权限判断、fail-closed）。
 * 列表行的下拉菜单与详情页的按钮组共用这份逻辑，保证两处操作定义一致：
 * 页面只需维护一份配置，新增/自定义操作时两处同步生效。
 */
export function resolveActionItems<T>(
  props: ActionMenuProps<T>,
  hasPermission: (code: string) => boolean,
): ActionMenuItem[] {
  const {
    record,
    onView,
    onEdit,
    onDelete,
    customActions = [],
    showView = true,
    showEdit = true,
    showDelete = true,
    viewPermission,
    editPermission,
    deletePermission,
  } = props

  const defaultActions: ActionMenuItem[] = []

  // fail-closed：权限码缺省（空字符串）时 hasPermission 返回 false，不渲染对应操作项
  const canView = showView && hasPermission(viewPermission ?? '')
  const canEdit = showEdit && hasPermission(editPermission ?? '')
  const canDelete = showDelete && hasPermission(deletePermission ?? '')

  if (canView && onView) {
    defaultActions.push({
      key: 'view',
      label: '查看详情',
      icon: <Eye className="h-4 w-4" />,
      onClick: () => onView(record),
    })
  }

  if (canEdit && onEdit) {
    defaultActions.push({
      key: 'edit',
      label: '编辑',
      icon: <Edit className="h-4 w-4" />,
      onClick: () => onEdit(record),
    })
  }

  if (canDelete && onDelete) {
    defaultActions.push({
      key: 'delete',
      label: '删除',
      icon: <Trash2 className="h-4 w-4" />,
      onClick: () => onDelete(record),
      danger: true,
    })
  }

  return [...defaultActions, ...customActions].filter((action) => !action.hidden)
}

export function ActionMenu<T>({
  record,
  onView,
  onEdit,
  onDelete,
  customActions = [],
  showView = true,
  showEdit = true,
  showDelete = true,
  viewPermission,
  editPermission,
  deletePermission,
}: ActionMenuProps<T>) {
  const { hasPermission } = usePermission()

  const allActions = resolveActionItems(
    {
      record,
      onView,
      onEdit,
      onDelete,
      customActions,
      showView,
      showEdit,
      showDelete,
      viewPermission,
      editPermission,
      deletePermission,
    },
    hasPermission,
  )
  
  if (allActions.length === 0) {
    return null
  }
  
  // 找到分隔符位置（危险操作前）
  const dangerIndex = allActions.findIndex(action => action.danger)
  const needSeparator = dangerIndex > 0
  
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" className="h-7 w-7 p-0" aria-label="更多操作">
          <MoreHorizontal className="h-4 w-4" />
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end">
        {allActions.map((action, index) => {
          // 在危险操作前添加分隔符
          const showSeparatorBefore = needSeparator && index === dangerIndex
          
          return (
            <div key={action.key}>
              {showSeparatorBefore && <DropdownMenuSeparator />}
              <DropdownMenuItem
                onClick={action.onClick}
                disabled={action.disabled}
                className={action.danger ? 'text-red-600 focus:text-red-600' : ''}
              >
                {action.icon}
                {action.label}
              </DropdownMenuItem>
            </div>
          )
        })}
      </DropdownMenuContent>
    </DropdownMenu>
  )
}

/**
 * 快速创建操作菜单的辅助函数
 */
export function createActionMenu<T>(config: {
  onView?: (record: T) => void
  onEdit?: (record: T) => void
  onDelete?: (record: T) => void
  customActions?: Array<Omit<ActionMenuItem, 'onClick'> & { onClick: (record: T) => void }>
}) {
  return function ActionMenuComponent({ record }: { record: T }) {
    const customActions = config.customActions?.map(action => ({
      ...action,
      onClick: () => action.onClick(record),
    })) || []
    
    return (
      <ActionMenu
        record={record}
        onView={config.onView}
        onEdit={config.onEdit}
        onDelete={config.onDelete}
        customActions={customActions}
      />
    )
  }
}
