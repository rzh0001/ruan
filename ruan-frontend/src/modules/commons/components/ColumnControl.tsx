'use client'

import { Settings, Eye, EyeOff, Check } from 'lucide-react'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
  DropdownMenuSeparator,
  DropdownMenuLabel,
} from '@/components/ui/dropdown-menu'

export interface ColumnConfig {
  key: string
  label: string
  visible: boolean
}

interface ColumnControlProps {
  columns: ColumnConfig[]
  onColumnChange: (columns: ColumnConfig[]) => void
}

export function ColumnControl({ columns, onColumnChange }: ColumnControlProps) {
  const handleToggleColumn = (key: string) => {
    const updatedColumns = columns.map(col => 
      col.key === key ? { ...col, visible: !col.visible } : col
    )
    onColumnChange(updatedColumns)
  }

  const handleShowAll = () => {
    const updatedColumns = columns.map(col => ({ ...col, visible: true }))
    onColumnChange(updatedColumns)
  }

  const handleHideAll = () => {
    const updatedColumns = columns.map(col => ({ ...col, visible: false }))
    onColumnChange(updatedColumns)
  }

  return (
    <DropdownMenu>
      <DropdownMenuTrigger asChild>
        <Button variant="outline" size="sm">
          <Settings className="h-4 w-4 mr-2" />
          列设置
        </Button>
      </DropdownMenuTrigger>
      <DropdownMenuContent align="end" className="w-48">
        <DropdownMenuLabel>显示列</DropdownMenuLabel>
        <DropdownMenuSeparator />
        
        <DropdownMenuItem 
          onClick={(e) => {
            e.preventDefault()
            handleShowAll()
          }}
          className="cursor-pointer"
        >
          <Eye className="h-4 w-4 mr-2" />
          全选
        </DropdownMenuItem>
        
        <DropdownMenuItem 
          onClick={(e) => {
            e.preventDefault()
            handleHideAll()
          }}
          className="cursor-pointer"
        >
          <EyeOff className="h-4 w-4 mr-2" />
          全不选
        </DropdownMenuItem>
        
        <DropdownMenuSeparator />
        
        {columns.map((column) => (
          <DropdownMenuItem 
            key={column.key}
            onClick={(e) => {
              e.preventDefault()
              handleToggleColumn(column.key)
            }}
            className="cursor-pointer"
          >
            <div className="flex items-center w-full">
              <div className="w-4 h-4 mr-2 flex items-center justify-center">
                {column.visible && (
                  <Check className="h-4 w-4 text-blue-600" />
                )}
              </div>
              {column.label}
            </div>
          </DropdownMenuItem>
        ))}
      </DropdownMenuContent>
    </DropdownMenu>
  )
}