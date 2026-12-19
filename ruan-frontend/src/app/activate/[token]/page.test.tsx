import { afterEach, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest
import { fireEvent, render, screen, waitFor } from '@testing-library/react'

jest.mock('@/lib/auth', () => ({
  authApi: {
    activate: jest.fn(),
  },
}))

// 覆盖 jest.setup 的 next/navigation mock（其中没有 useParams），供激活页读取 token
let paramsMock: { token?: string } = { token: 'valid-token' }
jest.mock('next/navigation', () => ({
  useParams: () => paramsMock,
}))

import ActivatePage, { activateErrorMessage } from '@/app/activate/[token]/page'
import { authApi } from '@/lib/auth'

const mockedActivate = authApi.activate as unknown as ReturnType<typeof jest.fn>

describe('ActivatePage', () => {
  beforeEach(() => {
    jest.clearAllMocks()
    paramsMock = { token: 'valid-token' }
  })

  afterEach(() => {
    jest.restoreAllMocks()
  })

  it('激活中：展示加载态', () => {
    // 永不 resolve，保持 loading
    mockedActivate.mockReturnValue(new Promise(() => {}))
    render(<ActivatePage />)

    expect(screen.getByText('正在激活...')).not.toBeNull()
    expect(mockedActivate).toHaveBeenCalledWith('valid-token')
  })

  it('激活成功：展示成功文案与 /login 引导链接', async () => {
    mockedActivate.mockResolvedValue({ data: '激活成功' })
    render(<ActivatePage />)

    expect(await screen.findByText('激活成功')).not.toBeNull()
    expect(screen.getByText('账户激活成功，请登录。')).not.toBeNull()
    expect(screen.getByRole('link', { name: '前往登录' }).getAttribute('href')).toBe('/login')
  })

  it('token 无效：展示失败文案与回登录/重新注册入口', async () => {
    mockedActivate.mockRejectedValue(new Error('激活链接错误'))
    render(<ActivatePage />)

    expect(await screen.findByText('激活失败')).not.toBeNull()
    expect(screen.getByText('激活链接无效，请确认链接是否完整或联系管理员。')).not.toBeNull()
    expect(screen.getByRole('link', { name: '返回登录' }).getAttribute('href')).toBe('/login')
    expect(screen.getByRole('link', { name: '重新注册' }).getAttribute('href')).toBe('/register')
  })

  it('token 过期失效：展示过期文案', async () => {
    mockedActivate.mockRejectedValue(new Error('激活链接失效'))
    render(<ActivatePage />)

    await waitFor(() => {
      expect(screen.getByText('激活失败')).not.toBeNull()
    })
    expect(screen.getByText('激活链接已失效或已过期，请重新注册或联系管理员重新发送激活邮件。')).not.toBeNull()
  })

  it('StrictMode 双调用同一个 token 只发一次激活请求', async () => {
    mockedActivate.mockResolvedValue({ data: '激活成功' })
    render(<ActivatePage />)

    expect(await screen.findByText('激活成功')).not.toBeNull()
    expect(mockedActivate).toHaveBeenCalledTimes(1)
  })

  it('同一页面从一个 token 导航到另一个 token 时重新激活', async () => {
    mockedActivate.mockResolvedValue({ data: '激活成功' })
    const { rerender } = render(<ActivatePage />)
    expect(await screen.findByText('激活成功')).not.toBeNull()
    expect(mockedActivate).toHaveBeenCalledWith('valid-token')

    paramsMock = { token: 'another-token' }
    mockedActivate.mockRejectedValueOnce(new Error('激活链接失效'))
    rerender(<ActivatePage />)

    expect(await screen.findByText('激活失败')).not.toBeNull()
    expect(mockedActivate).toHaveBeenCalledTimes(2)
    expect(mockedActivate).toHaveBeenLastCalledWith('another-token')
    expect(screen.getByText('激活链接已失效或已过期，请重新注册或联系管理员重新发送激活邮件。')).not.toBeNull()
  })

  it('激活失败时提供「重试激活」按钮，点击后重新发起激活请求', async () => {
    mockedActivate.mockRejectedValueOnce(new Error('系统繁忙'))
    render(<ActivatePage />)

    expect(await screen.findByText('激活失败')).not.toBeNull()
    expect(screen.getByText('系统繁忙')).not.toBeNull()
    expect(mockedActivate).toHaveBeenCalledTimes(1)

    mockedActivate.mockResolvedValueOnce({ data: '激活成功' })
    fireEvent.click(screen.getByRole('button', { name: /重试激活/ }))

    expect(await screen.findByText('激活成功')).not.toBeNull()
    expect(mockedActivate).toHaveBeenCalledTimes(2)

    // 成功后不再展示重试按钮
    expect(screen.queryByRole('button', { name: /重试激活/ })).toBeNull()
  })
})

describe('activateErrorMessage', () => {
  it('无消息返回通用失败文案', () => {
    expect(activateErrorMessage(undefined)).toBe('激活失败，请稍后重试')
  })

  it('失效/过期文案归类为过期提示', () => {
    expect(activateErrorMessage('激活链接失效')).toContain('已失效或已过期')
    expect(activateErrorMessage('激活链接已过期')).toContain('已失效或已过期')
  })

  it('激活链接错误归类为无效提示', () => {
    expect(activateErrorMessage('激活链接错误')).toContain('激活链接无效')
  })

  it('其他错误原样返回', () => {
    expect(activateErrorMessage('系统繁忙')).toBe('系统繁忙')
  })
})
