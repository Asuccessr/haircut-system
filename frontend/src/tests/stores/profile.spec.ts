import { createPinia, setActivePinia } from 'pinia'
import { vi } from 'vitest'

import { useProfileStore } from '@/stores/profile'

const { getUserProfileMock } = vi.hoisted(() => ({
  getUserProfileMock: vi.fn(),
}))

vi.mock('@/api', () => ({
  getUserProfile: getUserProfileMock,
}))

describe('profile store', () => {
  beforeEach(() => {
    setActivePinia(createPinia())
    getUserProfileMock.mockReset()
  })

  it('loads user info successfully', async () => {
    getUserProfileMock.mockResolvedValue({
      id: 1,
      username: 'demo',
      phone: '13800138000',
      email: 'demo@example.com',
      nickname: '演示用户',
      avatar: '',
      avatarText: '演',
      level: '普通用户',
      city: '--',
      introduction: 'intro',
      preferredStyles: [],
      addresses: [],
      gender: 0,
      status: 1,
      createdAt: '2026-04-15T10:00:00',
      lastLoginAt: '2026-04-15T11:00:00',
      lastLoginIp: '127.0.0.1',
    })

    const store = useProfileStore()
    await store.loadProfile()

    expect(store.profile?.id).toBe(1)
    expect(store.errorMessage).toBeNull()
    expect(store.loading).toBe(false)
  })

  it('sets error message and clears stale profile data when request fails', async () => {
    const store = useProfileStore()
    store.profile = {
      id: 9,
      username: 'stale',
      phone: '',
      email: '',
      nickname: '',
      avatar: '',
      avatarText: 'S',
      level: '普通用户',
      city: '--',
      introduction: '',
      preferredStyles: [],
      addresses: [],
      gender: 0,
      status: 1,
      createdAt: '',
      lastLoginAt: '',
      lastLoginIp: '',
    }
    getUserProfileMock.mockRejectedValue(new Error('网络异常'))

    await store.loadProfile()

    expect(store.profile).toBeNull()
    expect(store.errorMessage).toBe('网络异常')
    expect(store.loading).toBe(false)
  })
})
