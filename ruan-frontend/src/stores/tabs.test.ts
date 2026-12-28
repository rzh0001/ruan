import { beforeEach, describe, expect, it } from '@jest/globals'

import { getFallbackTabTitle, useTabsStore } from './tabs'

describe('tabs store：应用切换清空重建与标题兜底', () => {
  beforeEach(() => {
    useTabsStore.setState({
      appCode: null,
      tabs: [],
      activeTabId: null,
    })
  })

  it('resetForApp 清空旧标签并重建当前应用首页标签', () => {
    useTabsStore.getState().addTab({ href: '/system/account', title: '账户管理', closable: true })
    useTabsStore.getState().resetForApp('pm-workspace', {
      href: '/pm/project',
      title: '项目管理',
    })

    const { appCode, tabs, activeTabId } = useTabsStore.getState()
    expect(appCode).toBe('pm-workspace')
    expect(tabs).toHaveLength(1)
    expect(tabs[0].title).toBe('项目管理')
    expect(tabs[0].href).toBe('/pm/project')
    expect(tabs[0].closable).toBe(false)
    expect(activeTabId).toBe(tabs[0].id)
  })

  it('未传 title 时回退路径末段（忽略查询串），不再依赖写死 pathMap', () => {
    useTabsStore.getState().addTab({ href: '/api-key', title: '', closable: true })
    const tab = useTabsStore.getState().tabs.find((t) => t.href === '/api-key')
    expect(tab?.title).toBe('api-key')
  })

  it('getFallbackTabTitle 对未知路径取末段，带查询串取路径部分', () => {
    expect(getFallbackTabTitle('/unknown/path')).toBe('path')
    expect(getFallbackTabTitle('/system/sysDict/data?dictCode=sex')).toBe('data')
    expect(getFallbackTabTitle('/')).toBe('未知页面')
  })

  it('已存在同 href 的 tab 时仅激活不重复添加', () => {
    useTabsStore.getState().addTab({ href: '/api-key', title: 'API 密钥', closable: true })
    useTabsStore.getState().addTab({ href: '/api-key', title: 'API 密钥', closable: true })
    const matching = useTabsStore.getState().tabs.filter((t) => t.href === '/api-key')
    expect(matching.length).toBe(1)
    expect(useTabsStore.getState().activeTabId).toBe(matching[0].id)
  })

  it('带不同查询串的动态页面按完整 href 区分标签', () => {
    useTabsStore.getState().addTab({
      href: '/system/sysDict/data?dictCode=sex',
      title: '性别 - 字典数据',
      closable: true,
    })
    useTabsStore.getState().addTab({
      href: '/system/sysDict/data?dictCode=status',
      title: '状态 - 字典数据',
      closable: true,
    })
    expect(useTabsStore.getState().tabs).toHaveLength(2)
  })

  it('显式传入 title 时以传入值为准（不被默认标题覆盖）', () => {
    useTabsStore.getState().addTab({ href: '/api-key', title: '自定义', closable: true })
    const tab = useTabsStore.getState().tabs.find((t) => t.href === '/api-key')
    expect(tab?.title).toBe('自定义')
  })

  it('首页标签不可关闭', () => {
    useTabsStore.getState().resetForApp('ruan-admin', {
      href: '/dashboard',
      title: '仪表盘',
    })
    const home = useTabsStore.getState().tabs[0]
    useTabsStore.getState().removeTab(home.id)
    expect(useTabsStore.getState().tabs).toHaveLength(1)
  })

  it('closeAllTabs 只保留不可关闭的首页标签', () => {
    useTabsStore.getState().resetForApp('ruan-admin', {
      href: '/dashboard',
      title: '仪表盘',
    })
    useTabsStore.getState().addTab({ href: '/system/account', title: '账户管理', closable: true })
    useTabsStore.getState().closeAllTabs()
    const { tabs, activeTabId } = useTabsStore.getState()
    expect(tabs).toHaveLength(1)
    expect(tabs[0].href).toBe('/dashboard')
    expect(activeTabId).toBe(tabs[0].id)
  })
})
