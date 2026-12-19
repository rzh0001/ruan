import { describe, expect, it } from '@jest/globals'

import { resolveRedirectTarget, sanitizeRedirectPath } from '@/utils/auth-utils'

/**
 * 登录后 redirect 参数的安全校验（防开放重定向）。
 * 登录页（LoginForm）、已登录访问登录页（login/page.tsx）、强制改密成功（Providers）共用。
 */
describe('sanitizeRedirectPath', () => {
  it('接受站内路径', () => {
    expect(sanitizeRedirectPath('/system/account')).toBe('/system/account')
    expect(sanitizeRedirectPath('/job/jobLog?pageNum=2')).toBe('/job/jobLog?pageNum=2')
    expect(sanitizeRedirectPath('/')).toBe('/')
    expect(sanitizeRedirectPath('  /system/role  ')).toBe('/system/role')
  })

  it('拒绝协议相对 / 外站 / 非 http 协议，回退默认页', () => {
    expect(sanitizeRedirectPath('//evil.com')).toBe('/dashboard')
    expect(sanitizeRedirectPath('//evil.com/system/account')).toBe('/dashboard')
    expect(sanitizeRedirectPath('/\\evil.com')).toBe('/dashboard')
    expect(sanitizeRedirectPath('https://evil.com')).toBe('/dashboard')
    expect(sanitizeRedirectPath('http://localhost:3000/system/account')).toBe('/dashboard')
    expect(sanitizeRedirectPath('javascript:alert(1)')).toBe('/dashboard')
    expect(sanitizeRedirectPath('data:text/html,<script>alert(1)</script>')).toBe('/dashboard')
    expect(sanitizeRedirectPath('system/account')).toBe('/dashboard')
    expect(sanitizeRedirectPath('')).toBe('/dashboard')
    expect(sanitizeRedirectPath(null)).toBe('/dashboard')
    expect(sanitizeRedirectPath(undefined)).toBe('/dashboard')
  })

  it('拒绝控制字符，支持自定义回退页', () => {
    expect(sanitizeRedirectPath('/system/account\r\nSet-Cookie: x=1')).toBe('/dashboard')
    expect(sanitizeRedirectPath('/system/account\t')).toBe('/dashboard')
    expect(sanitizeRedirectPath('//evil.com', '/home')).toBe('/home')
  })
})

describe('resolveRedirectTarget', () => {
  it('从 search 中读取 redirect 并校验', () => {
    expect(resolveRedirectTarget('?redirect=%2Fsystem%2Faccount')).toBe('/system/account')
    expect(resolveRedirectTarget('?foo=1&redirect=%2Fjob%2FjobLog%3FpageNum%3D2')).toBe('/job/jobLog?pageNum=2')
  })

  it('缺失或不安全时回退 /dashboard', () => {
    expect(resolveRedirectTarget('')).toBe('/dashboard')
    expect(resolveRedirectTarget(null)).toBe('/dashboard')
    expect(resolveRedirectTarget('?foo=1')).toBe('/dashboard')
    expect(resolveRedirectTarget('?redirect=https%3A%2F%2Fevil.com')).toBe('/dashboard')
    expect(resolveRedirectTarget('?redirect=%2F%2Fevil.com')).toBe('/dashboard')
  })
})
