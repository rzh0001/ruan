"use client"

import * as React from "react"
import * as SelectPrimitive from "@radix-ui/react-select"
import { CheckIcon, ChevronDownIcon, ChevronUpIcon, X } from "lucide-react"

import { cn } from "@/lib/utils"

/**
 * 把 Root 的 disabled 状态透传给内部自定义的清除按钮。
 * Radix 只把 disabled 提供给它自己的 Trigger，而清除按钮是 Trigger 的兄弟节点，
 * 读不到该上下文，因此在禁用/加载态下仍可点击并改值。
 */
const SelectClearDisabledContext = React.createContext(false)

const SelectClear = ({
  disabled,
  children,
  ...props
}: React.ComponentPropsWithoutRef<typeof SelectPrimitive.Root>) => (
  <SelectClearDisabledContext.Provider value={Boolean(disabled)}>
    <SelectPrimitive.Root disabled={disabled} {...props}>
      {children}
    </SelectPrimitive.Root>
  </SelectClearDisabledContext.Provider>
)
SelectClear.displayName = "SelectClear"

const SelectClearGroup = SelectPrimitive.Group

const SelectClearValue = React.forwardRef<
  React.ComponentRef<typeof SelectPrimitive.Value>,
  React.ComponentPropsWithoutRef<typeof SelectPrimitive.Value>
>(({ className, placeholder, ...props }, ref) => (
  <SelectPrimitive.Value
    ref={ref}
    placeholder={placeholder}
    className={cn("text-foreground", className)}
    {...props}
  />
))
SelectClearValue.displayName = "SelectClearValue"

interface SelectClearTriggerProps extends React.ComponentPropsWithoutRef<typeof SelectPrimitive.Trigger> {
  onClear?: () => void
  hasValue?: boolean
}

const SelectClearTrigger = React.forwardRef<
  React.ComponentRef<typeof SelectPrimitive.Trigger>,
  SelectClearTriggerProps
>(({ className, children, onClear, hasValue, ...props }, ref) => {
  const rootDisabled = React.useContext(SelectClearDisabledContext)
  // 禁用态不展示清除按钮，且守卫拦截，避免清除只读/必填字段。
  const showClear = Boolean(hasValue) && !rootDisabled && Boolean(onClear)

  const handleClear = (e: React.MouseEvent) => {
    e.preventDefault()
    e.stopPropagation()
    if (showClear) {
      onClear!()
    }
  }

  return (
    <div className="relative">
      <SelectPrimitive.Trigger
        ref={ref}
        className={cn(
          "flex h-9 w-full items-center justify-between whitespace-nowrap rounded-[--radius-ui-select] border border-input bg-transparent px-3 py-2 text-sm ring-offset-background placeholder:text-muted-foreground focus:outline-none focus:ring-1 focus:ring-ring disabled:cursor-not-allowed disabled:opacity-50 [&>span]:line-clamp-1",
          showClear && "pr-8", // 为删除按钮留出空间
          className
        )}
        {...props}
      >
        <div className={cn("flex-1 text-left truncate", hasValue ? "text-foreground" : "text-muted-foreground")}>
          {children}
        </div>

        {!hasValue && (
          <SelectPrimitive.Icon asChild>
            <ChevronDownIcon className="h-4 w-4 opacity-50" />
          </SelectPrimitive.Icon>
        )}
      </SelectPrimitive.Trigger>

      {showClear && (
        <button
          type="button"
          aria-label="清除选择"
          className="absolute right-2 top-1/2 -translate-y-1/2 flex items-center justify-center w-4 h-4 cursor-pointer hover:bg-accent hover:text-accent-foreground transition-colors z-10"
          onClick={handleClear}
          onMouseDown={(e) => e.preventDefault()}
          title="清除选择"
        >
          <X className="h-3 w-3" />
        </button>
      )}
    </div>
  )
})
SelectClearTrigger.displayName = "SelectClearTrigger"

const SelectClearContent = React.forwardRef<
  React.ComponentRef<typeof SelectPrimitive.Content>,
  React.ComponentPropsWithoutRef<typeof SelectPrimitive.Content>
>(({ className, children, position = "popper", ...props }, ref) => (
  <SelectPrimitive.Portal>
    <SelectPrimitive.Content
      ref={ref}
      className={cn(
        "relative z-50 max-h-96 min-w-[8rem] overflow-hidden rounded-[--radius-ui-dropdown] border bg-popover text-popover-foreground shadow-md data-[state=open]:animate-in data-[state=closed]:animate-out data-[state=closed]:fade-out-0 data-[state=open]:fade-in-0 data-[state=closed]:zoom-out-95 data-[state=open]:zoom-in-95 data-[side=bottom]:slide-in-from-top-2 data-[side=left]:slide-in-from-right-2 data-[side=right]:slide-in-from-left-2 data-[side=top]:slide-in-from-bottom-2",
        position === "popper" &&
          "data-[side=bottom]:translate-y-1 data-[side=left]:-translate-x-1 data-[side=right]:translate-x-1 data-[side=top]:-translate-y-1",
        className
      )}
      position={position}
      {...props}
    >
      <SelectClearScrollUpButton />
      <SelectPrimitive.Viewport
        className={cn(
          "p-1",
          position === "popper" &&
            "h-[var(--radix-select-trigger-height)] w-full min-w-[var(--radix-select-trigger-width)]"
        )}
      >
        {children}
      </SelectPrimitive.Viewport>
      <SelectClearScrollDownButton />
    </SelectPrimitive.Content>
  </SelectPrimitive.Portal>
))
SelectClearContent.displayName = "SelectClearContent"

const SelectClearLabel = React.forwardRef<
  React.ComponentRef<typeof SelectPrimitive.Label>,
  React.ComponentPropsWithoutRef<typeof SelectPrimitive.Label>
>(({ className, ...props }, ref) => (
  <SelectPrimitive.Label
    ref={ref}
    className={cn("px-2 py-1.5 text-sm font-semibold text-muted-foreground", className)}
    {...props}
  />
))
SelectClearLabel.displayName = "SelectClearLabel"

const SelectClearItem = React.forwardRef<
  React.ComponentRef<typeof SelectPrimitive.Item>,
  React.ComponentPropsWithoutRef<typeof SelectPrimitive.Item>
>(({ className, children, ...props }, ref) => (
  <SelectPrimitive.Item
    ref={ref}
    className={cn(
      "relative flex w-full cursor-default select-none items-center py-1.5 pl-2 pr-8 text-sm text-foreground outline-none hover:bg-accent hover:text-accent-foreground focus:bg-accent focus:text-accent-foreground data-[disabled]:pointer-events-none data-[disabled]:opacity-50",
      className
    )}
    {...props}
  >
    <span className="absolute right-2 flex h-3.5 w-3.5 items-center justify-center">
      <SelectPrimitive.ItemIndicator>
        <CheckIcon className="h-4 w-4" />
      </SelectPrimitive.ItemIndicator>
    </span>
    <SelectPrimitive.ItemText>{children}</SelectPrimitive.ItemText>
  </SelectPrimitive.Item>
))
SelectClearItem.displayName = "SelectClearItem"

const SelectClearSeparator = React.forwardRef<
  React.ComponentRef<typeof SelectPrimitive.Separator>,
  React.ComponentPropsWithoutRef<typeof SelectPrimitive.Separator>
>(({ className, ...props }, ref) => (
  <SelectPrimitive.Separator
    ref={ref}
    className={cn("-mx-1 my-1 h-px bg-muted", className)}
    {...props}
  />
))
SelectClearSeparator.displayName = "SelectClearSeparator"

const SelectClearScrollUpButton = React.forwardRef<
  React.ComponentRef<typeof SelectPrimitive.ScrollUpButton>,
  React.ComponentPropsWithoutRef<typeof SelectPrimitive.ScrollUpButton>
>(({ className, ...props }, ref) => (
  <SelectPrimitive.ScrollUpButton
    ref={ref}
    className={cn(
      "flex cursor-default items-center justify-center py-1",
      className
    )}
    {...props}
  >
    <ChevronUpIcon className="h-4 w-4" />
  </SelectPrimitive.ScrollUpButton>
))
SelectClearScrollUpButton.displayName = "SelectClearScrollUpButton"

const SelectClearScrollDownButton = React.forwardRef<
  React.ComponentRef<typeof SelectPrimitive.ScrollDownButton>,
  React.ComponentPropsWithoutRef<typeof SelectPrimitive.ScrollDownButton>
>(({ className, ...props }, ref) => (
  <SelectPrimitive.ScrollDownButton
    ref={ref}
    className={cn(
      "flex cursor-default items-center justify-center py-1",
      className
    )}
    {...props}
  >
    <ChevronDownIcon className="h-4 w-4" />
  </SelectPrimitive.ScrollDownButton>
))
SelectClearScrollDownButton.displayName = "SelectClearScrollDownButton"

export {
  SelectClear,
  SelectClearGroup,
  SelectClearValue,
  SelectClearTrigger,
  SelectClearContent,
  SelectClearLabel,
  SelectClearItem,
  SelectClearSeparator,
  SelectClearScrollUpButton,
  SelectClearScrollDownButton,
}