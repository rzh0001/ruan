'use client'

import { ChevronLeft, ChevronRight, ChevronsLeft, ChevronsRight } from 'lucide-react'
import { Button } from '@/components/ui/button'
import {
  Select,
  SelectContent,
  SelectItem,
  SelectTrigger,
  SelectValue,
} from '@/components/ui/select'

interface PaginationProps {
  current: number
  total: number
  pageSize: number
  onPageChange: (page: number) => void
  onPageSizeChange?: (pageSize: number) => void
  showSizeChanger?: boolean
  pageSizeOptions?: number[]
  selectedCount?: number
}

export function Pagination({
  current,
  total,
  pageSize,
  onPageChange,
  onPageSizeChange,
  showSizeChanger = true,
  pageSizeOptions = [10, 20, 50, 100],
  selectedCount = 0
}: PaginationProps) {
  const totalPages = Math.ceil(total / pageSize)
  const startRecord = (current - 1) * pageSize + 1
  const endRecord = Math.min(current * pageSize, total)

  // 生成页码数组
  const getPageNumbers = () => {
    const pages: (number | string)[] = []
    const maxVisible = 7 // 最多显示7个页码

    if (totalPages <= maxVisible) {
      // 如果总页数不超过最大显示数，显示所有页码
      for (let i = 1; i <= totalPages; i++) {
        pages.push(i)
      }
    } else {
      // 复杂分页逻辑
      if (current <= 4) {
        // 当前页在前面
        for (let i = 1; i <= 5; i++) {
          pages.push(i)
        }
        pages.push('...')
        pages.push(totalPages)
      } else if (current >= totalPages - 3) {
        // 当前页在后面
        pages.push(1)
        pages.push('...')
        for (let i = totalPages - 4; i <= totalPages; i++) {
          pages.push(i)
        }
      } else {
        // 当前页在中间
        pages.push(1)
        pages.push('...')
        for (let i = current - 1; i <= current + 1; i++) {
          pages.push(i)
        }
        pages.push('...')
        pages.push(totalPages)
      }
    }

    return pages
  }

  // 没有数据时也显示完整的分页器结构
  if (total === 0) {
    return (
      <div className="flex items-center justify-between py-4 bg-gray-50/50">
        <div className="flex items-center space-x-4 text-sm text-gray-700">
          <span>共 0 条记录</span>
          {selectedCount > 0 && (
            <span className="text-blue-600">
              已选择 {selectedCount} 条
            </span>
          )}
          
          {showSizeChanger && onPageSizeChange && (
            <div className="flex items-center space-x-2">
              <span>每页显示</span>
              <Select
                value={pageSize.toString()}
                onValueChange={(value) => onPageSizeChange(parseInt(value))}
              >
                <SelectTrigger className="w-20">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {pageSizeOptions.map((size) => (
                    <SelectItem key={size} value={size.toString()}>
                      {size}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
              <span>条</span>
            </div>
          )}
        </div>
        
        <div className="flex items-center space-x-2">
          {/* 首页 */}
          <Button
            variant="outline"
            size="sm"
            disabled={true}
          >
            <ChevronsLeft className="h-4 w-4" />
          </Button>

          {/* 上一页 */}
          <Button
            variant="outline"
            size="sm"
            disabled={true}
          >
            <ChevronLeft className="h-4 w-4" />
          </Button>

          {/* 页码 - 显示第1页但禁用 */}
          <Button
            variant="outline"
            size="sm"
            className="min-w-10"
            disabled={true}
          >
            1
          </Button>

          {/* 下一页 */}
          <Button
            variant="outline"
            size="sm"
            disabled={true}
          >
            <ChevronRight className="h-4 w-4" />
          </Button>

          {/* 末页 */}
          <Button
            variant="outline"
            size="sm"
            disabled={true}
          >
            <ChevronsRight className="h-4 w-4" />
          </Button>
        </div>
      </div>
    )
  }

  // 如果只有一页，也显示分页按钮（但禁用状态）
  if (totalPages <= 1 && total > 0) {
    return (
      <div className="flex items-center justify-between py-4 bg-gray-50/50">
        <div className="flex items-center space-x-4 text-sm text-gray-700">
          <span>
            显示第 {startRecord} 到 {endRecord} 条，共 {total} 条记录
            {selectedCount > 0 && (
              <span className="ml-2 text-blue-600">
                已选择 {selectedCount} 条
              </span>
            )}
          </span>
          
          {showSizeChanger && onPageSizeChange && (
            <div className="flex items-center space-x-2">
              <span>每页显示</span>
              <Select
                value={pageSize.toString()}
                onValueChange={(value) => onPageSizeChange(parseInt(value))}
              >
                <SelectTrigger className="w-20">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  {pageSizeOptions.map((size) => (
                    <SelectItem key={size} value={size.toString()}>
                      {size}
                    </SelectItem>
                  ))}
                </SelectContent>
              </Select>
              <span>条</span>
            </div>
          )}
        </div>
        
        <div className="flex items-center space-x-2">
          {/* 首页 */}
          <Button
            variant="outline"
            size="sm"
            onClick={() => onPageChange(1)}
            disabled={true}
          >
            <ChevronsLeft className="h-4 w-4" />
          </Button>

          {/* 上一页 */}
          <Button
            variant="outline"
            size="sm"
            onClick={() => onPageChange(current - 1)}
            disabled={true}
          >
            <ChevronLeft className="h-4 w-4" />
          </Button>

          {/* 页码 - 只显示第1页 */}
          <Button
            variant="default"
            size="sm"
            className="min-w-10"
          >
            1
          </Button>

          {/* 下一页 */}
          <Button
            variant="outline"
            size="sm"
            onClick={() => onPageChange(current + 1)}
            disabled={true}
          >
            <ChevronRight className="h-4 w-4" />
          </Button>

          {/* 末页 */}
          <Button
            variant="outline"
            size="sm"
            onClick={() => onPageChange(totalPages)}
            disabled={true}
          >
            <ChevronsRight className="h-4 w-4" />
          </Button>
        </div>
      </div>
    )
  }

  return (
    <div className="flex items-center justify-between py-4 bg-gray-50/50">
      <div className="flex items-center space-x-4 text-sm text-gray-700">
        <span>
          显示第 {startRecord} 到 {endRecord} 条，共 {total} 条记录
          {selectedCount > 0 && (
            <span className="ml-2 text-blue-600">
              已选择 {selectedCount} 条
            </span>
          )}
        </span>
        
        {showSizeChanger && onPageSizeChange && (
          <div className="flex items-center space-x-2">
            <span>每页显示</span>
            <Select
              value={pageSize.toString()}
              onValueChange={(value) => onPageSizeChange(parseInt(value))}
            >
              <SelectTrigger className="w-20">
                <SelectValue />
              </SelectTrigger>
              <SelectContent>
                {pageSizeOptions.map((size) => (
                  <SelectItem key={size} value={size.toString()}>
                    {size}
                  </SelectItem>
                ))}
              </SelectContent>
            </Select>
            <span>条</span>
          </div>
        )}
      </div>

      <div className="flex items-center space-x-2">
        {/* 首页 */}
        <Button
          variant="outline"
          size="sm"
          onClick={() => onPageChange(1)}
          disabled={current <= 1}
        >
          <ChevronsLeft className="h-4 w-4" />
        </Button>

        {/* 上一页 */}
        <Button
          variant="outline"
          size="sm"
          onClick={() => onPageChange(current - 1)}
          disabled={current <= 1}
        >
          <ChevronLeft className="h-4 w-4" />
        </Button>

        {/* 页码 */}
        <div className="flex items-center space-x-1">
          {getPageNumbers().map((page, index) => (
            <div key={index}>
              {page === '...' ? (
                <span className="px-3 py-1 text-gray-500">...</span>
              ) : (
                <Button
                  variant={current === page ? "default" : "outline"}
                  size="sm"
                  onClick={() => onPageChange(page as number)}
                  className="min-w-10"
                >
                  {page}
                </Button>
              )}
            </div>
          ))}
        </div>

        {/* 下一页 */}
        <Button
          variant="outline"
          size="sm"
          onClick={() => onPageChange(current + 1)}
          disabled={current >= totalPages}
        >
          <ChevronRight className="h-4 w-4" />
        </Button>

        {/* 末页 */}
        <Button
          variant="outline"
          size="sm"
          onClick={() => onPageChange(totalPages)}
          disabled={current >= totalPages}
        >
          <ChevronsRight className="h-4 w-4" />
        </Button>
      </div>
    </div>
  )
}