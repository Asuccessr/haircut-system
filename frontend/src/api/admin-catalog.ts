import { apiClient } from './client'
import { ApiRequestError } from './errors'

import type { AdminCatalogServiceQuery, AdminCatalogServiceRow, PagedResult } from '@/types/models'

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

interface AdminCatalogServiceVO {
  serviceId?: number | string | null
  merchantId?: number | string | null
  categoryId?: number | string | null
  categoryName?: string | null
  serviceName?: string | null
  coverUrl?: string | null
  price?: number | string | null
  duration?: number | string | null
  supportHomeService?: number | string | null
  auditStatus?: string | null
  publishStatus?: string | null
  salesCount?: number | string | null
  auditRemark?: string | null
  createdAt?: string | null
  updatedAt?: string | null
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
  if (typeof value === 'number') {
    return Number.isFinite(value) ? value : 0
  }

  if (typeof value === 'string' && value.trim()) {
    const parsed = Number(value)
    return Number.isNaN(parsed) ? 0 : parsed
  }

  return 0
}

function toText(value: string | number | null | undefined) {
  if (value === null || value === undefined) {
    return ''
  }
  return String(value)
}

function mapItem(item: AdminCatalogServiceVO): AdminCatalogServiceRow {
  return {
    serviceId: toText(item.serviceId),
    merchantId: toText(item.merchantId),
    categoryId: toText(item.categoryId),
    categoryName: item.categoryName?.trim() || '未分类',
    serviceName: item.serviceName?.trim() || '未命名服务',
    coverUrl: item.coverUrl?.trim() || '',
    price: toNumber(item.price),
    duration: toNumber(item.duration),
    supportHomeService: toNumber(item.supportHomeService) === 1,
    auditStatus: item.auditStatus?.trim() || '',
    publishStatus: item.publishStatus?.trim() || '',
    salesCount: toNumber(item.salesCount),
    auditRemark: item.auditRemark?.trim() || '',
    createdAt: item.createdAt || '',
    updatedAt: item.updatedAt || '',
  }
}

function mapPageResult(raw: PageResultRaw<AdminCatalogServiceVO>): PagedResult<AdminCatalogServiceRow> {
  const itemsRaw = Array.isArray(raw.items) ? raw.items : []
  return {
    items: itemsRaw.map((item) => mapItem(item)),
    total: Math.max(0, toNumber(raw.total)),
    page: Math.max(1, toNumber(raw.page) || 1),
    pageSize: Math.max(1, toNumber(raw.pageSize) || 10),
  }
}

function buildQueryParams(query: AdminCatalogServiceQuery) {
  const params: Record<string, string | number> = {
    pageNum: Math.max(1, query.pageNum ?? 1),
    pageSize: Math.max(1, query.pageSize ?? 10),
  }

  if (query.keyword?.trim()) {
    params.keyword = query.keyword.trim()
  }
  if (query.auditStatus?.trim()) {
    params.auditStatus = query.auditStatus.trim()
  }
  if (query.publishStatus?.trim()) {
    params.publishStatus = query.publishStatus.trim()
  }
  if (query.merchantId?.trim()) {
    params.merchantId = query.merchantId.trim()
  }

  return params
}

export async function getAdminCatalogServices(query: AdminCatalogServiceQuery): Promise<PagedResult<AdminCatalogServiceRow>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<AdminCatalogServiceVO>>>('/admin/catalogServices', {
    params: buildQueryParams(query),
  })
  const data = ensureSuccess(response.data, '加载审核服务列表失败，请稍后重试。', response.status)
  return mapPageResult(data ?? {})
}

export async function approveAdminCatalogService(serviceId: string, remark: string): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/admin/catalogServices/${serviceId}/approve`, {
    remark,
  })
  ensureSuccess(response.data, '审核通过失败，请稍后重试。', response.status)
}

export async function rejectAdminCatalogService(serviceId: string, remark: string): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/admin/catalogServices/${serviceId}/reject`, {
    remark,
  })
  ensureSuccess(response.data, '审核驳回失败，请稍后重试。', response.status)
}
