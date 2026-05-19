import { apiClient } from './client'
import { ApiRequestError } from './errors'

import type {
  AdminReviewQuery,
  MerchantReviewQuery,
  PagedResult,
  ReviewCreatePayload,
  ReviewItem,
  ReviewQuery,
  ReviewReply,
  ReviewStat,
  ReviewSummary,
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

interface ReviewReplyVO {
  replyId?: number | string | null
  merchantId?: number | string | null
  content?: string | null
  createdAt?: string | null
  updatedAt?: string | null
}

interface ReviewItemVO {
  reviewId?: number | string | null
  orderId?: number | string | null
  userId?: number | string | null
  merchantId?: number | string | null
  serviceId?: number | string | null
  serviceName?: string | null
  coverUrl?: string | null
  overallScore?: number | string | null
  serviceScore?: number | string | null
  attitudeScore?: number | string | null
  environmentScore?: number | string | null
  onTimeScore?: number | string | null
  content?: string | null
  hasMedia?: number | boolean | string | null
  anonymousFlag?: number | boolean | string | null
  status?: string | null
  nickname?: string | null
  avatar?: string | null
  mediaUrls?: string[] | null
  reply?: ReviewReplyVO | null
  createdAt?: string | null
  updatedAt?: string | null
}

interface ReviewStatVO {
  serviceId?: number | string | null
  merchantId?: number | string | null
  reviewCount?: number | string | null
  avgScore?: number | string | null
  score1Count?: number | string | null
  score2Count?: number | string | null
  score3Count?: number | string | null
  score4Count?: number | string | null
  score5Count?: number | string | null
  mediaReviewCount?: number | string | null
  updatedAt?: string | null
}

interface ReviewCreateVO {
  reviewId?: number | string | null
}

export interface ReviewCreateResult {
  reviewId: string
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

function cleanParams<T extends Record<string, unknown>>(params: T): Partial<T> {
  return Object.fromEntries(
    Object.entries(params).filter(([, value]) => value !== undefined && value !== null && value !== ''),
  ) as Partial<T>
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

function mapReply(item?: ReviewReplyVO | null): ReviewReply | null {
  if (!item) return null
  return {
    replyId: toText(item.replyId),
    merchantId: toText(item.merchantId),
    content: item.content?.trim() || '',
    createdAt: item.createdAt || '',
    updatedAt: item.updatedAt || '',
  }
}

export function mapReviewItem(item: ReviewItemVO): ReviewItem {
  const anonymous = toBool(item.anonymousFlag)
  return {
    reviewId: toText(item.reviewId),
    orderId: toText(item.orderId),
    userId: toText(item.userId),
    merchantId: toText(item.merchantId),
    serviceId: toText(item.serviceId),
    serviceName: item.serviceName?.trim() || '',
    coverUrl: item.coverUrl?.trim() || '',
    overallScore: toNumber(item.overallScore),
    serviceScore: item.serviceScore == null ? undefined : toNumber(item.serviceScore),
    attitudeScore: item.attitudeScore == null ? undefined : toNumber(item.attitudeScore),
    environmentScore: item.environmentScore == null ? undefined : toNumber(item.environmentScore),
    onTimeScore: item.onTimeScore == null ? undefined : toNumber(item.onTimeScore),
    content: item.content?.trim() || '',
    hasMedia: toBool(item.hasMedia),
    anonymousFlag: anonymous,
    status: item.status?.trim() || 'VISIBLE',
    nickname: anonymous ? '匿名用户' : item.nickname?.trim() || '用户',
    avatar: item.avatar?.trim() || '',
    mediaUrls: Array.isArray(item.mediaUrls) ? item.mediaUrls.filter(Boolean) : [],
    reply: mapReply(item.reply),
    createdAt: item.createdAt || '',
    updatedAt: item.updatedAt || '',
  }
}

export function mapReviewSummary(item: ReviewItemVO): ReviewSummary {
  const review = mapReviewItem(item)
  return {
    id: review.reviewId,
    serviceId: review.serviceId,
    userName: review.nickname,
    rating: review.overallScore,
    title: review.serviceName || '用户评价',
    content: review.content || '用户暂未填写文字评价',
    createdAt: review.createdAt,
    avatar: review.avatar,
    mediaUrls: review.mediaUrls,
    replyContent: review.reply?.content || '',
  }
}

export function mapReviewStat(item: ReviewStatVO | null | undefined): ReviewStat {
  return {
    serviceId: toText(item?.serviceId),
    merchantId: toText(item?.merchantId),
    reviewCount: toNumber(item?.reviewCount),
    avgScore: toNumber(item?.avgScore),
    score1Count: toNumber(item?.score1Count),
    score2Count: toNumber(item?.score2Count),
    score3Count: toNumber(item?.score3Count),
    score4Count: toNumber(item?.score4Count),
    score5Count: toNumber(item?.score5Count),
    mediaReviewCount: toNumber(item?.mediaReviewCount),
    updatedAt: item?.updatedAt || '',
  }
}

function normalizeReviewQuery(query: ReviewQuery = {}) {
  return cleanParams({
    pageNum: query.pageNum ?? 1,
    pageSize: query.pageSize ?? 10,
    score: query.score,
    hasMedia: typeof query.hasMedia === 'boolean' ? (query.hasMedia ? 1 : 0) : query.hasMedia,
    sort: query.sort || 'latest',
  })
}

function normalizeCreatePayload(payload: ReviewCreatePayload) {
  return {
    orderId: Number(payload.orderId),
    overallScore: payload.overallScore,
    serviceScore: payload.serviceScore,
    attitudeScore: payload.attitudeScore,
    environmentScore: payload.environmentScore,
    onTimeScore: payload.onTimeScore,
    content: payload.content?.trim() || '',
    mediaUrls: payload.mediaUrls ?? [],
    anonymousFlag: payload.anonymousFlag ? 1 : 0,
  }
}

export async function createReview(payload: ReviewCreatePayload): Promise<ReviewCreateResult> {
  const response = await apiClient.post<ApiResponse<ReviewCreateVO>>('/reviews', normalizeCreatePayload(payload))
  const data = ensureSuccess(response.data, '提交评价失败，请稍后重试', response.status)
  return { reviewId: toText(data.reviewId) }
}

export async function getMyReviews(query: ReviewQuery = {}): Promise<PagedResult<ReviewItem>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<ReviewItemVO>>>('/reviews/my', {
    params: normalizeReviewQuery(query),
  })
  return mapPage(ensureSuccess(response.data, '加载我的评价失败，请稍后重试', response.status), mapReviewItem)
}

export async function getReviewDetail(reviewId: string): Promise<ReviewItem> {
  const response = await apiClient.get<ApiResponse<ReviewItemVO>>(`/reviews/${reviewId}`)
  return mapReviewItem(ensureSuccess(response.data, '加载评价详情失败，请稍后重试', response.status))
}

export async function getServiceReviewPage(serviceId: string, query: ReviewQuery = {}): Promise<PagedResult<ReviewItem>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<ReviewItemVO>>>(`/services/${serviceId}/reviews`, {
    params: normalizeReviewQuery(query),
  })
  return mapPage(ensureSuccess(response.data, '加载服务评价失败，请稍后重试', response.status), mapReviewItem)
}

export async function getServiceReviews(serviceId: string, query: ReviewQuery = {}): Promise<ReviewSummary[]> {
  const result = await getServiceReviewPage(serviceId, query)
  return result.items.map((item) => ({
    id: item.reviewId,
    serviceId: item.serviceId,
    userName: item.nickname,
    rating: item.overallScore,
    title: item.serviceName || '用户评价',
    content: item.content || '用户暂未填写文字评价',
    createdAt: item.createdAt,
    avatar: item.avatar,
    mediaUrls: item.mediaUrls,
    replyContent: item.reply?.content || '',
  }))
}

export async function getMerchantReviewPage(merchantId: string, query: ReviewQuery = {}): Promise<PagedResult<ReviewItem>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<ReviewItemVO>>>(`/merchant/${merchantId}/reviews`, {
    params: normalizeReviewQuery(query),
  })
  return mapPage(ensureSuccess(response.data, '加载商家公开评价失败，请稍后重试', response.status), mapReviewItem)
}

export async function getServiceReviewStat(serviceId: string): Promise<ReviewStat> {
  const response = await apiClient.get<ApiResponse<ReviewStatVO>>(`/services/${serviceId}/review-stat`)
  return mapReviewStat(ensureSuccess(response.data, '加载服务评分统计失败，请稍后重试', response.status))
}

export async function getMerchantReviewStat(merchantId: string): Promise<ReviewStat> {
  const response = await apiClient.get<ApiResponse<ReviewStatVO>>(`/merchant/${merchantId}/review-stat`)
  return mapReviewStat(ensureSuccess(response.data, '加载商家评分统计失败，请稍后重试', response.status))
}

export async function getMerchantReviews(query: MerchantReviewQuery = {}): Promise<PagedResult<ReviewItem>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<ReviewItemVO>>>('/merchant/reviews', {
    params: cleanParams({
      pageNum: query.pageNum ?? 1,
      pageSize: query.pageSize ?? 10,
      serviceId: query.serviceId,
      score: query.score,
      hasReply: query.hasReply,
    }),
  })
  return mapPage(ensureSuccess(response.data, '加载商家评价失败，请稍后重试', response.status), mapReviewItem)
}

export async function replyMerchantReview(reviewId: string, content: string): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/merchant/reviews/${reviewId}/reply`, {
    content: content.trim(),
  })
  ensureSuccess(response.data, '回复评价失败，请稍后重试', response.status)
}

export async function getAdminReviews(query: AdminReviewQuery = {}): Promise<PagedResult<ReviewItem>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<ReviewItemVO>>>('/admin/reviews', {
    params: cleanParams({
      pageNum: query.pageNum ?? 1,
      pageSize: query.pageSize ?? 10,
      keyword: query.keyword,
      serviceId: query.serviceId,
      merchantId: query.merchantId,
      userId: query.userId,
      score: query.score,
      status: query.status,
      hasMedia: typeof query.hasMedia === 'boolean' ? (query.hasMedia ? 1 : 0) : query.hasMedia,
      hasReply: query.hasReply,
    }),
  })
  return mapPage(ensureSuccess(response.data, '加载管理端评价失败，请稍后重试', response.status), mapReviewItem)
}

export async function hideAdminReview(reviewId: string): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/admin/reviews/${reviewId}/hide`)
  ensureSuccess(response.data, '隐藏评价失败，请稍后重试', response.status)
}

export async function showAdminReview(reviewId: string): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/admin/reviews/${reviewId}/show`)
  ensureSuccess(response.data, '恢复评价失败，请稍后重试', response.status)
}
