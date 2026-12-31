import { beforeEach, describe, expect, it, jest } from '@jest/globals'
import { fireEvent, render, screen } from '@testing-library/react'
import { toast } from 'sonner'
import { FilePicker, validateSelectedFile } from './FilePicker'
import { validateUploadFile } from '@/utils/import-export'

const MB = 1024 * 1024

function makeFile(name: string, type: string, size = 1024): File {
  const file = new File(['x'], name, { type })
  Object.defineProperty(file, 'size', { value: size })
  return file
}

function selectFiles(container: HTMLElement, files: File[]) {
  const input = container.querySelector('input[type="file"]') as HTMLInputElement
  fireEvent.change(input, { target: { files } })
}

describe('validateSelectedFile', () => {
  it('accept 支持扩展名、精确 MIME 与通配符', () => {
    expect(validateSelectedFile(makeFile('a.xlsx', ''), { accept: '.xlsx,.xls' })).toBe(true)
    expect(validateSelectedFile(makeFile('a.txt', 'text/plain'), { accept: '.xlsx,.xls' })).toContain('仅支持')
    expect(validateSelectedFile(makeFile('a.png', 'image/png'), { accept: 'image/*' })).toBe(true)
    expect(validateSelectedFile(makeFile('a.pdf', 'application/pdf'), { accept: 'image/*' })).toContain('仅支持')
    expect(validateSelectedFile(makeFile('a.json', 'application/json'), { accept: 'application/json' })).toBe(true)
  })

  it('maxSize 边界与自定义 validator', () => {
    expect(validateSelectedFile(makeFile('a.bin', 'application/octet-stream', 5 * MB), { maxSize: 5 * MB })).toBe(true)
    expect(validateSelectedFile(makeFile('a.bin', 'application/octet-stream', 5 * MB + 1), { maxSize: 5 * MB })).toBe('文件大小不能超过 5MB')
    expect(validateSelectedFile(makeFile('a.bin', 'application/octet-stream'), { validator: () => '自定义错误' })).toBe('自定义错误')
  })
})

describe('FilePicker', () => {
  beforeEach(() => {
    jest.clearAllMocks()
  })

  it('选择合法文件后回调并重置原生 input 以支持重复选择同一文件', () => {
    const onSelect = jest.fn()
    const { container } = render(
      <FilePicker onSelect={onSelect} accept="image/*">
        <button type="button">选择</button>
      </FilePicker>
    )
    const file = makeFile('photo.png', 'image/png')
    selectFiles(container, [file])
    expect(onSelect).toHaveBeenCalledTimes(1)
    expect(onSelect.mock.calls[0][0]).toEqual([file])
    expect((container.querySelector('input[type="file"]') as HTMLInputElement).value).toBe('')
    selectFiles(container, [file])
    expect(onSelect).toHaveBeenCalledTimes(2)
  })

  it('点击内部按钮转发到隐藏 input 且不递归', () => {
    const onSelect = jest.fn()
    const { container } = render(
      <FilePicker onSelect={onSelect} dropzone={false}>
        <button type="button">上传</button>
      </FilePicker>
    )
    const input = container.querySelector('input[type="file"]') as HTMLInputElement
    const clickSpy = jest.spyOn(input, 'click').mockImplementation(() => undefined)
    fireEvent.click(screen.getByRole('button', { name: '上传' }))
    expect(clickSpy).toHaveBeenCalledTimes(1)
  })

  it('disabled 时点击内部按钮不触发文件选择，内部元素 stopPropagation 也能拦截', () => {
    const onSelect = jest.fn()
    const { container } = render(
      <FilePicker onSelect={onSelect} dropzone={false} disabled>
        <button type="button">上传</button>
      </FilePicker>
    )
    const input = container.querySelector('input[type="file"]') as HTMLInputElement
    const clickSpy = jest.spyOn(input, 'click').mockImplementation(() => undefined)
    fireEvent.click(screen.getByRole('button', { name: '上传' }))
    expect(clickSpy).not.toHaveBeenCalled()

    const { container: otherContainer } = render(
      <FilePicker onSelect={onSelect} dropzone={false}>
        <button type="button" onClick={(event) => event.stopPropagation()}>移除</button>
      </FilePicker>
    )
    const otherInput = otherContainer.querySelector('input[type="file"]') as HTMLInputElement
    const otherClickSpy = jest.spyOn(otherInput, 'click').mockImplementation(() => undefined)
    fireEvent.click(screen.getByRole('button', { name: '移除' }))
    expect(otherClickSpy).not.toHaveBeenCalled()
  })

  it('multiple 传全部文件，单选仅取首个', () => {
    const onSelect = jest.fn()
    const files = [makeFile('a.png', 'image/png'), makeFile('b.png', 'image/png')]
    const { container, rerender } = render(<FilePicker onSelect={onSelect} multiple>{null}</FilePicker>)
    selectFiles(container, files)
    expect(onSelect.mock.calls[0][0]).toHaveLength(2)

    rerender(<FilePicker onSelect={onSelect}>{null}</FilePicker>)
    selectFiles(container, files)
    expect(onSelect.mock.calls[1][0]).toEqual([files[0]])
  })

  it('格式与大小校验失败时 toast 提示且不回调；混合文件只保留合法项', () => {
    const onSelect = jest.fn()
    const { container } = render(
      <FilePicker onSelect={onSelect} multiple accept="image/*" maxSize={2 * MB}>
        {null}
      </FilePicker>
    )
    const valid = makeFile('ok.png', 'image/png')
    const wrongType = makeFile('bad.txt', 'text/plain')
    const tooLarge = makeFile('big.png', 'image/png', 3 * MB)
    selectFiles(container, [wrongType, tooLarge, valid])
    expect(onSelect).toHaveBeenCalledTimes(1)
    expect(onSelect.mock.calls[0][0]).toEqual([valid])
    expect(toast.error).toHaveBeenCalledTimes(2)
  })

  it('拖拽选择走同一套校验，disabled 时忽略', () => {
    const onSelect = jest.fn()
    const { container, rerender } = render(
      <FilePicker onSelect={onSelect} accept="image/*">{null}</FilePicker>
    )
    const dropZone = container.firstChild as HTMLElement
    fireEvent.dragOver(dropZone)
    expect(dropZone.getAttribute('data-dragging')).toBe('true')
    fireEvent.drop(dropZone, { dataTransfer: { files: [makeFile('a.png', 'image/png')] } })
    expect(onSelect).toHaveBeenCalledTimes(1)
    expect(dropZone.getAttribute('data-dragging')).toBeNull()

    rerender(<FilePicker onSelect={onSelect} accept="image/*" disabled>{null}</FilePicker>)
    fireEvent.drop(dropZone, { dataTransfer: { files: [makeFile('b.png', 'image/png')] } })
    expect(onSelect).toHaveBeenCalledTimes(1)
  })

  it('triggerOnClick=false 时点击容器不触发文件选择', () => {
    const onSelect = jest.fn()
    const { container } = render(
      <FilePicker onSelect={onSelect} triggerOnClick={false}>
        <button type="button">仅拖拽</button>
      </FilePicker>
    )
    const input = container.querySelector('input[type="file"]') as HTMLInputElement
    const clickSpy = jest.spyOn(input, 'click').mockImplementation(() => undefined)
    fireEvent.click(container.firstChild as HTMLElement)
    expect(clickSpy).not.toHaveBeenCalled()
    expect(onSelect).not.toHaveBeenCalled()
  })
})

describe('validateUploadFile', () => {
  it('校验 Excel 类型与大小并返回可读错误', () => {
    expect(validateUploadFile(makeFile('a.xlsx', 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet'))).toBe(true)
    expect(validateUploadFile(makeFile('a.txt', 'text/plain'))).toBe('请选择Excel文件（.xlsx或.xls）')
    expect(validateUploadFile(makeFile('a.xlsx', 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', 11 * MB))).toBe('文件大小不能超过 10MB')
    expect(validateUploadFile(
      makeFile('a.xlsx', 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet', 2 * MB),
      { maxSize: 1 * MB }
    )).toBe('文件大小不能超过 1MB')
  })
})
