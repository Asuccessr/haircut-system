import { apiClient } from './client'
import { ApiRequestError } from './errors'

import type {
  LoginResult,
  LoginRequest,
  RegisterRequest,
} from '@/types/auth'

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

  return payload
}

export async function registerUser(payload: RegisterRequest) {
  const response = await apiClient.post<ApiResponse<null>>('/user/register', payload)
  ensureSuccess(response.data, '注册失败，请稍后重试')
}

export async function loginUser(payload: LoginRequest): Promise<LoginResult> {
  const response = await apiClient.post<ApiResponse<string>>('/user/login', payload)
  const data = ensureSuccess(response.data, '登录失败，请稍后重试')
  if (!data.data) {
    throw new Error(data.message || '登录失败，服务器未返回有效令牌')
  }

  return {
    token: data.data,
    message: data.message || '登录成功',
  }
}
