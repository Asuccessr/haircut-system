import { apiClient } from './client'
import { ApiRequestError } from './errors'

import type {
  AppointmentDetail,
  AppointmentListItem,
  AppointmentSlot,
  AppointmentStatus,
  AvailableSlot,
  BookingDraft,
  MerchantAppointmentItem,
  PagedResult,
  ScheduleException,
  ScheduleRule,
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

interface AppointmentSlotVO {
  startTime?: string | null
  endTime?: string | null
  available?: boolean | null
}

interface AppointmentDetailVO {
  appointmentId?: number | string | null
  appointmentNo?: string | null
  userId?: number | string | null
  merchantId?: number | string | null
  serviceId?: number | string | null
  appointmentDate?: string | null
  startTime?: string | null
  endTime?: string | null
  duration?: number | string | null
  isHomeService?: number | boolean | string | null
  addressId?: number | string | null
  addressSnapshot?: string | null
  contactName?: string | null
  contactPhone?: string | null
  userRemark?: string | null
  merchantRemark?: string | null
  status?: string | null
  source?: string | null
  cancelledBy?: string | null
  cancelledReason?: string | null
  createdAt?: string | null
  updatedAt?: string | null
}

interface AppointmentListItemVO {
  appointmentId?: number | string | null
  appointmentNo?: string | null
  merchantId?: number | string | null
  serviceId?: number | string | null
  tradeOrderId?: number | string | null
  tradeOrderNo?: string | null
  tradeOrderStatus?: string | null
  startTime?: string | null
  endTime?: string | null
  duration?: number | string | null
  isHomeService?: number | boolean | string | null
  status?: string | null
  userRemark?: string | null
  merchantRemark?: string | null
  createdAt?: string | null
  updatedAt?: string | null
}

interface MerchantAppointmentListItemVO extends AppointmentListItemVO {
  userId?: number | string | null
  contactName?: string | null
  contactPhone?: string | null
}

interface ScheduleRuleVO {
  id?: number | string | null
  merchantId?: number | string | null
  weekday?: number | string | null
  startTime?: string | null
  endTime?: string | null
  unitMinutes?: number | string | null
  status?: number | string | null
  createdAt?: string | null
  updatedAt?: string | null
}

interface ScheduleExceptionVO {
  id?: number | string | null
  merchantId?: number | string | null
  scheduleDate?: string | null
  exceptionType?: string | null
  startTime?: string | null
  endTime?: string | null
  remark?: string | null
  status?: number | string | null
  createdAt?: string | null
  updatedAt?: string | null
}

export interface AppointmentQuery {
  pageNum?: number
  pageSize?: number
  status?: string
  serviceId?: string
  startDate?: string
  endDate?: string
}

export interface MerchantAppointmentQuery extends AppointmentQuery {
  userId?: string
}

export interface AdminAppointmentQuery extends MerchantAppointmentQuery {
  merchantId?: string
}

export interface ScheduleRulePayload {
  weekday: number
  startTime: string
  endTime: string
  unitMinutes: number
  status?: number
}

export interface ScheduleExceptionPayload {
  scheduleDate: string
  exceptionType: string
  startTime?: string
  endTime?: string
  remark?: string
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

function toNumber(value: number | string | null | undefined): number {
  if (typeof value === 'number') return Number.isFinite(value) ? value : 0
  if (typeof value === 'string' && value.trim()) {
    const parsed = Number(value)
    return Number.isNaN(parsed) ? 0 : parsed
  }
  return 0
}

function toText(value: number | string | null | undefined): string {
  if (value === null || value === undefined) return ''
  return String(value)
}

function toBool(value: number | boolean | string | null | undefined): boolean {
  if (typeof value === 'boolean') return value
  if (typeof value === 'number') return value === 1
  return value === '1' || value === 'true'
}

function normalizeTime(value: string): string {
  if (!value) return ''
  if (/^\d{2}:\d{2}$/.test(value)) return `${value}:00`
  return value
}

function timeLabel(value: string): string {
  if (!value) return ''
  const timePart = value.includes('T') ? (value.split('T')[1] ?? '') : value
  return timePart.slice(0, 5)
}

function datePart(value: string): string {
  if (!value) return ''
  return value.includes('T') ? (value.split('T')[0] ?? '') : value.slice(0, 10)
}

function mapStatus(status?: string | null): AppointmentStatus {
  const value = (status || 'PENDING_CONFIRM').trim()
  if (
    value === 'PENDING_CONFIRM' ||
    value === 'CONFIRMED' ||
    value === 'REJECTED' ||
    value === 'CANCELLED' ||
    value === 'COMPLETED' ||
    value === 'NO_SHOW'
  ) {
    return value
  }
  return 'PENDING_CONFIRM'
}

function mapTradeOrderStatus(status?: string | null): TradeOrderStatus | undefined {
  const value = status?.trim()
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
  return undefined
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

export function mapAppointmentSlot(item: AppointmentSlotVO): AppointmentSlot {
  return {
    startTime: item.startTime || '',
    endTime: item.endTime || '',
    available: item.available !== false,
  }
}

function mapAvailableSlot(item: AppointmentSlotVO): AvailableSlot {
  const startTime = item.startTime || ''
  return {
    date: datePart(startTime),
    label: timeLabel(startTime),
    available: item.available !== false,
    startTime,
    endTime: item.endTime || '',
  }
}

export function mapAppointmentDetail(item: AppointmentDetailVO): AppointmentDetail {
  return {
    appointmentId: toText(item.appointmentId),
    appointmentNo: item.appointmentNo?.trim() || '',
    userId: toText(item.userId),
    merchantId: toText(item.merchantId),
    serviceId: toText(item.serviceId),
    appointmentDate: item.appointmentDate || datePart(item.startTime || ''),
    startTime: item.startTime || '',
    endTime: item.endTime || '',
    duration: toNumber(item.duration),
    isHomeService: toBool(item.isHomeService),
    addressId: item.addressId === null || item.addressId === undefined ? undefined : toText(item.addressId),
    addressSnapshot: item.addressSnapshot?.trim() || '',
    contactName: item.contactName?.trim() || '',
    contactPhone: item.contactPhone?.trim() || '',
    userRemark: item.userRemark?.trim() || '',
    merchantRemark: item.merchantRemark?.trim() || '',
    status: mapStatus(item.status),
    source: item.source?.trim() || '',
    cancelledBy: item.cancelledBy?.trim() || '',
    cancelledReason: item.cancelledReason?.trim() || '',
    createdAt: item.createdAt || '',
    updatedAt: item.updatedAt || '',
  }
}

export function mapAppointmentListItem(item: AppointmentListItemVO): AppointmentListItem {
  const appointmentId = toText(item.appointmentId)
  return {
    id: appointmentId,
    appointmentId,
    appointmentNo: item.appointmentNo?.trim() || '',
    merchantId: toText(item.merchantId),
    serviceId: toText(item.serviceId),
    tradeOrderId: item.tradeOrderId === null || item.tradeOrderId === undefined ? undefined : toText(item.tradeOrderId),
    tradeOrderNo: item.tradeOrderNo?.trim() || undefined,
    tradeOrderStatus: mapTradeOrderStatus(item.tradeOrderStatus),
    startTime: item.startTime || '',
    endTime: item.endTime || '',
    duration: toNumber(item.duration),
    isHomeService: toBool(item.isHomeService),
    status: mapStatus(item.status),
    userRemark: item.userRemark?.trim() || '',
    merchantRemark: item.merchantRemark?.trim() || '',
    createdAt: item.createdAt || '',
    updatedAt: item.updatedAt || '',
  }
}

export function mapMerchantAppointmentItem(item: MerchantAppointmentListItemVO): MerchantAppointmentItem {
  return {
    ...mapAppointmentListItem(item),
    userId: toText(item.userId),
    contactName: item.contactName?.trim() || '',
    contactPhone: item.contactPhone?.trim() || '',
  }
}

export function mapScheduleRule(item: ScheduleRuleVO): ScheduleRule {
  return {
    id: toText(item.id),
    merchantId: toText(item.merchantId),
    weekday: toNumber(item.weekday),
    startTime: item.startTime || '',
    endTime: item.endTime || '',
    unitMinutes: toNumber(item.unitMinutes),
    status: toNumber(item.status),
    createdAt: item.createdAt || '',
    updatedAt: item.updatedAt || '',
  }
}

export function mapScheduleException(item: ScheduleExceptionVO): ScheduleException {
  return {
    id: toText(item.id),
    merchantId: toText(item.merchantId),
    scheduleDate: item.scheduleDate || '',
    exceptionType: item.exceptionType?.trim() || 'CLOSED',
    startTime: item.startTime || '',
    endTime: item.endTime || '',
    remark: item.remark?.trim() || '',
    status: toNumber(item.status),
    createdAt: item.createdAt || '',
    updatedAt: item.updatedAt || '',
  }
}

export function toAppointmentCreatePayload(draft: BookingDraft) {
  return {
    serviceId: Number(draft.serviceId),
    appointmentDate: draft.date,
    startTime: normalizeTime(draft.time),
    isHomeService: draft.deliveryMode === 'home' ? 1 : 0,
    addressSnapshot: draft.deliveryMode === 'home' ? draft.address.trim() : '',
    contactName: draft.contactName?.trim() || '',
    contactPhone: draft.contactPhone?.trim() || '',
    userRemark: draft.note?.trim() || '',
  }
}

export async function getAvailableSlots(serviceId: string, appointmentDate: string): Promise<AvailableSlot[]> {
  const response = await apiClient.get<ApiResponse<AppointmentSlotVO[]>>('/appointments/slots', {
    params: {
      serviceId: Number(serviceId),
      appointmentDate,
    },
  })
  const data = ensureSuccess(response.data, '加载可预约时段失败，请稍后重试。', response.status)
  return (Array.isArray(data) ? data : []).map(mapAvailableSlot).filter((slot) => slot.label)
}

export async function createAppointment(payload: BookingDraft): Promise<AppointmentDetail> {
  const response = await apiClient.post<ApiResponse<AppointmentDetailVO>>('/appointments', toAppointmentCreatePayload(payload))
  return mapAppointmentDetail(ensureSuccess(response.data, '提交预约失败，请稍后重试。', response.status))
}

export async function getMyAppointments(query: AppointmentQuery = {}): Promise<PagedResult<AppointmentListItem>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<AppointmentListItemVO>>>('/appointments/my', {
    params: query,
  })
  return mapPage(ensureSuccess(response.data, '加载我的预约失败，请稍后重试。', response.status), mapAppointmentListItem)
}

export async function getAppointmentDetail(appointmentId: string): Promise<AppointmentDetail> {
  const response = await apiClient.get<ApiResponse<AppointmentDetailVO>>(`/appointments/${appointmentId}`)
  return mapAppointmentDetail(ensureSuccess(response.data, '加载预约详情失败，请稍后重试。', response.status))
}

export async function cancelAppointment(appointmentId: string, reason = ''): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/appointments/${appointmentId}/cancel`, { reason })
  ensureSuccess(response.data, '取消预约失败，请稍后重试。', response.status)
}

export async function rescheduleAppointment(appointmentId: string, payload: { appointmentDate: string; startTime: string; reason?: string }): Promise<AppointmentDetail> {
  const response = await apiClient.post<ApiResponse<AppointmentDetailVO>>(`/appointments/${appointmentId}/reschedule`, {
    appointmentDate: payload.appointmentDate,
    startTime: normalizeTime(payload.startTime),
    reason: payload.reason?.trim() || '',
  })
  return mapAppointmentDetail(ensureSuccess(response.data, '改期预约失败，请稍后重试。', response.status))
}

export async function getMerchantAppointments(query: MerchantAppointmentQuery = {}): Promise<PagedResult<MerchantAppointmentItem>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<MerchantAppointmentListItemVO>>>('/merchant/appointments', {
    params: query,
  })
  return mapPage(ensureSuccess(response.data, '加载商家预约失败，请稍后重试。', response.status), mapMerchantAppointmentItem)
}

export async function confirmMerchantAppointment(appointmentId: string): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/merchant/appointments/${appointmentId}/confirm`)
  ensureSuccess(response.data, '确认预约失败，请稍后重试。', response.status)
}

export async function rejectMerchantAppointment(appointmentId: string, remark = ''): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/merchant/appointments/${appointmentId}/reject`, { remark })
  ensureSuccess(response.data, '拒绝预约失败，请稍后重试。', response.status)
}

export async function completeMerchantAppointment(appointmentId: string): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/merchant/appointments/${appointmentId}/complete`)
  ensureSuccess(response.data, '完成预约失败，请稍后重试。', response.status)
}

export async function noShowMerchantAppointment(appointmentId: string): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/merchant/appointments/${appointmentId}/no-show`)
  ensureSuccess(response.data, '标记爽约失败，请稍后重试。', response.status)
}

export async function getScheduleRules(): Promise<ScheduleRule[]> {
  const response = await apiClient.get<ApiResponse<ScheduleRuleVO[]>>('/merchant/schedules/rules')
  const data = ensureSuccess(response.data, '加载排班规则失败，请稍后重试。', response.status)
  return (Array.isArray(data) ? data : []).map(mapScheduleRule)
}

export async function createScheduleRule(payload: ScheduleRulePayload): Promise<ScheduleRule> {
  const response = await apiClient.post<ApiResponse<ScheduleRuleVO>>('/merchant/schedules/rules', {
    ...payload,
    startTime: normalizeTime(payload.startTime),
    endTime: normalizeTime(payload.endTime),
    status: payload.status ?? 1,
  })
  return mapScheduleRule(ensureSuccess(response.data, '新增排班规则失败，请稍后重试。', response.status))
}

export async function updateScheduleRule(ruleId: string, payload: ScheduleRulePayload): Promise<ScheduleRule> {
  const response = await apiClient.put<ApiResponse<ScheduleRuleVO>>(`/merchant/schedules/rules/${ruleId}`, {
    ...payload,
    startTime: normalizeTime(payload.startTime),
    endTime: normalizeTime(payload.endTime),
    status: payload.status ?? 1,
  })
  return mapScheduleRule(ensureSuccess(response.data, '更新排班规则失败，请稍后重试。', response.status))
}

export async function deleteScheduleRule(ruleId: string): Promise<void> {
  const response = await apiClient.delete<ApiResponse<null>>(`/merchant/schedules/rules/${ruleId}`)
  ensureSuccess(response.data, '删除排班规则失败，请稍后重试。', response.status)
}

export async function getScheduleExceptions(query: { startDate?: string; endDate?: string } = {}): Promise<ScheduleException[]> {
  const response = await apiClient.get<ApiResponse<ScheduleExceptionVO[]>>('/merchant/schedules/exceptions', {
    params: query,
  })
  const data = ensureSuccess(response.data, '加载特殊排班失败，请稍后重试。', response.status)
  return (Array.isArray(data) ? data : []).map(mapScheduleException)
}

export async function createScheduleException(payload: ScheduleExceptionPayload): Promise<ScheduleException> {
  const response = await apiClient.post<ApiResponse<ScheduleExceptionVO>>('/merchant/schedules/exceptions', {
    ...payload,
    startTime: payload.startTime ? normalizeTime(payload.startTime) : undefined,
    endTime: payload.endTime ? normalizeTime(payload.endTime) : undefined,
  })
  return mapScheduleException(ensureSuccess(response.data, '新增特殊排班失败，请稍后重试。', response.status))
}

export async function getAdminAppointments(query: AdminAppointmentQuery = {}): Promise<PagedResult<AppointmentDetail>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<AppointmentDetailVO>>>('/admin/appointments', {
    params: query,
  })
  return mapPage(ensureSuccess(response.data, '加载管理端预约失败，请稍后重试。', response.status), mapAppointmentDetail)
}

export async function cancelAdminAppointment(appointmentId: string, reason = ''): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/admin/appointments/${appointmentId}/cancel`, { reason })
  ensureSuccess(response.data, '管理员取消预约失败，请稍后重试。', response.status)
}
