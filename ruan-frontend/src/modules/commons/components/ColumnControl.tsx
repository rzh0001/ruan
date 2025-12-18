'use client'

import { useState } from 'react'
import { Settings, Eye, EyeOff } from 'lucide-react'
import { Button } from '@/components/ui/button'
import {
  DropdownMenu,
  DropdownMenuContent,
  DropdownMenuItem,
  DropdownMenuTrigger,
  DropdownMenuSeparator,
  DropdownMenuLabel,
} from '@/components/ui/dropdown-menu'
import { Checkbox } from '@/components/ui/checkbox'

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
        
        <div className="flex items-center justify-between px-2 py-1">
          <Button 
            variant="ghost" 
            size="sm" 
            onClick={handleShowAll}
            className="h-6 px-2 text-xs"
          >
            <Eye className="h-3 w-3 mr-1" />
            全选
          </Button>
          <Button 
            variant="ghost" 
            size="sm" 
            onClick={handleHideAll}
            className="h-6 px-2 text-xs"
          >
            <EyeOff className="h-3 w-3 mr-1" />
            全不选
          </Button>
        </div>
        
        <DropdownMenuSeparator />
        
        {columns.map((column) => (
          <DropdownMenuItem 
            key={column.key}
            className="flex items-center space-x-2 cursor-pointer"
            onClick={() => handleToggleColumn(column.key)}
          >
            <Checkbox 
              checked={column.visible}
              onChange={() => handleToggleColumn(column.key)}
            />
            <span className="flex-1">{column.label}</span>
          </DropdownMenuItem>
        ))}
      </DropdownMenuContent>
    </DropdownMenu>
  )
}