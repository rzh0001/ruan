'use client'

import * as React from 'react'
import {
  addDays,
  addMonths,
  eachDayOfInterval,
  endOfMonth,
  endOfWeek,
  format,
  isSameDay,
  isSameMonth,
  isValid,
  startOfMonth,
  startOfWeek,
  subMonths,
} from 'date-fns'
import { ChevronLeft, ChevronRight } from 'lucide-react'

import { Button } from '@/components/ui/button'
import { Input } from '@/components/ui/input'
import { Popover, PopoverAnchor, PopoverContent } from '@/components/ui/popover'
import { cn } from '@/lib/utils'

/** 星期表头（周一为周首，与中文习惯一致） */
const WEEKDAY_LABELS = ['一', '二', '三', '四', '五', '六', '日'] as const

/** 方向键在日历网格中的天数偏移 */
const ARROW_DAY_DELTA: Record<string, number> = {
  ArrowLeft: -1,
  ArrowRight: 1,
  ArrowUp: -7,
  ArrowDown: 7,
}

type DateTimePickerType = 'datetime-local' | 'date'

type DateTimePickerProps = Omit<React.ComponentProps<typeof Input>, 'type' | 'value' | 'defaultValue'> & {
  /** 仅支持 datetime-local（默认）与 date */
  type?: DateTimePickerType
  value?: string
  defaultValue?: string
}

/**
 * 解析 datetime-local / date 字符串为本地 Date。
 * 手工拆解字段，避免依赖 Date 字符串解析带来的时区偏差；非法值返回 null。
 */
function parseDateTimeValue(raw: string | undefined, type: DateTimePickerType): Date | null {
  if (!raw) return null
  const match = /^(\d{4})-(\d{2})-(\d{2})(?:T(\d{2}):(\d{2})(?::(\d{2}))?)?$/.exec(raw)
  if (!match) return null
  const [, y, m, d, hh = '00', mm = '00', ss = '00'] = match
  const year = Number(y)
  const month = Number(m)
  const day = Number(d)
  const hour = Number(hh)
  const minute = Number(mm)
  const second = Number(ss)
  if (month < 1 || month > 12 || day < 1 || day > 31 || hour > 23 || minute > 59 || second > 59) {
    return null
  }
  const date = new Date(
    year,
    month - 1,
    day,
    type === 'date' ? 0 : hour,
    type === 'date' ? 0 : minute,
    type === 'date' ? 0 : second,
  )
  if (date.getFullYear() !== year || date.getMonth() !== month - 1 || date.getDate() !== day) {
    return null
  }
  return isValid(date) ? date : null
}

const HOURS = Array.from({ length: 24 }, (_, i) => i)
const MINUTES_AND_SECONDS = Array.from({ length: 60 }, (_, i) => i)

/**
 * 点击输入框任意位置即可弹出日期时间选择面板：
 * - 统一使用 Radix Popover 自绘日历与时间面板，绝不调用原生 showPicker()，跨浏览器样式一致；
 * - 隐藏浏览器原生 calendar-picker-indicator 并拦截 Alt+ArrowDown，杜绝原生 datetime-local 面板；
 * - 保留 Input 全部受控/非受控、allowClear、disabled、readOnly、label 关联与校验行为；
 * - 输出值格式与原 datetime-local 完全一致（yyyy-MM-ddTHH:mm 或带秒 yyyy-MM-ddTHH:mm:ss）。
 */
export const DateTimePicker = React.forwardRef<HTMLInputElement, DateTimePickerProps>(
  function DateTimePicker(
    {
      type = 'datetime-local',
      value,
      defaultValue,
      onChange,
      onClick,
      onFocus,
      onKeyDown,
      allowClear = false,
      disabled = false,
      readOnly = false,
      step,
      className,
      ...props
    },
    forwardedRef,
  ) {
    const [innerValue, setInnerValue] = React.useState<string>(defaultValue ?? '')
    const currentValue = value !== undefined ? value : innerValue
    const [panelOpen, setPanelOpen] = React.useState(false)
    const [draft, setDraft] = React.useState<Date>(() => new Date())
    const [viewMonth, setViewMonth] = React.useState<Date>(() => startOfMonth(new Date()))
    const [focusedDate, setFocusedDate] = React.useState<Date>(() => new Date())
    const [pendingFocusKey, setPendingFocusKey] = React.useState<string | null>(null)
    const inputRef = React.useRef<HTMLInputElement | null>(null)
    const panelRef = React.useRef<HTMLDivElement | null>(null)
    /** 关闭面板后主动归还焦点时，避免 focus 事件再次把面板打开 */
    const suppressFocusOpenRef = React.useRef(false)

    const setRefs = React.useCallback((node: HTMLInputElement | null) => {
      inputRef.current = node
      if (typeof forwardedRef === 'function') forwardedRef(node)
      else if (forwardedRef) forwardedRef.current = node
    }, [forwardedRef])

    const parsedValue = parseDateTimeValue(currentValue, type)
    const withSeconds = type === 'datetime-local' &&
      step !== undefined && Number(step) > 0 && Number(step) < 60

    const emitValue = React.useCallback((next: Date | null) => {
      let formatted = ''
      if (next && isValid(next)) {
        if (type === 'date') formatted = format(next, 'yyyy-MM-dd')
        else formatted = format(next, withSeconds ? "yyyy-MM-dd'T'HH:mm:ss" : "yyyy-MM-dd'T'HH:mm")
      }
      setInnerValue(formatted)
      const el = inputRef.current
      const fakeEvent = {
        target: { value: formatted, name: el?.name ?? '', type },
        currentTarget: { value: formatted, name: el?.name ?? '', type },
      } as unknown as React.ChangeEvent<HTMLInputElement>
      onChange?.(fakeEvent)
    }, [onChange, type, withSeconds])

    const openPanel = React.useCallback(() => {
      const base = parseDateTimeValue(currentValue, type) ?? new Date()
      setDraft(base)
      setViewMonth(startOfMonth(base))
      setFocusedDate(base)
      setPanelOpen(true)
    }, [currentValue, type])

    const handlePanelOpenChange = (nextOpen: boolean) => {
      if (nextOpen) {
        openPanel()
      } else {
        setPanelOpen(false)
        setPendingFocusKey(null)
      }
    }

    const handleClick = (e: React.MouseEvent<HTMLInputElement>) => {
      onClick?.(e)
      if (e.defaultPrevented || disabled || readOnly) return
      if (!panelOpen) openPanel()
    }

    const handleFocus = (e: React.FocusEvent<HTMLInputElement>) => {
      onFocus?.(e)
      if (e.defaultPrevented) return
      if (suppressFocusOpenRef.current) {
        suppressFocusOpenRef.current = false
        return
      }
      if (disabled || readOnly || panelOpen) return
      openPanel()
    }

    const handleKeyDown = (e: React.KeyboardEvent<HTMLInputElement>) => {
      onKeyDown?.(e)
      if (e.defaultPrevented || disabled || readOnly) return
      // Alt+ArrowDown / Alt+Down 是 Chromium 打开原生选择器的快捷键，一律拦截
      if (e.altKey && (e.key === 'ArrowDown' || e.key === 'Down')) {
        e.preventDefault()
      }
      if (e.key === 'Enter' || e.key === 'ArrowDown') {
        e.preventDefault()
        if (!panelOpen) openPanel()
      }
    }

    React.useEffect(() => {
      if (!panelOpen || !pendingFocusKey) return
      panelRef.current?.querySelector<HTMLButtonElement>(`button[data-day="${pendingFocusKey}"]`)?.focus()
      setPendingFocusKey(null)
    }, [panelOpen, pendingFocusKey, viewMonth])

    const handleDaySelect = (day: Date) => {
      const next = new Date(
        day.getFullYear(),
        day.getMonth(),
        day.getDate(),
        type === 'date' ? 0 : draft.getHours(),
        type === 'date' ? 0 : draft.getMinutes(),
        type === 'date' ? 0 : draft.getSeconds(),
      )
      setDraft(next)
      setFocusedDate(next)
      emitValue(next)
    }

    const handleDayKeyDown = (e: React.KeyboardEvent<HTMLButtonElement>, day: Date) => {
      let next: Date | null = null
      const delta = ARROW_DAY_DELTA[e.key]
      if (delta !== undefined) next = addDays(day, delta)
      else if (e.key === 'Home') next = startOfWeek(day, { weekStartsOn: 1 })
      else if (e.key === 'End') next = endOfWeek(day, { weekStartsOn: 1 })
      else if (e.key === 'PageUp') next = addMonths(day, -1)
      else if (e.key === 'PageDown') next = addMonths(day, 1)
      if (!next) return
      e.preventDefault()
      setFocusedDate(next)
      if (!isSameMonth(next, viewMonth)) setViewMonth(startOfMonth(next))
      setPendingFocusKey(format(next, 'yyyy-MM-dd'))
    }

    const handleTimeChange = (unit: 'hours' | 'minutes' | 'seconds', raw: string) => {
      const next = new Date(
        draft.getFullYear(),
        draft.getMonth(),
        draft.getDate(),
        unit === 'hours' ? Number(raw) : draft.getHours(),
        unit === 'minutes' ? Number(raw) : draft.getMinutes(),
        unit === 'seconds' ? Number(raw) : draft.getSeconds(),
      )
      setDraft(next)
      emitValue(next)
    }

    const weeks = React.useMemo(() => {
      const start = startOfWeek(startOfMonth(viewMonth), { weekStartsOn: 1 })
      const end = endOfWeek(endOfMonth(viewMonth), { weekStartsOn: 1 })
      return eachDayOfInterval({ start, end })
    }, [viewMonth])

    return (
      <Popover open={panelOpen} onOpenChange={handlePanelOpenChange}>
        <PopoverAnchor asChild>
          <Input
            {...props}
            ref={setRefs}
            type={type}
            value={currentValue}
            onChange={onChange}
            onClick={handleClick}
            onFocus={handleFocus}
            onKeyDown={handleKeyDown}
            allowClear={allowClear}
            disabled={disabled}
            readOnly={readOnly}
            step={step}
            className={cn(
              'w-full [&::-webkit-calendar-picker-indicator]:hidden [&::-webkit-calendar-picker-indicator]:pointer-events-none [&::-webkit-calendar-picker-indicator]:appearance-none',
              className,
            )}
          />
        </PopoverAnchor>
        <PopoverContent
          align="start"
          className="w-auto p-3"
          onPointerDownOutside={(e) => {
            if (e.target === inputRef.current) e.preventDefault()
          }}
          onOpenAutoFocus={(e) => {
            e.preventDefault()
            panelRef.current?.querySelector<HTMLButtonElement>('button[data-day][tabindex="0"]')?.focus()
          }}
          onCloseAutoFocus={(e) => {
            e.preventDefault()
            suppressFocusOpenRef.current = true
            inputRef.current?.focus()
            queueMicrotask(() => {
              suppressFocusOpenRef.current = false
            })
          }}
        >
          <div ref={panelRef} data-testid="datetime-picker-panel" className="w-64 space-y-3" data-panel="shadcn">
            <div className="flex items-center justify-between">
              <Button
                type="button"
                variant="ghost"
                size="icon-sm"
                aria-label="上个月"
                onClick={() => setViewMonth((m) => subMonths(m, 1))}
              >
                <ChevronLeft />
              </Button>
              <span className="text-sm font-medium" aria-live="polite">
                {format(viewMonth, 'yyyy年M月')}
              </span>
              <Button
                type="button"
                variant="ghost"
                size="icon-sm"
                aria-label="下个月"
                onClick={() => setViewMonth((m) => addMonths(m, 1))}
              >
                <ChevronRight />
              </Button>
            </div>

            <div role="grid" aria-label={format(viewMonth, 'yyyy年M月')}>
              <div className="grid grid-cols-7 gap-0.5 text-center text-xs text-muted-foreground">
                {WEEKDAY_LABELS.map((label) => (
                  <div key={label} role="columnheader" className="py-1">
                    {label}
                  </div>
                ))}
              </div>
              <div className="grid grid-cols-7 gap-0.5">
                {weeks.map((day) => {
                  const dayKey = format(day, 'yyyy-MM-dd')
                  const selected = parsedValue ? isSameDay(parsedValue, day) : false
                  const isFocused = isSameDay(focusedDate, day)
                  const outside = !isSameMonth(day, viewMonth)
                  return (
                    <button
                      key={dayKey}
                      type="button"
                      data-day={dayKey}
                      aria-label={format(day, 'yyyy年M月d日')}
                      aria-pressed={selected}
                      tabIndex={isFocused ? 0 : -1}
                      onClick={() => handleDaySelect(day)}
                      onKeyDown={(e) => handleDayKeyDown(e, day)}
                      className={cn(
                        'h-8 rounded-(--radius-ui-input) text-sm transition-colors outline-none hover:bg-accent focus-visible:ring-2 focus-visible:ring-ring',
                        outside && 'text-muted-foreground/60',
                        selected && 'bg-primary text-primary-foreground hover:bg-primary/90',
                      )}
                    >
                      {format(day, 'd')}
                    </button>
                  )
                })}
              </div>
            </div>

            {type === 'datetime-local' && (
              <div className="flex items-center gap-1.5 border-t border-border pt-2">
                <span className="text-xs text-muted-foreground">时间</span>
                <select
                  aria-label="时"
                  value={String(draft.getHours())}
                  onChange={(e) => handleTimeChange('hours', e.target.value)}
                  className="h-8 rounded-(--radius-ui-input) border border-input bg-background px-1 text-sm outline-none focus-visible:ring-2 focus-visible:ring-ring"
                >
                  {HOURS.map((h) => (
                    <option key={h} value={h}>{String(h).padStart(2, '0')}</option>
                  ))}
                </select>
                <span>:</span>
                <select
                  aria-label="分"
                  value={String(draft.getMinutes())}
                  onChange={(e) => handleTimeChange('minutes', e.target.value)}
                  className="h-8 rounded-(--radius-ui-input) border border-input bg-background px-1 text-sm outline-none focus-visible:ring-2 focus-visible:ring-ring"
                >
                  {MINUTES_AND_SECONDS.map((m) => (
                    <option key={m} value={m}>{String(m).padStart(2, '0')}</option>
                  ))}
                </select>
                {withSeconds && (
                  <>
                    <span>:</span>
                    <select
                      aria-label="秒"
                      value={String(draft.getSeconds())}
                      onChange={(e) => handleTimeChange('seconds', e.target.value)}
                      className="h-8 rounded-(--radius-ui-input) border border-input bg-background px-1 text-sm outline-none focus-visible:ring-2 focus-visible:ring-ring"
                    >
                      {MINUTES_AND_SECONDS.map((s) => (
                        <option key={s} value={s}>{String(s).padStart(2, '0')}</option>
                      ))}
                    </select>
                  </>
                )}
              </div>
            )}

            <div className="flex items-center justify-between gap-2 border-t border-border pt-2">
              <div className="flex gap-1">
                <Button
                  type="button"
                  variant="ghost"
                  size="sm"
                  onClick={() => {
                    const now = new Date()
                    setDraft(now)
                    setViewMonth(startOfMonth(now))
                    setFocusedDate(now)
                    emitValue(now)
                  }}
                >
                  {type === 'date' ? '今天' : '现在'}
                </Button>
                {allowClear && (
                  <Button
                    type="button"
                    variant="ghost"
                    size="sm"
                    onClick={() => {
                      emitValue(null)
                      setPanelOpen(false)
                    }}
                  >
                    清空
                  </Button>
                )}
              </div>
              <Button type="button" size="sm" onClick={() => setPanelOpen(false)}>
                确定
              </Button>
            </div>
          </div>
        </PopoverContent>
      </Popover>
    )
  },
)
