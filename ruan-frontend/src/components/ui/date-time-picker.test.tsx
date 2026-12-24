import { afterEach, beforeAll, beforeEach, describe, expect, it, jest } from '@jest/globals'
import { fireEvent, render, screen, waitFor } from '@testing-library/react'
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

describe('DateTimePicker', () => {
  const originalUserAgent = navigator.userAgent

  beforeEach(() => {
    Object.defineProperty(navigator, 'userAgent', {
      configurable: true,
      value: originalUserAgent,
    })
  })

  afterEach(() => {
    jest.restoreAllMocks()
    Object.defineProperty(navigator, 'userAgent', {
      configurable: true,
      value: originalUserAgent,
    })
  })

  it('点击输入框任意位置（左/中/右）均在用户手势中调用原生 showPicker', () => {
    const showPicker = jest.fn()
    render(<DateTimePicker aria-label="过期时间" />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker

    for (const clientX of [4, 120, 320]) {
      fireEvent.click(input, { clientX })
    }

    expect(showPicker).toHaveBeenCalledTimes(3)
    expect(screen.queryByTestId('datetime-picker-panel')).toBeNull()
  })

  it.each([
    ['NotAllowedError', new DOMException('需要用户手势', 'NotAllowedError')],
    ['NotSupportedError', new DOMException('该类型不支持原生选择器', 'NotSupportedError')],
  ])('showPicker 抛出 %s 时自动回退到兜底面板', (_name, error) => {
    const showPicker = jest.fn(() => {
      throw error
    })
    render(<DateTimePicker aria-label="过期时间" />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker

    fireEvent.click(input, { clientX: 150 })

    expect(showPicker).toHaveBeenCalledTimes(1)
    expect(screen.getByTestId('datetime-picker-panel')).toBeTruthy()
  })

  it('浏览器不支持 showPicker 时点击输入框任意位置打开兜底面板', () => {
    render(<ControlledPicker initial="2026-03-10T08:30" />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement
    expect(typeof input.showPicker).toBe('undefined')

    fireEvent.click(input, { clientX: 100 })

    expect(screen.getByTestId('datetime-picker-panel')).toBeTruthy()
    expect(screen.getByText('2026年3月')).toBeTruthy()
    expect(screen.getByRole('button', { name: '2026年3月10日' }).getAttribute('aria-pressed')).toBe('true')
  })

  it('Safari / iOS 下即使存在 showPicker 也直接使用兜底面板', () => {
    Object.defineProperty(navigator, 'userAgent', {
      configurable: true,
      value: 'Mozilla/5.0 (iPhone; CPU iPhone OS 17_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Version/17.0 Mobile/15E148 Safari/604.1',
    })
    const showPicker = jest.fn()
    render(<DateTimePicker aria-label="过期时间" />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker

    fireEvent.click(input)

    expect(showPicker).not.toHaveBeenCalled()
    expect(screen.getByTestId('datetime-picker-panel')).toBeTruthy()
  })

  it('兜底面板选择日期与时间后输出 yyyy-MM-ddTHH:mm，确定后关闭并归还焦点', async () => {
    const onChangeSpy = jest.fn()
    render(<ControlledPicker initial="2026-03-10T08:30" onChangeSpy={onChangeSpy} />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement

    fireEvent.click(input, { clientX: 60 })
    fireEvent.click(screen.getByRole('button', { name: '2026年3月15日' }))
    expect(onChangeSpy).toHaveBeenLastCalledWith('2026-03-15T08:30')
    expect(input.value).toBe('2026-03-15T08:30')

    fireEvent.change(screen.getByLabelText('时'), { target: { value: '14' } })
    expect(onChangeSpy).toHaveBeenLastCalledWith('2026-03-15T14:30')

    fireEvent.click(screen.getByRole('button', { name: '确定' }))
    await waitFor(() => expect(screen.queryByTestId('datetime-picker-panel')).toBeNull())
    expect(document.activeElement).toBe(input)
  })

  it('step=1 时兜底面板保留秒精度，输出 yyyy-MM-ddTHH:mm:ss', () => {
    const onChangeSpy = jest.fn()
    render(<ControlledPicker initial="2026-03-10T08:30:05" step={1} onChangeSpy={onChangeSpy} />)
    fireEvent.click(screen.getByLabelText('过期时间') as HTMLInputElement)

    expect(screen.getByLabelText('秒')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: '2026年3月12日' }))
    expect(onChangeSpy).toHaveBeenLastCalledWith('2026-03-12T08:30:05')

    fireEvent.change(screen.getByLabelText('秒'), { target: { value: '9' } })
    expect(onChangeSpy).toHaveBeenLastCalledWith('2026-03-12T08:30:09')
  })

  it('type="date" 时兜底面板仅选择日期，输出 yyyy-MM-dd', () => {
    const onChangeSpy = jest.fn()
    render(<ControlledPicker type="date" initial="2026-03-10" onChangeSpy={onChangeSpy} />)
    fireEvent.click(screen.getByLabelText('过期时间') as HTMLInputElement)

    expect(screen.queryByLabelText('时')).toBeNull()
    fireEvent.click(screen.getByRole('button', { name: '2026年3月20日' }))
    expect(onChangeSpy).toHaveBeenLastCalledWith('2026-03-20')
  })

  it('allowClear 的清除按钮清空值且不弹出选择面板', () => {
    const onChange = jest.fn()
    render(
      <DateTimePicker
        aria-label="过期时间"
        allowClear
        defaultValue="2026-03-10T08:30"
        onChange={onChange}
      />,
    )
    expect(screen.getByLabelText('过期时间')).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: '清除' }))

    expect(onChange).toHaveBeenCalledTimes(1)
    expect((onChange.mock.calls[0] as unknown as [{ target: { value: string } }])[0].target.value).toBe('')
    expect(screen.queryByTestId('datetime-picker-panel')).toBeNull()
  })

  it('兜底面板的清空按钮输出空字符串并关闭面板', async () => {
    const onChangeSpy = jest.fn()
    render(<ControlledPicker allowClear initial="2026-03-10T08:30" onChangeSpy={onChangeSpy} />)
    fireEvent.click(screen.getByLabelText('过期时间') as HTMLInputElement)

    fireEvent.click(screen.getByRole('button', { name: '清空' }))

    expect(onChangeSpy).toHaveBeenLastCalledWith('')
    await waitFor(() => expect(screen.queryByTestId('datetime-picker-panel')).toBeNull())
  })

  it('disabled / readOnly 状态下点击和按键均不弹面板、不调用 showPicker', () => {
    const showPicker = jest.fn()
    const { rerender } = render(<DateTimePicker aria-label="过期时间" disabled />)
    let input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker
    fireEvent.click(input)
    fireEvent.keyDown(input, { key: 'Enter' })
    expect(showPicker).not.toHaveBeenCalled()
    expect(screen.queryByTestId('datetime-picker-panel')).toBeNull()

    rerender(<DateTimePicker aria-label="过期时间" readOnly />)
    input = screen.getByLabelText('过期时间') as HTMLInputElement
    input.showPicker = showPicker
    fireEvent.click(input)
    fireEvent.keyDown(input, { key: 'ArrowDown' })
    expect(showPicker).not.toHaveBeenCalled()
    expect(screen.queryByTestId('datetime-picker-panel')).toBeNull()
  })

  it('键盘可访问：Tab 可达、Enter/ArrowDown 打开、方向键移动日历焦点、Esc 关闭并归还焦点', async () => {
    render(<ControlledPicker initial="2026-03-10T08:30" />)
    const input = screen.getByLabelText('过期时间') as HTMLInputElement

    input.focus()
    expect(document.activeElement).toBe(input)
    fireEvent.keyDown(input, { key: 'Enter' })
    expect(screen.getByTestId('datetime-picker-panel')).toBeTruthy()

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

    fireEvent.keyDown(input, { key: 'ArrowDown' })
    expect(screen.getByTestId('datetime-picker-panel')).toBeTruthy()
  })
})

describe('TextField 集成 datetime-local', () => {
  it('label 关联输入框、点击任意位置弹兜底面板、必填校验保持不变', async () => {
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
    expect(input.type).toBe('datetime-local')

    fireEvent.click(input, { clientX: 90 })
    expect(screen.getByTestId('datetime-picker-panel')).toBeTruthy()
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
  })
})
