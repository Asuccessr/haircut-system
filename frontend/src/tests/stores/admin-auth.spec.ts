import { createPinia, setActivePinia } from 'pinia'
import { vi } from 'vitest'

import { ADMIN_AUTH_STORAGE_KEY } from '@/constants/auth'
import { useAdminAuthStore } from '@/stores/admin-auth'

const { adminLoginMock, adminRegisterMock } = vi.hoisted(() => ({
  adminLoginMock: vi.fn(),
  adminRegisterMock: vi.fn(),
}))

vi.mock('@/api', () => ({
  adminLogin: adminLoginMock,
  adminRegister: adminRegisterMock,
}))

describe('admin auth store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    window.localStorage.clear()
    adminLoginMock.mockReset()
    adminRegisterMock.mockReset()
  })

  it('stores admin token in isolated localStorage key', async () => {
    const store = useAdminAuthStore()
    adminLoginMock.mockResolvedValue({
      token: 'admin-token',
      userId: 100,
      message: 'ok',
    })

    await store.submitLogin({
      username: 'admin',
      passwordHash: '123456',
    })

    expect(store.isAuthenticated).toBe(true)
    expect(store.session?.token).toBe('admin-token')
    expect(window.localStorage.getItem(ADMIN_AUTH_STORAGE_KEY)).toContain('admin-token')
  })

  it('hydrates and clears admin session', () => {
    const store = useAdminAuthStore()
    window.localStorage.setItem(
      ADMIN_AUTH_STORAGE_KEY,
      JSON.stringify({ token: 'admin-token', nickname: 'admin-user' }),
    )

    store.hydrateSession()
    expect(store.isAuthenticated).toBe(true)

    store.logout()
    expect(store.isAuthenticated).toBe(false)
    expect(window.localStorage.getItem(ADMIN_AUTH_STORAGE_KEY)).toBeNull()
  })
})
