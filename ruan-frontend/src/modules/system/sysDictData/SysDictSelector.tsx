'use client'

import React from 'react'
import {useQuery} from '@tanstack/react-query'
import {ScrollArea} from '@/components/ui/scroll-area'
import {Input} from '@/components/ui/input'
import {cn} from '@/lib/utils'
import {sysDictApi} from '@/modules/system/sysDict/sysDict.data'
interface SysDictSelectorProps {
  selectedDictCode?: string | null
  onSelect?: (dictCode: string | null) => void
}

export function SysDictSelector({ selectedDictCode, onSelect }: SysDictSelectorProps) {
  const [searchTerm, setSearchTerm] = React.useState('')

  // 获取所有字典列表
  const { data: queryResult, isLoading } = useQuery({
    queryKey: ['sysDict', 'all'],
    queryFn: async () => {
      const res = await sysDictApi.getList({ pageNum: 1, pageSize: 999 })
      return res.data
    },
  })

  // 用 useMemo 保持空数组引用稳定，避免下方 useMemo 的依赖每次渲染都变化
  const dicts = React.useMemo(() => queryResult?.records ?? [], [queryResult?.records])

  // 搜索过滤
  const filteredDicts = React.useMemo(() => {
    if (!searchTerm) return dicts
    const term = searchTerm.toLowerCase()
    return dicts.filter(
      d => d.dictName.toLowerCase().includes(term) || d.dictCode.toLowerCase().includes(term)
    )
  }, [dicts, searchTerm])

  if (isLoading) {
    return (
      <div className="h-full flex flex-col bg-card border-r border-border">
        <div className="p-4 text-center text-muted-foreground text-sm">加载中...</div>
      </div>
    )
  }

  return (
    <div className="h-full flex flex-col bg-card border-r border-border">
      {/* 搜索框 */}
      <div className="p-3 border-b border-border">
        <Input
          placeholder="搜索字典..."
          value={searchTerm}
          onChange={e => setSearchTerm(e.target.value)}
          className="text-sm"
        />
      </div>

      {/* 标题 */}
      <div className="px-3 py-2 text-xs font-medium text-muted-foreground border-b border-border/50">
        字典列表（{dicts.length}）
      </div>

      {/* 字典列表 */}
      <ScrollArea className="flex-1">
        <div className="py-1">
          {filteredDicts.map(dict => (
            <div
              key={dict.id}
              className={cn(
                'flex items-center gap-2 px-3 py-2.5 cursor-pointer text-sm transition-colors',
                'hover:bg-muted/50 border-b border-border/30',
                selectedDictCode === dict.dictCode
                  ? 'bg-primary/5 border-l-2 border-primary text-primary font-medium'
                  : 'border-l-2 border-transparent text-foreground'
              )}
              onClick={() => onSelect?.(dict.dictCode)}
            >
              <div className="flex flex-col min-w-0 flex-1">
                <span className="truncate">{dict.dictName}</span>
                <span className="text-xs text-muted-foreground truncate">{dict.dictCode}</span>
              </div>
            </div>
          ))}

          {filteredDicts.length === 0 && (
            <div className="text-center text-muted-foreground text-sm py-8">
              {searchTerm ? '没有匹配的字典' : '暂无字典数据'}
            </div>
          )}
        </div>
      </ScrollArea>

      {/* 清除选择 */}
      {selectedDictCode && (
        <div className="p-2 border-t border-border">
          <button
            className="w-full text-xs text-muted-foreground hover:text-foreground text-center py-1"
            onClick={() => onSelect?.(null)}
          >
            显示所有
          </button>
        </div>
      )}
    </div>
  )
}
