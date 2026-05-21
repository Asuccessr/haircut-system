export type * from '@/types/models'
export type * from '@/types/auth'
export type * from '@/types/admin-auth'
export type * from '@/types/upload'

import type {
  AIRecord,
  AvailableCouponTemplate,
  AdminCatalogServiceQuery,
  AdminDashboardData,
  AdminMerchantRow,
  AdminServiceRow,
  AdminUserRow,
  BookingDraft,
  ChatMessage,
  ChatSession,
  CouponSummary,
  HomeIndexData,
  MerchantDashboardData,
  MerchantProfile,
  MerchantServiceInput,
  OrderSummary,
  PlatformSettings,
  PortfolioItem,
  ServiceQuery,
  UserInfo,
} from '@/types/models'

import { adminLogin, adminRegister } from './admin-auth'
import {
  approveAdminCatalogService as approveAdminCatalogServiceLive,
  getAdminCatalogServices as getAdminCatalogServicesLive,
  rejectAdminCatalogService as rejectAdminCatalogServiceLive,
} from './admin-catalog'
import {
  cancelAdminAppointment,
  cancelAppointment,
  completeMerchantAppointment,
  confirmMerchantAppointment,
  createAppointment,
  createScheduleException,
  createScheduleRule,
  deleteScheduleRule,
  getAdminAppointments,
  getAvailableSlots as getAvailableSlotsLive,
  getMerchantAppointments,
  getMyAppointments as getMyAppointmentsLive,
  getScheduleExceptions,
  getScheduleRules,
  noShowMerchantAppointment,
  rejectMerchantAppointment,
  rescheduleAppointment,
  updateScheduleRule,
} from './appointment'
import { loginUser, registerUser } from './auth-main'
import {
  deleteMerchantService as deleteMerchantServiceLive,
  getHomeIndex as getHomeIndexLive,
  getMerchantServices as getMerchantServicesLive,
  getServiceCategories as getServiceCategoriesLive,
  getServiceDetail as getServiceDetailLive,
  getServices as getServicesLive,
  saveMerchantService as saveMerchantServiceLive,
} from './catalog'
import {
  claimCoupon as claimCouponLive,
  createAdminCouponTemplate,
  createMerchantCouponTemplate,
  getAdminCouponTemplates,
  getAvailableMerchantCoupons,
  getMerchantPlatformCouponPreference,
  getMerchantCouponTemplates,
  getMyCoupons as getMyCouponsLive,
  pollCouponClaimRequest,
  pauseAdminCouponTemplate,
  pauseMerchantCouponTemplate,
  publishAdminCouponTemplate,
  publishMerchantCouponTemplate,
  updateMerchantPlatformCouponPreference,
} from './coupon'
import { ApiRequestError, NotImplementedApiError } from './errors'
import { getMerchantInfo, registerMerchant } from './merchant'
import {
  getMerchantOwnServices as getMerchantOwnServicesLive,
  publishMerchantService as publishMerchantServiceLive,
  unpublishMerchantService as unpublishMerchantServiceLive,
  updateMerchantService as updateMerchantServiceLive,
} from './merchant-catalog'
import { getAiMemoryProfile, mapAiServiceContext, streamAiChat } from './ai'
import { getOssPresign, uploadImageToOss, validateImageFile } from './oss'
import {
  createReview,
  getAdminReviews,
  getMerchantReviews,
  getMerchantReviewPage,
  getMerchantReviewStat,
  getMyReviews,
  getReviewDetail,
  getServiceReviewPage,
  getServiceReviews as getServiceReviewsLive,
  getServiceReviewStat,
  hideAdminReview,
  replyMerchantReview,
  showAdminReview,
} from './review'
import {
  applyTradeRefund,
  approveAdminTradeRefund,
  cancelAdminTradeOrder,
  cancelTradeOrder,
  completeMerchantTradeOrder,
  confirmMerchantTradeOrder,
  createTradeOrder,
  getAdminTradeOrders,
  getMerchantTradeOrders,
  getMyTradeOrders,
  getTradeOrderCreateRequest,
  getTradeOrderDetail,
  mockPaymentCallback,
  payTradeOrder,
  previewTradeOrder,
  serveMerchantTradeOrder,
} from './trade'
import { getUserInfo, updateUserAvatar } from './user'

function pending<T>(featureKey: string, message: string): Promise<T> {
  return Promise.reject(new NotImplementedApiError(featureKey, message))
}

function appointmentToOrderSummary(appointment: {
  appointmentId: string
  serviceId: string
  merchantId: string
  appointmentDate?: string
  startTime: string
  endTime?: string
  isHomeService: boolean
}): OrderSummary {
  return {
    id: appointment.appointmentId,
    serviceName: `服务 #${appointment.serviceId}`,
    merchantName: `商家 #${appointment.merchantId}`,
    date: appointment.appointmentDate || appointment.startTime.slice(0, 10),
    time: appointment.endTime
      ? `${appointment.startTime.slice(11, 16)}-${appointment.endTime.slice(11, 16)}`
      : appointment.startTime.slice(11, 16),
    deliveryMode: appointment.isHomeService ? 'home' : 'in_store',
    status: '待确认' as OrderSummary['status'],
    payableAmount: 0,
  }
}

export const getHomeIndex = () => getHomeIndexLive()
export const getServiceCategories = () => getServiceCategoriesLive()
export const getServices = (query: ServiceQuery) => getServicesLive(query)
export const getServiceDetail = (serviceId: string) => getServiceDetailLive(serviceId)
export const getServiceReviews = (serviceId: string) => getServiceReviewsLive(serviceId)
export const getMerchantPortfolio = (_merchantId: string) =>
  pending<PortfolioItem[]>('merchant.portfolio', '商家作品集接口尚未接入后端。')

export const getAvailableSlots = (serviceId: string, date: string) => getAvailableSlotsLive(serviceId, date)
export const getCouponsByMerchant = (merchantId: string): Promise<AvailableCouponTemplate[]> =>
  getAvailableMerchantCoupons(merchantId)
export const claimCoupon = (templateId: string) => claimCouponLive(templateId)
export const getCouponClaimRequest = (requestId: string) => pollCouponClaimRequest(requestId)
export const previewOrder = (payload: { appointmentId: string; couponId?: string }) => previewTradeOrder(payload)
export const createOrder = async (payload: BookingDraft): Promise<OrderSummary> => {
  const appointment = await createAppointment(payload)
  return appointmentToOrderSummary(appointment)
}
export const payOrder = (orderId: string) => payTradeOrder(orderId, 'MOCK')

export const getChatSessions = () => pending<ChatSession[]>('chat.sessions', '咨询会话列表接口尚未接入后端。')
export const getChatMessages = (_sessionId: string) =>
  pending<ChatMessage[]>('chat.messages', '咨询消息接口尚未接入后端。')
export const createChatSession = (_payload: { merchantId: string; serviceId?: string }) =>
  pending<ChatSession>('chat.session.create', '创建咨询会话接口尚未接入后端。')
export const sendChatMessage = (_payload: { sessionId: string; content: string }) =>
  pending<ChatMessage[]>('chat.message.send', '发送咨询消息接口尚未接入后端。')

export const getUserProfile = () => getUserInfo()
export const updateUserProfile = (_payload: Partial<UserInfo>) =>
  pending<UserInfo>('profile.update', '更新个人资料接口尚未接入后端。')
export const getMyOrders = async (): Promise<OrderSummary[]> => {
  const result = await getMyTradeOrders({ pageNum: 1, pageSize: 20 })
  return result.items.map((order) => ({
    id: order.orderId,
    serviceName: `预约 #${order.appointmentId}`,
    merchantName: `商家 #${order.merchantId}`,
    date: order.createdAt.slice(0, 10),
    time: order.createdAt.slice(11, 16),
    deliveryMode: 'in_store',
    status: order.status === 'PENDING_PAYMENT' ? '待支付' : order.status === 'COMPLETED' ? '已完成' : '进行中',
    payableAmount: order.payableAmount,
  }))
}
export const getMyCoupons = (query?: Parameters<typeof getMyCouponsLive>[0]) => getMyCouponsLive(query)
export const getMyAiRecords = () => pending<AIRecord[]>('profile.ai-records', '我的 AI 记录接口尚未接入后端。')
export const getMyAppointments = (query?: Parameters<typeof getMyAppointmentsLive>[0]) => getMyAppointmentsLive(query)

export const getMerchantOverview = async (): Promise<MerchantDashboardData> => {
  const pendingAppointments = await getMerchantAppointments({ pageNum: 1, pageSize: 5, status: 'PENDING_CONFIRM' })
  return {
    stats: [
      { label: '待处理预约', value: String(pendingAppointments.total), hint: '等待商家确认' },
      { label: '今日预约', value: '-', hint: '可在预约管理筛选日期' },
      { label: '服务数量', value: '-', hint: '服务管理实时查看' },
      { label: '消息', value: '-', hint: '咨询接口待接入' },
    ],
    pendingOrders: pendingAppointments.items.map(appointmentToOrderSummary),
    sessions: [],
    quickActions: ['确认预约', '配置排班', '发布服务'],
  }
}
export const getMerchantServices = () => getMerchantServicesLive()
export const getMerchantOwnServices = (pageNum?: number, pageSize?: number) =>
  getMerchantOwnServicesLive(pageNum, pageSize)
export const saveMerchantService = (payload: MerchantServiceInput) => saveMerchantServiceLive(payload)
export const updateMerchantService = (serviceId: string, payload: MerchantServiceInput) =>
  updateMerchantServiceLive(serviceId, payload)
export const publishMerchantService = (serviceId: string) => publishMerchantServiceLive(serviceId)
export const unpublishMerchantService = (serviceId: string) => unpublishMerchantServiceLive(serviceId)
export const deleteMerchantService = (serviceId: string) => deleteMerchantServiceLive(serviceId)
export const getMerchantCoupons = () => pending<CouponSummary[]>('merchant.coupons', '商家优惠券接口尚未接入后端。')
export {
  getMerchantCouponTemplates,
  createMerchantCouponTemplate,
  publishMerchantCouponTemplate,
  pauseMerchantCouponTemplate,
  getAdminCouponTemplates,
  createAdminCouponTemplate,
  publishAdminCouponTemplate,
  pauseAdminCouponTemplate,
  getMerchantPlatformCouponPreference,
  updateMerchantPlatformCouponPreference,
}
export const getMerchantOrders = async (): Promise<OrderSummary[]> => {
  const result = await getMerchantTradeOrders({ pageNum: 1, pageSize: 20 })
  return result.items.map((order) => ({
    id: order.orderId,
    serviceName: `预约 #${order.appointmentId}`,
    merchantName: `用户 #${order.userId}`,
    date: order.appointmentDate || order.startTime.slice(0, 10),
    time: order.endTime ? `${order.startTime.slice(11, 16)}-${order.endTime.slice(11, 16)}` : order.startTime.slice(11, 16),
    deliveryMode: 'in_store',
    status: order.status === 'PENDING_PAYMENT' ? '待支付' : order.status === 'COMPLETED' ? '已完成' : '进行中',
    payableAmount: order.payableAmount,
  }))
}
export const updateMerchantOrderStatus = (_payload: { orderId: string; status: OrderSummary['status'] }) =>
  pending<void>('merchant.orders.status', '商家订单状态更新接口尚未接入后端。')
export const getMerchantChatSessions = () =>
  pending<ChatSession[]>('merchant.chat.sessions', '商家咨询会话接口尚未接入后端。')
export const getMerchantProfile = () => pending<MerchantProfile>('merchant.profile', '商家资料接口尚未接入后端。')
export const updateMerchantProfile = (_payload: MerchantProfile) =>
  pending<MerchantProfile>('merchant.profile.update', '商家资料更新接口尚未接入后端。')

export const getAdminOverview = () => pending<AdminDashboardData>('admin.overview', '管理端概览接口尚未接入后端。')
export const getAdminUsers = () => pending<AdminUserRow[]>('admin.users', '管理端用户列表接口尚未接入后端。')
export const getAdminMerchants = () =>
  pending<AdminMerchantRow[]>('admin.merchants', '管理端商家列表接口尚未接入后端。')
export const getAdminCatalogServices = (query: AdminCatalogServiceQuery) => getAdminCatalogServicesLive(query)
export const approveAdminCatalogService = (serviceId: string, remark: string) =>
  approveAdminCatalogServiceLive(serviceId, remark)
export const rejectAdminCatalogService = (serviceId: string, remark: string) =>
  rejectAdminCatalogServiceLive(serviceId, remark)
export const getAdminServices = async (): Promise<AdminServiceRow[]> => {
  const result = await getAdminCatalogServicesLive({ pageNum: 1, pageSize: 20 })
  return result.items.map<AdminServiceRow>((item) => ({
    id: item.serviceId,
    name: item.serviceName,
    merchantName: item.merchantId ? `商家 #${item.merchantId}` : '商家信息待补充',
    price: item.price,
    categoryName: item.categoryName,
    status: (item.publishStatus === 'PUBLISHED' ? '上架' : item.auditStatus === 'PENDING' ? '待审核' : '下架') as AdminServiceRow['status'],
  }))
}
export const getAdminOrders = async (): Promise<OrderSummary[]> => {
  const result = await getAdminTradeOrders({ pageNum: 1, pageSize: 20 })
  return result.items.map((order) => ({
    id: order.orderId,
    serviceName: order.serviceName || `预约 #${order.appointmentId}`,
    merchantName: `商家 #${order.merchantId}`,
    date: order.appointmentDate || order.startTime.slice(0, 10),
    time: order.endTime ? `${order.startTime.slice(11, 16)}-${order.endTime.slice(11, 16)}` : order.startTime.slice(11, 16),
    deliveryMode: order.supportHomeService ? 'home' : 'in_store',
    status: order.status === 'PENDING_PAYMENT' ? '待支付' : order.status === 'COMPLETED' ? '已完成' : '进行中',
    payableAmount: order.payableAmount,
  }))
}
export const updateAdminEntityStatus = (_payload: { id: string; status: string }) =>
  pending<void>('admin.entity.status', '管理端状态更新接口尚未接入后端。')
export const getPlatformSettings = () => pending<PlatformSettings>('admin.settings', '平台配置接口尚未接入后端。')
export const savePlatformSettings = (_payload: PlatformSettings) =>
  pending<PlatformSettings>('admin.settings.save', '平台配置保存接口尚未接入后端。')
export const getAiEntryContent = () =>
  pending<{ title: string; steps: string[]; privacyNote: string }>('ai.entry', 'AI 展示内容接口尚未接入后端。')
export { getAiMemoryProfile, streamAiChat, mapAiServiceContext }

export { registerUser, loginUser, adminRegister, adminLogin }
export { registerMerchant, getMerchantInfo }
export { getUserInfo, updateUserAvatar }
export { getOssPresign, uploadImageToOss, validateImageFile }
export { NotImplementedApiError, ApiRequestError }
export {
  createReview,
  getAdminReviews,
  getMerchantReviews,
  getMerchantReviewPage,
  getMerchantReviewStat,
  getMyReviews,
  getReviewDetail,
  getServiceReviewPage,
  getServiceReviewStat,
  hideAdminReview,
  replyMerchantReview,
  showAdminReview,
}
export {
  applyTradeRefund,
  approveAdminTradeRefund,
  cancelAdminTradeOrder,
  cancelAdminAppointment,
  cancelAppointment,
  cancelTradeOrder,
  completeMerchantAppointment,
  completeMerchantTradeOrder,
  confirmMerchantAppointment,
  confirmMerchantTradeOrder,
  createAppointment,
  createTradeOrder,
  createScheduleException,
  createScheduleRule,
  deleteScheduleRule,
  getAdminAppointments,
  getAdminTradeOrders,
  getMerchantAppointments,
  getMerchantTradeOrders,
  getMyTradeOrders,
  getTradeOrderCreateRequest,
  getTradeOrderDetail,
  getScheduleExceptions,
  getScheduleRules,
  mockPaymentCallback,
  noShowMerchantAppointment,
  payTradeOrder,
  previewTradeOrder,
  rejectMerchantAppointment,
  rescheduleAppointment,
  serveMerchantTradeOrder,
  updateScheduleRule,
}
