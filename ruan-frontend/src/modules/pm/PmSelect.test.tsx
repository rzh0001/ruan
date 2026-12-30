import { beforeAll, describe, expect, it, jest } from '@jest/globals'
import { fireEvent, render, screen, waitFor } from '@testing-library/react'

import { PmSelect, type PmSelectOption } from './PmSelect'

const OPTIONS: PmSelectOption[] = [
  { value: 'pm.task.assign', label: '指派' },
  { value: 'pm.task.comment', label: '评论' },
]

beforeAll(() => {
  // jsdom 缺少 Radix Select 打开面板所需的指针/滚动 API
  if (!Element.prototype.hasPointerCapture) {
    Element.prototype.hasPointerCapture = () => false
  }
  if (!Element.prototype.setPointerCapture) {
    Element.prototype.setPointerCapture = () => {}
  }
  if (!Element.prototype.releasePointerCapture) {
    Element.prototype.releasePointerCapture = () => {}
  }
  if (!Element.prototype.scrollIntoView) {
    Element.prototype.scrollIntoView = () => {}
  }
  if (!global.ResizeObserver) {
    global.ResizeObserver = class {
      observe() {}
      unobserve() {}
      disconnect() {}
    } as unknown as typeof ResizeObserver
  }
})

async function openSelect() {
  fireEvent.keyDown(screen.getByRole('combobox'), { key: 'Enter' })
  await waitFor(() => expect(screen.getByRole('listbox')).toBeTruthy())
}

describe('PmSelect 空值哨兵与受控语义', () => {
  it('空值回显 emptyLabel 且不暴露哨兵字符串', async () => {
    render(
      <PmSelect
        ariaLabel="通知分类筛选"
        emptyLabel="分类：全部"
        value=""
        onValueChange={jest.fn()}
        options={OPTIONS}
      />,
    )
    const trigger = screen.getByRole('combobox')
    expect(trigger.textContent).toContain('分类：全部')
    expect(trigger.textContent).not.toContain('__pm_select_empty__')

    await openSelect()
    expect(screen.getByRole('option', { name: '分类：全部' })).toBeTruthy()
    expect(screen.getByRole('option', { name: '指派' })).toBeTruthy()
  })

  it('选中空值项回调空字符串，选中真实项回调真实 value', async () => {
    const onValueChange = jest.fn()
    const view = (value: string) => (
      <PmSelect
        ariaLabel="通知分类筛选"
        emptyLabel="分类：全部"
        value={value}
        onValueChange={onValueChange}
        options={OPTIONS}
      />
    )
    const { rerender } = render(view(''))

    await openSelect()
    fireEvent.click(screen.getByRole('option', { name: '指派' }))
    expect(onValueChange).toHaveBeenCalledWith('pm.task.assign')

    // 受控组件按父组件 state 回写 value 后再选回空值项
    rerender(view('pm.task.assign'))
    await openSelect()
    fireEvent.click(screen.getByRole('option', { name: '分类：全部' }))
    expect(onValueChange).toHaveBeenCalledWith('')
    expect(onValueChange).not.toHaveBeenCalledWith('__pm_select_empty__')
  })

  it('未提供 emptyLabel 时保持受控，随 value 变化更新显示', () => {
    const { rerender } = render(
      <PmSelect
        ariaLabel="目标状态"
        value="developing"
        onValueChange={jest.fn()}
        options={[
          { value: 'developing', label: '开发中' },
          { value: 'done', label: '已完成' },
        ]}
      />,
    )
    expect(screen.getByRole('combobox').textContent).toContain('开发中')

    rerender(
      <PmSelect
        ariaLabel="目标状态"
        value="done"
        onValueChange={jest.fn()}
        options={[
          { value: 'developing', label: '开发中' },
          { value: 'done', label: '已完成' },
        ]}
      />,
    )
    expect(screen.getByRole('combobox').textContent).toContain('已完成')
  })

  it('disabled 时触发器不可交互', () => {
    render(
      <PmSelect
        ariaLabel="修改角色"
        emptyLabel="选择新角色"
        value=""
        disabled
        onValueChange={jest.fn()}
        options={OPTIONS}
      />,
    )
    expect(screen.getByRole('combobox').hasAttribute('disabled')).toBe(true)
  })
})
