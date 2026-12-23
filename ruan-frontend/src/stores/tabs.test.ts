import { beforeEach, describe, expect, it } from '@jest/globals'

import { useTabsStore } from './tabs'

describe('tabs store：getDefaultTitle 默认标题', () => {
  beforeEach(() => {
    // 重置到初始状态（仅保留首页仪表板）
    useTabsStore.setState({
      tabs: [{ id: 'dashboard', title: '仪表板', href: '/dashboard', closable: false }],
      activeTabId: 'dashboard',
    })
  })

  it('/api-key 未传 title 时使用「API 密钥」（是 API 密钥，不是 fallback 的 api-key）', () => {
    useTabsStore.getState().addTab({ href: '/api-key', title: '', closable: true })
    const tab = useTabsStore.getState().tabs.find((t) => t.href === '/api-key')
    expect(tab).toBeTruthy()
    expect(tab?.title).toBe('API 密钥')
  })

  it('未登记的路径仍 fallback 为路径末段（不回归）', () => {
    useTabsStore.getState().addTab({ href: '/unknown/path', title: '', closable: true })
    const tab = useTabsStore.getState().tabs.find((t) => t.href === '/unknown/path')
    expect(tab?.title).toBe('path')
  })

  it('已存在同 href 的 tab 时仅激活不重复添加', () => {
    useTabsStore.getState().addTab({ href: '/api-key', title: '', closable: true })
    useTabsStore.getState().addTab({ href: '/api-key', title: '', closable: true })
    const matching = useTabsStore.getState().tabs.filter((t) => t.href === '/api-key')
    expect(matching.length).toBe(1)
    expect(useTabsStore.getState().activeTabId).toBe(matching[0].id)
  })

  it('显式传入 title 时以传入值为准（不被默认标题覆盖）', () => {
    useTabsStore.getState().addTab({ href: '/api-key', title: '自定义', closable: true })
    const tab = useTabsStore.getState().tabs.find((t) => t.href === '/api-key')
    expect(tab?.title).toBe('自定义')
  })
})
