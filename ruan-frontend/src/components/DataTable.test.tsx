import { describe, expect, it } from '@jest/globals'

import { fireEvent, render, screen } from '@testing-library/react'

import { DataTable, normalizeColumnWidth, type TableColumn } from '@/components/DataTable'

type Row = { id: string; name: string; traceId: string; status: string }

const rows: Row[] = [
  { id: '1', name: '系统管理员', traceId: 'trace-0001', status: '0' },
]

const columns: TableColumn[] = [
  { key: 'name', label: '名称', visible: true, width: '150' },
  { key: 'traceId', label: 'traceId', visible: true, width: '240px' },
  { key: 'status', label: '状态', visible: true, width: '100px', align: 'right' },
]

function renderTable(extra?: Partial<React.ComponentProps<typeof DataTable<Row>>>) {
  return render(
    <DataTable<Row>
      data={rows}
      columns={columns}
      getRowId={(item) => item.id}
      renderCell={(item, key) => item[key as keyof Row]}
      showSelection={false}
      showActions={false}
      {...extra}
    />
  )
}

function findHead(text: string): HTMLElement {
  const head = screen.getByText(text).closest('th')
  if (!head) throw new Error(`找不到表头：${text}`)
  return head
}

function findCell(text: string): HTMLElement {
  const cell = screen.getByText(text).closest('td')
  if (!cell) throw new Error(`找不到单元格：${text}`)
  return cell
}

describe('normalizeColumnWidth', () => {
  it('无单位的纯数字补上 px，带单位的原样保留', () => {
    expect(normalizeColumnWidth('150')).toBe('150px')
    expect(normalizeColumnWidth('150px')).toBe('150px')
    expect(normalizeColumnWidth(' 80 ')).toBe('80px')
    expect(normalizeColumnWidth('10rem')).toBe('10rem')
    expect(normalizeColumnWidth('50%')).toBe('50%')
  })

  it('空值 / 空串 / 未定义返回 undefined（不限制列宽）', () => {
    expect(normalizeColumnWidth(undefined)).toBeUndefined()
    expect(normalizeColumnWidth('')).toBeUndefined()
    expect(normalizeColumnWidth('   ')).toBeUndefined()
  })
})

describe('DataTable 列宽（colgroup + col 声明宽度，table width:100% 撑满 + minWidth 为列宽之和）', () => {
  const colWidths = (table: HTMLElement) =>
    Array.from(table.querySelectorAll('colgroup > col')).map((col) => (col as HTMLElement).style.width)

  it('每列用 <colgroup><col> 声明宽度：全定宽时补 auto 占位列，无单位宽度补 px', () => {
    renderTable()

    const table = screen.getByRole('table')
    const cols = table.querySelectorAll('colgroup > col')
    expect(cols).toHaveLength(4)
    expect(colWidths(table)).toEqual(['150px', '240px', '100px', ''])
    expect(table.querySelector('col[data-layout-spacer="true"]')).not.toBeNull()
    expect(table.querySelector('th[data-layout-spacer="true"]')).not.toBeNull()
    expect(table.querySelector('td[data-layout-spacer="true"]')).not.toBeNull()

    // 宽度声明在 <col> 上，而不是分散到每个 th/td 的 inline style
    expect(findHead('名称').style.width).toBe('')
    expect(findCell('系统管理员').style.width).toBe('')
    expect(findCell('trace-0001').style.width).toBe('')
  })

  it('存在未配置 width 的数据列时不补占位列，由 auto 列吸收剩余空间', () => {
    const mixedColumns: TableColumn[] = [
      { key: 'name', label: '名称', visible: true, width: '150px' },
      { key: 'traceId', label: 'traceId', visible: true },
      { key: 'status', label: '状态', visible: true, width: '100px' },
    ]
    renderTable({ columns: mixedColumns, showSelection: true, showActions: true })

    const table = screen.getByRole('table')
    // 选择列 48 + 150 + auto + 100 + 操作列 64，无占位列
    expect(colWidths(table)).toEqual(['48px', '150px', '', '100px', '64px'])
    expect(table.querySelector('[data-layout-spacer="true"]')).toBeNull()
    expect(table.style.minWidth).toBe('362px')
  })

  it('选择列 48px、操作列 64px 由 <col> 声明，表格 width:100% 撑满容器且 minWidth 为列宽之和', () => {
    render(
      <DataTable<Row>
        data={rows}
        columns={columns}
        getRowId={(item) => item.id}
        renderCell={(item, key) => item[key as keyof Row]}
        renderActions={() => <button type="button">查看</button>}
      />
    )

    const table = screen.getByRole('table')
    expect(table.className).toContain('table-fixed')
    // 表格不再按内容宽度定宽（max-content），改为 100% 撑满父容器
    expect(table.style.tableLayout).toBe('fixed')
    expect(table.style.width).toBe('100%')
    expect(table.style.maxWidth).toBe('')
    // minWidth = 48 + 150 + 240 + 100 + 64，保证窄屏下固定列不被压缩、可横向滚动
    expect(table.style.minWidth).toBe('602px')

    // col 顺序：选择列 48px → 数据列 150/240/100 → auto 占位列 → 操作列 64px
    expect(colWidths(table)).toEqual(['48px', '150px', '240px', '100px', '', '64px'])

    // 单元格本身不再写死宽度，列宽完全由 col 决定
    const checkboxes = screen.getAllByRole('checkbox')
    expect((checkboxes[0].closest('th') as HTMLElement).style.width).toBe('')
    expect((checkboxes[1].closest('td') as HTMLElement).style.width).toBe('')
    expect((screen.getByText('操作').closest('th') as HTMLElement).style.width).toBe('')
    expect((screen.getByText('查看').closest('td') as HTMLElement).style.width).toBe('')
  })

  it('未配置 width 的列不写死宽度，其 col 为 auto 吸收剩余空间；minWidth 只累加固定列与配置列', () => {
    const flexibleColumns: TableColumn[] = [
      { key: 'name', label: '名称', visible: true },
      { key: 'traceId', label: 'traceId', visible: true, width: '240px' },
      { key: 'status', label: '状态', visible: true },
    ]
    render(
      <DataTable<Row>
        data={rows}
        columns={flexibleColumns}
        getRowId={(item) => item.id}
        renderCell={(item, key) => item[key as keyof Row]}
      />
    )

    const table = screen.getByRole('table')
    // 选择列 48 + traceId 240 + 操作列 64；未配置 width 的两列不参与求和
    expect(table.style.minWidth).toBe('352px')
    expect(colWidths(table)).toEqual(['48px', '', '240px', '', '64px'])
  })

  it('未配置 width 的列不写 col 宽度（不写死 inline style），由表格按内容分配', () => {
    const flexibleColumns: TableColumn[] = [
      { key: 'name', label: '名称', visible: true },
      { key: 'traceId', label: 'traceId', visible: true, width: '' },
      { key: 'status', label: '状态', visible: true, width: '   ' },
    ]
    render(
      <DataTable<Row>
        data={rows}
        columns={flexibleColumns}
        getRowId={(item) => item.id}
        renderCell={(item, key) => item[key as keyof Row]}
        showSelection={false}
        showActions={false}
      />
    )

    const table = screen.getByRole('table')
    const cols = table.querySelectorAll('colgroup > col')
    expect(cols).toHaveLength(3)
    expect(colWidths(table)).toEqual(['', '', ''])
    expect(findHead('名称').style.width).toBe('')
    expect(findHead('traceId').style.width).toBe('')
  })

  it('不可见列不渲染 col，col 数量与可见列数一致', () => {
    const withHidden: TableColumn[] = [
      { key: 'id', label: 'ID', visible: false, width: '80px' },
      { key: 'name', label: '名称', visible: true, width: '150px' },
      { key: 'status', label: '状态', visible: true, width: '100px' },
    ]
    render(
      <DataTable<Row>
        data={rows}
        columns={withHidden}
        getRowId={(item) => item.id}
        renderCell={(item, key) => item[key as keyof Row]}
        showSelection={false}
        showActions={false}
      />
    )

    const table = screen.getByRole('table')
    expect(colWidths(table)).toEqual(['150px', '100px', ''])
    expect(screen.queryByText('ID')).toBeNull()
  })

  it('auto 滚动模式：表格同样 width:100% 撑满容器，minWidth 为列宽之和', () => {
    renderTable({ scrollMode: 'auto' })

    const table = screen.getByRole('table')
    expect(table.style.tableLayout).toBe('fixed')
    expect(table.style.width).toBe('100%')
    expect(table.style.minWidth).toBe('490px')
    expect(colWidths(table)).toEqual(['150px', '240px', '100px', ''])
  })

  it('数据列默认居中，显式 align 按配置生效；表头居中', () => {
    renderTable()

    expect(findCell('系统管理员').style.textAlign).toBe('center')
    expect(findCell('trace-0001').style.textAlign).toBe('center')
    expect(findCell('0').style.textAlign).toBe('right')

    // 表头始终居中（SortableTableHead 固定 text-center）
    expect(findHead('名称').className).toContain('text-center')
    expect(findHead('traceId').className).toContain('text-center')
  })

  it('操作列表头与六行单元格都居中（sticky right-0 保持不变），选择列保持居中', () => {
    const sixRows: Row[] = Array.from({ length: 6 }, (_, index) => ({
      id: String(index + 1),
      name: `项目${index + 1}`,
      traceId: `trace-${index + 1}`,
      status: '0',
    }))
    render(
      <DataTable<Row>
        data={sixRows}
        columns={columns}
        getRowId={(item) => item.id}
        renderCell={(item, key) => item[key as keyof Row]}
        renderActions={() => <button type="button">更多操作</button>}
      />
    )

    const actionHead = findHead('操作')
    expect(actionHead.className).toContain('text-center')
    expect(actionHead.className).toContain('sticky')
    expect(actionHead.className).toContain('right-0')
    expect(actionHead.className).toContain('z-30')

    const actionButtons = screen.getAllByRole('button', { name: '更多操作' })
    expect(actionButtons).toHaveLength(6)
    for (const button of actionButtons) {
      const actionCell = button.closest('td') as HTMLElement
      expect(actionCell.className).toContain('text-center')
      expect(actionCell.className).toContain('sticky')
      expect(actionCell.className).toContain('right-0')
      expect(actionCell.className).toContain('z-10')
      expect(button.parentElement?.className).toContain('justify-center')
      // 单元格自身不写宽度，宽度由 col 声明 64px 决定
      expect(actionCell.style.width).toBe('')
    }
    expect(colWidths(screen.getByRole('table'))).toEqual([
      '48px', '150px', '240px', '100px', '', '64px',
    ])

    // 选择列（表头与单元格）保持居中
    const checkboxes = screen.getAllByRole('checkbox')
    expect((checkboxes[0].closest('th') as HTMLElement).className).toContain('text-center')
    expect((checkboxes[1].closest('td') as HTMLElement).className).toContain('text-center')
  })

  it('可排序列点击表头仍按升/降/取消三态排序（列宽改动不影响排序）', () => {
    const sortRows: Row[] = [
      { id: '1', name: 'B', traceId: 't-b', status: '0' },
      { id: '2', name: 'A', traceId: 't-a', status: '0' },
    ]
    render(
      <DataTable<Row>
        data={sortRows}
        columns={columns}
        getRowId={(item) => item.id}
        renderCell={(item, key) => item[key as keyof Row]}
        showSelection={false}
        showActions={false}
      />
    )

    const firstCellText = () => {
      const tableRows = screen.getAllByRole('row')
      return tableRows[1].querySelector('td')?.textContent
    }
    expect(firstCellText()).toBe('B')

    fireEvent.click(screen.getByText('名称'))
    expect(firstCellText()).toBe('A')

    fireEvent.click(screen.getByText('名称'))
    expect(firstCellText()).toBe('B')
  })
})
