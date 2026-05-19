import { vi } from 'vitest'

import { ApiRequestError } from '@/api/errors'
import { getUserInfo, updateUserAvatar } from '@/api/user'

const { apiGetMock, apiPutMock } = vi.hoisted(() => ({
  apiGetMock: vi.fn(),
  apiPutMock: vi.fn(),
}))

vi.mock('@/api/client', () => ({
  apiClient: {
    get: apiGetMock,
    put: apiPutMock,
  },
}))

describe('user api', () => {
  beforeEach(() => {
    apiGetMock.mockReset()
    apiPutMock.mockReset()
  })

  it('maps /user/info payload to a safe UserInfo model', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: '获取用户信息成功',
        data: {
          id: 11,
          username: 'lin',
          nickname: '林同学',
          phone: '13800138000',
          email: 'lin@example.com',
          avatar: '',
          gender: 1,
          status: 1,
          createdAt: '2026-04-15T10:00:00',
          lastLoginAt: '2026-04-15T13:00:00',
          lastLoginIp: '127.0.0.1',
        },
      },
    })

    const result = await getUserInfo()

    expect(result.id).toBe(11)
    expect(result.username).toBe('lin')
    expect(result.nickname).toBe('林同学')
    expect(result.gender).toBe(1)
    expect(result.status).toBe(1)
    expect(result.avatarText).toBe('林')
    expect(result.preferredStyles).toEqual([])
    expect(result.addresses).toEqual([])
  })

  it('throws ApiRequestError when business code is not 200', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 500,
        message: '系统异常',
        data: null,
      },
    })

    const request = getUserInfo()
    await expect(request).rejects.toBeInstanceOf(ApiRequestError)
    await expect(request).rejects.toMatchObject({
      message: '系统异常',
      status: 200,
      code: 500,
    })
  })

  it('updates user avatar with avatarUrl payload', async () => {
    apiPutMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: null,
      },
    })

    await updateUserAvatar('https://oss.example.com/user/avatar/a.jpg')

    expect(apiPutMock).toHaveBeenCalledWith('/user/avatar', {
      avatarUrl: 'https://oss.example.com/user/avatar/a.jpg',
    })
  })
})
