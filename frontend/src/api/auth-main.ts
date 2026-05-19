import { apiClient } from './client'
import { ApiRequestError } from './errors'

import type { LoginRequest, LoginResult, RegisterRequest } from '@/types/auth'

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

export async function registerUser(payload: RegisterRequest) {
  const response = await apiClient.post<ApiResponse<null>>('/user/register', payload)
  ensureSuccess(response.data, 'Register failed. Please try again later.', response.status)
}

export async function loginUser(payload: LoginRequest): Promise<LoginResult> {
  const response = await apiClient.post<ApiResponse<LoginPayloadData>>('/user/login', payload)
  const data = ensureSuccess(response.data, 'Login failed. Please try again later.', response.status)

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
    throw new ApiRequestError(data.message || 'Login failed: missing token in response.', {
      status: response.status,
      code: data.code,
    })
  }

  return {
    token,
    userId,
    message: data.message || 'Login success',
  }
}
