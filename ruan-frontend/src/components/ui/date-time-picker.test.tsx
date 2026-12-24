import { afterEach, beforeAll, describe, expect, it, jest } from '@jest/globals'
import { act, fireEvent, render, screen, waitFor } from '@testing-library/react'
import * as React from 'react'
import { useForm } from 'react-hook-form'
import { zodResolver } from '@hookform/resolvers/zod'
import { z } from 'zod'

import { Form } from '@/components/ui/form'
import { TextField } from '@/components/form/TextField'
import { DateTimePicker } from './date-time-picker'

// jsdom 缺少 Radix Popover 所需的指针 / 观察器 API
beforeAll(() => {
  if (!window.PointerEvent) {
    class PointerEventPolyfill extends MouseEvent {
      pointerId: number
      pointerType: string
      constructor(type: string, params: PointerEventInit = {}) {
        super(type, params)
        this.pointerId = params.pointerId ?? 1
        this.pointerType = params.pointerType ?? 'mouse'
      }
    }
    ;(window as unknown as { PointerEvent: unknown }).PointerEvent = PointerEventPolyfill
  }
  Element.prototype.hasPointerCapture = () => false
  Element.prototype.setPointerCapture = () => {}
  Element.prototype.releasePointerCapture = () => {}
  Element.prototype.scrollIntoView = () => {}
  ;(globalThis as unknown as { ResizeObserver: unknown }).ResizeObserver = class {
    observe() {}
    unobserve() {}
    disconnect() {}
  }
})

function ControlledPicker({
  initial = '',
  onChangeSpy,
  ...props
}: Omit<React.ComponentProps<typeof DateTimePicker>, 'value' | 'onChange'> & {
  initial?: string
  onChangeSpy?: (value: string) => void
}) {
  const [value, setValue] = React.useState(initial)
  return (
    <DateTimePicker
      aria-label="过期时间"
      {...props}
      value={value}
      onChange={(e) => {
        setValue(e.target.value)
        onChangeSpy?.(e.target.value)
      }}
    />
  )
}

/** 断言 shadcn 自绘面板的关键元素齐全（含左右箭头、时分秒下拉、现在/确定） */
function expectShadcnPanel(options: { withTime?: boolean; withSeconds?: boolean; withNow?: boolean } = {}) {
  expect(screen.getByTestId('datetime-picker-panel')).toBeTruthy()
  expect(screen.getByRole('button', { name: '上个月' })).toBeTruthy()
  expect(screen.getByRole('button', { name: '下个月' })).toBeTruthy()
  if (options.withTime !== false) {
    expect(screen.getByLabelText('时')).toBeTruthy()
    expect(screen.getByLabelText('分')).toBeTruthy()
    if (options.withSeconds) expect(screen.getByLabelText('秒')).toBeTruthy()
  }
  expect(screen.getByRole('button', { name: options.withNow === false ? '今天' : '现在' })).toBeTruthy()
  expect(screen.getByRole('button', { name: '确定' })).toBeTruthy()
}

describe('DateTimePicker', () => {
  afterEach(() => {
    jest.restoreAllMocks()
  })

  it('点击输入框任意位置（左/中/右）一律打开 shadcn 自绘面板，绝不调用 showPicker', () => {
    const showPicker = jest.fn()
    render(<DateTimePicker aria-label="过期时间" />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker
    // 隐藏浏览器原生日历图标，避免原生 datetime-local 面板被点击触发
    expect(input.className).toContain('::-webkit-calendar-picker-indicator]:hidden')

    for (const clientX of [4, 120, 320]) {
      fireEvent.click(input, { clientX })
    }

    expect(showPicker).not.toHaveBeenCalled()
    expectShadcnPanel()
  })

  it.each([
    ['Chromium', 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36'],
    ['Safari / iOS', 'Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1'],
    ['Firefox', 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10.15; rv:132.0) Gecko/20100101 Firefox/132.0'],
  ])('%s 下即使存在 showPicker 也只弹出 shadcn 面板', (_name, userAgent) => {
    Object.defineProperty(navigator, 'userAgent', { configurable: true, value: userAgent })
    const showPicker = jest.fn()
    render(<DateTimePicker aria-label="过期时间" />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker

    fireEvent.click(input, { clientX: 150 })

    expect(showPicker).not.toHaveBeenCalled()
    expectShadcnPanel()
  })

  it.each([
    ['聚焦', (input: HTMLInputElement) => fireEvent.focus(input)],
    ['Enter', (input: HTMLInputElement) => fireEvent.keyDown(input, { key: 'Enter' })],
    ['ArrowDown', (input: HTMLInputElement) => fireEvent.keyDown(input, { key: 'ArrowDown' })],
    ['Alt+ArrowDown', (input: HTMLInputElement) => fireEvent.keyDown(input, { key: 'ArrowDown', altKey: true })],
  ])('%s 打开 shadcn 自绘面板且不调用 showPicker', (_name, trigger) => {
    const showPicker = jest.fn()
    render(<ControlledPicker initial="2026-03-10T08:30" />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker

    trigger(input)

    expect(showPicker).not.toHaveBeenCalled()
    expectShadcnPanel()
    expect(screen.getByText('2026年3月')).toBeTruthy()
    expect(screen.getByRole('button', { name: '2026年3月10日' }).getAttribute('aria-pressed')).toBe('true')
  })

  it('shadcn 面板选择日期与时间后输出 yyyy-MM-ddTHH:mm，确定后关闭并归还焦点且不重复弹开', async () => {
    const showPicker = jest.fn()
    const onChangeSpy = jest.fn()
    render(<ControlledPicker initial="2026-03-10T08:30" onChangeSpy={onChangeSpy} />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker

    fireEvent.click(input, { clientX: 60 })
    fireEvent.click(screen.getByRole('button', { name: '2026年3月15日' }))
    expect(onChangeSpy).toHaveBeenLastCalledWith('2026-03-15T08:30')
    expect(input.value).toBe('2026-03-15T08:30')

    fireEvent.change(screen.getByLabelText('时'), { target: { value: '14' } })
    expect(onChangeSpy).toHaveBeenLastCalledWith('2026-03-15T14:30')

    fireEvent.click(screen.getByRole('button', { name: '确定' }))
    await waitFor(() => expect(screen.queryByTestId('datetime-picker-panel')).toBeNull())
    expect(document.activeElement).toBe(input)
    expect(screen.queryByTestId('datetime-picker-panel')).toBeNull()
    expect(showPicker).not.toHaveBeenCalled()
  })

  it('step=1 时面板保留秒精度，输出 yyyy-MM-ddTHH:mm:ss', () => {
    const showPicker = jest.fn()
    const onChangeSpy = jest.fn()
    render(<ControlledPicker initial="2026-03-10T08:30:05" step={1} onChangeSpy={onChangeSpy} />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker
    fireEvent.click(input)

    expectShadcnPanel({ withSeconds: true })
    fireEvent.click(screen.getByRole('button', { name: '2026年3月12日' }))
    expect(onChangeSpy).toHaveBeenLastCalledWith('2026-03-12T08:30:05')

    fireEvent.change(screen.getByLabelText('秒'), { target: { value: '9' } })
    expect(onChangeSpy).toHaveBeenLastCalledWith('2026-03-12T08:30:09')
    expect(showPicker).not.toHaveBeenCalled()
  })

  it('type="date" 时面板仅选择日期，输出 yyyy-MM-dd', () => {
    const showPicker = jest.fn()
    const onChangeSpy = jest.fn()
    render(<ControlledPicker type="date" initial="2026-03-10" onChangeSpy={onChangeSpy} />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker
    fireEvent.click(input)

    expectShadcnPanel({ withTime: false, withNow: false })
    expect(screen.queryByLabelText('时')).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: '2026年3月20日' }))
    expect(onChangeSpy).toHaveBeenLastCalledWith('2026-03-20')
    expect(showPicker).not.toHaveBeenCalled()
  })

  it('allowClear 的清除按钮清空值且不弹出选择面板', () => {
    const showPicker = jest.fn()
    const onChange = jest.fn()
    render(
      <DateTimePicker
        aria-label="过期时间"
        allowClear
        defaultValue="2026-03-10T08:30"
        onChange={onChange}
      />,
    )
    const input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker
    expect(screen.getByLabelText('过期时间')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: '清除' }))

    expect(onChange).toHaveBeenCalledTimes(1)
    expect((onChange.mock.calls[0] as unknown as [{ target: { value: string } }])[0].target.value).toBe('')
    expect(screen.queryByTestId('datetime-picker-panel')).toBeNull()
    expect(showPicker).not.toHaveBeenCalled()
  })

  it('面板的清空按钮输出空字符串并关闭面板', async () => {
    const showPicker = jest.fn()
    const onChangeSpy = jest.fn()
    render(<ControlledPicker allowClear initial="2026-03-10T08:30" onChangeSpy={onChangeSpy} />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker
    fireEvent.click(input)

    fireEvent.click(screen.getByRole('button', { name: '清空' }))

    expect(onChangeSpy).toHaveBeenLastCalledWith('')
    expect(showPicker).not.toHaveBeenCalled()
    await waitFor(() => expect(screen.queryByTestId('datetime-picker-panel')).toBeNull())
  })

  it('非受控模式选择日期后保留自绘面板输出格式', () => {
    const onChange = jest.fn()
    render(<DateTimePicker aria-label="过期时间" defaultValue="2026-03-10T08:30" onChange={onChange} />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement

    fireEvent.click(input)
    fireEvent.click(screen.getByRole('button', { name: '2026年3月11日' }))

    expect(input.value).toBe('2026-03-11T08:30')
    expect((onChange.mock.calls.at(-1) as unknown as [{ target: { value: string } }])[0].target.value).toBe('2026-03-11T08:30')
  })

  it('disabled / readOnly 状态下点击、聚焦和按键均不弹面板、不调用 showPicker', () => {
    const showPicker = jest.fn()
    const { rerender } = render(<DateTimePicker aria-label="过期时间" disabled />)
    let input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker
    fireEvent.click(input)
    fireEvent.focus(input)
    fireEvent.keyDown(input, { key: 'Enter' })
    expect(showPicker).not.toHaveBeenCalled()
    expect(screen.queryByTestId('datetime-picker-panel')).toBeNull()

    rerender(<DateTimePicker aria-label="过期时间" readOnly />)
    input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker
    fireEvent.click(input)
    fireEvent.focus(input)
    fireEvent.keyDown(input, { key: 'ArrowDown' })
    expect(showPicker).not.toHaveBeenCalled()
    expect(screen.queryByTestId('datetime-picker-panel')).toBeNull()
  })

  it('键盘可访问：聚焦即打开、方向键移动日历焦点、Esc 关闭并归还焦点、ArrowDown 重新打开', async () => {
    const showPicker = jest.fn()
    render(<ControlledPicker initial="2026-03-10T08:30" />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker

    act(() => input.focus())
    expectShadcnPanel()

    const initialDay = document.activeElement as HTMLButtonElement
    expect(initialDay.getAttribute('data-day')).toBe('2026-03-10')
    fireEvent.keyDown(initialDay, { key: 'ArrowRight' })
    await waitFor(() => {
      expect((document.activeElement as HTMLElement).getAttribute('data-day')).toBe('2026-03-11')
    })
    fireEvent.keyDown(document.activeElement!, { key: 'ArrowDown' })
    await waitFor(() => {
      expect((document.activeElement as HTMLElement).getAttribute('data-day')).toBe('2026-03-18')
    })

    fireEvent.keyDown(document.activeElement!, { key: 'Escape' })
    await waitFor(() => expect(screen.queryByTestId('datetime-picker-panel')).toBeNull())
    expect(document.activeElement).toBe(input)
    expect(screen.queryByTestId('datetime-picker-panel')).toBeNull()

    fireEvent.keyDown(input, { key: 'ArrowDown' })
    expectShadcnPanel()
    expect(showPicker).not.toHaveBeenCalled()
  })
})

describe('TextField 集成 datetime-local', () => {
  it('label 关联输入框、点击任意位置弹 shadcn 面板、必填校验保持不变', async () => {
    const showPicker = jest.fn()
    const onSubmit = jest.fn()
    const schema = z.object({ expiresAt: z.string().min(1, '请填写过期时间') })
    function FormHarness() {
      const form = useForm<{ expiresAt: string }>({
        defaultValues: { expiresAt: '' },
        resolver: zodResolver(schema),
      })
      return (
        <Form {...form}>
          <form onSubmit={form.handleSubmit(onSubmit)}>
            <TextField
              control={form.control}
              name="expiresAt"
              label="过期时间"
              type="datetime-local"
              required
            />
            <button type="submit">提交</button>
          </form>
        </Form>
      )
    }

    render(<FormHarness />)
    const input = screen.getByLabelText(/过期时间/) as HTMLInputElement
    input.showPicker = showPicker
    expect(input.type).toBe('datetime-local')

    fireEvent.click(input, { clientX: 90 })
    expectShadcnPanel()
    fireEvent.keyDown(document.activeElement!, { key: 'Escape' })

    fireEvent.click(screen.getByRole('button', { name: '提交' }))
    await waitFor(() => expect(screen.getByText('请填写过期时间')).toBeTruthy())
    expect(onSubmit).not.toHaveBeenCalled()

    fireEvent.click(input)
    fireEvent.click(screen.getByRole('button', { name: '现在' }))
    fireEvent.click(screen.getByRole('button', { name: '提交' }))
    await waitFor(() => expect(onSubmit).toHaveBeenCalledTimes(1))
    const submitted = (onSubmit.mock.calls[0] as unknown as [{ expiresAt: string }])[0]
    expect(submitted.expiresAt).toMatch(/^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/)
    expect(showPicker).not.toHaveBeenCalled()
  })
})
