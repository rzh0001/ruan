import { beforeEach, describe, expect, it } from '@jest/globals'
import { fireEvent, render, screen } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'

declare const jest: typeof import('@jest/globals').jest

let mockPermission = true

jest.mock('@/hooks/usePermission', () => ({
  usePermission: () => ({
    hasPermission: () => mockPermission,
    hasAnyPermission: () => mockPermission,
    isSuperAdmin: false,
  }),
}))

jest.mock('./sysDept.data', () => ({
  useSysDeptTree: () => ({
    data: [
      {
        id: '018cc251-f402-796a-8157-4e606a2f3958',
        deptName: '总部',
        deptCode: 'HQ',
        deptLevel: 1,
        status: 1,
        sortOrder: 1,
        children: [],
      },
    ],
    isLoading: false,
    error: null,
  }),
  sysDeptApi: { delete: jest.fn(), update: jest.fn() },
}))

import { SysDeptTreeTable } from './SysDeptTreeTable'

function renderTable() {
  return render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <SysDeptTreeTable />
    </QueryClientProvider>,
  )
}

describe('SysDeptTreeTable 操作列', () => {
  beforeEach(() => {
    mockPermission = true
  })

  it('操作列固定 64px、表头和单元格居中，操作收敛在 ActionMenu 内', async () => {
    const { container } = renderTable()
    const cols = Array.from(container.querySelectorAll('colgroup col'))
    expect(cols).toHaveLength(6)
    // 仅名称列留 auto，其余列显式定宽，操作列固定 64px
    expect(cols.map((col) => (col as HTMLElement).style.width)).toEqual([
      '', '160px', '100px', '100px', '100px', '64px',
    ])
    // minWidth = 240 + 160 + 100 + 100 + 100 + 64，窄屏触发横向滚动而非压扁列
    expect(screen.getByRole('table').style.minWidth).toBe('764px')

    const header = screen.getByText('操作').closest('th') as HTMLElement
    expect(header.className).toContain('text-center')

    const cell = screen.getByText('总部').closest('tr')?.querySelector('td:last-child') as HTMLElement
    expect(cell.className).toContain('text-center')
    expect(cell.textContent).not.toContain('添加下级')
    expect(cell.textContent).not.toContain('详情')

    // 详情弹窗 footer 不含自指「详情」或「添加下级」按钮
    fireEvent.doubleClick(screen.getByText('总部'))
    const dialog = await screen.findByRole('dialog')
    const footerButtons = Array.from(dialog.querySelectorAll('button')).map((b) => b.textContent?.trim() ?? '')
    expect(footerButtons).not.toContain('添加下级')
    expect(footerButtons).not.toContain('详情')
  })

  it('无任何操作权限时不渲染操作按钮，双击也不打开详情', () => {
    mockPermission = false
    renderTable()

    expect(screen.queryByRole('button', { name: '更多操作' })).toBeNull()
    fireEvent.doubleClick(screen.getByText('总部'))
    expect(screen.queryByRole('dialog')).toBeNull()
  })
})
