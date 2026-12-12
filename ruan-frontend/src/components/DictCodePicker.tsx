'use client'

import { useState, useEffect } from 'react'
import { Check, ChevronsUpDown, X, Plus, ExternalLink } from 'lucide-react'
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
import {
  Dialog,
  DialogContent,
  DialogHeader,
  DialogTitle,
} from '@/components/ui/dialog'
import {
  AlertDialog,
  AlertDialogContent,
  AlertDialogHeader,
  AlertDialogTitle,
  AlertDialogDescription,
  AlertDialogFooter,
  AlertDialogCancel,
  AlertDialogAction,
} from '@/components/ui/alert-dialog'
import { sysDictApi } from '@/modules/system/sysDict/sysDict.data'
import { SysDictForm } from '@/modules/system/sysDict/SysDictListPanel'
import { toast } from 'sonner'
import type { SysDict, SysDictCreateDto } from '@/modules/system/sysDict/sysDict.data'

interface DictCodePickerProps {
  value?: string
  onChange: (value: string) => void
  disabled?: boolean
  placeholder?: string
  /** 表名，用于快速添加字典时生成字典编码 */
  tableName?: string
  /** 字段名，用于快速添加字典时生成字典编码 */
  fieldName?: string
  /** 字段显示名称，用于快速添加字典时生成字典名称 */
  fieldLabel?: string
}

export function DictCodePicker({
  value,
  onChange,
  disabled = false,
  placeholder = '请选择数据字典编码',
  tableName,
  fieldName,
  fieldLabel
}: DictCodePickerProps) {
  const [open, setOpen] = useState(false)
  const [dictCodes, setDictCodes] = useState<SysDict[]>([])
  const [loading, setLoading] = useState(false)
  const [showAddDialog, setShowAddDialog] = useState(false)
  const [showConfirmDialog, setShowConfirmDialog] = useState(false)
  const [addLoading, setAddLoading] = useState(false)

  // 生成建议的字典编码和名称
  const generateDictInfo = () => {
    if (!tableName || !fieldName) {
      return {
        dictCode: '',
        dictName: ''
      }
    }
    
    // 生成字典编码：表名_字段名
    const dictCode = `${tableName}_${fieldName}`
    
    // 优先使用字段显示名称，如果没有则使用字段名映射
    let dictName = fieldLabel || ''
    
    // 如果没有字段显示名称，则使用字段名映射
    if (!dictName) {
      const fieldNameMap: Record<string, string> = {
        'status': '状态',
        'type': '类型',
        'level': '级别',
        'category': '分类',
        'priority': '优先级',
        'gender': '性别',
        'role': '角色',
        'permission': '权限',
        'grade': '等级',
        'rank': '排名',
        'mode': '模式',
        'method': '方式',
        'format': '格式',
        'unit': '单位',
        'currency': '货币',
        'language': '语言',
        'region': '地区',
        'country': '国家',
        'province': '省份',
        'city': '城市',
        'district': '区县'
      }
      
      dictName = fieldNameMap[fieldName] || fieldName
    }
    
    return {
      dictCode,
      dictName
    }
  }

  // 从API获取数据字典编码列表
  const loadDictCodes = async () => {
    setLoading(true)
    try {
      const { data } = await sysDictApi.getList({
        pageNum: 1,
        pageSize: 1000, // 获取所有数据字典
      })
      setDictCodes(data.records || [])
    } catch (error) {
      console.error('加载数据字典编码失败:', error)
      // 如果API失败，使用模拟数据
      const mockData: SysDict[] = [
        {
          id: '1',
          dictCode: 'sys_yes_no',
          dictName: '是否', 
          description: '通用是否选项',
          created: new Date().toISOString(),
          updated: new Date().toISOString(),
          version: 1
        },
        {
          id: '2',
          dictCode: 'sys_status',
          dictName: '状态', 
          description: '通用状态选项',
          created: new Date().toISOString(),
          updated: new Date().toISOString(),
          version: 1
        },
        {
          id: '3',
          dictCode: 'sys_gender',
          dictName: '性别', 
          description: '性别选项',
          created: new Date().toISOString(),
          updated: new Date().toISOString(),
          version: 1
        },
        {
          id: '4',
          dictCode: 'user_type',
          dictName: '用户类型', 
          description: '用户类型分类',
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

  useEffect(() => {
    // 挂载时拉取外部字典数据：加载态由异步请求驱动，这里必须发起一次同步初始化调用，
    // 属于 effect 与外部系统同步的合法场景，故局部关闭该规则。
    // eslint-disable-next-line react-hooks/set-state-in-effect
    loadDictCodes()
  }, [])

  const selectedDict = dictCodes.find(dict => dict.dictCode === value)
  const { dictCode: suggestedCode, dictName: suggestedName } = generateDictInfo()

  // 处理快速添加字典
  const handleQuickAdd = () => {
    if (!tableName || !fieldName) {
      toast.error('无法生成字典编码，缺少表名或字段名信息')
      return
    }
    setShowConfirmDialog(true)
  }

  // 确认添加字典
  const handleConfirmAdd = () => {
    setShowConfirmDialog(false)
    setShowAddDialog(true)
  }

  // 提交新字典
  const handleSubmitDict = async (data: SysDictCreateDto) => {
    setAddLoading(true)
    try {
      await sysDictApi.create(data)
      toast.success('字典创建成功')
      
      // 刷新字典列表
      await loadDictCodes()
      
      // 自动选中新创建的字典
      onChange(data.dictCode)
      
      setShowAddDialog(false)
    } catch (error) {
      console.error('创建字典失败:', error)
      toast.error('创建字典失败')
    } finally {
      setAddLoading(false)
    }
  }

  // 跳转到字典维护页面
  const handleGoToDict = () => {
    if (!value) return
    
    // 在新页面中打开字典数据管理页面，并传递字典编码参数
    const url = `/system/sysDictData?dictCode=${encodeURIComponent(value)}`
    window.open(url, '_blank')
  }

  return (
    <>
      <div className="relative flex items-center gap-2 group">
        <div className="flex-1 relative">
          <Popover open={open} onOpenChange={setOpen}>
            <PopoverTrigger asChild>
              <Button
                variant="outline"
                role="combobox"
                aria-expanded={open}
                className="w-full justify-between group"
                disabled={disabled}
              >
                {selectedDict ? (
                  <div className="flex items-center gap-2">
                    <span className="font-medium">{selectedDict.dictCode}</span>
                    <span className="text-muted-foreground">({selectedDict.dictName})</span>
                  </div>
                ) : (
                  <span className="text-muted-foreground">{placeholder}</span>
                )}
                {/* 自定义右侧图标区域 */}
                <div className="flex items-center">
                  {/* 清空按钮 - 平时隐藏，鼠标悬停显示 */}
                  {value && (
                    <div
                      className="h-4 w-4 p-0 hover:bg-muted opacity-0 group-hover:opacity-100 transition-opacity duration-200 mr-1 cursor-pointer flex items-center justify-center"
                      onClick={(e) => {
                        e.stopPropagation()
                        onChange('')
                      }}
                    >
                      <X className="h-3 w-3 text-muted-foreground/60 hover:text-muted-foreground" />
                    </div>
                  )}
                  {/* 下拉箭头 - 始终显示 */}
                  <ChevronsUpDown className="h-4 w-4 shrink-0 opacity-50" />
                </div>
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
                            "h-4 w-4",
                            value === dict.dictCode ? "opacity-100" : "opacity-0"
                          )}
                        />
                        <div className="flex-1">
                          <div className="flex items-center gap-2">
                            <span className="font-medium">{dict.dictCode}</span>
                            <span className="text-sm text-muted-foreground">({dict.dictName})</span>
                          </div>
                          {dict.description && (
                            <div className="text-xs text-muted-foreground mt-1">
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
        </div>
        
        {/* 快速添加字典按钮 */}
        {tableName && fieldName && (
          <Button
            type="button"
            variant="outline"
            size="sm"
            className="shrink-0"
            onClick={handleQuickAdd}
            disabled={disabled}
            title={`快速添加 ${suggestedCode} 字典`}
          >
            <Plus className="h-4 w-4" />
          </Button>
        )}
        
        {/* 跳转到字典维护页面按钮 */}
        {value && (
          <Button
            type="button"
            variant="outline"
            size="sm"
            className="shrink-0"
            onClick={handleGoToDict}
            disabled={disabled}
            title={`维护 ${value} 字典数据`}
          >
            <ExternalLink className="h-4 w-4" />
          </Button>
        )}
      </div>

      {/* 确认添加字典对话框 */}
      <AlertDialog open={showConfirmDialog} onOpenChange={setShowConfirmDialog}>
        <AlertDialogContent>
          <AlertDialogHeader>
            <AlertDialogTitle>添加字典确认</AlertDialogTitle>
            <AlertDialogDescription>
              确认要添加 <strong>{suggestedCode}</strong> 字典吗？
              <br />
                     <span className="text-sm text-muted-foreground mt-2 block">
                字典编码：{suggestedCode}
                <br />
                字典名称：{suggestedName}
              </span>
            </AlertDialogDescription>
          </AlertDialogHeader>
          <AlertDialogFooter>
            <AlertDialogCancel>取消</AlertDialogCancel>
            <AlertDialogAction onClick={handleConfirmAdd}>
              确认添加
            </AlertDialogAction>
          </AlertDialogFooter>
        </AlertDialogContent>
      </AlertDialog>

      {/* 添加字典对话框 */}
      <Dialog open={showAddDialog} onOpenChange={setShowAddDialog}>
        <DialogContent className="max-w-md">
          <DialogHeader>
            <DialogTitle>快速添加字典</DialogTitle>
          </DialogHeader>
          <SysDictForm
            initialData={{
              dictCode: suggestedCode,
              dictName: suggestedName,
              description: `${tableName}表${fieldName}字段的数据字典`
            }}
            onSubmit={handleSubmitDict}
            onCancel={() => setShowAddDialog(false)}
            loading={addLoading}
          />
        </DialogContent>
      </Dialog>
    </>
  )
}