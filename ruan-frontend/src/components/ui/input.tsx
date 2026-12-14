import * as React from "react"

import { cn } from "@/lib/utils"
import { X } from "lucide-react"

function Input({
  className,
  type,
  allowClear = false,
  value,
  defaultValue,
  onChange,
  ...props
}: React.ComponentProps<"input"> & { allowClear?: boolean }) {
  // 非受控模式下内部跟踪值（内部受控化），用于决定是否显示清除按钮
  const [innerValue, setInnerValue] = React.useState<string | number | readonly string[]>(defaultValue ?? "")
  const isControlled = value !== undefined
  const currentValue = isControlled ? value : innerValue
  const hasValue = currentValue !== undefined && currentValue !== null && String(currentValue) !== ""

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    onChange?.(e)
    if (!isControlled) setInnerValue(e.target.value)
  }

  const handleClear = (e: React.MouseEvent) => {
    e.preventDefault()
    e.stopPropagation()
    if (!isControlled) {
      setInnerValue("")
      return
    }
    // 受控模式：模拟 input change 事件，由父组件接管清空
    const fakeEvent = {
      target: { value: "" },
      currentTarget: { value: "" },
    } as unknown as React.ChangeEvent<HTMLInputElement>
    onChange?.(fakeEvent)
  }

  const inputEl = (
    <input
      type={type}
      data-slot="input"
      value={currentValue ?? ''}
      onChange={handleChange}
      className={cn(
        "file:text-foreground placeholder:text-muted-foreground selection:bg-primary selection:text-primary-foreground dark:bg-input/30 border-input h-9 w-full min-w-0 rounded-(--radius-ui-input) border bg-transparent px-3 py-1 text-base transition-[color,box-shadow] outline-none file:inline-flex file:h-7 file:border-0 file:bg-transparent file:text-sm file:font-medium disabled:pointer-events-none disabled:cursor-not-allowed disabled:opacity-50 md:text-sm",
        "focus-visible:border-ring focus-visible:ring-ring/50 focus-visible:ring-[3px]",
        "aria-invalid:ring-destructive/20 dark:aria-invalid:ring-destructive/40 aria-invalid:border-destructive",
        allowClear && hasValue && "pr-8", // 为清除按钮留出空间
        className
      )}
      {...props}
    />
  )

  if (!allowClear) return inputEl

  return (
    <span className="relative inline-block">
      {inputEl}
      {hasValue && (
        <button
          type="button"
          tabIndex={-1}
          onClick={handleClear}
          className="absolute right-2 top-1/2 -translate-y-1/2 flex h-4 w-4 items-center justify-center rounded-full text-muted-foreground transition-colors hover:bg-muted hover:text-foreground focus:outline-none"
          title="清除"
          aria-label="清除"
        >
          <X className="h-3.5 w-3.5" />
        </button>
      )}
    </span>
  )
}

export { Input }
