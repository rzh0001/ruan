import { afterEach, beforeEach, describe, expect, it } from '@jest/globals'

declare const jest: typeof import('@jest/globals').jest
import { fireEvent, render, screen, waitFor } from '@testing-library/react'

import { RegisterForm, validateRegisterForm } from '@/components/RegisterForm'
import { authApi } from '@/lib/auth'
import type { PasswordPolicy } from '@/types/auth'

jest.mock('@/lib/auth', () => ({
  authApi: {
    register: jest.fn(),
    getPasswordPolicy: jest.fn(),
  },
}))

const mockedRegister = authApi.register as unknown as ReturnType<typeof jest.fn>
const mockedPolicy = authApi.getPasswordPolicy as unknown as ReturnType<typeof jest.fn>

const policy: PasswordPolicy = {
  minLength: 8,
  maxLength: 32,
  requireUpper: true,
  requireLower: true,
  requireDigit: true,
  requireSpecial: false,
  expireDays: 90,
  historyCount: 5,
  registerEnabled: true,
}

/** 填满表单的合法值 */
const validForm = {
  loginName: 'zhangsan',
  nickname: '张三',
  email: 'zhangsan@example.com',
  password: 'Abcd1234',
  confirmPassword: 'Abcd1234',
}

async function waitForPolicyReady() {
  // 密码策略加载完成后提交按钮才可用（按钮初始 disabled）
  await waitFor(() => {
    expect(screen.getByRole('button', { name: /^注册$/ }).hasAttribute('disabled')).toBe(false)
  })
}

async function fillValidInputs() {
  await waitForPolicyReady()
  fireEvent.change(screen.getByLabelText('登录名'), { target: { value: validForm.loginName } })
  fireEvent.change(screen.getByLabelText('昵称（选填）'), { target: { value: validForm.nickname } })
  fireEvent.change(screen.getByLabelText('邮箱'), { target: { value: validForm.email } })
  fireEvent.change(screen.getByLabelText('密码'), { target: { value: validForm.password } })
  fireEvent.change(screen.getByLabelText('确认密码'), { target: { value: validForm.confirmPassword } })
}

describe('RegisterForm', () => {
  beforeEach(() => {
    jest.clearAllMocks()
    mockedPolicy.mockResolvedValue({ data: policy })
  })

  afterEach(() => {
    jest.restoreAllMocks()
  })

  it('密码框使用 PasswordInput（眼睛按钮可切换明文/密文）', async () => {
    render(<RegisterForm />)
    await waitForPolicyReady()

    const pwd = screen.getByLabelText('密码') as HTMLInputElement
    const confirm = screen.getByLabelText('确认密码') as HTMLInputElement
    expect(pwd.type).toBe('password')
    expect(confirm.type).toBe('password')

    const toggle = screen.getAllByRole('button', { name: '显示密码' })[0]
    fireEvent.click(toggle)
    expect(pwd.type).toBe('text')
    // 两个密码框都带眼睛按钮
    expect(screen.getAllByRole('button', { name: '显示密码' }).length).toBe(1)
    expect(screen.getAllByRole('button', { name: '隐藏密码' }).length).toBe(1)
  })

  it('输入密码后按后端策略展示规则满足情况与强度', async () => {
    render(<RegisterForm />)
    await waitForPolicyReady()

    fireEvent.change(screen.getByLabelText('密码'), { target: { value: 'Abcd1234' } })
    expect(screen.getByText('长度 8-32 位')).not.toBeNull()
    expect(screen.getByText('大写字母')).not.toBeNull()
    expect(screen.getByText('小写字母')).not.toBeNull()
    expect(screen.getByText('数字')).not.toBeNull()
    expect(screen.getByLabelText('密码强度：4')).not.toBeNull()
  })

  it('提交合法表单：调用 authApi.register 并回调 onRegistered', async () => {
    mockedRegister.mockResolvedValue({ data: true })
    const onRegistered = jest.fn()
    render(<RegisterForm onRegistered={onRegistered} />)

    await fillValidInputs()
    fireEvent.click(screen.getByRole('button', { name: /^注册$/ }))

    await waitFor(() => {
      expect(mockedRegister).toHaveBeenCalledWith({
        loginName: 'zhangsan',
        password: 'Abcd1234',
        email: 'zhangsan@example.com',
        nickname: '张三',
      })
    })
    expect(onRegistered).toHaveBeenCalledWith('zhangsan')
  })

  it('昵称为空时不传 nickname', async () => {
    mockedRegister.mockResolvedValue({ data: true })
    render(<RegisterForm />)

    await fillValidInputs()
    fireEvent.change(screen.getByLabelText('昵称（选填）'), { target: { value: '' } })
    fireEvent.click(screen.getByRole('button', { name: /^注册$/ }))

    await waitFor(() => {
      expect(mockedRegister).toHaveBeenCalledWith({
        loginName: 'zhangsan',
        password: 'Abcd1234',
        email: 'zhangsan@example.com',
        nickname: undefined,
      })
    })
  })

  it('两次密码不一致：不请求注册并展示错误', async () => {
    render(<RegisterForm />)
    await fillValidInputs()
    fireEvent.change(screen.getByLabelText('确认密码'), { target: { value: 'Abcd12345' } })
    fireEvent.click(screen.getByRole('button', { name: /^注册$/ }))

    expect(await screen.findByText('两次输入的密码不一致')).not.toBeNull()
    expect(mockedRegister).not.toHaveBeenCalled()
  })

  it('密码不满足后端策略：不请求注册并展示错误', async () => {
    render(<RegisterForm />)
    await fillValidInputs()
    fireEvent.change(screen.getByLabelText('密码'), { target: { value: 'abcd1234' } })
    fireEvent.change(screen.getByLabelText('确认密码'), { target: { value: 'abcd1234' } })
    fireEvent.click(screen.getByRole('button', { name: /^注册$/ }))

    expect(await screen.findByText('密码必须包含至少一个大写字母')).not.toBeNull()
    expect(mockedRegister).not.toHaveBeenCalled()
  })

  it('后端注册失败：展示后端错误文案', async () => {
    mockedRegister.mockRejectedValue(new Error('账户名已被使用: zhangsan'))
    render(<RegisterForm />)

    await fillValidInputs()
    fireEvent.click(screen.getByRole('button', { name: /^注册$/ }))

    expect(await screen.findByText('账户名已被使用: zhangsan')).not.toBeNull()
  })

  it('密码策略接口失败：禁用提交并提示', async () => {
    mockedPolicy.mockRejectedValue(new Error('network'))
    render(<RegisterForm />)

    expect(await screen.findByText('密码策略加载失败，后端服务可能不可用，请稍后重试')).not.toBeNull()
    expect(screen.getByRole('button', { name: /^注册$/ }).hasAttribute('disabled')).toBe(true)
  })

  it('注册通道关闭（registerEnabled=false）：展示提示并隐藏表单', async () => {
    mockedPolicy.mockResolvedValue({ data: { ...policy, registerEnabled: false } })
    render(<RegisterForm />)

    expect(await screen.findByText('注册通道已关闭，请联系管理员创建账户。')).not.toBeNull()
    expect(screen.getByRole('link', { name: '返回登录' }).getAttribute('href')).toBe('/login')
    expect(screen.queryByLabelText('登录名')).toBeNull()
    expect(mockedRegister).not.toHaveBeenCalled()
  })

  it('登录链接指向 /login', async () => {
    render(<RegisterForm />)
    const link = screen.getByRole('link', { name: '立即登录' })
    expect(link.getAttribute('href')).toBe('/login')
  })
})

describe('validateRegisterForm', () => {
  it('合法表单返回 null', () => {
    expect(validateRegisterForm(validForm)).toBeNull()
  })

  it('登录名长度不足 / 含非法字符', () => {
    expect(validateRegisterForm({ ...validForm, loginName: 'ab' })).toBe('登录名长度必须在 3-20 个字符之间')
    expect(validateRegisterForm({ ...validForm, loginName: 'zhang san' })).toBe('登录名只能包含字母、数字、下划线、点和短横线')
  })

  it('昵称超过 50 字符', () => {
    expect(validateRegisterForm({ ...validForm, nickname: 'a'.repeat(51) })).toBe('昵称长度不能超过 50 个字符')
  })

  it('邮箱为空 / 格式不正确', () => {
    expect(validateRegisterForm({ ...validForm, email: '' })).toBe('请输入邮箱')
    expect(validateRegisterForm({ ...validForm, email: 'not-an-email' })).toBe('邮箱格式不正确')
  })

  it('密码为空 / 两次不一致', () => {
    expect(validateRegisterForm({ ...validForm, password: '' })).toBe('请输入密码')
    expect(validateRegisterForm({ ...validForm, confirmPassword: 'Abcd12345' })).toBe('两次输入的密码不一致')
  })
})
