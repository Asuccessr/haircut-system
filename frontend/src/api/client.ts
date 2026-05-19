import axios from 'axios'

import { ADMIN_AUTH_STORAGE_KEY, AUTH_STORAGE_KEY } from '@/constants/auth'
import { ApiRequestError } from './errors'

export const apiClient = axios.create({
  baseURL: '/api',
  timeout: 12000,
})

type AuthScope = 'user' | 'admin'
type UnauthorizedHandler = (message?: string) => void

const unauthorizedHandlers: Record<AuthScope, UnauthorizedHandler | null> = {
  user: null,
  admin: null,
}

export function registerUnauthorizedHandler(handler: UnauthorizedHandler) {
  unauthorizedHandlers.user = handler
}

export function registerAdminUnauthorizedHandler(handler: UnauthorizedHandler) {
  unauthorizedHandlers.admin = handler
}

function resolveAuthScope(url?: string): AuthScope {
  return url?.startsWith('/admin/') ? 'admin' : 'user'
}

function getStorageKey(scope: AuthScope) {
  return scope === 'admin' ? ADMIN_AUTH_STORAGE_KEY : AUTH_STORAGE_KEY
}

function getStoredSession(scope: AuthScope) {
  if (typeof window === 'undefined') {
    return null
  }

  const raw = window.localStorage.getItem(getStorageKey(scope))
  if (!raw) {
    return null
  }

  try {
    return JSON.parse(raw) as { token?: string }
  } catch {
    return null
  }
}

apiClient.interceptors.request.use((config) => {
  const scope = resolveAuthScope(config.url)
  const session = getStoredSession(scope)
  if (session?.token) {
    config.headers.Authorization = `Bearer ${session.token}`
  }

  return config
})

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error?.response?.status as number | undefined
    const url = (error?.config?.url as string | undefined) ?? ''
    const scope = resolveAuthScope(url)
    const method = (error?.config?.method as string | undefined) ?? 'get'
    const codeRaw = error?.response?.data?.code as number | string | undefined
    const code = typeof codeRaw === 'number' ? codeRaw : Number.isNaN(Number(codeRaw)) ? undefined : Number(codeRaw)
    const message =
      (error?.response?.data?.message as string | undefined) ??
      (error?.response?.data?.error as string | undefined) ??
      error?.message ??
      '请求失败，请稍后重试'

    const isUserAuthEndpoint = url.includes('/user/login') || url.includes('/user/register')
    const isAdminAuthEndpoint = url.includes('/admin/login') || url.includes('/admin/register')
    const shouldHandleUnauthorized = scope === 'admin' ? !isAdminAuthEndpoint : !isUserAuthEndpoint

    if (shouldHandleUnauthorized && (status === 401 || status === 403)) {
      unauthorizedHandlers[scope]?.(message)
    }

    return Promise.reject(
      new ApiRequestError(message, {
        status,
        code,
        url,
        method,
      }),
    )
  },
)
