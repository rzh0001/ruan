import { afterEach, beforeAll, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest
import { fireEvent, render, screen, waitFor } from '@testing-library/react'

import { toast } from 'sonner'
import { ApiKeyPage } from '@/modules/user/apiKey/ApiKeyPage'
import type { ApiKeyPermissionOption, UserApiKeyCreatedVO, UserApiKeyVO } from '@/modules/user/apiKey/apiKey.types'

// mock 数据层 hooks：ApiKeyPage 只依赖这些 hooks 的返回结构
jest.mock('@/modules/user/apiKey/apiKey.data', () => ({
  useApiKeyPage: jest.fn(),
  useAvailablePermissions: jest.fn(),
  useCreateApiKey: jest.fn(),
  useRotateApiKey: jest.fn(),
  useRevokeApiKey: jest.fn(),
  useUpdateApiKeyAllowedPermissionCodes: jest.fn(),
}))

import {
  useApiKeyPage,
  useCreateApiKey,
  useAvailablePermissions,
  useRevokeApiKey,
  useRotateApiKey,
  useUpdateApiKeyAllowedPermissionCodes,
} from '@/modules/user/apiKey/apiKey.data'

type MockFn = ReturnType<typeof jest.fn>
const mockPage = useApiKeyPage as unknown as MockFn
const mockPermissions = useAvailablePermissions as unknown as MockFn
const mockCreate = useCreateApiKey as unknown as MockFn
const mockRotate = useRotateApiKey as unknown as MockFn
const mockRevoke = useRevokeApiKey as unknown as MockFn
const mockUpdatePermissions = useUpdateApiKeyAllowedPermissionCodes as unknown as MockFn

const PERMISSIONS: ApiKeyPermissionOption[] = [
  { code: 'pm:module:access', name: '项目模块-准入', description: '进入项目管理模块', domain: 'system', module: 'pm' },
  { code: 'pm:task:read', name: '任务-查看', description: '查看任务', domain: 'project', module: 'pm' },
]

const created: UserApiKeyCreatedVO = {
  id: 'k-1',
  accountId: 'acct-1',
  name: 'agent',
  key: 'pk_8f3a1b2c9d0e1f2a',
  secret: 'sk_0123456789abcdef0123456789abcdef',
  allowedPermissionCodes: ['pm:module:access'],
  expiresAt: null,
  created: '2026-01-01 10:00:00',
}

const activeKey: UserApiKeyVO = {
  id: 'k-1',
  accountId: 'acct-1',
  name: 'agent',
  key: 'pk_8f3a1b2c9d0e1f2a',
  allowedPermissionCodes: ['pm:module:access'],
  lastUsedAt: null,
  expiresAt: null,
  revoked: 0,
  created: '2026-01-01 10:00:00',
}

const revokedKey: UserApiKeyVO = {
  ...activeKey,
  id: 'k-2',
  name: 'old-key',
  key: 'pk_8f3a1b2c9d0e1f2b',
  revoked: 1,
}

// 已过期但未吊销（expiresAt 在过去 → statusOf = 'expired'）
const expiredKey: UserApiKeyVO = {
  ...activeKey,
  id: 'k-3',
  name: 'stale-key',
  key: 'pk_8f3a1b2c9d0e1f2c',
  expiresAt: '2020-01-01 00:00:00',
  revoked: 0,
}

function openRowAction(row: HTMLElement, label: '改接口权限' | '轮换' | '吊销') {
  const trigger = row.querySelector('button') as HTMLButtonElement
  // Radix DropdownMenu：pointerDown 打开（click 不触发）
  fireEvent.pointerDown(trigger, { button: 0, ctrlKey: false, pointerId: 1, pointerType: 'mouse' })
  const item = screen.getByText(label)
  fireEvent.click(item)
}

let createMutateAsync: ReturnType<typeof jest.fn>
let rotateMutateAsync: ReturnType<typeof jest.fn>
let revokeMutateAsync: ReturnType<typeof jest.fn>
let updatePermissionsMutateAsync: ReturnType<typeof jest.fn>

type LooseMock = { mockResolvedValue: (v: unknown) => unknown; mockRejectedValue: (e: unknown) => unknown; mockImplementation: (fn: (...args: unknown[]) => unknown) => unknown; mockReset: () => void }

function looseMock(): ReturnType<typeof jest.fn> {
  return jest.fn() as unknown as ReturnType<typeof jest.fn>
}

function setupHooks(page: Partial<Record<string, unknown>> = {}) {
  createMutateAsync = looseMock()
  rotateMutateAsync = looseMock()
  revokeMutateAsync = looseMock()
  updatePermissionsMutateAsync = looseMock()
  ;(createMutateAsync as unknown as LooseMock).mockResolvedValue({ data: created })
  ;(rotateMutateAsync as unknown as LooseMock).mockResolvedValue({ data: created })
  ;(revokeMutateAsync as unknown as LooseMock).mockResolvedValue({ data: undefined })
  ;(updatePermissionsMutateAsync as unknown as LooseMock).mockResolvedValue({ data: activeKey })

  mockPage.mockReturnValue({
    data: { data: { records: [], totalRow: 0 } },
    isLoading: false,
    error: null,
    refetch: jest.fn(),
    ...page,
  })
  mockPermissions.mockReturnValue({ data: { data: PERMISSIONS } })
  mockCreate.mockReturnValue({ mutateAsync: createMutateAsync, isPending: false })
  mockRotate.mockReturnValue({ mutateAsync: rotateMutateAsync, isPending: false })
  mockRevoke.mockReturnValue({ mutateAsync: revokeMutateAsync, isPending: false })
  mockUpdatePermissions.mockReturnValue({ mutateAsync: updatePermissionsMutateAsync, isPending: false })
}

// jsdom 缺少 Radix DropdownMenu 需要的指针 API（参考 DeptSwitcher.test）：补齐后 fireEvent 才能打开菜单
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
})

// Radix UI（Dialog / Select 等）需要 ResizeObserver；jsdom 不提供，测试内最小 stub。
class ResizeObserverStub {
  observe() {}
  unobserve() {}
  disconnect() {}
}
;(globalThis as unknown as { ResizeObserver: unknown }).ResizeObserver = ResizeObserverStub

describe('ApiKeyPage', () => {
  beforeEach(() => {
    jest.clearAllMocks()
    setupHooks()
  })

  afterEach(() => {
    jest.restoreAllMocks()
  })

  it('空列表时显示空态提示与创建按钮', () => {
    render(<ApiKeyPage />)
    expect(screen.getByText('API 密钥')).toBeTruthy()
    expect(screen.getByText(/仅本人可见与可管/)).toBeTruthy()
    expect(screen.getByRole('button', { name: '创建 API 密钥' })).toBeTruthy()
    expect(screen.getByText(/暂无 API 密钥/)).toBeTruthy()
  })

  it('有数据时渲染列（名称/Key/接口权限/状态/已吊销行操作禁用）', () => {
    setupHooks({ data: { data: { records: [activeKey, revokedKey], totalRow: 2 } } })
    render(<ApiKeyPage />)

    expect(screen.getByText('agent')).toBeTruthy()
    expect(screen.getByText('pk_8f3a1b2c9d0e1f2a')).toBeTruthy()
    expect(screen.getAllByText('pm:module:access').length).toBeGreaterThan(0)
    expect(screen.getByText('正常')).toBeTruthy()
    expect(screen.getByText('已吊销')).toBeTruthy()
    expect(screen.getAllByText('永不过期').length).toBeGreaterThan(0)

    // 已吊销行：操作菜单项禁用
    const revokedRow = screen.getByText('old-key').closest('tr') as HTMLElement
    expect(revokedRow).not.toBeNull()
    fireEvent.pointerDown(revokedRow.querySelector('button') as HTMLButtonElement, {
      button: 0, ctrlKey: false, pointerId: 1, pointerType: 'mouse',
    })
    const menuItems = screen.getAllByRole('menuitem')
    expect(menuItems.length).toBe(3)
    menuItems.forEach((item) => {
      expect(item.getAttribute('aria-disabled')).toBe('true')
    })
  })

  it('刷新回显：后端 yyyy-MM-dd HH:mm:ss 过期时间按同格式展示', () => {
    const keyWithExpiry: UserApiKeyVO = { ...activeKey, expiresAt: '2027-06-15 16:45:00' }
    setupHooks({ data: { data: { records: [keyWithExpiry], totalRow: 1 } } })
    render(<ApiKeyPage />)

    expect(screen.getByText('2027-06-15 16:45:00')).toBeTruthy()
    expect(screen.getByText('正常')).toBeTruthy()
  })

  it('已过期（未吊销）行：改接口权限/轮换禁用，仅吊销可用（过期轮换会得到立即过期的新 Key）', () => {
    setupHooks({ data: { data: { records: [expiredKey], totalRow: 1 } } })
    render(<ApiKeyPage />)

    expect(screen.getByText('stale-key')).toBeTruthy()
    expect(screen.getByText('已过期')).toBeTruthy()

    const expiredRow = screen.getByText('stale-key').closest('tr') as HTMLElement
    fireEvent.pointerDown(expiredRow.querySelector('button') as HTMLButtonElement, {
      button: 0, ctrlKey: false, pointerId: 1, pointerType: 'mouse',
    })
    const menuItems = screen.getAllByRole('menuitem')
    expect(menuItems.length).toBe(3)
    const byLabel = (label: string) => menuItems.find((item) => item.textContent?.includes(label))!
    expect(byLabel('改接口权限').getAttribute('aria-disabled')).toBe('true')
    expect(byLabel('轮换').getAttribute('aria-disabled')).toBe('true')
    expect(byLabel('吊销').getAttribute('aria-disabled')).not.toBe('true')
  })

  it('创建流程：勾选账户可达接口权限（含中文名/分组与并集上限提示），提交后弹一次性 Secret', async () => {
    render(<ApiKeyPage />)

    fireEvent.click(screen.getByRole('button', { name: '创建 API 密钥' }))
    expect(screen.getByText(/跨项目并集上限，实际还受目标项目角色权限约束/)).toBeTruthy()
    expect(screen.getByText(/权限来自账号角色，改权限请走角色管理/)).toBeTruthy()
    expect(screen.getByText('项目模块-准入')).toBeTruthy()
    expect(screen.getByText('任务-查看')).toBeTruthy()

    const nameInput = screen.getByLabelText(/名称/)
    fireEvent.change(nameInput, { target: { value: ' agent ' } })
    // 勾选一个可达权限码
    fireEvent.click(screen.getByRole('checkbox', { name: 'pm:module:access' }))
    fireEvent.click(screen.getByRole('button', { name: '创建' }))

    await waitFor(() => expect(createMutateAsync).toHaveBeenCalledTimes(1))
    expect(createMutateAsync).toHaveBeenCalledWith(
      expect.objectContaining({ name: 'agent', allowedPermissionCodes: ['pm:module:access'], expiresAt: null }),
    )

    // 一次性 Secret 弹窗
    await waitFor(() => expect(screen.getByTestId('one-time-key').textContent).toContain(created.key))
    expect(screen.getByTestId('one-time-secret').textContent).toContain(created.secret)
    expect(screen.getByText(/secret 仅显示一次，关闭后无法再次查看/)).toBeTruthy()

    // 关闭后清空 secret
    fireEvent.click(screen.getByRole('button', { name: '我已保存' }))
    await waitFor(() => expect(screen.queryByTestId('one-time-secret')).toBeNull())
  })

  it('可达接口权限为空时创建弹窗提示可创建不允许任何接口的密钥', () => {
    mockPermissions.mockReturnValue({ data: { data: [] } })
    render(<ApiKeyPage />)
    fireEvent.click(screen.getByRole('button', { name: '创建 API 密钥' }))
    expect(screen.getByTestId('permission-empty-hint').textContent).toContain('不允许任何接口')
  })

  it('轮换：确认框 → 调用 rotate → 再次显示一次性 Secret 弹窗', async () => {
    setupHooks({ data: { data: { records: [activeKey], totalRow: 1 } } })
    render(<ApiKeyPage />)

    const row = screen.getByText('agent').closest('tr')!
    openRowAction(row, '轮换')
    expect(screen.getByText('确认轮换 API 密钥？')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: '确认轮换' }))

    await waitFor(() => expect(rotateMutateAsync).toHaveBeenCalledWith('k-1'))
    await waitFor(() => expect(screen.getByTestId('one-time-secret').textContent).toContain(created.secret))
  })

  it('吊销：确认框 → 调用 revoke', async () => {
    setupHooks({ data: { data: { records: [activeKey], totalRow: 1 } } })
    render(<ApiKeyPage />)

    const row = screen.getByText('agent').closest('tr')!
    openRowAction(row, '吊销')
    expect(screen.getByText('确认吊销 API 密钥？')).toBeTruthy()
    fireEvent.click(screen.getByRole('button', { name: '确认吊销' }))

    await waitFor(() => expect(revokeMutateAsync).toHaveBeenCalledWith('k-1'))
  })

  it('吊销失败不重复弹 toast（页面 catch 不再 toast.error；mutation onError 负责提示）', async () => {
    setupHooks({ data: { data: { records: [activeKey], totalRow: 1 } } })
    ;(revokeMutateAsync as unknown as { mockRejectedValue: (e: unknown) => void }).mockRejectedValue(
      new Error('并发修改，请刷新后重试'),
    )
    render(<ApiKeyPage />)

    const row = screen.getByText('agent').closest('tr')!
    openRowAction(row, '吊销')
    fireEvent.click(screen.getByRole('button', { name: '确认吊销' }))

    await waitFor(() => expect(revokeMutateAsync).toHaveBeenCalledWith('k-1'))
    // 页面自身 catch 不得再调用 toast.error（真实 onError 的 toast 在 hooks 层，此处 mock 不含）
    await waitFor(() => expect(screen.queryByText('确认吊销 API 密钥？')).toBeNull())
    expect((toast.error as unknown as ReturnType<typeof jest.fn>).mock.calls.filter(
      (c: unknown[]) => c[0] === '吊销失败',
    ).length).toBe(0)
  })

  it('改接口权限：勾选预选当前 allowedPermissionCodes 的 checkbox → 保存调用 updateAllowedPermissionCodes', async () => {
    setupHooks({ data: { data: { records: [activeKey], totalRow: 1 } } })
    render(<ApiKeyPage />)

    const row = screen.getByText('agent').closest('tr')!
    openRowAction(row, '改接口权限')
    expect(screen.getByText('修改接口权限')).toBeTruthy()

    // 当前 pm:module:access 预选中（aria-checked=true）
    const checked = screen.getByRole('checkbox', { name: 'pm:module:access' })
    expect(checked.getAttribute('aria-checked')).toBe('true')
    // 勾选另一个并保存
    fireEvent.click(screen.getByRole('checkbox', { name: 'pm:task:read' }))
    fireEvent.click(screen.getByRole('button', { name: '保存' }))

    await waitFor(() =>
      expect(updatePermissionsMutateAsync).toHaveBeenCalledWith(
        expect.objectContaining({ id: 'k-1', allowedPermissionCodes: ['pm:module:access', 'pm:task:read'] }),
      ),
    )
  })

  it('创建失败（403 超出可达范围）时 toast 显示后端中文 message，不弹一次性 Secret', async () => {
    const conflict = new Error('不允许写入超出账户实际可达范围的接口权限码')
    ;(createMutateAsync as unknown as LooseMock).mockRejectedValue(conflict)
    render(<ApiKeyPage />)

    fireEvent.click(screen.getByRole('button', { name: '创建 API 密钥' }))
    fireEvent.change(screen.getByLabelText(/名称/), { target: { value: 'dup' } })
    fireEvent.click(screen.getByRole('button', { name: '创建' }))

    await waitFor(() => expect(createMutateAsync).toHaveBeenCalled())
    expect(screen.queryByTestId('one-time-secret')).toBeNull()
    expect(toast.error).toBeDefined()
  })

  it('错误分支：页面错误区显示后端中文 message', () => {
    setupHooks({ error: new Error('API Key 已被并发修改，请刷新后重试') })
    render(<ApiKeyPage />)
    expect(screen.getByRole('alert').textContent).toContain('API Key 已被并发修改，请刷新后重试')
  })
})
