import { vi } from 'vitest'

import {
  claimCoupon,
  createAdminCouponTemplate,
  getAvailableMerchantCoupons,
  getAdminCouponTemplates,
  getMerchantPlatformCouponPreference,
  pollCouponClaimRequest,
  createMerchantCouponTemplate,
  getMerchantCouponTemplates,
  getMyCoupons,
  pauseAdminCouponTemplate,
  pauseMerchantCouponTemplate,
  publishAdminCouponTemplate,
  publishMerchantCouponTemplate,
  updateMerchantPlatformCouponPreference,
} from '@/api/coupon'

const { apiGetMock, apiPostMock, apiPutMock } = vi.hoisted(() => ({
  apiGetMock: vi.fn(),
  apiPostMock: vi.fn(),
  apiPutMock: vi.fn(),
}))

vi.mock('@/api/client', () => ({
  apiClient: {
    get: apiGetMock,
    post: apiPostMock,
    put: apiPutMock,
  },
}))

describe('coupon api', () => {
  beforeEach(() => {
    apiGetMock.mockReset()
    apiPostMock.mockReset()
    apiPutMock.mockReset()
  })

  it('loads my coupon page with status filter and merchant context', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          items: [
            {
              userCouponId: 101,
              templateId: 9,
              merchantId: 88,
              title: '工作日满 100 减 20',
              couponType: 1,
              thresholdAmount: '100.00',
              discountAmount: '20.00',
              discountRate: null,
              validStartTime: '2026-05-01T00:00:00',
              validEndTime: '2026-05-31T23:59:59',
              status: 0,
              displayStatus: 0,
            },
          ],
          total: 1,
          page: 2,
          pageSize: 6,
        },
      },
    })

    const result = await getMyCoupons({ status: 0, merchantId: '88', pageNum: 2, pageSize: 6 })

    expect(apiGetMock).toHaveBeenCalledWith('/coupons/my-coupons', {
      params: { status: 0, merchantId: '88', pageNum: 2, pageSize: 6 },
    })
    expect(result.page).toBe(2)
    expect(result.items[0]?.userCouponId).toBe('101')
    expect(result.items[0]?.discountAmount).toBe(20)
  })

  it('loads available merchant coupons for service detail page', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: [
          {
            templateId: 77,
            merchantId: 88,
            title: '店铺新客券',
            couponType: 1,
            thresholdAmount: '100.00',
            discountAmount: '20.00',
            discountRate: null,
            totalStock: 100,
            remainingStock: 88,
            receiveLimitPerUser: 1,
            issueMode: 'SECKILL',
            validType: 1,
            startTime: '2026-05-01T00:00:00',
            endTime: '2026-05-31T23:59:59',
            validDays: 0,
            issueStartTime: '2026-05-01T00:00:00',
            issueEndTime: '2026-05-31T23:59:59',
            isClaimed: true,
          },
        ],
      },
    })

    const result = await getAvailableMerchantCoupons('88')

    expect(apiGetMock).toHaveBeenCalledWith('/coupons/templates/available', {
      params: { merchantId: 88 },
    })
    expect(result[0]?.templateId).toBe('77')
    expect(result[0]?.merchantId).toBe('88')
    expect(result[0]?.isClaimed).toBe(true)
    expect(result[0]?.remainingStock).toBe(88)
  })

  it('loads merchant coupon templates with trimmed title and mapped stats', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          items: [
            {
              id: 12,
              merchantId: 88,
              title: '新客券',
              couponType: 3,
              thresholdAmount: '0',
              discountAmount: '30',
              discountRate: '0',
              totalStock: '-1',
              issuedStock: 18,
              usedStock: 5,
              remainingStock: '-1',
              receiveLimitPerUser: 1,
              issueMode: 'NORMAL',
              validType: 3,
              validDays: 7,
              issueStartTime: '2026-05-01T10:00:00',
              issueEndTime: '2026-05-31T23:59:59',
              status: 1,
            },
          ],
          total: 1,
          page: 1,
          pageSize: 10,
        },
      },
    })

    const result = await getMerchantCouponTemplates({
      title: '  新客券  ',
      status: 1,
      pageNum: 1,
      pageSize: 10,
    })

    expect(apiGetMock).toHaveBeenCalledWith('/merchant/coupons/templates', {
      params: { title: '新客券', status: 1, pageNum: 1, pageSize: 10 },
    })
    expect(result.items[0]?.id).toBe('12')
    expect(result.items[0]?.totalStock).toBe(-1)
    expect(result.items[0]?.status).toBe(1)
  })

  it('loads platform coupon templates from admin endpoint', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          items: [
            {
              id: 22,
              merchantId: 0,
              title: '平台秒杀券',
              couponType: 1,
              thresholdAmount: '100',
              discountAmount: '30',
              discountRate: null,
              totalStock: 500,
              issuedStock: 10,
              usedStock: 3,
              remainingStock: 490,
              receiveLimitPerUser: 1,
              issueMode: 'SECKILL',
              validType: 1,
              startTime: '2026-05-20T00:00:00',
              endTime: '2026-05-31T23:59:59',
              issueStartTime: '2026-05-18T10:00:00',
              issueEndTime: '2026-05-31T23:59:59',
              status: 1,
            },
          ],
          total: 1,
          page: 1,
          pageSize: 10,
        },
      },
    })

    const result = await getAdminCouponTemplates({
      merchantId: '0',
      title: ' 平台秒杀券 ',
      status: 1,
      pageNum: 1,
      pageSize: 10,
    })

    expect(apiGetMock).toHaveBeenCalledWith('/admin/coupons/templates', {
      params: { merchantId: '0', title: '平台秒杀券', status: 1, pageNum: 1, pageSize: 10 },
    })
    expect(result.items[0]?.issueMode).toBe('SECKILL')
  })

  it('creates merchant coupon template with normalized datetime payload', async () => {
    apiPostMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: 66,
      },
    })

    const result = await createMerchantCouponTemplate({
      title: ' 周末折扣券 ',
      couponType: 2,
      thresholdAmount: 100,
      discountRate: 0.8,
      totalStock: 200,
      receiveLimitPerUser: 1,
      issueMode: 'SECKILL',
      validType: 1,
      startTime: '2026-05-20T00:00',
      endTime: '2026-05-31T23:59',
      issueStartTime: '2026-05-18T10:00',
      issueEndTime: '2026-05-31T23:59',
    })

    expect(apiPostMock).toHaveBeenCalledWith('/merchant/coupons/templates', {
      title: '周末折扣券',
      couponType: 2,
      thresholdAmount: 100,
      discountAmount: undefined,
      discountRate: 0.8,
      totalStock: 200,
      receiveLimitPerUser: 1,
      issueMode: 'SECKILL',
      validType: 1,
      startTime: '2026-05-20T00:00:00',
      endTime: '2026-05-31T23:59:00',
      validDays: undefined,
      issueStartTime: '2026-05-18T10:00:00',
      issueEndTime: '2026-05-31T23:59:00',
    })
    expect(result).toBe('66')
  })

  it('claims coupon by template id and returns async status', async () => {
    apiPostMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          accepted: true,
          requestId: 'req-77',
          requestStatus: 'PROCESSING',
          message: '排队中',
          userCouponId: null,
        },
      },
    })

    const result = await claimCoupon('77')

    expect(apiPostMock).toHaveBeenCalledWith('/coupons/claim', {
      templateId: 77,
    })
    expect(result.requestId).toBe('req-77')
    expect(result.requestStatus).toBe('PROCESSING')
  })

  it('polls coupon claim request result', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          accepted: true,
          requestId: 'req-77',
          requestStatus: 'SUCCESS',
          message: '领取成功',
          userCouponId: 301,
        },
      },
    })

    const result = await pollCouponClaimRequest('req-77')

    expect(apiGetMock).toHaveBeenCalledWith('/coupons/claim-requests/req-77')
    expect(result.userCouponId).toBe('301')
    expect(result.requestStatus).toBe('SUCCESS')
  })

  it('publishes and pauses template by id', async () => {
    apiPutMock.mockResolvedValue({
      status: 200,
      data: { code: 200, message: 'ok', data: null },
    })

    await publishMerchantCouponTemplate('8')
    await pauseMerchantCouponTemplate('8')
    await publishAdminCouponTemplate('9')
    await pauseAdminCouponTemplate('9')

    expect(apiPutMock).toHaveBeenCalledWith('/merchant/coupons/templates/8/publish')
    expect(apiPutMock).toHaveBeenCalledWith('/merchant/coupons/templates/8/pause')
    expect(apiPutMock).toHaveBeenCalledWith('/admin/coupons/templates/9/publish')
    expect(apiPutMock).toHaveBeenCalledWith('/admin/coupons/templates/9/pause')
  })

  it('creates platform coupon template on admin endpoint', async () => {
    apiPostMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: 88,
      },
    })

    const result = await createAdminCouponTemplate({
      title: ' 全平台秒杀券 ',
      couponType: 1,
      thresholdAmount: 100,
      discountAmount: 30,
      totalStock: 500,
      receiveLimitPerUser: 1,
      issueMode: 'SECKILL',
      validType: 1,
      startTime: '2026-05-20T00:00',
      endTime: '2026-05-31T23:59',
      issueStartTime: '2026-05-18T10:00',
      issueEndTime: '2026-05-31T23:59',
    })

    expect(apiPostMock).toHaveBeenCalledWith('/admin/coupons/templates', {
      merchantId: 0,
      title: '全平台秒杀券',
      couponType: 1,
      thresholdAmount: 100,
      discountAmount: 30,
      discountRate: undefined,
      totalStock: 500,
      receiveLimitPerUser: 1,
      issueMode: 'SECKILL',
      validType: 1,
      startTime: '2026-05-20T00:00:00',
      endTime: '2026-05-31T23:59:00',
      validDays: undefined,
      issueStartTime: '2026-05-18T10:00:00',
      issueEndTime: '2026-05-31T23:59:00',
    })
    expect(result).toBe('88')
  })

  it('loads and updates merchant platform coupon preference', async () => {
    apiGetMock.mockResolvedValueOnce({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          allowPlatformCoupons: false,
        },
      },
    })
    apiPutMock.mockResolvedValueOnce({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          allowPlatformCoupons: true,
        },
      },
    })

    const current = await getMerchantPlatformCouponPreference()
    const updated = await updateMerchantPlatformCouponPreference(true)

    expect(apiGetMock).toHaveBeenCalledWith('/merchant/platform-coupon-preference')
    expect(apiPutMock).toHaveBeenCalledWith('/merchant/platform-coupon-preference', {
      allowPlatformCoupons: true,
    })
    expect(current.allowPlatformCoupons).toBe(false)
    expect(updated.allowPlatformCoupons).toBe(true)
  })
})
