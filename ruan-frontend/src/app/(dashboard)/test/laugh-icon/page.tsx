'use client'

import { createElement } from 'react'
import { getIcon, isValidIconName } from '@/utils/icon-mapper'
import { Card, CardContent, CardHeader, CardTitle } from '@/components/ui/card'
import { Badge } from '@/components/ui/badge'

export default function LaughIconTestPage() {
  const LaughIcon = getIcon('Laugh')
  const isValid = isValidIconName('Laugh')

  return (
    <div className="container mx-auto p-6">
      <Card className="max-w-md mx-auto">
        <CardHeader>
          <CardTitle>Laugh 图标测试</CardTitle>
        </CardHeader>
        <CardContent className="text-center space-y-4">
          <div className="flex justify-center">
            {createElement(LaughIcon, { size: 64, className: 'text-yellow-500' })}
          </div>
          
          <div>
            <Badge variant={isValid ? 'default' : 'destructive'}>
              {isValid ? '图标可用' : '图标不可用'}
            </Badge>
          </div>
          
          <div className="text-sm text-muted-foreground">
            图标名称: <code>Laugh</code>
          </div>
          
          <div className="text-sm">
            {isValid 
              ? '✅ Laugh 图标现在可以在侧边栏菜单中使用了！' 
              : '❌ Laugh 图标不可用'
            }
          </div>
          
          <div className="text-xs text-muted-foreground">
            保存菜单后请刷新页面查看效果
          </div>
        </CardContent>
      </Card>
    </div>
  )
}