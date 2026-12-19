import { afterEach, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest
import { act, fireEvent, render, screen, waitFor } from '@testing-library/react'

jest.mock('next/image', () => ({
  __esModule: true,
  default: (props: Record<string, unknown>) => {
    // eslint-disable-next-line @next/next/no-img-element
    return <img alt={String(props.alt ?? '')} />
  },
}))

jest.mock('@/modules/file/file.api', () => ({
  publicShareApi: {
    getInfo: jest.fn(),
  },
}))

// 覆盖 jest.setup 的 next/navigation mock（其中没有 useParams），供分享页读取 shareCode
jest.mock('next/navigation', () => ({
  useParams: () => ({ shareCode: '23c69bf18f91471c' }),
}))

import SharePreviewPage, { isPasswordError, shareErrorMessage } from '@/app/share/[shareCode]/page'
import { publicShareApi } from '@/modules/file/file.api'
import type { ShareFileVO } from '@/modules/file/file.types'

const getInfoMock = publicShareApi.getInfo as unknown as ReturnType<typeof jest.fn>

const baseInfo: ShareFileVO = {
  fileId: 'f-1',
  fileName: 'share_test.txt',
  fileSize: 22,
  extension: 'txt',
  mimeType: 'text/plain',
  shareType: 2,
  shareCode: '23c69bf18f91471c',
  downloadLimit: 0,
  downloadCount: 0,
}

describe('分享页错误分类', () => {
  it('isPasswordError 识别「密码错误」', () => {
    expect(isPasswordError('密码错误')).toBe(true)
    expect(isPasswordError('分享不存在或已失效')).toBe(false)
  })

  it('shareErrorMessage 区分过期/失效', () => {
    expect(shareErrorMessage('分享已过期')).toBe('分享已过期')
    expect(shareErrorMessage('分享不存在或已失效')).toBe('文件不存在或分享已失效')
    expect(shareErrorMessage('')).toBe('文件不存在或分享已失效')
  })
})

describe('带密码分享页：密码框展示与验证', () => {
  beforeEach(() => {
    jest.clearAllMocks()
    // 预览 fetch 在 jsdom 下跳过真实请求
    global.fetch = jest.fn(async () => ({
      ok: true,
      text: async () => 'hello from share',
    })) as unknown as typeof fetch
  })

  afterEach(() => {
    jest.restoreAllMocks()
  })

  async function renderPage() {
    await act(async () => {
      render(<SharePreviewPage />)
    })
  }

  it('首次 /info 返回 needPassword=true → 显示密码框（含显示/隐藏眼睛按钮），不显示失效', async () => {
    getInfoMock.mockResolvedValueOnce({ data: { ...baseInfo, needPassword: true } })
    await renderPage()

    await waitFor(() => {
      expect(screen.getByPlaceholderText('请输入访问密码')).not.toBeNull()
    })
    // 密码框眼睛按钮存在
    expect(screen.getByRole('button', { name: '显示密码' })).not.toBeNull()
    expect(screen.queryByText('文件不存在或分享已失效')).toBeNull()
    // 密码框默认 type=password
    expect((screen.getByPlaceholderText('请输入访问密码') as HTMLInputElement).type).toBe('password')
  })

  it('输错密码 → 显示「密码错误，请重试」，密码框保留', async () => {
    getInfoMock
      .mockResolvedValueOnce({ data: { ...baseInfo, needPassword: true } })
      .mockRejectedValueOnce(new Error('密码错误'))
    await renderPage()
    await waitFor(() => {
      expect(screen.getByPlaceholderText('请输入访问密码')).not.toBeNull()
    })

    fireEvent.change(screen.getByPlaceholderText('请输入访问密码'), { target: { value: 'wrong' } })
    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: '验证' }))
    })

    await waitFor(() => {
      expect(screen.getByText('密码错误，请重试')).not.toBeNull()
    })
    expect(screen.getByPlaceholderText('请输入访问密码')).not.toBeNull()
  })

  it('输对密码 → needPassword=false → 进入已验证态并展示文本预览', async () => {
    getInfoMock
      .mockResolvedValueOnce({ data: { ...baseInfo, needPassword: true } })
      .mockResolvedValueOnce({ data: { ...baseInfo, needPassword: false } })
    await renderPage()
    await waitFor(() => {
      expect(screen.getByPlaceholderText('请输入访问密码')).not.toBeNull()
    })

    fireEvent.change(screen.getByPlaceholderText('请输入访问密码'), { target: { value: 'Share1234' } })
    await act(async () => {
      fireEvent.click(screen.getByRole('button', { name: '验证' }))
    })

    await waitFor(() => {
      expect(screen.queryByPlaceholderText('请输入访问密码')).toBeNull()
    })
    // 文本预览加载完成
    await waitFor(() => {
      expect(screen.getByText('hello from share')).not.toBeNull()
    })
    expect(getInfoMock).toHaveBeenLastCalledWith('23c69bf18f91471c', 'Share1234')
  })

  it('公开分享（shareType=1）不需要密码，直接展示预览', async () => {
    getInfoMock.mockResolvedValueOnce({ data: { ...baseInfo, shareType: 1 } })
    await renderPage()

    await waitFor(() => {
      expect(screen.getByText('share_test.txt')).not.toBeNull()
    })
    expect(screen.queryByPlaceholderText('请输入访问密码')).toBeNull()
  })
})
