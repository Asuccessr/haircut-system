import { createPinia, setActivePinia } from 'pinia'
import { flushPromises, mount } from '@vue/test-utils'
import { createMemoryHistory, createRouter } from 'vue-router'
import { vi } from 'vitest'

const {
  applyTradeRefundMock,
  cancelAppointmentMock,
  cancelTradeOrderMock,
  confirmMock,
  createReviewMock,
  createTradeOrderMock,
  getMyAppointmentsMock,
  getMyCouponsMock,
  getMyReviewsMock,
  getMyTradeOrdersMock,
  getTradeOrderDetailMock,
  getUserProfileMock,
  messageErrorMock,
  messageSuccessMock,
  messageWarningMock,
  mockPaymentCallbackMock,
  payTradeOrderMock,
  previewTradeOrderMock,
  promptMock,
  rescheduleAppointmentMock,
  updateUserAvatarMock,
  uploadImageToOssMock,
} = vi.hoisted(() => ({
  applyTradeRefundMock: vi.fn(),
  cancelAppointmentMock: vi.fn(),
  cancelTradeOrderMock: vi.fn(),
  confirmMock: vi.fn(),
  createReviewMock: vi.fn(),
  createTradeOrderMock: vi.fn(),
  getMyAppointmentsMock: vi.fn(),
  getMyCouponsMock: vi.fn(),
  getMyReviewsMock: vi.fn(),
  getMyTradeOrdersMock: vi.fn(),
  getTradeOrderDetailMock: vi.fn(),
  getUserProfileMock: vi.fn(),
  messageErrorMock: vi.fn(),
  messageSuccessMock: vi.fn(),
  messageWarningMock: vi.fn(),
  mockPaymentCallbackMock: vi.fn(),
  payTradeOrderMock: vi.fn(),
  previewTradeOrderMock: vi.fn(),
  promptMock: vi.fn(),
  rescheduleAppointmentMock: vi.fn(),
  updateUserAvatarMock: vi.fn(),
  uploadImageToOssMock: vi.fn(),
}))

vi.mock('element-plus', async () => {
  const actual = await vi.importActual<typeof import('element-plus')>('element-plus')

  return {
    ...actual,
    ElMessage: {
      success: messageSuccessMock,
      error: messageErrorMock,
      warning: messageWarningMock,
    },
    ElMessageBox: {
      confirm: confirmMock,
      prompt: promptMock,
    },
  }
})

vi.mock('@/api', () => ({
  applyTradeRefund: applyTradeRefundMock,
  cancelAppointment: cancelAppointmentMock,
  cancelTradeOrder: cancelTradeOrderMock,
  createReview: createReviewMock,
  createTradeOrder: createTradeOrderMock,
  getMyAppointments: getMyAppointmentsMock,
  getMyCoupons: getMyCouponsMock,
  getMyReviews: getMyReviewsMock,
  getMyTradeOrders: getMyTradeOrdersMock,
  getTradeOrderDetail: getTradeOrderDetailMock,
  getUserProfile: getUserProfileMock,
  mockPaymentCallback: mockPaymentCallbackMock,
  payTradeOrder: payTradeOrderMock,
  previewTradeOrder: previewTradeOrderMock,
  rescheduleAppointment: rescheduleAppointmentMock,
  updateUserAvatar: updateUserAvatarMock,
  uploadImageToOss: uploadImageToOssMock,
}))

import ProfileInfoPage from '@/pages/profile/ProfileInfoPage.vue'

function buildProfile() {
  return {
    id: 1,
    username: 'demo',
    phone: '13800138000',
    email: 'demo@example.com',
    nickname: '演示用户',
    avatar: '',
    avatarText: '演',
    level: '普通用户',
    city: '上海',
    introduction: 'intro',
    preferredStyles: [],
    addresses: [],
    gender: 0,
    status: 1,
    createdAt: '2026-05-01T10:00:00',
    lastLoginAt: '2026-05-18T09:00:00',
    lastLoginIp: '127.0.0.1',
  }
}

function buildPageResult<T>(items: T[]) {
  return {
    items,
    total: items.length,
    page: 1,
    pageSize: 10,
  }
}

function buildAppointment(overrides: Partial<ReturnType<typeof buildAppointmentBase>> = {}) {
  return {
    ...buildAppointmentBase(),
    ...overrides,
  }
}

function buildAppointmentBase() {
  return {
    id: '2001',
    appointmentId: '2001',
    appointmentNo: 'APT2001',
    merchantId: '88',
    serviceId: '3001',
    tradeOrderId: undefined,
    tradeOrderNo: undefined,
    tradeOrderStatus: undefined,
    serviceName: '服务 #3001',
    merchantName: '商家 #88',
    startTime: '2026-05-18T15:00:00',
    endTime: '2026-05-18T16:00:00',
    duration: 60,
    isHomeService: false,
    status: 'CONFIRMED' as const,
    userRemark: '按时到店',
    merchantRemark: '',
    createdAt: '2026-05-17T12:00:00',
    updatedAt: '2026-05-17T12:00:00',
  }
}

function buildCoupon() {
  return {
    userCouponId: '101',
    templateId: '12',
    merchantId: '88',
    title: '满100减20',
    couponType: 1 as const,
    thresholdAmount: 100,
    discountAmount: 20,
    discountRate: 0,
    validStartTime: '2026-05-01T00:00:00',
    validEndTime: '2026-05-20T15:14:00',
    status: 0 as const,
    displayStatus: 0 as const,
    orderNo: '',
    lockedAt: '',
    usedAt: '',
    expiredAt: '',
    source: 'CLAIM',
    createdAt: '2026-05-01T10:00:00',
  }
}

function buildPreview(discountAmount: number, payableAmount: number) {
  return {
    appointmentId: '2001',
    serviceId: '3001',
    merchantId: '88',
    serviceName: '自然层次剪',
    coverUrl: '',
    categoryId: '1',
    price: 188,
    duration: 60,
    supportHomeService: false,
    appointmentDate: '2026-05-18',
    startTime: '2026-05-18T15:00:00',
    endTime: '2026-05-18T16:00:00',
    totalAmount: 188,
    discountAmount,
    payableAmount,
  }
}

function buildTradeOrder(status: 'PAID' | 'PENDING_PAYMENT') {
  return {
    orderId: '700',
    orderNo: 'ORD700',
    merchantId: '88',
    appointmentId: '2001',
    payableAmount: 168,
    paidAmount: status === 'PAID' ? 168 : 0,
    status,
    payDeadline: '2026-05-18T16:00:00',
    createdAt: '2026-05-18T15:00:00',
    updatedAt: '2026-05-18T15:05:00',
  }
}

function findButtonByText(wrapper: ReturnType<typeof mount>, text: string) {
  const button = wrapper.findAll('button').find((item) => item.text() === text)
  if (!button) {
    throw new Error(`Button not found: ${text}`)
  }
  return button
}

function hasButtonText(wrapper: ReturnType<typeof mount>, text: string) {
  return wrapper.findAll('button').some((item) => item.text() === text)
}

function findBodyButtonByText(text: string) {
  const button = Array.from(document.body.querySelectorAll('button')).find(
    (item) => item.textContent?.trim() === text,
  )
  if (!button) {
    throw new Error(`Body button not found: ${text}`)
  }
  return button
}

async function mountPage() {
  setActivePinia(createPinia())
  const pinia = createPinia()
  const router = createRouter({
    history: createMemoryHistory(),
    routes: [{ path: '/profile', component: ProfileInfoPage }],
  })

  router.push('/profile?tab=appointments')
  await router.isReady()

  const wrapper = mount(ProfileInfoPage, {
    attachTo: document.body,
    global: {
      plugins: [pinia, router],
      stubs: {
        teleport: false,
      },
    },
  })

  await flushPromises()

  return { wrapper, router }
}

describe('ProfileInfoPage order dialog payment flow', () => {
  afterEach(() => {
    document.body.innerHTML = ''
  })

  beforeEach(() => {
    applyTradeRefundMock.mockReset()
    cancelAppointmentMock.mockReset()
    cancelTradeOrderMock.mockReset()
    confirmMock.mockReset()
    createReviewMock.mockReset()
    createTradeOrderMock.mockReset()
    getMyAppointmentsMock.mockReset()
    getMyCouponsMock.mockReset()
    getMyReviewsMock.mockReset()
    getMyTradeOrdersMock.mockReset()
    getTradeOrderDetailMock.mockReset()
    getUserProfileMock.mockReset()
    messageErrorMock.mockReset()
    messageSuccessMock.mockReset()
    messageWarningMock.mockReset()
    mockPaymentCallbackMock.mockReset()
    payTradeOrderMock.mockReset()
    previewTradeOrderMock.mockReset()
    promptMock.mockReset()
    rescheduleAppointmentMock.mockReset()
    updateUserAvatarMock.mockReset()
    uploadImageToOssMock.mockReset()

    getUserProfileMock.mockResolvedValue(buildProfile())
    getMyAppointmentsMock.mockResolvedValue(buildPageResult([buildAppointment()]))
    getMyReviewsMock.mockResolvedValue(buildPageResult([]))
    getMyCouponsMock.mockResolvedValue(buildPageResult([buildCoupon()]))
    getMyTradeOrdersMock.mockResolvedValue(buildPageResult([]))
  })

  it('creates order, pays immediately, and switches to the orders tab after success', async () => {
    getMyAppointmentsMock
      .mockResolvedValueOnce(buildPageResult([buildAppointment()]))
      .mockResolvedValueOnce(buildPageResult([
        buildAppointment({
          tradeOrderId: '700',
          tradeOrderNo: 'ORD700',
          tradeOrderStatus: 'PAID',
        }),
      ]))
    getMyTradeOrdersMock
      .mockResolvedValueOnce(buildPageResult([]))
      .mockResolvedValueOnce(buildPageResult([buildTradeOrder('PAID')]))
    previewTradeOrderMock
      .mockResolvedValueOnce(buildPreview(0, 188))
      .mockResolvedValueOnce(buildPreview(20, 168))
    createTradeOrderMock.mockResolvedValue({
      orderId: '700',
      orderNo: 'ORD700',
      status: 'PENDING_PAYMENT',
    })
    payTradeOrderMock.mockResolvedValue({
      payNo: 'PAY700',
      payAmount: 168,
      payChannel: 'MOCK',
      payStatus: 'PAYING',
      mockPayUrl: 'mock://pay/success?payNo=PAY700',
    })
    confirmMock.mockResolvedValue(undefined)
    mockPaymentCallbackMock.mockResolvedValue(undefined)

    const { wrapper, router } = await mountPage()
    expect(wrapper.text()).toContain('我的券包')

    await findButtonByText(wrapper, '生成订单').trigger('click')
    await flushPromises()
    expect(document.body.textContent || '').toContain('生成订单并选择优惠券')
    expect(document.body.textContent || '').toContain('确认并支付')
    expect(getMyCouponsMock).toHaveBeenLastCalledWith({
      merchantId: '88',
      pageNum: 1,
      pageSize: 100,
      status: 0,
    })

    const couponRadios = wrapper.findAll('input[type="radio"][name="order-coupon"]')
    await couponRadios[1]!.trigger('change')
    await flushPromises()

    findBodyButtonByText('确认并支付').click()
    await flushPromises()

    expect(createTradeOrderMock).toHaveBeenCalledWith({
      appointmentId: '2001',
      couponId: '101',
      userRemark: '按时到店',
    })
    expect(payTradeOrderMock).toHaveBeenCalledWith('700', 'MOCK')
    expect(confirmMock).toHaveBeenCalledWith(
      expect.stringContaining('支付金额：¥168'),
      '确认并支付',
      expect.objectContaining({
        confirmButtonText: '确认支付',
        cancelButtonText: '稍后支付',
      }),
    )
    expect(mockPaymentCallbackMock).toHaveBeenCalledWith({
      payNo: 'PAY700',
      success: true,
      notifyContent: '用户在订单弹窗完成 MOCK 支付',
    })
    expect(router.currentRoute.value.query.tab).toBe('orders')
    expect(getMyTradeOrdersMock).toHaveBeenCalledTimes(2)
    expect(getMyAppointmentsMock).toHaveBeenCalledTimes(2)
    expect(wrapper.text()).toContain('订单号 ORD700')
    expect(messageSuccessMock).toHaveBeenCalledWith('支付成功，订单已更新')
  })

  it('keeps a created order pending when the user cancels mock payment', async () => {
    getMyAppointmentsMock
      .mockResolvedValueOnce(buildPageResult([buildAppointment()]))
      .mockResolvedValueOnce(buildPageResult([
        buildAppointment({
          tradeOrderId: '700',
          tradeOrderNo: 'ORD700',
          tradeOrderStatus: 'PENDING_PAYMENT',
        }),
      ]))
    getMyTradeOrdersMock
      .mockResolvedValueOnce(buildPageResult([]))
      .mockResolvedValueOnce(buildPageResult([buildTradeOrder('PENDING_PAYMENT')]))
    previewTradeOrderMock.mockResolvedValue(buildPreview(0, 188))
    createTradeOrderMock.mockResolvedValue({
      orderId: '700',
      orderNo: 'ORD700',
      status: 'PENDING_PAYMENT',
    })
    payTradeOrderMock.mockResolvedValue({
      payNo: 'PAY700',
      payAmount: 188,
      payChannel: 'MOCK',
      payStatus: 'PAYING',
      mockPayUrl: 'mock://pay/success?payNo=PAY700',
    })
    confirmMock.mockRejectedValue('cancel')

    const { wrapper, router } = await mountPage()

    await findButtonByText(wrapper, '生成订单').trigger('click')
    await flushPromises()
    findBodyButtonByText('确认并支付').click()
    await flushPromises()

    expect(createTradeOrderMock).toHaveBeenCalledWith({
      appointmentId: '2001',
      couponId: undefined,
      userRemark: '按时到店',
    })
    expect(payTradeOrderMock).toHaveBeenCalledWith('700', 'MOCK')
    expect(mockPaymentCallbackMock).not.toHaveBeenCalled()
    expect(router.currentRoute.value.query.tab).toBe('orders')
    expect(getMyTradeOrdersMock).toHaveBeenCalledTimes(2)
    expect(getMyAppointmentsMock).toHaveBeenCalledTimes(2)
    expect(wrapper.text()).toContain('去支付')
    expect(messageWarningMock).toHaveBeenCalledWith('订单已创建，可稍后支付')
  })

  it('shows linked order state on appointments and jumps to the order list', async () => {
    getMyAppointmentsMock.mockResolvedValue(buildPageResult([
      buildAppointment({
        tradeOrderId: '700',
        tradeOrderNo: 'ORD700',
        tradeOrderStatus: 'PAID',
      }),
    ]))
    getMyTradeOrdersMock
      .mockResolvedValueOnce(buildPageResult([buildTradeOrder('PAID')]))
      .mockResolvedValueOnce(buildPageResult([buildTradeOrder('PAID')]))

    const { wrapper, router } = await mountPage()

    expect(wrapper.text()).toContain('已完成')
    expect(wrapper.text()).toContain('关联订单 ORD700')
    expect(hasButtonText(wrapper, '生成订单')).toBe(false)
    expect(hasButtonText(wrapper, '改期')).toBe(false)
    expect(hasButtonText(wrapper, '取消')).toBe(false)

    await findButtonByText(wrapper, '查看订单').trigger('click')
    await flushPromises()

    expect(router.currentRoute.value.query.tab).toBe('orders')
    expect(wrapper.text()).toContain('订单号 ORD700')
  })
})
