import { apiClient } from './client'
import { ApiRequestError } from './errors'

import type {
  AsyncRequestStatus,
  MerchantTradeOrderItem,
  PagedResult,
  PayResult,
  RefundResult,
  TradeOrderCreateResult,
  TradeOrderDetail,
  TradeOrderListItem,
  TradeOrderPreview,
  TradeOrderStatus,
} from '@/types/models'

interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

interface PageResultRaw<T> {
  items?: T[] | null
  total?: number | string | null
  page?: number | string | null
  pageSize?: number | string | null
}

interface TradeOrderPreviewVO {
  appointmentId?: number | string | null
  serviceId?: number | string | null
  merchantId?: number | string | null
  serviceName?: string | null
  coverUrl?: string | null
  categoryId?: number | string | null
  price?: number | string | null
  duration?: number | string | null
  supportHomeService?: number | boolean | string | null
  appointmentDate?: string | null
  startTime?: string | null
  endTime?: string | null
  totalAmount?: number | string | null
  discountAmount?: number | string | null
  payableAmount?: number | string | null
}

interface TradeOrderCreateVO {
  accepted?: boolean | null
  orderId?: number | string | null
  orderNo?: string | null
  status?: string | null
  requestId?: string | null
  requestStatus?: string | null
  message?: string | null
}

interface TradeOrderListItemVO {
  orderId?: number | string | null
  orderNo?: string | null
  merchantId?: number | string | null
  appointmentId?: number | string | null
  payableAmount?: number | string | null
  paidAmount?: number | string | null
  status?: string | null
  payDeadline?: string | null
  createdAt?: string | null
  updatedAt?: string | null
}

interface TradeOrderDetailVO extends TradeOrderListItemVO {
  userId?: number | string | null
  totalAmount?: number | string | null
  discountAmount?: number | string | null
  couponId?: number | string | null
  userRemark?: string | null
  cancelledReason?: string | null
  cancelledBy?: string | null
  completedTime?: string | null
  closedTime?: string | null
  serviceId?: number | string | null
  serviceName?: string | null
  coverUrl?: string | null
  categoryId?: number | string | null
  price?: number | string | null
  duration?: number | string | null
  quantity?: number | string | null
  supportHomeService?: number | boolean | string | null
  appointmentDate?: string | null
  startTime?: string | null
  endTime?: string | null
}

interface MerchantTradeOrderListItemVO {
  orderId?: number | string | null
  orderNo?: string | null
  userId?: number | string | null
  appointmentId?: number | string | null
  payableAmount?: number | string | null
  paidAmount?: number | string | null
  status?: string | null
  appointmentDate?: string | null
  startTime?: string | null
  endTime?: string | null
  createdAt?: string | null
  updatedAt?: string | null
}

interface PayVO {
  payNo?: string | null
  payAmount?: number | string | null
  payChannel?: string | null
  payStatus?: string | null
  mockPayUrl?: string | null
}

interface RefundVO {
  refundNo?: string | null
  refundAmount?: number | string | null
  refundStatus?: string | null
}

export interface TradeOrderQuery {
  pageNum?: number
  pageSize?: number
  status?: string
}

export interface MerchantTradeOrderQuery extends TradeOrderQuery {
  orderNo?: string
  appointmentDate?: string
}

export interface AdminTradeOrderQuery extends TradeOrderQuery {
  userId?: string
  merchantId?: string
  orderNo?: string
}

function ensureSuccess<T>(payload: ApiResponse<T>, fallbackMessage: string, status?: number) {
  if (!payload || payload.code !== 200) {
    throw new ApiRequestError(payload?.message || fallbackMessage, {
      status,
      code: payload?.code,
    })
  }

  return payload.data
}

function toText(value: number | string | null | undefined): string {
  if (value === null || value === undefined) return ''
  return String(value)
}

function toNumber(value: number | string | null | undefined): number {
  if (typeof value === 'number') return Number.isFinite(value) ? value : 0
  if (typeof value === 'string' && value.trim()) {
    const parsed = Number(value)
    return Number.isNaN(parsed) ? 0 : parsed
  }
  return 0
}

function toBool(value: number | boolean | string | null | undefined): boolean {
  if (typeof value === 'boolean') return value
  if (typeof value === 'number') return value === 1
  return value === '1' || value === 'true'
}

function mapStatus(status?: string | null): TradeOrderStatus {
  const value = (status || 'PENDING_PAYMENT').trim()
  if (
    value === 'PENDING_PAYMENT' ||
    value === 'PAID' ||
    value === 'CONFIRMED' ||
    value === 'SERVING' ||
    value === 'COMPLETED' ||
    value === 'CANCELLED' ||
    value === 'REFUNDING' ||
    value === 'REFUNDED' ||
    value === 'CLOSED'
  ) {
    return value
  }
  return 'PENDING_PAYMENT'
}

function mapAsyncRequestStatus(status?: string | null): AsyncRequestStatus {
  const value = (status || 'PROCESSING').trim().toUpperCase()
  if (value === 'SUCCESS' || value === 'FAILED') {
    return value
  }
  return 'PROCESSING'
}

function mapPage<TIn, TOut>(raw: PageResultRaw<TIn>, mapper: (item: TIn) => TOut): PagedResult<TOut> {
  const items = Array.isArray(raw?.items) ? raw.items : []
  return {
    items: items.map(mapper),
    total: Math.max(0, toNumber(raw?.total)),
    page: Math.max(1, toNumber(raw?.page) || 1),
    pageSize: Math.max(1, toNumber(raw?.pageSize) || 10),
  }
}

export function mapTradeOrderPreview(item: TradeOrderPreviewVO): TradeOrderPreview {
  return {
    appointmentId: toText(item.appointmentId),
    serviceId: toText(item.serviceId),
    merchantId: toText(item.merchantId),
    serviceName: item.serviceName?.trim() || '',
    coverUrl: item.coverUrl?.trim() || '',
    categoryId: toText(item.categoryId),
    price: toNumber(item.price),
    duration: toNumber(item.duration),
    supportHomeService: toBool(item.supportHomeService),
    appointmentDate: item.appointmentDate || '',
    startTime: item.startTime || '',
    endTime: item.endTime || '',
    totalAmount: toNumber(item.totalAmount),
    discountAmount: toNumber(item.discountAmount),
    payableAmount: toNumber(item.payableAmount),
  }
}

export function mapTradeOrderCreateResult(item: TradeOrderCreateVO): TradeOrderCreateResult {
  return {
    accepted: item.accepted === true,
    orderId: toText(item.orderId),
    orderNo: item.orderNo?.trim() || '',
    status: mapStatus(item.status),
    requestId: toText(item.requestId),
    requestStatus: mapAsyncRequestStatus(item.requestStatus),
    message: item.message?.trim() || '',
  }
}

export function mapTradeOrderListItem(item: TradeOrderListItemVO): TradeOrderListItem {
  return {
    orderId: toText(item.orderId),
    orderNo: item.orderNo?.trim() || '',
    merchantId: toText(item.merchantId),
    appointmentId: toText(item.appointmentId),
    payableAmount: toNumber(item.payableAmount),
    paidAmount: toNumber(item.paidAmount),
    status: mapStatus(item.status),
    payDeadline: item.payDeadline || '',
    createdAt: item.createdAt || '',
    updatedAt: item.updatedAt || '',
  }
}

export function mapTradeOrderDetail(item: TradeOrderDetailVO): TradeOrderDetail {
  return {
    ...mapTradeOrderListItem(item),
    userId: toText(item.userId),
    totalAmount: toNumber(item.totalAmount),
    discountAmount: toNumber(item.discountAmount),
    couponId: toText(item.couponId),
    userRemark: item.userRemark?.trim() || '',
    cancelledReason: item.cancelledReason?.trim() || '',
    cancelledBy: item.cancelledBy?.trim() || '',
    completedTime: item.completedTime || '',
    closedTime: item.closedTime || '',
    serviceId: toText(item.serviceId),
    serviceName: item.serviceName?.trim() || '',
    coverUrl: item.coverUrl?.trim() || '',
    categoryId: toText(item.categoryId),
    price: toNumber(item.price),
    duration: toNumber(item.duration),
    quantity: toNumber(item.quantity),
    supportHomeService: toBool(item.supportHomeService),
    appointmentDate: item.appointmentDate || '',
    startTime: item.startTime || '',
    endTime: item.endTime || '',
  }
}

export function mapMerchantTradeOrderItem(item: MerchantTradeOrderListItemVO): MerchantTradeOrderItem {
  return {
    orderId: toText(item.orderId),
    orderNo: item.orderNo?.trim() || '',
    userId: toText(item.userId),
    appointmentId: toText(item.appointmentId),
    payableAmount: toNumber(item.payableAmount),
    paidAmount: toNumber(item.paidAmount),
    status: mapStatus(item.status),
    appointmentDate: item.appointmentDate || '',
    startTime: item.startTime || '',
    endTime: item.endTime || '',
    createdAt: item.createdAt || '',
    updatedAt: item.updatedAt || '',
  }
}

export function mapPayResult(item: PayVO): PayResult {
  return {
    payNo: item.payNo?.trim() || '',
    payAmount: toNumber(item.payAmount),
    payChannel: item.payChannel?.trim() || 'MOCK',
    payStatus: item.payStatus?.trim() || '',
    mockPayUrl: item.mockPayUrl?.trim() || '',
  }
}

export function mapRefundResult(item: RefundVO): RefundResult {
  return {
    refundNo: item.refundNo?.trim() || '',
    refundAmount: toNumber(item.refundAmount),
    refundStatus: item.refundStatus?.trim() || '',
  }
}

// Trade service still uses the couponId field name, but the value passed from the UI is userCouponId.
export async function previewTradeOrder(payload: { appointmentId: string; couponId?: string }): Promise<TradeOrderPreview> {
  const response = await apiClient.post<ApiResponse<TradeOrderPreviewVO>>('/orders/preview', {
    appointmentId: Number(payload.appointmentId),
    couponId: payload.couponId ? Number(payload.couponId) : undefined,
  })
  return mapTradeOrderPreview(ensureSuccess(response.data, '订单预览失败，请稍后重试。', response.status))
}

// Trade service still uses the couponId field name, but the value passed from the UI is userCouponId.
export async function createTradeOrder(payload: { appointmentId: string; couponId?: string; userRemark?: string }): Promise<TradeOrderCreateResult> {
  const response = await apiClient.post<ApiResponse<TradeOrderCreateVO>>('/orders', {
    appointmentId: Number(payload.appointmentId),
    couponId: payload.couponId ? Number(payload.couponId) : undefined,
    userRemark: payload.userRemark?.trim() || '',
  })
  return mapTradeOrderCreateResult(ensureSuccess(response.data, '创建订单失败，请稍后重试。', response.status))
}

export async function getTradeOrderCreateRequest(requestId: string): Promise<TradeOrderCreateResult> {
  const response = await apiClient.get<ApiResponse<TradeOrderCreateVO>>(`/orders/create-requests/${requestId}`)
  return mapTradeOrderCreateResult(ensureSuccess(response.data, '查询建单结果失败，请稍后重试。', response.status))
}

export async function getMyTradeOrders(query: TradeOrderQuery = {}): Promise<PagedResult<TradeOrderListItem>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<TradeOrderListItemVO>>>('/orders/my', {
    params: query,
  })
  return mapPage(ensureSuccess(response.data, '加载我的订单失败，请稍后重试。', response.status), mapTradeOrderListItem)
}

export async function getTradeOrderDetail(orderId: string): Promise<TradeOrderDetail> {
  const response = await apiClient.get<ApiResponse<TradeOrderDetailVO>>(`/orders/${orderId}`)
  return mapTradeOrderDetail(ensureSuccess(response.data, '加载订单详情失败，请稍后重试。', response.status))
}

export async function payTradeOrder(orderId: string, payChannel = 'MOCK'): Promise<PayResult> {
  const response = await apiClient.post<ApiResponse<PayVO>>(`/orders/${orderId}/pay`, { payChannel })
  return mapPayResult(ensureSuccess(response.data, '创建支付单失败，请稍后重试。', response.status))
}

export async function mockPaymentCallback(payload: { payNo: string; success?: boolean; thirdPartyTradeNo?: string; notifyContent?: string; failReason?: string }): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>('/payments/callback/mock', {
    payNo: payload.payNo,
    success: payload.success ?? true,
    thirdPartyTradeNo: payload.thirdPartyTradeNo || `MOCK_${payload.payNo}`,
    notifyContent: payload.notifyContent || '前端模拟支付成功',
    failReason: payload.failReason || '',
  })
  ensureSuccess(response.data, '模拟支付回调失败，请稍后重试。', response.status)
}

export async function cancelTradeOrder(orderId: string, reason = ''): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/orders/${orderId}/cancel`, { reason })
  ensureSuccess(response.data, '取消订单失败，请稍后重试。', response.status)
}

export async function applyTradeRefund(orderId: string, reason: string): Promise<RefundResult> {
  const response = await apiClient.post<ApiResponse<RefundVO>>(`/orders/${orderId}/refund`, { reason })
  return mapRefundResult(ensureSuccess(response.data, '申请退款失败，请稍后重试。', response.status))
}

export async function getMerchantTradeOrders(query: MerchantTradeOrderQuery = {}): Promise<PagedResult<MerchantTradeOrderItem>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<MerchantTradeOrderListItemVO>>>('/merchant/orders', {
    params: query,
  })
  return mapPage(ensureSuccess(response.data, '加载商家订单失败，请稍后重试。', response.status), mapMerchantTradeOrderItem)
}

export async function confirmMerchantTradeOrder(orderId: string, remark = ''): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/merchant/orders/${orderId}/confirm`, { remark })
  ensureSuccess(response.data, '确认订单失败，请稍后重试。', response.status)
}

export async function serveMerchantTradeOrder(orderId: string, remark = ''): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/merchant/orders/${orderId}/serve`, { remark })
  ensureSuccess(response.data, '开始服务失败，请稍后重试。', response.status)
}

export async function completeMerchantTradeOrder(orderId: string, remark = ''): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/merchant/orders/${orderId}/complete`, { remark })
  ensureSuccess(response.data, '完成订单失败，请稍后重试。', response.status)
}

export async function getAdminTradeOrders(query: AdminTradeOrderQuery = {}): Promise<PagedResult<TradeOrderDetail>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<TradeOrderDetailVO>>>('/admin/orders', {
    params: query,
  })
  return mapPage(ensureSuccess(response.data, '加载管理端订单失败，请稍后重试。', response.status), mapTradeOrderDetail)
}

export async function cancelAdminTradeOrder(orderId: string, reason = ''): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/admin/orders/${orderId}/cancel`, { reason })
  ensureSuccess(response.data, '管理员取消订单失败，请稍后重试。', response.status)
}

export async function approveAdminTradeRefund(orderId: string, remark = ''): Promise<RefundResult> {
  const response = await apiClient.post<ApiResponse<RefundVO>>(`/admin/orders/${orderId}/refund/approve`, { remark })
  return mapRefundResult(ensureSuccess(response.data, '审核退款失败，请稍后重试。', response.status))
}
