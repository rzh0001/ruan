import { beforeEach, describe, expect, it, jest } from '@jest/globals'
import { fireEvent, render, screen, waitFor } from '@testing-library/react'
import { toast } from 'sonner'
import { FileUpload } from './FileUpload'
import { ImageUpload } from './ImageUpload'

function makeFile(name: string, type: string, size = 1024): File {
  const file = new File(['x'], name, { type })
  Object.defineProperty(file, 'size', { value: size })
  return file
}

function selectFiles(container: HTMLElement, files: File[]) {
  const input = container.querySelector('input[type="file"]') as HTMLInputElement
  fireEvent.change(input, { target: { files } })
}

describe('FileUpload', () => {
  beforeEach(() => {
    jest.clearAllMocks()
  })

  it('button 变体：选择文件即上传，成功回调 onSuccess', async () => {
    const onUpload = jest.fn<(file: File) => Promise<{ fileId: string }>>().mockResolvedValue({ fileId: 'f1' })
    const onSuccess = jest.fn()
    const { container } = render(
      <FileUpload variant="button" ariaLabel="上传附件" onUpload={onUpload} onSuccess={onSuccess} />
    )
    const file = makeFile('a.pdf', 'application/pdf')
    selectFiles(container, [file])
    await waitFor(() => expect(onSuccess).toHaveBeenCalledWith({ fileId: 'f1' }, file))
    expect(onUpload).toHaveBeenCalledWith(file)
  })

  it('上传中禁用按钮，失败时提示错误并恢复', async () => {
    let rejectUpload!: (error: Error) => void
    const onUpload = jest.fn<(file: File) => Promise<void>>(
      () => new Promise<void>((_resolve, reject) => { rejectUpload = reject })
    )
    const { container } = render(
      <FileUpload variant="button" ariaLabel="上传附件" onUpload={onUpload} />
    )
    selectFiles(container, [makeFile('a.pdf', 'application/pdf')])
    expect((screen.getByRole('button', { name: '上传附件' }) as HTMLButtonElement).disabled).toBe(true)
    expect(screen.getByText('上传中...')).toBeTruthy()

    rejectUpload(new Error('服务异常'))
    await waitFor(() => expect((screen.getByRole('button', { name: '上传附件' }) as HTMLButtonElement).disabled).toBe(false))
    expect(toast.error).toHaveBeenCalledWith('服务异常')
  })

  it('silentError 时抑制组件内置错误提示', async () => {
    const onUpload = jest.fn<(file: File) => Promise<void>>().mockRejectedValue(new Error('服务异常'))
    const { container } = render(
      <FileUpload variant="button" ariaLabel="上传附件" onUpload={onUpload} silentError />
    )
    selectFiles(container, [makeFile('b.pdf', 'application/pdf')])
    await waitFor(() => expect((screen.getByRole('button', { name: '上传附件' }) as HTMLButtonElement).disabled).toBe(false))
    expect(onUpload).toHaveBeenCalledTimes(1)
    expect(toast.error).not.toHaveBeenCalled()
  })

  it('校验失败不调用 onUpload', () => {
    const onUpload = jest.fn<(file: File) => Promise<void>>().mockResolvedValue(undefined)
    const { container } = render(
      <FileUpload variant="button" ariaLabel="上传图片" accept="image/*" onUpload={onUpload} />
    )
    selectFiles(container, [makeFile('a.txt', 'text/plain')])
    expect(onUpload).not.toHaveBeenCalled()
    expect(toast.error).toHaveBeenCalled()
  })

  it('dropzone 变体：点击与键盘 Enter 均可打开文件选择', () => {
    const onUpload = jest.fn<(file: File) => Promise<void>>().mockResolvedValue(undefined)
    const { container } = render(<FileUpload ariaLabel="拖拽上传" onUpload={onUpload} />)
    const input = container.querySelector('input[type="file"]') as HTMLInputElement
    const clickSpy = jest.spyOn(input, 'click').mockImplementation(() => undefined)

    fireEvent.click(screen.getByRole('button', { name: '拖拽上传' }))
    fireEvent.keyDown(screen.getByRole('button', { name: '拖拽上传' }), { key: 'Enter' })
    expect(clickSpy).toHaveBeenCalledTimes(2)
  })
})

describe('ImageUpload', () => {
  beforeEach(() => {
    jest.clearAllMocks()
  })

  it('选择合法图片后输出 data URL，删除时清空', async () => {
    const onChange = jest.fn()
    const { container, rerender } = render(<ImageUpload onChange={onChange} />)
    selectFiles(container, [makeFile('a.png', 'image/png')])
    await waitFor(() => expect(onChange).toHaveBeenCalledWith(expect.stringContaining('data:image/png;base64,')))
    rerender(<ImageUpload value="data:image/png;base64,AAAA" onChange={onChange} />)
    fireEvent.click(screen.getByRole('button', { name: '移除图片' }))
    expect(onChange).toHaveBeenLastCalledWith('')
  })

  it('非图片或超限时拒绝并提示', () => {
    const onChange = jest.fn()
    const { container } = render(<ImageUpload onChange={onChange} maxSize={1} />)
    selectFiles(container, [makeFile('a.txt', 'text/plain')])
    expect(onChange).not.toHaveBeenCalled()
    expect(toast.error).toHaveBeenCalledWith('仅支持 image/* 格式的文件')
    selectFiles(container, [makeFile('big.png', 'image/png', 2 * 1024 * 1024)])
    expect(onChange).not.toHaveBeenCalled()
    expect(toast.error).toHaveBeenCalledWith('文件大小不能超过 1MB')
  })
})
