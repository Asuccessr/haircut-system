import { apiClient } from './client'
import { ApiRequestError } from './errors'

import type { MerchantInfo, MerchantRegisterRequest } from '@/types/models'
import { toMerchantFormData } from '@/utils/merchant'

interface ApiResponse<T> {
  code: number
  message: string
  data: T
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

export async function registerMerchant(payload: MerchantRegisterRequest) {
  const formData = toMerchantFormData(payload)
  const response = await apiClient.post<ApiResponse<null>>('/merchant/add', formData, {
    headers: {
      'Content-Type': 'application/x-www-form-urlencoded',
    },
  })
  ensureSuccess(response.data, '商家入驻失败，请稍后重试。', response.status)
}

export async function getMerchantInfo(): Promise<MerchantInfo> {
  const response = await apiClient.get<ApiResponse<MerchantInfo>>('/merchant/info')
  return ensureSuccess(response.data, '查询商家信息失败，请稍后重试。', response.status)
}
