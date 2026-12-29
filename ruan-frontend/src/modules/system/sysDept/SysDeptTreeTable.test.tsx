import { describe, expect, it } from '@jest/globals'
import { fireEvent, render, screen } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'

declare const jest: typeof import('@jest/globals').jest

jest.mock('@/hooks/usePermission', () => ({
  usePermission: () => ({
    hasPermission: () => true,
    hasAnyPermission: () => true,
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

describe('SysDeptTreeTable 操作列', () => {
  it('操作列固定 64px、表头和单元格居中，操作收敛在 ActionMenu 内', async () => {
    const { container } = render(<QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}><SysDeptTreeTable /></QueryClientProvider>)
    const cols = Array.from(container.querySelectorAll('colgroup col'))
    expect(cols).toHaveLength(6)
    expect((cols[5] as HTMLElement).style.width).toBe('64px')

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
})
