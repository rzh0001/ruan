import { beforeEach, describe, expect, it } from '@jest/globals'
import { fireEvent, render, screen } from '@testing-library/react'
import { QueryClient, QueryClientProvider } from '@tanstack/react-query'

declare const jest: typeof import('@jest/globals').jest

let mockPermission = true

const mockDirectory = {
  id: '018cc251-f402-796a-8157-4e606a2f3958',
  menuName: '系统管理',
  menuCode: 'system',
  menuType: 1,
  sortOrder: 1,
  children: [],
}

const mockButton = {
  id: '018cc251-f402-796a-8157-4e606a2f3959',
  menuName: '新增部门',
  menuCode: 'system:dept:create',
  menuType: 3,
  sortOrder: 2,
  children: [],
}

let mockMenuData: typeof mockDirectory[] = [mockDirectory]

jest.mock('@/hooks/usePermission', () => ({
  usePermission: () => ({
    hasPermission: () => mockPermission,
    hasAnyPermission: () => mockPermission,
    isSuperAdmin: false,
  }),
}))

jest.mock('./sysMenu.data', () => ({
  useSysMenuTree: () => ({
    data: mockMenuData,
    isLoading: false,
    error: null,
  }),
  sysMenuApi: { delete: jest.fn(), update: jest.fn() },
}))

import { SysMenuTreeTable } from './SysMenuTreeTable'

function renderTable() {
  return render(
    <QueryClientProvider client={new QueryClient({ defaultOptions: { queries: { retry: false } } })}>
      <SysMenuTreeTable />
    </QueryClientProvider>,
  )
}

// jsdom 未实现 PointerEvent，Radix 触发器在 pointerdown 上读不到 button/ctrlKey，
// 改用键盘打开（Radix 触发器支持 Enter / 空格 / ArrowDown）
async function openActionMenu(rowName: string) {
  const row = screen.getByText(rowName).closest('tr') as HTMLElement
  const trigger = row.querySelector('button[aria-label="更多操作"]') as HTMLButtonElement
  fireEvent.keyDown(trigger, { key: 'Enter' })
  const items = await screen.findAllByRole('menuitem')
  return items.map((item) => item.textContent?.trim() ?? '')
}

describe('SysMenuTreeTable 操作列', () => {
  beforeEach(() => {
    mockPermission = true
    mockMenuData = [mockDirectory]
  })

  it('操作列固定 64px、表头和单元格居中，操作收敛在 ActionMenu 内', async () => {
    const { container } = renderTable()
    const cols = Array.from(container.querySelectorAll('colgroup col'))
    expect(cols).toHaveLength(5)
    expect(cols.map((col) => (col as HTMLElement).style.width)).toEqual([
      '', '160px', '100px', '100px', '64px',
    ])
    // minWidth = 240 + 160 + 100 + 100 + 64，窄屏触发横向滚动而非压扁列
    expect(screen.getByRole('table').style.minWidth).toBe('664px')

    const header = screen.getByText('操作').closest('th') as HTMLElement
    expect(header.className).toContain('text-center')

    const cell = screen.getByText('系统管理').closest('tr')?.querySelector('td:last-child') as HTMLElement
    expect(cell.className).toContain('text-center')
    expect(cell.textContent).not.toContain('添加下级')
    expect(cell.textContent).not.toContain('详情')

    // 详情弹窗 footer 不含自指「详情」或「添加下级」按钮
    fireEvent.doubleClick(screen.getByText('系统管理'))
    const dialog = await screen.findByRole('dialog')
    const footerButtons = Array.from(dialog.querySelectorAll('button')).map((b) => b.textContent?.trim() ?? '')
    expect(footerButtons).not.toContain('添加下级')
    expect(footerButtons).not.toContain('详情')
  })

  it('目录类型下拉包含「添加下级」与「详情」', async () => {
    renderTable()
    const labels = await openActionMenu('系统管理')
    expect(labels.some((label) => label.includes('添加下级'))).toBe(true)
    expect(labels.some((label) => label.includes('详情'))).toBe(true)
  })

  it('按钮类型（menuType=3）下拉不出现「添加下级」，仍保留「详情」', async () => {
    mockMenuData = [mockButton]
    renderTable()
    const labels = await openActionMenu('新增部门')
    expect(labels.some((label) => label.includes('添加下级'))).toBe(false)
    expect(labels.some((label) => label.includes('详情'))).toBe(true)
  })

  it('无任何操作权限时不渲染操作按钮', () => {
    mockPermission = false
    renderTable()

    expect(screen.queryByRole('button', { name: '更多操作' })).toBeNull()
  })
})
