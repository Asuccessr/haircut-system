import { apiClient } from './client'
import { ApiRequestError } from './errors'

import type { UserInfo } from '@/types/models'

interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

interface UserInfoRaw {
  id?: number | string
  username?: string | null
  phone?: string | null
  email?: string | null
  nickname?: string | null
  avatar?: string | null
  gender?: number | string | null
  status?: number | string | null
  createdAt?: string | null
  lastLoginAt?: string | null
  lastLoginIp?: string | null
  roleCodes?: string[] | null
  merchant?: boolean | null
  merchantId?: number | string | null
  merchantReviewStatus?: string | null
}

function toNumber(value: number | string | null | undefined): number | undefined {
  if (typeof value === 'number') {
    return Number.isFinite(value) ? value : undefined
  }

  if (typeof value === 'string' && value.trim()) {
    const parsed = Number(value)
    return Number.isNaN(parsed) ? undefined : parsed
  }

  return undefined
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

function mapUserInfo(raw: UserInfoRaw): UserInfo {
  const nickname = raw.nickname ?? ''
  const username = raw.username ?? ''
  const displayName = nickname || username

  return {
    id: toNumber(raw.id) ?? 0,
    username,
    nickname,
    phone: raw.phone ?? '',
    email: raw.email ?? '',
    avatar: raw.avatar ?? '',
    avatarText: (displayName.trim().charAt(0) || 'U').toUpperCase(),
    level: '普通用户',
    city: '--',
    introduction: '你可以在这里查看账号基础资料，后续会逐步开放更多可编辑信息。',
    preferredStyles: [],
    addresses: [],
    gender: toNumber(raw.gender) ?? 0,
    status: toNumber(raw.status) ?? 1,
    createdAt: raw.createdAt ?? '',
    lastLoginAt: raw.lastLoginAt ?? '',
    lastLoginIp: raw.lastLoginIp ?? '',
    roleCodes: Array.isArray(raw.roleCodes) ? raw.roleCodes : [],
    merchant: Boolean(raw.merchant),
    merchantId: toNumber(raw.merchantId),
    merchantReviewStatus: raw.merchantReviewStatus ?? '',
  }
}

export async function getUserInfo(): Promise<UserInfo> {
  const response = await apiClient.get<ApiResponse<UserInfoRaw>>('/user/info')
  const data = ensureSuccess(response.data, 'Load user info failed. Please try again later.', response.status)
  return mapUserInfo(data ?? {})
}

export async function updateUserAvatar(avatarUrl: string): Promise<void> {
  const response = await apiClient.put<ApiResponse<null>>('/user/avatar', {
    avatarUrl,
  })
  ensureSuccess(response.data, '更新头像失败，请稍后重试。', response.status)
}
