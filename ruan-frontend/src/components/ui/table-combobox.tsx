"use client"

import * as React from "react"
import { Check, ChevronsUpDown, X } from "lucide-react"

import { cn } from "@/lib/utils"
import { Button } from "@/components/ui/button"
import {
  Command,
  CommandEmpty,
  CommandGroup,
  CommandInput,
  CommandItem,
  CommandList,
} from "@/components/ui/command"
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from "@/components/ui/popover"
import { Badge } from "@/components/ui/badge"

export interface TableComboboxOption {
  tableName: string
  tableComment?: string
  tableType?: string
  schemaName?: string
}

interface TableComboboxProps {
  options: TableComboboxOption[]
  value?: string | null
  onValueChange?: (value: string | undefined) => void
  placeholder?: string
  searchPlaceholder?: string
  emptyText?: string
  className?: string
  disabled?: boolean
  allowClear?: boolean
}

export function TableCombobox({
  options,
  value,
  onValueChange,
  placeholder = "请选择表...",
  searchPlaceholder = "搜索表名...",
  emptyText = "未找到相关表",
  className,
  disabled = false,
  allowClear = false,
}: TableComboboxProps) {
  const [open, setOpen] = React.useState(false)

  const selectedOption = options.find((option) => option.tableName === value)

  const handleSelect = (selectedValue: string) => {
    const option = options.find((opt) => opt.tableName === selectedValue)
    if (option) {
      onValueChange?.(option.tableName)
      setOpen(false)
    }
  }

  const handleClear = (e: React.MouseEvent) => {
    e.preventDefault()
    e.stopPropagation()
    onValueChange?.(undefined)
  }

  const getTableTypeColor = React.useCallback((tableName: string) => {
    const name = tableName.toLowerCase()
    if (name.startsWith('sys_')) return 'bg-destructive/10 text-destructive'
    if (name.startsWith('dev_')) return 'bg-primary/10 text-primary'
    return 'bg-chart-2/10 text-chart-2'
  }, [])

  const getTableTypeLabel = React.useCallback((tableName: string) => {
    const name = tableName.toLowerCase()
    if (name.startsWith('sys_')) return '系统表'
    if (name.startsWith('dev_')) return '开发表'
    return '业务表'
  }, [])

  return (
    <Popover open={open} onOpenChange={setOpen}>
      <PopoverTrigger asChild>
        <Button
          variant="outline"
          role="combobox"
          aria-expanded={open}
          className={cn("w-full justify-between h-10", className)}
          disabled={disabled}
        >
          <span className="flex-1 text-left truncate">
            {selectedOption ? (
              <div className="flex items-center gap-2">
                <code className="text-sm font-mono bg-muted px-1 py-0.5">
                  {selectedOption.tableName}
                </code>
                <Badge
                  variant="secondary"
                  className={`${getTableTypeColor(selectedOption.tableName)} text-xs`}
                >
                  {getTableTypeLabel(selectedOption.tableName)}
                </Badge>
              </div>
            ) : (
              <span className="text-muted-foreground">{placeholder}</span>
            )}
          </span>
          <div className="flex items-center gap-1 ml-2">
            {allowClear && selectedOption && (
              <Button
                variant="ghost"
                size="sm"
                className="h-4 w-4 p-0 hover:bg-muted"
                onClick={handleClear}
                type="button"
              >
                <X className="h-3 w-3" />
              </Button>
            )}
            <ChevronsUpDown className="h-4 w-4 shrink-0 opacity-50" />
          </div>
        </Button>
      </PopoverTrigger>
      <PopoverContent className="w-[var(--radix-popover-trigger-width)] p-0" align="start">
        <Command>
          <CommandInput placeholder={searchPlaceholder} />
          <CommandList>
            <CommandEmpty>{emptyText}</CommandEmpty>
            <CommandGroup>
              {options.map((option) => (
                <CommandItem
                  key={option.tableName}
                  value={option.tableName}
                  onSelect={handleSelect}
                  className="flex items-center gap-2 py-3"
                >
                  <Check
                    className={cn(
                      "h-4 w-4 shrink-0",
                      value === option.tableName ? "opacity-100" : "opacity-0"
                    )}
                  />
                  <div className="flex items-center justify-between w-full min-w-0">
                    <div className="flex items-center gap-2 min-w-0 flex-1">
                      <code className="text-sm font-mono bg-muted px-2 py-1 shrink-0">
                        {option.tableName}
                      </code>
                      <Badge
                        variant="secondary"
                        className={`${getTableTypeColor(option.tableName)} text-xs shrink-0`}
                      >
                        {getTableTypeLabel(option.tableName)}
                      </Badge>
                    </div>
                    {option.tableComment && (
                      <span className="text-xs text-muted-foreground ml-2 truncate">
                        {option.tableComment}
                      </span>
                    )}
                  </div>
                </CommandItem>
              ))}
            </CommandGroup>
          </CommandList>
        </Command>
      </PopoverContent>
    </Popover>
  )
}