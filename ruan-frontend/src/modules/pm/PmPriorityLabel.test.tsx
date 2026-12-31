import { describe, expect, it } from '@jest/globals'
import { render, screen } from '@testing-library/react'

import { PmPriorityLabel } from './PmPriorityLabel'

describe('PmPriorityLabel', () => {
  it.each([
    [1, '最高', 'rgb(180, 35, 24)', '700'],
    [2, '高', 'rgb(181, 71, 8)', '700'],
    [3, '中', 'rgb(23, 92, 211)', '600'],
    [4, '低', 'rgb(71, 84, 103)', '500'],
    [5, '最低', 'rgb(102, 112, 133)', '500'],
  ])('priority %i 显示纯文本「%s」并使用对应颜色', (priority, label, color, weight) => {
    render(<PmPriorityLabel priority={priority} />)
    const node = screen.getByTitle(`priority ${priority}：${label}`)
    expect(node.textContent).toBe(label)
    expect(node.style.color).toBe(color)
    expect(node.style.fontWeight).toBe(weight)
  })

  it('空优先级回退破折号', () => {
    render(<PmPriorityLabel priority={null} />)
    expect(screen.getByText('—')).toBeTruthy()
  })
})
