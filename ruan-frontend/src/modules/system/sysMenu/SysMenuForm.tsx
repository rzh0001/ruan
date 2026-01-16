'use client'

import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Label } from '@/components/ui/label'
import { Textarea } from '@/components/ui/textarea'
import { Switch } from '@/components/ui/switch'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { DictSelect } from '@/modules/commons/components/DictSelect'
import type { SysMenu, SysMenuCreateDto, SysMenuUpdateDto } from './sysMenu.types'

// 表单验证模式
const sysMenuSchema = z.object({
})

type SysMenuFormData = z.infer<typeof sysMenuSchema>

interface SysMenuFormProps {
  initialData?: SysMenu
  onSubmit: (data: SysMenuCreateDto | SysMenuUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function SysMenuForm({ initialData, onSubmit, onCancel, loading }: SysMenuFormProps) {
  const form = useForm<SysMenuFormData>({
    resolver: zodResolver(sysMenuSchema),
    defaultValues: {
    },
  })

  const handleSubmit = (data: SysMenuFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as SysMenuUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as SysMenuCreateDto)
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>{initialData ? '编辑' : '新增'}菜单表</CardTitle>
      </CardHeader>
      <CardContent>
        <form onSubmit={form.handleSubmit(handleSubmit)} className="space-y-4">

          <div className="flex justify-end space-x-2 pt-4">
            {onCancel && (
              <Button type="button" variant="outline" onClick={onCancel} disabled={loading}>
                取消
              </Button>
            )}
            <Button type="submit" disabled={loading}>
              {loading ? '保存中...' : '保存'}
            </Button>
          </div>
        </form>
      </CardContent>
    </Card>
  )
}