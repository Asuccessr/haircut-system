import { apiClient } from './client'
import { ApiRequestError } from './errors'

import type { AdminLoginRequest, AdminLoginResult, AdminRegisterRequest } from '@/types/admin-auth'

interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

type LoginPayloadData = string | { token: string; userId?: number | string } | null

function ensureSuccess<T>(payload: ApiResponse<T>, fallbackMessage: string, status?: number) {
  if (!payload || payload.code !== 200) {
    throw new ApiRequestError(payload?.message || fallbackMessage, {
      status,
      code: payload?.code,
    })
  }

  return payload
}

export async function adminRegister(payload: AdminRegisterRequest) {
  const response = await apiClient.post<ApiResponse<null>>('/admin/register', payload)
  ensureSuccess(response.data, '管理员注册失败，请稍后重试。', response.status)
}

export async function adminLogin(payload: AdminLoginRequest): Promise<AdminLoginResult> {
  const response = await apiClient.post<ApiResponse<LoginPayloadData>>('/admin/login', payload)
  const data = ensureSuccess(response.data, '管理员登录失败，请稍后重试。', response.status)
  const payloadData = data.data
  const token = typeof payloadData === 'string' ? payloadData : payloadData?.token
  const userIdRaw = typeof payloadData === 'string' ? undefined : payloadData?.userId
  const userId =
    typeof userIdRaw === 'number'
      ? userIdRaw
      : Number.isNaN(Number(userIdRaw))
        ? undefined
        : Number(userIdRaw)

  if (!token) {
    throw new ApiRequestError(data.message || '管理员登录失败：后端未返回 token。', {
      status: response.status,
      code: data.code,
    })
  }

  return {
    token,
    userId,
    message: data.message || '登录成功',
  }
}
