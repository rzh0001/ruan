'use client'

import { ReactNode } from 'react'
import { MoreHorizontal, Edit, Trash2, Eye } from 'lucide-react'
import { Button } from '@/components/ui/button'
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

interface ActionMenuProps<T> {
  record: T
  onView?: (record: T) => void
  onEdit?: (record: T) => void
  onDelete?: (record: T) => void
  customActions?: ActionMenuItem[]
  showView?: boolean
  showEdit?: boolean
  showDelete?: boolean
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
}: ActionMenuProps<T>) {
  // 构建默认操作项
  const defaultActions: ActionMenuItem[] = []
  
  if (showView && onView) {
    defaultActions.push({
      key: 'view',
      label: '查看详情',
      icon: <Eye className="mr-2 h-4 w-4" />,
      onClick: () => onView(record),
    })
  }
  
  if (showEdit && onEdit) {
    defaultActions.push({
      key: 'edit',
      label: '编辑',
      icon: <Edit className="mr-2 h-4 w-4" />,
      onClick: () => onEdit(record),
    })
  }
  
  if (showDelete && onDelete) {
    defaultActions.push({
      key: 'delete',
      label: '删除',
      icon: <Trash2 className="mr-2 h-4 w-4" />,
      onClick: () => onDelete(record),
      danger: true,
    })
  }
  
  // 合并所有操作项
  const allActions = [...defaultActions, ...customActions].filter(action => !action.hidden)
  
  if (allActions.length === 0) {
    return null
  }
  
  // 找到分隔符位置（危险操作前）
  const dangerIndex = allActions.findIndex(action => action.danger)
  const needSeparator = dangerIndex > 0
  
  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button variant="ghost" className="h-8 w-8 p-0">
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