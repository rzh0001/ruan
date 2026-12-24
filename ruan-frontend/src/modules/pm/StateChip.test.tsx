import { describe, expect, it } from '@jest/globals'
import { render, screen } from '@testing-library/react'
import { PmStateChip } from './StateChip'
import type { PmTaskStateVO } from './project/project.data'

const state = (
  code: string,
  name: string,
  color: string,
  projectId: string | null = null,
): PmTaskStateVO => ({
  id: `${code}-${projectId ?? 'global'}`,
  projectId,
  code,
  name,
  color,
  category: 'active',
  sortOrder: 1,
  version: 0,
})

describe('PmStateChip 多项目状态字典匹配', () => {
  const states = [
    state('developing', '开发中', '#06B6D4', null),
    state('developing', '研发中（项目A）', '#123456', 'project-a'),
    state('developing', '编码中（项目B）', '#654321', 'project-b'),
  ]

  it('按所属项目优先匹配项目覆盖行，不串用其它项目的名称与颜色', () => {
    const { rerender } = render(
      <PmStateChip code="developing" projectId="project-a" states={states} />,
    )
    expect(screen.getByText('研发中（项目A）')).toBeTruthy()
    expect(document.querySelector('span[style]')?.getAttribute('style')).toContain('rgb(18, 52, 86)')

    rerender(<PmStateChip code="developing" projectId="project-b" states={states} />)
    expect(screen.getByText('编码中（项目B）')).toBeTruthy()
    expect(document.querySelector('span[style]')?.getAttribute('style')).toContain('rgb(101, 67, 33)')
  })

  it('项目无覆盖行时回退全局模板，未知 code 原样显示', () => {
    const { rerender } = render(
      <PmStateChip code="developing" projectId="project-c" states={states} />,
    )
    expect(screen.getByText('开发中')).toBeTruthy()
    rerender(<PmStateChip code="custom" projectId="project-a" states={states} />)
    expect(screen.getByText('custom')).toBeTruthy()
  })
})
