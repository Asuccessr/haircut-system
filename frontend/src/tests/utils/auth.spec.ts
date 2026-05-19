import { buildLoginPayload, buildRegisterPayload, validateRegisterForm } from '@/utils/auth'

describe('auth utilities', () => {
  it('maps register form fields to the backend dto contract', () => {
    const payload = buildRegisterPayload({
      username: 'luna',
      nickname: 'Luna',
      contactMode: 'phone',
      phone: '13800138000',
      email: '',
      password: 'secret88',
      confirmPassword: 'secret88',
      avatar: '',
      gender: 2,
    })

    expect(payload).toEqual({
      username: 'luna',
      nickname: 'Luna',
      phone: '13800138000',
      email: undefined,
      passwordHash: 'secret88',
      avatar: undefined,
      gender: 2,
    })
  })

  it('reports validation errors for empty contact and mismatched passwords', () => {
    const errors = validateRegisterForm({
      username: 'demo',
      nickname: '演示用户',
      contactMode: 'email',
      phone: '',
      email: '',
      password: '123456',
      confirmPassword: '654321',
      avatar: '',
      gender: 0,
    })

    expect(errors.email).toBe('请输入邮箱地址')
    expect(errors.confirmPassword).toBe('两次输入的密码不一致')
  })

  it('maps login account to phone/email/username payload', () => {
    expect(buildLoginPayload('13800138000', '123456')).toEqual({
      phone: '13800138000',
      passwordHash: '123456',
    })

    expect(buildLoginPayload('user@example.com', '123456')).toEqual({
      email: 'user@example.com',
      passwordHash: '123456',
    })

    expect(buildLoginPayload('lin_user', '123456')).toEqual({
      username: 'lin_user',
      passwordHash: '123456',
    })
  })
})
