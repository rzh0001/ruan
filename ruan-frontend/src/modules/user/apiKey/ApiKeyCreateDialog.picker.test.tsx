import { afterEach, beforeAll, describe, expect, it, jest } from '@jest/globals'
import { fireEvent, render, screen, waitFor } from '@testing-library/react'

import { toApiDateTime, toLocalDateTime } from '@/modules/commons/utils/date-utils'
import { ApiKeyCreateDialog } from './ApiKeyCreateDialog'
import type { ApiKeyPermissionOption, UserApiKeyCreateDto } from './apiKey.types'

const SAMPLE_PERMISSIONS: ApiKeyPermissionOption[] = [
  { code: 'pm:module:access', name: '项目模块-准入', description: '进入项目管理模块', domain: 'system', module: 'pm' },
]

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

describe('ApiKeyCreateDialog 过期时间选择', () => {
  afterEach(() => {
    jest.restoreAllMocks()
  })

  it('点击输入框任意位置弹 shadcn 自绘面板（不调用 showPicker），选择日期时间后提交为 yyyy-MM-dd HH:mm:ss', async () => {
    const onSubmit = jest.fn<(data: UserApiKeyCreateDto) => void>()
    const showPicker = jest.fn()
    render(
      <ApiKeyCreateDialog
        open
        onOpenChange={() => {}}
        availablePermissions={SAMPLE_PERMISSIONS}
        onSubmit={onSubmit}
      />,
    )

    fireEvent.change(screen.getByLabelText(/名称/), { target: { value: 'agent' } })
    const expiresInput = screen.getByLabelText(/过期时间/) as HTMLInputElement
    expiresInput.showPicker = showPicker
    expect(expiresInput.type).toBe('datetime-local')

    fireEvent.click(expiresInput, { clientX: 120 })
    expect(showPicker).not.toHaveBeenCalled()
    expect(screen.getByTestId('datetime-picker-panel')).toBeTruthy()
    expect(screen.getByRole('button', { name: '上个月' })).toBeTruthy()
    expect(screen.getByRole('button', { name: '下个月' })).toBeTruthy()

    fireEvent.click(screen.getByRole('button', { name: '下个月' }))
    const monthLabel = screen.getByText(/^\d{4}年\d{1,2}月$/).textContent!
    const [year, month] = monthLabel.match(/(\d{4})年(\d{1,2})月/)!.slice(1).map(Number)
    fireEvent.click(screen.getByRole('button', { name: `${year}年${month}月15日` }))
    fireEvent.change(screen.getByLabelText('时'), { target: { value: '16' } })
    fireEvent.change(screen.getByLabelText('分'), { target: { value: '45' } })
    fireEvent.change(screen.getByLabelText('秒'), { target: { value: '0' } })
    fireEvent.click(screen.getByRole('button', { name: '确定' }))

    const expectedDate = `${year}-${String(month).padStart(2, '0')}-15T16:45`
    const expectedBackendDate = `${year}-${String(month).padStart(2, '0')}-15 16:45:00`
    expect(expiresInput.value).toBe(expectedDate)

    fireEvent.click(screen.getByRole('button', { name: '创建' }))
    await waitFor(() => expect(onSubmit).toHaveBeenCalledTimes(1))
    expect(onSubmit).toHaveBeenCalledWith(
      expect.objectContaining({ name: 'agent', expiresAt: expectedBackendDate }),
    )
    const submitted = onSubmit.mock.calls[0][0]
    expect(submitted.expiresAt).toBe(toApiDateTime(expectedDate))
    expect(submitted.expiresAt).not.toContain('T')
    expect(showPicker).not.toHaveBeenCalled()
  })

  it('过期时间留空（永不过期）时提交 null；名称为空仍触发校验', async () => {
    const onSubmit = jest.fn<(data: UserApiKeyCreateDto) => void>()
    render(
      <ApiKeyCreateDialog
        open
        onOpenChange={() => {}}
        availablePermissions={[]}
        onSubmit={onSubmit}
      />,
    )

    fireEvent.click(screen.getByRole('button', { name: '创建' }))
    await waitFor(() => expect(screen.getByRole('alert').textContent).toContain('请输入名称'))
    expect(onSubmit).not.toHaveBeenCalled()

    fireEvent.change(screen.getByLabelText(/名称/), { target: { value: 'agent' } })
    fireEvent.click(screen.getByRole('button', { name: '创建' }))
    await waitFor(() => expect(onSubmit).toHaveBeenCalledTimes(1))
    expect(onSubmit).toHaveBeenCalledWith(
      expect.objectContaining({ name: 'agent', expiresAt: null }),
    )
  })

  it('面板提供「清空」按钮（allowClear），清空后输入框为空且提交 expiresAt 为 null', async () => {
    const onSubmit = jest.fn<(data: UserApiKeyCreateDto) => void>()
    render(
      <ApiKeyCreateDialog
        open
        onOpenChange={() => {}}
        availablePermissions={[]}
        onSubmit={onSubmit}
      />,
    )

    fireEvent.change(screen.getByLabelText(/名称/), { target: { value: 'agent' } })
    const expiresInput = screen.getByLabelText(/过期时间/) as HTMLInputElement
    fireEvent.click(expiresInput)
    expect(screen.getByTestId('datetime-picker-panel')).toBeTruthy()

    const clearButton = screen.getByRole('button', { name: '清空' })
    fireEvent.click(clearButton)
    expect(expiresInput.value).toBe('')

    fireEvent.click(screen.getByRole('button', { name: '创建' }))
    await waitFor(() => expect(onSubmit).toHaveBeenCalledTimes(1))
    expect(onSubmit).toHaveBeenCalledWith(
      expect.objectContaining({ name: 'agent', expiresAt: null }),
    )
  })

  it('刷新回显口径一致：后端 yyyy-MM-dd HH:mm:ss 与 datetime-local 互转，关闭重开后不残留旧值', async () => {
    const onSubmit = jest.fn<(data: UserApiKeyCreateDto) => void>()
    const { rerender } = render(
      <ApiKeyCreateDialog
        open
        onOpenChange={() => {}}
        availablePermissions={[]}
        onSubmit={onSubmit}
      />,
    )

    const backendValue = '2027-06-15 16:45:00'
    const localValue = toLocalDateTime(backendValue)
    expect(localValue).toBe('2027-06-15T16:45')
    expect(toApiDateTime(localValue)).toBe(backendValue)

    fireEvent.change(screen.getByLabelText(/名称/), { target: { value: 'agent' } })
    fireEvent.change(screen.getByLabelText(/过期时间/), { target: { value: localValue } })
    expect((screen.getByLabelText(/过期时间/) as HTMLInputElement).value).toBe(localValue)
    fireEvent.click(screen.getByRole('button', { name: '创建' }))
    await waitFor(() => expect(onSubmit).toHaveBeenCalledTimes(1))
    expect(onSubmit).toHaveBeenCalledWith(
      expect.objectContaining({ name: 'agent', expiresAt: backendValue }),
    )

    rerender(
      <ApiKeyCreateDialog
        open={false}
        onOpenChange={() => {}}
        availablePermissions={[]}
        onSubmit={onSubmit}
      />,
    )
    rerender(
      <ApiKeyCreateDialog
        open
        onOpenChange={() => {}}
        availablePermissions={[]}
        onSubmit={onSubmit}
      />,
    )
    expect((screen.getByLabelText(/过期时间/) as HTMLInputElement).value).toBe('')
    expect((screen.getByLabelText(/名称/) as HTMLInputElement).value).toBe('')
  })
})
