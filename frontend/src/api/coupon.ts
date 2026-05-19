import { apiClient } from './client'
import { ApiRequestError } from './errors'

import type {
  AvailableCouponTemplate,
  AsyncRequestStatus,
  CouponClaimResult,
  CouponIssueMode,
  CouponTemplateCreateInput,
  CouponTemplateListItem,
  CouponTemplateQuery,
  CouponTemplateStatus,
  CouponType,
  CouponValidType,
  MerchantPlatformCouponPreference,
  PagedResult,
  UserCouponDisplayStatus,
  UserCouponListItem,
  UserCouponQuery,
  UserCouponStatus,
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

interface UserCouponListItemVO {
  userCouponId?: number | string | null
  templateId?: number | string | null
  merchantId?: number | string | null
  title?: string | null
  couponType?: number | string | null
  thresholdAmount?: number | string | null
  discountAmount?: number | string | null
  discountRate?: number | string | null
  validStartTime?: string | null
  validEndTime?: string | null
  status?: number | string | null
  displayStatus?: number | string | null
  orderNo?: string | null
  lockedAt?: string | null
  usedAt?: string | null
  expiredAt?: string | null
  source?: string | null
  createdAt?: string | null
}

interface CouponTemplateListItemVO {
  id?: number | string | null
  merchantId?: number | string | null
  title?: string | null
  couponType?: number | string | null
  thresholdAmount?: number | string | null
  discountAmount?: number | string | null
  discountRate?: number | string | null
  totalStock?: number | string | null
  issuedStock?: number | string | null
  usedStock?: number | string | null
  remainingStock?: number | string | null
  receiveLimitPerUser?: number | string | null
  validType?: number | string | null
  startTime?: string | null
  endTime?: string | null
  validDays?: number | string | null
  issueStartTime?: string | null
  issueEndTime?: string | null
  status?: number | string | null
  createdAt?: string | null
  updatedAt?: string | null
  issueMode?: string | null
}

interface AvailableCouponTemplateVO {
  templateId?: number | string | null
  merchantId?: number | string | null
  title?: string | null
  couponType?: number | string | null
  thresholdAmount?: number | string | null
  discountAmount?: number | string | null
  discountRate?: number | string | null
  totalStock?: number | string | null
  remainingStock?: number | string | null
  receiveLimitPerUser?: number | string | null
  issueMode?: string | null
  validType?: number | string | null
  startTime?: string | null
  endTime?: string | null
  validDays?: number | string | null
  issueStartTime?: string | null
  issueEndTime?: string | null
  isClaimed?: boolean | null
}

interface CouponClaimResultVO {
  accepted?: boolean | null
  requestId?: string | null
  requestStatus?: string | null
  message?: string | null
  userCouponId?: number | string | null
}

interface MerchantPlatformCouponPreferenceVO {
  allowPlatformCoupons?: boolean | null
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

function toBoolean(value: boolean | null | undefined): boolean {
  return value === true
}

function toNumber(value: number | string | null | undefined): number {
  if (typeof value === 'number') {
    return Number.isFinite(value) ? value : 0
  }

  if (typeof value === 'string' && value.trim()) {
    const parsed = Number(value)
    return Number.isNaN(parsed) ? 0 : parsed
  }

  return 0
}

function toOptionalNumber(value: number | null | undefined): number | undefined {
  if (value === null || value === undefined || Number.isNaN(value)) {
    return undefined
  }

  return value
}

function mapCouponType(value: number | string | null | undefined): CouponType {
  const parsed = toNumber(value)
  if (parsed === 2 || parsed === 3) {
    return parsed
  }
  return 1
}

function mapValidType(value: number | string | null | undefined): CouponValidType {
  return toNumber(value) === 3 ? 3 : 1
}

function mapTemplateStatus(value: number | string | null | undefined): CouponTemplateStatus {
  const parsed = toNumber(value)
  if (parsed === 1 || parsed === 2 || parsed === 3) {
    return parsed
  }
  return 0
}

function mapUserCouponStatus(value: number | string | null | undefined): UserCouponStatus {
  const parsed = toNumber(value)
  if (parsed === 1 || parsed === 2 || parsed === 3) {
    return parsed
  }
  return 0
}

function mapDisplayStatus(value: number | string | null | undefined): UserCouponDisplayStatus {
  const parsed = toNumber(value)
  if (parsed === 1 || parsed === 2) {
    return parsed
  }
  return 0
}

function mapIssueMode(value?: string | null): CouponIssueMode {
  return value?.trim().toUpperCase() === 'SECKILL' ? 'SECKILL' : 'NORMAL'
}

function mapAsyncRequestStatus(value?: string | null): AsyncRequestStatus {
  const status = value?.trim().toUpperCase()
  if (status === 'SUCCESS' || status === 'FAILED') {
    return status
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

function mapUserCoupon(item: UserCouponListItemVO): UserCouponListItem {
  return {
    userCouponId: toText(item.userCouponId),
    templateId: toText(item.templateId),
    merchantId: toText(item.merchantId),
    title: item.title?.trim() || '',
    couponType: mapCouponType(item.couponType),
    thresholdAmount: toNumber(item.thresholdAmount),
    discountAmount: toNumber(item.discountAmount),
    discountRate: toNumber(item.discountRate),
    validStartTime: item.validStartTime || '',
    validEndTime: item.validEndTime || '',
    status: mapUserCouponStatus(item.status),
    displayStatus: mapDisplayStatus(item.displayStatus),
    orderNo: item.orderNo?.trim() || '',
    lockedAt: item.lockedAt || '',
    usedAt: item.usedAt || '',
    expiredAt: item.expiredAt || '',
    source: item.source?.trim() || '',
    createdAt: item.createdAt || '',
  }
}

function mapCouponTemplate(item: CouponTemplateListItemVO): CouponTemplateListItem {
  return {
    id: toText(item.id),
    merchantId: toText(item.merchantId),
    title: item.title?.trim() || '',
    couponType: mapCouponType(item.couponType),
    thresholdAmount: toNumber(item.thresholdAmount),
    discountAmount: toNumber(item.discountAmount),
    discountRate: toNumber(item.discountRate),
    totalStock: toNumber(item.totalStock),
    issuedStock: toNumber(item.issuedStock),
    usedStock: toNumber(item.usedStock),
    remainingStock: toNumber(item.remainingStock),
    receiveLimitPerUser: toNumber(item.receiveLimitPerUser),
    issueMode: mapIssueMode(item.issueMode),
    validType: mapValidType(item.validType),
    startTime: item.startTime || '',
    endTime: item.endTime || '',
    validDays: toNumber(item.validDays),
    issueStartTime: item.issueStartTime || '',
    issueEndTime: item.issueEndTime || '',
    status: mapTemplateStatus(item.status),
    createdAt: item.createdAt || '',
    updatedAt: item.updatedAt || '',
  }
}

function mapAvailableCouponTemplate(item: AvailableCouponTemplateVO): AvailableCouponTemplate {
  return {
    templateId: toText(item.templateId),
    merchantId: toText(item.merchantId),
    title: item.title?.trim() || '',
    couponType: mapCouponType(item.couponType),
    thresholdAmount: toNumber(item.thresholdAmount),
    discountAmount: toNumber(item.discountAmount),
    discountRate: toNumber(item.discountRate),
    totalStock: toNumber(item.totalStock),
    remainingStock: toNumber(item.remainingStock),
    receiveLimitPerUser: toNumber(item.receiveLimitPerUser),
    issueMode: mapIssueMode(item.issueMode),
    validType: mapValidType(item.validType),
    startTime: item.startTime || '',
    endTime: item.endTime || '',
    validDays: toNumber(item.validDays),
    issueStartTime: item.issueStartTime || '',
    issueEndTime: item.issueEndTime || '',
    isClaimed: toBoolean(item.isClaimed),
  }
}

function mapCouponClaimResult(item: CouponClaimResultVO): CouponClaimResult {
  return {
    accepted: item.accepted === true,
    requestId: toText(item.requestId),
    requestStatus: mapAsyncRequestStatus(item.requestStatus),
    message: item.message?.trim() || '',
    userCouponId: toText(item.userCouponId),
  }
}

function mapMerchantPlatformCouponPreference(
  item?: MerchantPlatformCouponPreferenceVO | null,
): MerchantPlatformCouponPreference {
  return {
    allowPlatformCoupons: item?.allowPlatformCoupons !== false,
  }
}

function normalizeDateTimeInput(value?: string) {
  const trimmed = value?.trim()
  if (!trimmed) {
    return undefined
  }

  return trimmed.length === 16 ? `${trimmed}:00` : trimmed
}

function resolvePositiveId(value: string, label: string) {
  const parsed = Number(value)
  if (!Number.isFinite(parsed) || parsed <= 0) {
    throw new ApiRequestError(`${label}不合法，请刷新后重试。`, {
      status: 400,
      code: 400,
    })
  }

  return parsed
}

function resolveTemplateId(templateId: string) {
  return resolvePositiveId(templateId, '优惠券模板ID')
}

function resolveMerchantId(merchantId: string) {
  return resolvePositiveId(merchantId, '商家ID')
}

export async function getAvailableMerchantCoupons(merchantId: string): Promise<AvailableCouponTemplate[]> {
  const response = await apiClient.get<ApiResponse<AvailableCouponTemplateVO[]>>('/coupons/templates/available', {
    params: {
      merchantId: resolveMerchantId(merchantId),
    },
  })

  const data = ensureSuccess(response.data, '加载店铺优惠券失败，请稍后重试。', response.status)
  return Array.isArray(data) ? data.map(mapAvailableCouponTemplate) : []
}

export async function getMyCoupons(query: UserCouponQuery = {}): Promise<PagedResult<UserCouponListItem>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<UserCouponListItemVO>>>('/coupons/my-coupons', {
    params: {
      status: query.status,
      merchantId: query.merchantId,
      pageNum: query.pageNum,
      pageSize: query.pageSize,
    },
  })

  return mapPage(ensureSuccess(response.data, '加载我的优惠券失败，请稍后重试。', response.status), mapUserCoupon)
}

export async function getMerchantCouponTemplates(
  query: CouponTemplateQuery = {},
): Promise<PagedResult<CouponTemplateListItem>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<CouponTemplateListItemVO>>>(
    '/merchant/coupons/templates',
    {
      params: {
        title: query.title?.trim() || undefined,
        status: query.status === '' ? undefined : query.status,
        pageNum: query.pageNum,
        pageSize: query.pageSize,
      },
    },
  )

  return mapPage(
    ensureSuccess(response.data, '加载商家优惠券模板失败，请稍后重试。', response.status),
    mapCouponTemplate,
  )
}

export async function getAdminCouponTemplates(
  query: CouponTemplateQuery = {},
): Promise<PagedResult<CouponTemplateListItem>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<CouponTemplateListItemVO>>>(
    '/admin/coupons/templates',
    {
      params: {
        merchantId: query.merchantId,
        title: query.title?.trim() || undefined,
        status: query.status === '' ? undefined : query.status,
        pageNum: query.pageNum,
        pageSize: query.pageSize,
      },
    },
  )

  return mapPage(
    ensureSuccess(response.data, '加载平台优惠券模板失败，请稍后重试。', response.status),
    mapCouponTemplate,
  )
}

export async function createMerchantCouponTemplate(payload: CouponTemplateCreateInput): Promise<string> {
  const response = await apiClient.post<ApiResponse<number | string>>('/merchant/coupons/templates', {
    title: payload.title.trim(),
    couponType: payload.couponType,
    thresholdAmount: toOptionalNumber(payload.thresholdAmount),
    discountAmount: toOptionalNumber(payload.discountAmount),
    discountRate: toOptionalNumber(payload.discountRate),
    totalStock: payload.totalStock,
    receiveLimitPerUser: toOptionalNumber(payload.receiveLimitPerUser),
    issueMode: payload.issueMode,
    validType: payload.validType,
    startTime: normalizeDateTimeInput(payload.startTime),
    endTime: normalizeDateTimeInput(payload.endTime),
    validDays: toOptionalNumber(payload.validDays),
    issueStartTime: normalizeDateTimeInput(payload.issueStartTime),
    issueEndTime: normalizeDateTimeInput(payload.issueEndTime),
  })

  return toText(ensureSuccess(response.data, '创建优惠券模板失败，请稍后重试。', response.status))
}

export async function createAdminCouponTemplate(payload: CouponTemplateCreateInput): Promise<string> {
  const response = await apiClient.post<ApiResponse<number | string>>('/admin/coupons/templates', {
    merchantId: 0,
    title: payload.title.trim(),
    couponType: payload.couponType,
    thresholdAmount: toOptionalNumber(payload.thresholdAmount),
    discountAmount: toOptionalNumber(payload.discountAmount),
    discountRate: toOptionalNumber(payload.discountRate),
    totalStock: payload.totalStock,
    receiveLimitPerUser: toOptionalNumber(payload.receiveLimitPerUser),
    issueMode: payload.issueMode,
    validType: payload.validType,
    startTime: normalizeDateTimeInput(payload.startTime),
    endTime: normalizeDateTimeInput(payload.endTime),
    validDays: toOptionalNumber(payload.validDays),
    issueStartTime: normalizeDateTimeInput(payload.issueStartTime),
    issueEndTime: normalizeDateTimeInput(payload.issueEndTime),
  })

  return toText(ensureSuccess(response.data, '创建平台优惠券模板失败，请稍后重试。', response.status))
}

export async function claimCoupon(templateId: string): Promise<CouponClaimResult> {
  const resolvedTemplateId = resolveTemplateId(templateId)
  const response = await apiClient.post<ApiResponse<CouponClaimResultVO>>('/coupons/claim', {
    templateId: resolvedTemplateId,
  })
  return mapCouponClaimResult(ensureSuccess(response.data, '领取优惠券失败，请稍后重试。', response.status))
}

export async function pollCouponClaimRequest(requestId: string): Promise<CouponClaimResult> {
  const response = await apiClient.get<ApiResponse<CouponClaimResultVO>>(`/coupons/claim-requests/${requestId}`)
  return mapCouponClaimResult(ensureSuccess(response.data, '查询领券结果失败，请稍后重试。', response.status))
}

export async function publishMerchantCouponTemplate(templateId: string): Promise<void> {
  const resolvedTemplateId = resolveTemplateId(templateId)
  const response = await apiClient.put<ApiResponse<null>>(`/merchant/coupons/templates/${resolvedTemplateId}/publish`)
  ensureSuccess(response.data, '发布优惠券模板失败，请稍后重试。', response.status)
}

export async function pauseMerchantCouponTemplate(templateId: string): Promise<void> {
  const resolvedTemplateId = resolveTemplateId(templateId)
  const response = await apiClient.put<ApiResponse<null>>(`/merchant/coupons/templates/${resolvedTemplateId}/pause`)
  ensureSuccess(response.data, '暂停优惠券模板失败，请稍后重试。', response.status)
}

export async function publishAdminCouponTemplate(templateId: string): Promise<void> {
  const resolvedTemplateId = resolveTemplateId(templateId)
  const response = await apiClient.put<ApiResponse<null>>(`/admin/coupons/templates/${resolvedTemplateId}/publish`)
  ensureSuccess(response.data, '发布平台优惠券模板失败，请稍后重试。', response.status)
}

export async function pauseAdminCouponTemplate(templateId: string): Promise<void> {
  const resolvedTemplateId = resolveTemplateId(templateId)
  const response = await apiClient.put<ApiResponse<null>>(`/admin/coupons/templates/${resolvedTemplateId}/pause`)
  ensureSuccess(response.data, '暂停平台优惠券模板失败，请稍后重试。', response.status)
}

export async function getMerchantPlatformCouponPreference(): Promise<MerchantPlatformCouponPreference> {
  const response = await apiClient.get<ApiResponse<MerchantPlatformCouponPreferenceVO>>(
    '/merchant/platform-coupon-preference',
  )
  return mapMerchantPlatformCouponPreference(
    ensureSuccess(response.data, '加载平台券开关失败，请稍后重试。', response.status),
  )
}

export async function updateMerchantPlatformCouponPreference(
  allowPlatformCoupons: boolean,
): Promise<MerchantPlatformCouponPreference> {
  const response = await apiClient.put<ApiResponse<MerchantPlatformCouponPreferenceVO>>(
    '/merchant/platform-coupon-preference',
    {
      allowPlatformCoupons,
    },
  )
  return mapMerchantPlatformCouponPreference(
    ensureSuccess(response.data, '更新平台券开关失败，请稍后重试。', response.status),
  )
}
