import React from 'react'
import { render, screen, fireEvent } from '@testing-library/react'
import { SearchForm, type SearchField } from '../SearchForm'

// 模拟搜索字段
const mockSearchFields: SearchField[] = [
  { key: 'field1', label: '字段1', type: 'text', placeholder: '请输入字段1' },
  { key: 'field2', label: '字段2', type: 'text', placeholder: '请输入字段2' },
  { key: 'field3', label: '字段3', type: 'select', options: [{ label: '选项1', value: '1' }] },
  { key: 'field4', label: '字段4', type: 'number', placeholder: '请输入字段4' },
  { key: 'field5', label: '字段5', type: 'text', placeholder: '请输入字段5' },
  { key: 'field6', label: '字段6', type: 'text', placeholder: '请输入字段6' },
]

const mockProps = {
  fields: mockSearchFields,
  onSearch: jest.fn(),
  onReset: jest.fn(),
  loading: false,
}

describe('SearchForm 折叠功能', () => {
  beforeEach(() => {
    jest.clearAllMocks()
  })

  test('默认情况下应该显示前4个字段', () => {
    render(<SearchForm {...mockProps} />)
    
    // 前4个字段应该可见
    expect(screen.getByPlaceholderText('请输入字段1')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('请输入字段2')).toBeInTheDocument()
    expect(screen.getByText('字段3')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('请输入字段4')).toBeInTheDocument()
    
    // 后2个字段应该不可见
    expect(screen.queryByPlaceholderText('请输入字段5')).not.toBeInTheDocument()
    expect(screen.queryByPlaceholderText('请输入字段6')).not.toBeInTheDocument()
  })

  test('应该显示展开按钮并显示隐藏字段数量', () => {
    render(<SearchForm {...mockProps} />)
    
    const expandButton = screen.getByText(/展开.*2.*个更多条件/)
    expect(expandButton).toBeInTheDocument()
  })

  test('点击展开按钮应该显示所有字段', () => {
    render(<SearchForm {...mockProps} />)
    
    const expandButton = screen.getByText(/展开/)
    fireEvent.click(expandButton)
    
    // 所有字段都应该可见
    expect(screen.getByPlaceholderText('请输入字段1')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('请输入字段2')).toBeInTheDocument()
    expect(screen.getByText('字段3')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('请输入字段4')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('请输入字段5')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('请输入字段6')).toBeInTheDocument()
    
    // 按钮文本应该变为"收起"
    expect(screen.getByText('收起')).toBeInTheDocument()
  })

  test('点击收起按钮应该隐藏多余字段', () => {
    render(<SearchForm {...mockProps} />)
    
    // 先展开
    const expandButton = screen.getByText(/展开/)
    fireEvent.click(expandButton)
    
    // 再收起
    const collapseButton = screen.getByText('收起')
    fireEvent.click(collapseButton)
    
    // 后2个字段应该不可见
    expect(screen.queryByPlaceholderText('请输入字段5')).not.toBeInTheDocument()
    expect(screen.queryByPlaceholderText('请输入字段6')).not.toBeInTheDocument()
    
    // 按钮文本应该变回"展开"
    expect(screen.getByText(/展开/)).toBeInTheDocument()
  })

  test('自定义 defaultVisibleCount 应该生效', () => {
    render(<SearchForm {...mockProps} defaultVisibleCount={2} />)
    
    // 只有前2个字段应该可见
    expect(screen.getByPlaceholderText('请输入字段1')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('请输入字段2')).toBeInTheDocument()
    
    // 其他字段应该不可见
    expect(screen.queryByText('字段3')).not.toBeInTheDocument()
    expect(screen.queryByPlaceholderText('请输入字段4')).not.toBeInTheDocument()
    
    // 展开按钮应该显示正确的隐藏字段数量
    expect(screen.getByText(/展开.*4.*个更多条件/)).toBeInTheDocument()
  })

  test('禁用折叠功能时应该显示所有字段', () => {
    render(<SearchForm {...mockProps} disableCollapse={true} />)
    
    // 所有字段都应该可见
    expect(screen.getByPlaceholderText('请输入字段1')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('请输入字段2')).toBeInTheDocument()
    expect(screen.getByText('字段3')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('请输入字段4')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('请输入字段5')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('请输入字段6')).toBeInTheDocument()
    
    // 不应该有展开/收起按钮
    expect(screen.queryByText(/展开/)).not.toBeInTheDocument()
    expect(screen.queryByText(/收起/)).not.toBeInTheDocument()
  })

  test('字段数量不超过阈值时不应该显示折叠功能', () => {
    const fewFields = mockSearchFields.slice(0, 3) // 只有3个字段
    render(<SearchForm {...mockProps} fields={fewFields} />)
    
    // 所有字段都应该可见
    expect(screen.getByPlaceholderText('请输入字段1')).toBeInTheDocument()
    expect(screen.getByPlaceholderText('请输入字段2')).toBeInTheDocument()
    expect(screen.getByText('字段3')).toBeInTheDocument()
    
    // 不应该有展开/收起按钮
    expect(screen.queryByText(/展开/)).not.toBeInTheDocument()
    expect(screen.queryByText(/收起/)).not.toBeInTheDocument()
  })

  test('搜索和重置功能应该正常工作', () => {
    render(<SearchForm {...mockProps} />)
    
    // 输入搜索条件
    const input1 = screen.getByPlaceholderText('请输入字段1')
    fireEvent.change(input1, { target: { value: 'test value' } })
    
    // 点击搜索按钮
    const searchButton = screen.getByText('搜索')
    fireEvent.click(searchButton)
    
    expect(mockProps.onSearch).toHaveBeenCalledWith(
      expect.objectContaining({ field1: 'test value' })
    )
    
    // 点击重置按钮
    const resetButton = screen.getByText('重置')
    fireEvent.click(resetButton)
    
    expect(mockProps.onReset).toHaveBeenCalled()
  })
})