import { apiClient } from './client'
import { ApiRequestError } from './errors'

import type { MerchantOwnedService, MerchantServiceInput, PagedResult } from '@/types/models'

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

interface MerchantServiceListItemVO {
  serviceId?: number | string | null
  categoryId?: number | string | null
  categoryName?: string | null
  serviceName?: string | null
  coverUrl?: string | null
  mediaUrls?: string[] | null
  price?: number | string | null
  duration?: number | string | null
  supportHomeService?: number | string | null
  auditStatus?: string | null
  publishStatus?: string | null
  salesCount?: number | string | null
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

function mapServiceItem(item: MerchantServiceListItemVO): MerchantOwnedService {
  return {
    id: toText(item.serviceId),
    categoryId: toText(item.categoryId),
    categoryName: item.categoryName?.trim() || '未分类',
    serviceName: item.serviceName?.trim() || '未命名服务',
    coverUrl: item.coverUrl?.trim() || '',
    mediaUrls: Array.isArray(item.mediaUrls)
      ? item.mediaUrls.map((url) => url?.trim()).filter((url): url is string => Boolean(url))
      : [],
    price: toNumber(item.price),
    duration: toNumber(item.duration),
    supportHomeService: toNumber(item.supportHomeService) === 1,
    auditStatus: item.auditStatus?.trim() || 'PENDING',
    publishStatus: item.publishStatus?.trim() || 'DRAFT',
    salesCount: toNumber(item.salesCount),
    createdAt: item.createdAt || '',
    updatedAt: item.updatedAt || '',
  }
}

function mapPageResult(raw: PageResultRaw<MerchantServiceListItemVO>): PagedResult<MerchantOwnedService> {
  const itemsRaw = Array.isArray(raw.items) ? raw.items : []
  return {
    items: itemsRaw.map((item) => mapServiceItem(item)),
    total: Math.max(0, toNumber(raw.total)),
    page: Math.max(1, toNumber(raw.page) || 1),
    pageSize: Math.max(1, toNumber(raw.pageSize) || 10),
  }
}

function toUpdateFormData(payload: MerchantServiceInput) {
  const formData = new URLSearchParams()
  formData.set('categoryId', payload.categoryId)
  formData.set('serviceName', payload.serviceName)
  if (payload.coverUrl) {
    formData.set('coverUrl', payload.coverUrl)
  }
  if (payload.description) {
    formData.set('description', payload.description)
  }
  formData.set('price', String(payload.price))
  formData.set('duration', String(payload.duration))
  formData.set('supportHomeService', payload.supportHomeService ? '1' : '0')

  for (const tag of payload.tags ?? []) {
    const value = tag?.trim()
    if (value) {
      formData.append('tags', value)
    }
  }

  for (const mediaUrl of payload.mediaUrls ?? []) {
    const value = mediaUrl?.trim()
    if (value) {
      formData.append('mediaUrls', value)
    }
  }

  return formData
}

export async function getMerchantOwnServices(pageNum = 1, pageSize = 10): Promise<PagedResult<MerchantOwnedService>> {
  const response = await apiClient.get<ApiResponse<PageResultRaw<MerchantServiceListItemVO>>>('/merchant/catalog/myService', {
    params: {
      pageNum: Math.max(1, pageNum),
      pageSize: Math.max(1, pageSize),
    },
  })
  const data = ensureSuccess(response.data, '加载商家服务列表失败，请稍后重试。', response.status)
  return mapPageResult(data ?? {})
}

export async function updateMerchantService(serviceId: string, payload: MerchantServiceInput): Promise<void> {
  const response = await apiClient.put<ApiResponse<null>>(`/merchant/catalog/update/${serviceId}`, toUpdateFormData(payload), {
    headers: {
      'Content-Type': 'application/x-www-form-urlencoded',
    },
  })
  ensureSuccess(response.data, '更新商家服务失败，请稍后重试。', response.status)
}

export async function publishMerchantService(serviceId: string): Promise<void> {
  const response = await apiClient.put<ApiResponse<null>>(`/merchant/catalog/publishService/${serviceId}`)
  ensureSuccess(response.data, '上架服务失败，请稍后重试。', response.status)
}

export async function unpublishMerchantService(serviceId: string): Promise<void> {
  const response = await apiClient.post<ApiResponse<null>>(`/merchant/catalog/unpublishService/${serviceId}`)
  ensureSuccess(response.data, '下架服务失败，请稍后重试。', response.status)
}
