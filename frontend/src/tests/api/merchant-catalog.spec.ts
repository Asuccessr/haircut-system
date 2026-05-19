import { vi } from 'vitest'

import {
  getMerchantOwnServices,
  publishMerchantService,
  unpublishMerchantService,
  updateMerchantService,
} from '@/api/merchant-catalog'

const { apiGetMock, apiPostMock, apiPutMock } = vi.hoisted(() => ({
  apiGetMock: vi.fn(),
  apiPostMock: vi.fn(),
  apiPutMock: vi.fn(),
}))

vi.mock('@/api/client', () => ({
  apiClient: {
    get: apiGetMock,
    put: apiPutMock,
    post: apiPostMock,
  },
}))

describe('merchant catalog api', () => {
  beforeEach(() => {
    apiGetMock.mockReset()
    apiPostMock.mockReset()
    apiPutMock.mockReset()
  })

  it('maps myService response to paged merchant owned services', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          items: [
            {
              serviceId: 11,
              categoryId: 2,
              coverUrl: 'https://img.example.com/cover.jpg',
              mediaUrls: ['https://img.example.com/1.jpg'],
              categoryName: '染发',
              serviceName: '测试服务',
              supportHomeService: 1,
              auditStatus: 'PENDING',
              publishStatus: 'DRAFT',
            },
          ],
          total: 1,
          page: 1,
          pageSize: 10,
        },
      },
    })

    const result = await getMerchantOwnServices(1, 10)
    expect(apiGetMock).toHaveBeenCalledWith('/merchant/catalog/myService', {
      params: { pageNum: 1, pageSize: 10 },
    })
    expect(result.items[0]?.id).toBe('11')
    expect(result.items[0]?.supportHomeService).toBe(true)
    expect(result.items[0]?.coverUrl).toBe('https://img.example.com/cover.jpg')
    expect(result.items[0]?.mediaUrls).toEqual(['https://img.example.com/1.jpg'])
  })

  it('serializes update payload as URLSearchParams', async () => {
    apiPutMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: null,
      },
    })

    await updateMerchantService('11', {
      categoryId: '2',
      serviceName: '修剪',
      price: 199,
      duration: 50,
      supportHomeService: true,
      tags: ['自然'],
      mediaUrls: ['https://img.example.com/1.jpg'],
    })

    expect(apiPutMock).toHaveBeenCalledTimes(1)
    const [, body, config] = apiPutMock.mock.calls[0]
    expect(body).toBeInstanceOf(URLSearchParams)
    expect((body as URLSearchParams).get('supportHomeService')).toBe('1')
    expect(config.headers['Content-Type']).toBe('application/x-www-form-urlencoded')
  })

  it('calls publish and unpublish endpoints', async () => {
    apiPutMock.mockResolvedValue({
      status: 200,
      data: { code: 200, message: 'ok', data: null },
    })
    apiPostMock.mockResolvedValue({
      status: 200,
      data: { code: 200, message: 'ok', data: null },
    })

    await publishMerchantService('21')
    await unpublishMerchantService('21')

    expect(apiPutMock).toHaveBeenCalledWith('/merchant/catalog/publishService/21')
    expect(apiPostMock).toHaveBeenCalledWith('/merchant/catalog/unpublishService/21')
  })
})
