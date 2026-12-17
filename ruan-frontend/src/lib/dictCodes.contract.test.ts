import { describe, expect, it } from '@jest/globals'
import fs from 'node:fs'
import path from 'node:path'
import { DICT, DATA_SCOPE_VALUE, STATUS_DICT } from './dictCodes'

/**
 * 字典契约测试（防漂移）。
 * 锁定前端 DICT 常量与后端 Flyway 种子 / Java 常量一致，
 * 任何一侧改动而另一侧未同步都会在此失败。
 */

const repoRoot = path.resolve(__dirname, '../../..')
const migrationDir = path.join(repoRoot, 'ruan-starter/src/main/resources/db/migration')

function readMigration(name: string): string {
  const file = path.join(migrationDir, name)
  expect(fs.existsSync(file)).toBe(true)
  return fs.readFileSync(file, 'utf-8')
}

describe('字典契约：前端 DICT 常量 ↔ 后端种子迁移', () => {
  const seeds =
    readMigration('V10__seed_common_dicts.sql') +
    readMigration('V11__seed_status_dicts.sql') +
    readMigration('V12__add_account_inactive_status.sql') +
    readMigration('V19__seed_job_exec_status_dict.sql')

  it('DICT 中的每个 dictCode 都在后端种子中登记为 dict_type', () => {
    for (const [name, code] of Object.entries(DICT)) {
      if (name === 'YES_NO') continue // YES_NO 在 V10，下面单独覆盖
      expect(seeds).toContain(`'${code}'`)
    }
  })

  it('YES_NO / ENABLE_STATUS 通用字典存在', () => {
    expect(seeds).toContain("'YES_NO'")
    expect(seeds).toContain("'ENABLE_STATUS'")
  })

  it('任务执行状态字典 0=成功(绿)、1=失败(红)，不使用 YES_NO', () => {
    const v19 = readMigration('V19__seed_job_exec_status_dict.sql')
    expect(DICT.JOB_EXEC_STATUS).toBe('job_exec_status')
    expect(v19).toContain("'job_exec_status'")
    expect(v19).toContain("'成功', '0', 1, '#52c41a'")
    expect(v19).toContain("'失败', '1', 2, '#ff4d4f'")
    const jobLogPanel = fs.readFileSync(
      path.join(repoRoot, 'ruan-frontend/src/modules/job/jobLog/JobLogListPanel.tsx'),
      'utf-8',
    )
    expect(jobLogPanel).not.toContain('DICT.YES_NO')
  })

  it('账户类型字典 1..5 与常量语义对齐', () => {
    const v10 = readMigration('V10__seed_common_dicts.sql')
    expect(v10).toContain("'管理员',   '1'")
    expect(v10).toContain("'普通用户', '2'")
    expect(v10).toContain("'部门管理员', '3'")
    expect(v10).toContain("'审计员',   '4'")
    expect(v10).toContain("'访客',     '5'")
  })

  it('数据权限范围码值与后端 DataScopeConstants 对齐', () => {
    const java = fs.readFileSync(
      path.join(repoRoot, 'ruan-commons/src/main/java/com/ruanzh/constant/DataScopeConstants.java'),
      'utf-8',
    )
    expect(java).toContain(`ALL = ${DATA_SCOPE_VALUE.ALL}`)
    expect(java).toContain(`DEPT_AND_CHILD = ${DATA_SCOPE_VALUE.DEPT_AND_CHILD}`)
    expect(java).toContain(`DEPT_ONLY = ${DATA_SCOPE_VALUE.DEPT_ONLY}`)
    expect(java).toContain(`SELF_ONLY = ${DATA_SCOPE_VALUE.SELF_ONLY}`)
    expect(java).toContain(`CUSTOM = ${DATA_SCOPE_VALUE.CUSTOM}`)
  })

  it('STATUS_DICT 映射覆盖全部业务域且值为已登记字典', () => {
    const domains = ['account', 'role', 'dept', 'position', 'menu'] as const
    for (const domain of domains) {
      expect(STATUS_DICT[domain]).toBeDefined()
      expect(Object.values(DICT)).toContain(STATUS_DICT[domain])
    }
    expect(STATUS_DICT.account).toBe(DICT.ACCOUNT_STATUS)
    expect(STATUS_DICT.role).toBe(DICT.ROLE_STATUS)
  })

  it('DICT 值唯一，不存在重复 dictCode', () => {
    const values = Object.values(DICT)
    expect(new Set(values).size).toBe(values.length)
  })
})
