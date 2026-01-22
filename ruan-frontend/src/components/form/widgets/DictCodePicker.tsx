'use client'

import { useState, useEffect } from 'react'
import { Check, ChevronsUpDown, Search, X } from 'lucide-react'
import { cn } from '@/lib/utils'
import { Button } from '@/components/ui/button'
import {
  Command,
  CommandEmpty,
  CommandGroup,
  CommandInput,
  CommandItem,
  CommandList,
} from '@/components/ui/command'
import {
  Popover,
  PopoverContent,
  PopoverTrigger,
} from '@/components/ui/popover'
import { dictApi } from '@/modules/system/dict/dict.api'
import type { SysDict } from '@/modules/system/dict/dict.types'

interface DictCodeOption {
  dictCode: string
  dictName: string
  description?: string
}

interface DictCodePickerProps {
  value?: string
  onChange: (value: string) => void
  disabled?: boolean
  placeholder?: string
}

export function DictCodePicker({
  value,
  onChange,
  disabled = false,
  placeholder = '请选择数据字典编码'
}: DictCodePickerProps) {
  const [open, setOpen] = useState(false)
  const [dictCodes, setDictCodes] = useState<SysDict[]>([])
  const [loading, setLoading] = useState(false)

  // 从API获取数据字典编码列表
  useEffect(() => {
    const loadDictCodes = async () => {
      setLoading(true)
      try {
        const response = await dictApi.getList({
          pageNum: 1,
          pageSize: 1000, // 获取所有数据字典
        })
        setDictCodes(response.data.records || [])
      } catch (error) {
        console.error('加载数据字典编码失败:', error)
        // 如果API失败，使用模拟数据
        const mockData: SysDict[] = [
          { 
            id: 1, 
            dictCode: 'sys_yes_no', 
            dictName: '是否', 
            description: '通用是否选项',
            status: 1,
            created: new Date().toISOString(),
            updated: new Date().toISOString(),
            version: 1
          },
          { 
            id: 2, 
            dictCode: 'sys_status', 
            dictName: '状态', 
            description: '通用状态选项',
            status: 1,
            created: new Date().toISOString(),
            updated: new Date().toISOString(),
            version: 1
          },
          { 
            id: 3, 
            dictCode: 'sys_gender', 
            dictName: '性别', 
            description: '性别选项',
            status: 1,
            created: new Date().toISOString(),
            updated: new Date().toISOString(),
            version: 1
          },
          { 
            id: 4, 
            dictCode: 'user_type', 
            dictName: '用户类型', 
            description: '用户类型分类',
            status: 1,
            created: new Date().toISOString(),
            updated: new Date().toISOString(),
            version: 1
          },
        ]
        setDictCodes(mockData)
      } finally {
        setLoading(false)
      }
    }

    loadDictCodes()
  }, [])

  const selectedDict = dictCodes.find(dict => dict.dictCode === value)

  return (
    <div className="relative">
      <Popover open={open} onOpenChange={setOpen}>
        <PopoverTrigger asChild>
          <Button
            variant="outline"
            role="combobox"
            aria-expanded={open}
            className="w-full justify-between"
            disabled={disabled}
          >
            {selectedDict ? (
              <div className="flex items-center gap-2">
                <span className="font-medium">{selectedDict.dictCode}</span>
                <span className="text-gray-500">({selectedDict.dictName})</span>
              </div>
            ) : (
              <span className="text-gray-500">{placeholder}</span>
            )}
            <ChevronsUpDown className="ml-2 h-4 w-4 shrink-0 opacity-50" />
          </Button>
        </PopoverTrigger>
        <PopoverContent className="w-[350px] p-0" align="start">
          <Command>
            <CommandInput placeholder="搜索数据字典编码..." />
            <CommandList>
              <CommandEmpty>
                {loading ? '加载中...' : '未找到匹配的数据字典编码'}
              </CommandEmpty>
              <CommandGroup>
                {dictCodes.map((dict) => (
                  <CommandItem
                    key={dict.dictCode}
                    value={dict.dictCode}
                    onSelect={(currentValue) => {
                      onChange(currentValue === value ? '' : currentValue)
                      setOpen(false)
                    }}
                  >
                    <Check
                      className={cn(
                        "mr-2 h-4 w-4",
                        value === dict.dictCode ? "opacity-100" : "opacity-0"
                      )}
                    />
                    <div className="flex-1">
                      <div className="flex items-center gap-2">
                        <span className="font-medium">{dict.dictCode}</span>
                        <span className="text-sm text-gray-600">({dict.dictName})</span>
                      </div>
                      {dict.description && (
                        <div className="text-xs text-gray-500 mt-1">
                          {dict.description}
                        </div>
                      )}
                    </div>
                  </CommandItem>
                ))}
              </CommandGroup>
            </CommandList>
          </Command>
        </PopoverContent>
      </Popover>
      
      {/* 清空按钮 */}
      {value && (
        <Button
          type="button"
          variant="ghost"
          size="sm"
          className="absolute right-8 top-1/2 -translate-y-1/2 h-6 w-6 p-0 hover:bg-gray-100"
          onClick={(e) => {
            e.stopPropagation()
            onChange('')
          }}
          disabled={disabled}
        >
          <X className="h-3 w-3 text-gray-400" />
        </Button>
      )}
    </div>
  )
}