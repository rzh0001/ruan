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
import type { BinanceAccount, BinanceAccountCreateDto, BinanceAccountUpdateDto } from './binanceAccount.types'

// 表单验证模式
const binanceAccountSchema = z.object({
})

type BinanceAccountFormData = z.infer<typeof binanceAccountSchema>

interface BinanceAccountFormProps {
  initialData?: BinanceAccount
  onSubmit: (data: BinanceAccountCreateDto | BinanceAccountUpdateDto) => void
  onCancel?: () => void
  loading?: boolean
}

export function BinanceAccountForm({ initialData, onSubmit, onCancel, loading }: BinanceAccountFormProps) {
  const form = useForm<BinanceAccountFormData>({
    resolver: zodResolver(binanceAccountSchema),
    defaultValues: {
    },
  })

  const handleSubmit = (data: BinanceAccountFormData) => {
    if (initialData) {
      // 更新模式
      onSubmit({
        ...data,
        id: initialData.id,
        version: initialData.version,
      } as BinanceAccountUpdateDto)
    } else {
      // 创建模式
      onSubmit(data as BinanceAccountCreateDto)
    }
  }

  return (
    <Card>
      <CardHeader>
        <CardTitle>{initialData ? '编辑' : '新增'}Binance账户表</CardTitle>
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