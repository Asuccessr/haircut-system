import { createPinia, setActivePinia } from 'pinia'
import { vi } from 'vitest'

import { AUTH_STORAGE_KEY } from '@/constants/auth'
import { useAuthStore } from '@/stores/auth'

const { loginUserMock, registerUserMock } = vi.hoisted(() => ({
  loginUserMock: vi.fn(),
  registerUserMock: vi.fn(),
}))

vi.mock('@/api', () => ({
  loginUser: loginUserMock,
  registerUser: registerUserMock,
}))

describe('auth store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    window.localStorage.clear()
    loginUserMock.mockReset()
    registerUserMock.mockReset()
  })

  it('captures and consumes redirect targets', () => {
    const authStore = useAuthStore()

    authStore.captureRedirect('/checkout?serviceId=s1')

    expect(authStore.pendingRedirect).toBe('/checkout?serviceId=s1')
    expect(authStore.consumeRedirect('/')).toBe('/checkout?serviceId=s1')
    expect(authStore.pendingRedirect).toBe('')
    expect(authStore.consumeRedirect('/profile')).toBe('/profile')
  })

  it('stores login token in session and localStorage after successful login', async () => {
    const authStore = useAuthStore()
    loginUserMock.mockResolvedValue({
      token: 'token-abc',
      userId: 9527,
      message: '登录成功',
    })

    const result = await authStore.submitLogin({
      username: 'demo-user',
      passwordHash: '123456',
    })

    expect(result.token).toBe('token-abc')
    expect(result.userId).toBe(9527)
    expect(authStore.isAuthenticated).toBe(true)
    expect(authStore.session?.token).toBe('token-abc')
    expect(authStore.session?.userId).toBe(9527)
    expect(authStore.session?.nickname).toBe('demo-user')
    expect(window.localStorage.getItem(AUTH_STORAGE_KEY)).toContain('token-abc')
  })

  it('hydrates and clears persisted session', () => {
    const authStore = useAuthStore()
    window.localStorage.setItem(
      AUTH_STORAGE_KEY,
      JSON.stringify({ token: 'token-hydrate', nickname: 'hydrate-user' }),
    )

    authStore.hydrateSession()
    expect(authStore.isAuthenticated).toBe(true)
    expect(authStore.session?.token).toBe('token-hydrate')

    authStore.logout()
    expect(authStore.isAuthenticated).toBe(false)
    expect(window.localStorage.getItem(AUTH_STORAGE_KEY)).toBeNull()
  })
})
