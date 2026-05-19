import { vi } from 'vitest'

import {
  cancelAdminTradeOrder,
  createTradeOrder,
  getTradeOrderCreateRequest,
  getMerchantTradeOrders,
  getMyTradeOrders,
  mockPaymentCallback,
  payTradeOrder,
  previewTradeOrder,
} from '@/api/trade'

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

describe('trade api', () => {
  beforeEach(() => {
    apiGetMock.mockReset()
    apiPostMock.mockReset()
  })

  it('previews and creates trade order by appointment id', async () => {
    apiPostMock
      .mockResolvedValueOnce({
        status: 200,
        data: {
          code: 200,
          message: 'ok',
          data: {
            appointmentId: 9,
            serviceId: 1001,
            merchantId: 88,
            serviceName: '自然层次剪',
            price: '188.00',
            payableAmount: '188.00',
            totalAmount: '188.00',
            discountAmount: 0,
          },
        },
      })
      .mockResolvedValueOnce({
        status: 200,
        data: {
          code: 200,
          message: 'ok',
          data: {
            accepted: true,
            orderId: 7,
            orderNo: 'ORD7',
            status: 'PENDING_PAYMENT',
            requestId: '',
            requestStatus: 'SUCCESS',
            message: '创建成功',
          },
        },
      })

    const preview = await previewTradeOrder({ appointmentId: '9' })
    const order = await createTradeOrder({ appointmentId: '9', userRemark: '按时到店' })

    expect(apiPostMock).toHaveBeenCalledWith('/orders/preview', {
      appointmentId: 9,
      couponId: undefined,
    })
    expect(apiPostMock).toHaveBeenCalledWith('/orders', {
      appointmentId: 9,
      couponId: undefined,
      userRemark: '按时到店',
    })
    expect(preview.payableAmount).toBe(188)
    expect(order.status).toBe('PENDING_PAYMENT')
    expect(order.requestStatus).toBe('SUCCESS')
  })

  it('passes selected userCouponId through the couponId field and supports async create polling', async () => {
    apiPostMock
      .mockResolvedValueOnce({
        status: 200,
        data: {
          code: 200,
          message: 'ok',
          data: {
            appointmentId: 9,
            totalAmount: '188.00',
            discountAmount: '30.00',
            payableAmount: '158.00',
          },
        },
      })
      .mockResolvedValueOnce({
        status: 200,
        data: {
          code: 200,
          message: 'ok',
          data: {
            accepted: true,
            orderId: null,
            orderNo: null,
            status: null,
            requestId: 'req-8',
            requestStatus: 'PROCESSING',
            message: '排队中',
          },
        },
      })
    apiGetMock.mockResolvedValueOnce({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          accepted: true,
          orderId: 8,
          orderNo: 'ORD8',
          status: 'PENDING_PAYMENT',
          requestId: 'req-8',
          requestStatus: 'SUCCESS',
          message: '创建成功',
        },
      },
    })

    await previewTradeOrder({ appointmentId: '9', couponId: '101' })
    const submit = await createTradeOrder({ appointmentId: '9', couponId: '101', userRemark: '使用券下单' })
    const result = await getTradeOrderCreateRequest('req-8')

    expect(apiPostMock).toHaveBeenCalledWith('/orders/preview', {
      appointmentId: 9,
      couponId: 101,
    })
    expect(apiPostMock).toHaveBeenCalledWith('/orders', {
      appointmentId: 9,
      couponId: 101,
      userRemark: '使用券下单',
    })
    expect(apiGetMock).toHaveBeenCalledWith('/orders/create-requests/req-8')
    expect(submit.requestStatus).toBe('PROCESSING')
    expect(result.orderId).toBe('8')
  })

  it('loads user and merchant order pages', async () => {
    apiGetMock.mockResolvedValue({
      status: 200,
      data: {
        code: 200,
        message: 'ok',
        data: {
          items: [{ orderId: 1, orderNo: 'ORD1', status: 'PAID', payableAmount: '188.00' }],
          total: 1,
          page: 1,
          pageSize: 10,
        },
      },
    })

    const myOrders = await getMyTradeOrders({ pageNum: 1, pageSize: 10, status: 'PAID' })
    const merchantOrders = await getMerchantTradeOrders({ pageNum: 1, pageSize: 10, orderNo: 'ORD' })

    expect(apiGetMock).toHaveBeenCalledWith('/orders/my', {
      params: { pageNum: 1, pageSize: 10, status: 'PAID' },
    })
    expect(apiGetMock).toHaveBeenCalledWith('/merchant/orders', {
      params: { pageNum: 1, pageSize: 10, orderNo: 'ORD' },
    })
    expect(myOrders.items[0]?.status).toBe('PAID')
    expect(merchantOrders.items[0]?.payableAmount).toBe(188)
  })

  it('creates mock payment and calls callback endpoint', async () => {
    apiPostMock
      .mockResolvedValueOnce({
        status: 200,
        data: {
          code: 200,
          message: 'ok',
          data: {
            payNo: 'PAY1',
            payAmount: 188,
            payChannel: 'MOCK',
            payStatus: 'PAYING',
            mockPayUrl: 'mock://pay/success?payNo=PAY1',
          },
        },
      })
      .mockResolvedValueOnce({
        status: 200,
        data: { code: 200, message: 'ok', data: null },
      })

    const pay = await payTradeOrder('7', 'MOCK')
    await mockPaymentCallback({ payNo: pay.payNo, success: true })

    expect(apiPostMock).toHaveBeenCalledWith('/orders/7/pay', { payChannel: 'MOCK' })
    expect(apiPostMock).toHaveBeenCalledWith('/payments/callback/mock', {
      payNo: 'PAY1',
      success: true,
      thirdPartyTradeNo: 'MOCK_PAY1',
      notifyContent: '前端模拟支付成功',
      failReason: '',
    })
  })

  it('calls admin cancel endpoint with reason', async () => {
    apiPostMock.mockResolvedValue({
      status: 200,
      data: { code: 200, message: 'ok', data: null },
    })

    await cancelAdminTradeOrder('7', '平台取消')

    expect(apiPostMock).toHaveBeenCalledWith('/admin/orders/7/cancel', { reason: '平台取消' })
  })
})
