import { vi } from 'vitest'

import {
  approveAdminCatalogService,
  getAdminCatalogServices,
  rejectAdminCatalogService,
} from '@/api/admin-catalog'

const { apiGetMock, apiPostMock } = vi.hoisted(() => ({
  apiGetMock: vi.fn(),
  apiPostMock: vi.fn(),
}))

vi.mock('@/api/client', () => ({
  apiClient: {
    get: apiGetMock,
    post: apiPostMock,
  },
}))

describe('admin catalog api', () => {
  beforeEach(() => {
    apiGetMock.mockReset()
    apiPostMock.mockReset()
  })

  it('maps query params and returns paged audit list', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          items: [{ serviceId: 1, serviceName: '测试', supportHomeService: 0 }],
          total: 1,
          page: 2,
          pageSize: 10,
        },
      },
    })

    const result = await getAdminCatalogServices({
      pageNum: 2,
      pageSize: 10,
      keyword: '测试',
      auditStatus: 'PENDING',
      publishStatus: 'DRAFT',
      merchantId: '99',
    })

    expect(apiGetMock).toHaveBeenCalledWith('/admin/catalogServices', {
      params: {
        pageNum: 2,
        pageSize: 10,
        keyword: '测试',
        auditStatus: 'PENDING',
        publishStatus: 'DRAFT',
        merchantId: '99',
      },
    })
    expect(result.page).toBe(2)
    expect(result.items[0]?.supportHomeService).toBe(false)
  })

  it('posts approve and reject with remark', async () => {
    apiPostMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: null,
      },
    })

    await approveAdminCatalogService('18', '通过，信息完整')
    await rejectAdminCatalogService('19', '驳回，资料不足')

    expect(apiPostMock).toHaveBeenNthCalledWith(1, '/admin/catalogServices/18/approve', {
      remark: '通过，信息完整',
    })
    expect(apiPostMock).toHaveBeenNthCalledWith(2, '/admin/catalogServices/19/reject', {
      remark: '驳回，资料不足',
    })
  })
})
