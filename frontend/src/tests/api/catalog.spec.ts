import { vi } from 'vitest'

import { deleteMerchantService, getMerchantServices, getServiceDetail, getServices } from '@/api/catalog'
import { ApiRequestError } from '@/api/errors'

const { apiDeleteMock, apiGetMock, apiPostMock, getUserInfoMock } = vi.hoisted(() => ({
  apiDeleteMock: vi.fn(),
  apiGetMock: vi.fn(),
  apiPostMock: vi.fn(),
  getUserInfoMock: vi.fn(),
}))

vi.mock('@/api/client', () => ({
  apiClient: {
    get: apiGetMock,
    post: apiPostMock,
    delete: apiDeleteMock,
  },
}))

vi.mock('@/api/user', () => ({
  getUserInfo: getUserInfoMock,
}))

describe('catalog api', () => {
  beforeEach(() => {
    apiGetMock.mockReset()
    apiPostMock.mockReset()
    apiDeleteMock.mockReset()
    getUserInfoMock.mockReset()
  })

  it('maps service query params to backend contract', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          items: [
            {
              serviceId: 5,
              merchantId: 2,
              merchantName: 'Mori Atelier',
              categoryId: 3,
              categoryName: '剪发',
              serviceName: '质感修剪',
              coverUrl: 'https://img.example.com/service-cover.jpg',
              price: 128,
              duration: 45,
              supportHomeService: 1,
            },
          ],
          total: 1,
          page: 2,
          pageSize: 20,
        },
      },
    })

    const result = await getServices({
      keyword: '层次',
      category: '3',
      homeService: true,
      merchantId: '12',
      sort: 'rating',
      page: 2,
      pageSize: 20,
    })

    expect(apiGetMock).toHaveBeenCalledWith('/catalog/services', {
      params: {
        keyword: '层次',
        categoryId: 3,
        merchantId: 12,
        supportHomeService: 1,
        sort: 'popular',
        pageNum: 2,
        pageSize: 20,
      },
    })
    expect(result.items[0]?.coverUrl).toBe('https://img.example.com/service-cover.jpg')
    expect(result.items[0]?.merchantName).toBe('Mori Atelier')
  })

  it('maps service detail media urls to gallery list', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          serviceId: 8,
          merchantId: 2,
          merchantName: 'Serein Color Lab',
          categoryId: 1,
          categoryName: '剪发',
          serviceName: '测试服务',
          coverUrl: 'https://img.example.com/cover.jpg',
          description: 'desc',
          price: 168,
          duration: 60,
          supportHomeService: 1,
          salesCount: 20,
          mediaUrls: ['https://img.example.com/1.jpg', 'https://img.example.com/2.jpg'],
          tags: ['修颜'],
        },
      },
    })

    const detail = await getServiceDetail('8')

    expect(detail?.id).toBe('8')
    expect(detail?.merchantName).toBe('Serein Color Lab')
    expect(detail?.merchant.name).toBe('Serein Color Lab')
    expect(detail?.gallery).toEqual([
      'https://img.example.com/cover.jpg',
      'https://img.example.com/1.jpg',
      'https://img.example.com/2.jpg',
    ])
    expect(detail?.supportsHomeService).toBe(true)
  })

  it('falls back to a generic merchant label when merchantName is missing', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          items: [
            {
              serviceId: 12,
              merchantId: 5,
              categoryId: 1,
              serviceName: '基础修剪',
              price: 88,
              duration: 35,
              supportHomeService: 0,
            },
          ],
          total: 1,
          page: 1,
          pageSize: 10,
        },
      },
    })

    const result = await getServices({ page: 1, pageSize: 10 })

    expect(result.items[0]?.merchantName).toBe('商家信息待完善')
  })

  it('falls back to legacy delete endpoint when delete api fails', async () => {
    apiDeleteMock.mockRejectedValue(new ApiRequestError('Method not allowed', { status: 405, code: 405 }))
    apiPostMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: null,
      },
    })

    await deleteMerchantService('9')

    expect(apiDeleteMock).toHaveBeenCalledWith('/merchant/catalog/services/9')
    expect(apiPostMock).toHaveBeenCalledWith('/merchant/catalog/delete', { serviceId: 9 })
  })

  it('loads merchant services via current user merchantId', async () => {
    getUserInfoMock.mockResolvedValue({
      merchantId: 77,
    })
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          items: [],
          total: 0,
          page: 1,
          pageSize: 100,
        },
      },
    })

    await getMerchantServices()

    expect(apiGetMock).toHaveBeenCalledWith('/catalog/services', {
      params: expect.objectContaining({
        merchantId: 77,
        pageNum: 1,
        pageSize: 100,
      }),
    })
  })
})
