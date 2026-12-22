import { describe, expect, it } from '@jest/globals'
import fs from 'node:fs'
import path from 'node:path'

const panelSource = fs.readFileSync(path.join(__dirname, 'JobLogListPanel.tsx'), 'utf-8')

describe('任务日志列表 UI 契约', () => {
  it('执行状态列表与详情统一使用 job_exec_status 字典', () => {
    expect(panelSource).toContain('dictCode: DICT.JOB_EXEC_STATUS')
    expect(panelSource).toContain('dictCode={DICT.JOB_EXEC_STATUS}')
    expect(panelSource).not.toContain('DICT.YES_NO')
  })

  it('列表列与详情字段不再展示日志信息', () => {
    expect(panelSource).not.toContain("label: '日志信息'")
    expect(panelSource).not.toContain("key: 'jobMessage'")
  })

  it('运行日志入口传 runtimeLog 初始标签，普通查看仍传 basic', () => {
    expect(panelSource).toContain("openDetail(record, 'runtimeLog')")
    expect(panelSource).toContain("onView: () => openDetail(record)")
    expect(panelSource).toContain("const [detailInitialTab, setDetailInitialTab] = useState('basic')")
    expect(panelSource).toContain('initialTab={detailInitialTab}')
  })

  it('任务日志只读：不含删除/批量删除/勾选相关入口（防删除入口回退）', () => {
    // 日志只增不改不删：后端已移除 6 个删除接口，前端不得把删除入口加回来
    expect(panelSource).not.toContain('job:jobLog:delete')
    expect(panelSource).not.toContain('showDelete')
    expect(panelSource).not.toContain('BatchActions')
    expect(panelSource).not.toContain('useSelection')
    expect(panelSource).not.toContain('useDeleteConfirmDialog')
    expect(panelSource).not.toContain('useTableActions')
    expect(panelSource).not.toContain('useBatchDeleteJobLogs')
    expect(panelSource).not.toContain('deletePermission')
  })
})
