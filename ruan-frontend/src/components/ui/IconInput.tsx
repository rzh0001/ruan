import { useState } from 'react'
import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { IconPicker } from './IconPicker'
import * as LucideIcons from 'lucide-react'

interface IconInputProps {
  value?: string
  onChange?: (value: string) => void
  placeholder?: string
  disabled?: boolean
  className?: string
}

export const IconInput: React.FC<IconInputProps> = ({
  value,
  onChange,
  placeholder = "选择图标",
  disabled,
  className
}) => {
  const [pickerOpen, setPickerOpen] = useState(false)

  // 渲染图标预览
  const renderIconPreview = () => {
    if (!value) return null

    const IconComponent = LucideIcons[value as keyof typeof LucideIcons] as React.ComponentType<{ size?: number }> | undefined
    
    if (!IconComponent) return null

    return <IconComponent size={16} />
  }

  const handleClear = () => {
    onChange?.('')
  }

  return (
    <div className={`flex gap-2 ${className}`}>
      {/* 图标预览和输入框 */}
      <div className="flex-1 relative">
        <Input
          value={value || ''}
          onChange={(e) => onChange?.(e.target.value)}
          placeholder={placeholder}
          disabled={disabled}
          className="pr-8"
        />
        {value && (
          <div className="absolute right-2 top-1/2 -translate-y-1/2 text-muted-foreground">
            {renderIconPreview()}
          </div>
        )}
      </div>

      {/* 选择按钮 */}
      <Button
        type="button"
        variant="outline"
        size="sm"
        onClick={() => setPickerOpen(true)}
        disabled={disabled}
      >
        选择
      </Button>

      {/* 清除按钮 */}
      {value && (
        <Button
          type="button"
          variant="outline"
          size="sm"
          onClick={handleClear}
          disabled={disabled}
        >
          清除
        </Button>
      )}

      {/* 图标选择器 */}
      <IconPicker
        value={value}
        onChange={onChange}
        open={pickerOpen}
        onOpenChange={setPickerOpen}
      />
    </div>
  )
}