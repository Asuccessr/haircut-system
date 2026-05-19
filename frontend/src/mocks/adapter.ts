import type {
  AdminMerchantRow,
  AdminServiceRow,
  AdminUserRow,
  BookingDraft,
  ChatMessage,
  ChatSession,
  CouponSummary,
  MerchantDashboardData,
  MerchantProfile,
  MerchantServiceInput,
  OrderPreview,
  OrderSummary,
  PlatformSettings,
  ServiceSummary,
  UserProfile,
} from '@/types/models'

import {
  adminDashboard,
  adminMerchants,
  adminOrders,
  adminServices,
  adminUsers,
  availableSlotsByService,
  chatMessagesBySession,
  chatSessions,
  coupons,
  homeIndex,
  merchantDashboard,
  merchantProfile,
  platformSettings,
  portfolioByMerchant,
  reviewsByService,
  serviceCategories,
  serviceDetails,
  services,
  userProfile,
} from './fixtures'

function wait<T>(payload: T, delay = 120) {
  return new Promise<T>((resolve) => {
    window.setTimeout(() => resolve(payload), delay)
  })
}

function clone<T>(payload: T): T {
  return JSON.parse(JSON.stringify(payload)) as T
}

export const getHomeIndexMock = () => wait(clone(homeIndex))
export const getServiceCategoriesMock = () => wait(clone(serviceCategories))

export async function getServicesMock(query: {
  keyword?: string
  category?: string
  homeService?: boolean
  merchantId?: string
  sort?: string
  page?: number
  pageSize?: number
}) {
  const keyword = query.keyword?.trim().toLowerCase() ?? ''

  let items = services.filter((item) => {
    const matchesKeyword =
      !keyword ||
      `${item.name}${item.shortDescription}${item.tags.join('')}${item.merchantName}`.toLowerCase().includes(keyword)
    const matchesCategory = !query.category || item.categoryId === query.category
    const matchesHome = !query.homeService || item.supportsHomeService
    const matchesMerchant = !query.merchantId || item.merchantId === query.merchantId
    return matchesKeyword && matchesCategory && matchesHome && matchesMerchant
  })

  items = [...items].sort((left, right) => {
    switch (query.sort) {
      case 'price_asc':
        return left.price - right.price
      case 'price_desc':
        return right.price - left.price
      case 'rating':
        return right.rating - left.rating
      default:
        return right.popularity - left.popularity
    }
  })

  const pageSize = query.pageSize ?? 6
  const page = query.page ?? 1
  const start = (page - 1) * pageSize

  return wait({
    items: clone(items.slice(start, start + pageSize)),
    total: items.length,
    page,
    pageSize,
  })
}

export const getServiceDetailMock = (serviceId: string) => wait(clone(serviceDetails[serviceId]))
export const getServiceReviewsMock = (serviceId: string) => wait(clone(reviewsByService[serviceId] ?? []))
export const getMerchantPortfolioMock = (merchantId: string) => wait(clone(portfolioByMerchant[merchantId] ?? []))
export const getAvailableSlotsMock = (serviceId: string, date: string) =>
  wait(clone((availableSlotsByService[serviceId] ?? []).filter((slot) => slot.date === date)))
export const getCouponsByMerchantMock = (merchantId?: string) =>
  wait(clone(coupons.filter((coupon) => !merchantId || !coupon.merchantId || coupon.merchantId === merchantId)))

export async function previewOrderMock(payload: BookingDraft): Promise<OrderPreview> {
  const service = services.find((item) => item.id === payload.serviceId)
  const originalAmount = service?.price ?? 0
  const serviceFee = payload.deliveryMode === 'home' ? 20 : 0
  const discountAmount = 0

  return wait({
    originalAmount,
    discountAmount,
    serviceFee,
    payableAmount: originalAmount + serviceFee - discountAmount,
  })
}

export async function createOrderMock(payload: BookingDraft): Promise<OrderSummary> {
  const service = services.find((item) => item.id === payload.serviceId)
  const preview = await previewOrderMock(payload)
  return wait({
    id: `o-${Date.now()}`,
    serviceName: service?.name ?? '未知服务',
    merchantName: serviceDetails[payload.serviceId]?.merchant.name ?? '未知商家',
    date: payload.date,
    time: payload.time,
    deliveryMode: payload.deliveryMode,
    status: '待支付',
    payableAmount: preview.payableAmount,
  })
}

export const payOrderMock = (orderId: string) =>
  wait({
    orderId,
    success: true,
    paidAt: '2026-04-12 16:45',
  })

export const getUserProfileMock = (): Promise<UserProfile> => wait(clone(userProfile))
export const updateUserProfileMock = (payload: Partial<UserProfile>) => wait(clone({ ...userProfile, ...payload }))
export const getMyOrdersMock = () => wait(clone(userProfile.orders))
export const getMyCouponsMock = (): Promise<CouponSummary[]> => wait(clone(userProfile.coupons))
export const getMyAiRecordsMock = () => wait(clone(userProfile.aiRecords))
export const getMyAppointmentsMock = () => wait(clone(userProfile.appointments))

export const getChatSessionsMock = (): Promise<ChatSession[]> => wait(clone(chatSessions))
export const getChatMessagesMock = (sessionId: string): Promise<ChatMessage[]> =>
  wait(clone(chatMessagesBySession[sessionId] ?? []))

export async function createChatSessionMock(payload: { merchantId: string; serviceId?: string }): Promise<ChatSession> {
  const existing = chatSessions.find(
    (item) => item.merchantId === payload.merchantId && item.serviceId === payload.serviceId,
  )
  if (existing) {
    return wait(clone(existing))
  }

  return wait({
    id: `chat-${Date.now()}`,
    merchantId: payload.merchantId,
    merchantName: serviceDetails[payload.serviceId ?? 's1']?.merchant.name ?? '新商家',
    serviceId: payload.serviceId,
    serviceName: payload.serviceId ? serviceDetails[payload.serviceId]?.name : undefined,
    unreadCount: 0,
    lastMessage: '已创建会话，欢迎咨询服务细节。',
    updatedAt: '刚刚',
  })
}

export const sendChatMessageMock = (payload: { sessionId: string; content: string }): Promise<ChatMessage[]> =>
  wait(
    clone([
      { id: `msg-user-${Date.now()}`, sessionId: payload.sessionId, role: 'user', content: payload.content, createdAt: '刚刚' },
      {
        id: `msg-merchant-${Date.now() + 1}`,
        sessionId: payload.sessionId,
        role: 'merchant',
        content: '收到，我们会结合服务时长、脸型和门店排期尽快给你建议。',
        createdAt: '刚刚',
      },
    ]),
  )

export const getMerchantOverviewMock = (): Promise<MerchantDashboardData> => wait(clone(merchantDashboard))
export const getMerchantServicesMock = (): Promise<ServiceSummary[]> =>
  wait(clone(services.filter((item) => item.merchantId === 'm1')))
export const saveMerchantServiceMock = (payload: MerchantServiceInput) =>
  wait(clone({ id: payload.id ?? `draft-${Date.now()}`, ...payload }))
export const deleteMerchantServiceMock = (serviceId: string) => wait({ serviceId, success: true })
export const getMerchantCouponsMock = () => wait(clone(coupons.filter((item) => item.merchantId === 'm1' || !item.merchantId)))
export const getMerchantOrdersMock = (): Promise<OrderSummary[]> => wait(clone(userProfile.orders))
export const updateMerchantOrderStatusMock = (payload: { orderId: string; status: OrderSummary['status'] }) => wait(clone(payload))
export const getMerchantChatSessionsMock = () => wait(clone(chatSessions))
export const getMerchantProfileMock = (): Promise<MerchantProfile> => wait(clone(merchantProfile))
export const updateMerchantProfileMock = (payload: MerchantProfile) => wait(clone(payload))

export const getAdminOverviewMock = () => wait(clone(adminDashboard))
export const getAdminUsersMock = (): Promise<AdminUserRow[]> => wait(clone(adminUsers))
export const getAdminMerchantsMock = (): Promise<AdminMerchantRow[]> => wait(clone(adminMerchants))
export const getAdminServicesMock = (): Promise<AdminServiceRow[]> => wait(clone(adminServices))
export const getAdminOrdersMock = (): Promise<OrderSummary[]> => wait(clone(adminOrders))
export const updateAdminEntityStatusMock = (payload: { id: string; status: string }) => wait(clone(payload))
export const getPlatformSettingsMock = (): Promise<PlatformSettings> => wait(clone(platformSettings))
export const savePlatformSettingsMock = (payload: PlatformSettings) => wait(clone(payload))
export const getAiEntryContentMock = () =>
  wait(
    clone({
      title: '脸型灵感入口',
      steps: ['上传清晰正脸照', '得到脸型判断与风格方向', '跳转预约匹配服务'],
      privacyNote: '首期演示版只展示 AI 能力入口，不会实际上传与分析照片。',
    }),
  )
