import { AUTH_STORAGE_KEY } from '@/constants/auth'
import type { AiAppointmentDraftView, AiMemoryProfile, AiServiceContext, ServiceDetail } from '@/types/models'

import { ApiRequestError } from './errors'

interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

interface AiMemoryProfileRaw {
  sessionId?: string | null
  memorySummary?: string | null
  monthlyQuota?: number | string | null
  usedQuota?: number | string | null
  remainingQuota?: number | string | null
  shortTermMessageCount?: number | string | null
  draft?: AiAppointmentDraftViewRaw | null
  lastSummarizedAt?: string | null
}

interface AiAppointmentDraftViewRaw {
  serviceId?: number | string | null
  appointmentDate?: string | null
  startTime?: string | null
  isHomeService?: number | boolean | string | null
  addressId?: number | string | null
  addressSnapshot?: string | null
  contactName?: string | null
  contactPhone?: string | null
  userRemark?: string | null
  ready?: boolean | null
  missingFields?: string[] | null
  updatedAt?: string | null
}

interface StreamSessionEvent {
  sessionId?: string
  requestId?: string
}

interface StreamDeltaEvent {
  content?: string
}

interface StreamErrorEvent {
  code?: number
  message?: string
}

export interface AiChatStreamHandlers {
  onSession?: (payload: StreamSessionEvent) => void
  onDelta?: (payload: StreamDeltaEvent) => void
  onDone?: () => void
  onError?: (payload: StreamErrorEvent) => void
}

export interface AiChatStreamRequest {
  sessionId?: string
  message: string
}

function ensureSuccess<T>(payload: ApiResponse<T>, fallbackMessage: string, status?: number) {
  if (!payload || payload.code !== 200) {
    throw new ApiRequestError(payload?.message || fallbackMessage, {
      status,
      code: payload?.code,
      url: '/api/ai/memory/profile',
      method: 'GET',
    })
  }

  return payload.data
}

function toNumber(value: number | string | null | undefined) {
  if (typeof value === 'number') {
    return Number.isFinite(value) ? value : 0
  }

  if (typeof value === 'string' && value.trim()) {
    const parsed = Number(value)
    return Number.isNaN(parsed) ? 0 : parsed
  }

  return 0
}

function toText(value: number | string | null | undefined) {
  if (value === null || value === undefined) {
    return ''
  }

  return String(value)
}

function toBool(value: number | boolean | string | null | undefined) {
  if (typeof value === 'boolean') {
    return value
  }

  if (typeof value === 'number') {
    return value === 1
  }

  return value === '1' || value === 'true'
}

function getStoredToken() {
  if (typeof window === 'undefined') {
    return ''
  }

  const raw = window.localStorage.getItem(AUTH_STORAGE_KEY)
  if (!raw) {
    return ''
  }

  try {
    const session = JSON.parse(raw) as { token?: string }
    return session.token?.trim() || ''
  } catch {
    return ''
  }
}

function buildRequestHeaders(contentType = true) {
  const headers = new Headers()
  if (contentType) {
    headers.set('Content-Type', 'application/json')
  }

  const token = getStoredToken()
  if (token) {
    headers.set('Authorization', `Bearer ${token}`)
  }

  return headers
}

function mapDraft(raw?: AiAppointmentDraftViewRaw | null): AiAppointmentDraftView | null {
  if (!raw) {
    return null
  }

  return {
    serviceId: toText(raw.serviceId) || undefined,
    appointmentDate: raw.appointmentDate || '',
    startTime: raw.startTime || '',
    isHomeService: toBool(raw.isHomeService),
    addressId: toText(raw.addressId) || undefined,
    addressSnapshot: raw.addressSnapshot?.trim() || '',
    contactName: raw.contactName?.trim() || '',
    contactPhone: raw.contactPhone?.trim() || '',
    userRemark: raw.userRemark?.trim() || '',
    ready: Boolean(raw.ready),
    missingFields: Array.isArray(raw.missingFields) ? raw.missingFields : [],
    updatedAt: raw.updatedAt || '',
  }
}

function mapMemoryProfile(raw?: AiMemoryProfileRaw | null): AiMemoryProfile {
  return {
    sessionId: raw?.sessionId?.trim() || undefined,
    memorySummary: raw?.memorySummary?.trim() || '',
    monthlyQuota: Math.max(0, toNumber(raw?.monthlyQuota)),
    usedQuota: Math.max(0, toNumber(raw?.usedQuota)),
    remainingQuota: Math.max(0, toNumber(raw?.remainingQuota)),
    shortTermMessageCount: Math.max(0, toNumber(raw?.shortTermMessageCount)),
    draft: mapDraft(raw?.draft),
    lastSummarizedAt: raw?.lastSummarizedAt || '',
  }
}

async function readErrorMessage(response: Response, fallbackMessage: string) {
  const contentType = response.headers.get('content-type') || ''

  try {
    if (contentType.includes('application/json')) {
      const payload = (await response.json()) as Partial<ApiResponse<unknown>> & { error?: string }
      return payload.message || payload.error || fallbackMessage
    }

    const text = (await response.text()).trim()
    return text || fallbackMessage
  } catch {
    return fallbackMessage
  }
}

function parseEventBlock(block: string) {
  let eventName = 'message'
  const dataLines: string[] = []

  for (const rawLine of block.split(/\r?\n/)) {
    const line = rawLine.trimEnd()
    if (!line || line.startsWith(':')) {
      continue
    }

    if (line.startsWith('event:')) {
      eventName = line.slice(6).trim() || 'message'
      continue
    }

    if (line.startsWith('data:')) {
      dataLines.push(line.slice(5).trimStart())
    }
  }

  return {
    eventName,
    dataText: dataLines.join('\n'),
  }
}

function parseEventPayload(dataText: string) {
  if (!dataText) {
    return {}
  }

  try {
    return JSON.parse(dataText) as Record<string, unknown>
  } catch {
    return { message: dataText }
  }
}

function assertReadableStream(response: Response) {
  if (!response.body) {
    throw new ApiRequestError('AI 助手没有返回可读取的数据流，请稍后重试。', {
      status: response.status,
      url: '/api/ai/chat',
      method: 'POST',
    })
  }

  return response.body.getReader()
}

export async function getAiMemoryProfile(): Promise<AiMemoryProfile> {
  const response = await fetch('/api/ai/memory/profile', {
    method: 'GET',
    headers: buildRequestHeaders(false),
  })

  if (!response.ok) {
    throw new ApiRequestError(
      await readErrorMessage(response, '加载 AI 助手画像失败，请稍后重试。'),
      {
        status: response.status,
        url: '/api/ai/memory/profile',
        method: 'GET',
      },
    )
  }

  const payload = (await response.json()) as ApiResponse<AiMemoryProfileRaw>
  return mapMemoryProfile(ensureSuccess(payload, '加载 AI 助手画像失败，请稍后重试。', response.status))
}

export async function streamAiChat(
  request: AiChatStreamRequest,
  handlers: AiChatStreamHandlers = {},
): Promise<void> {
  const response = await fetch('/api/ai/chat', {
    method: 'POST',
    headers: buildRequestHeaders(true),
    body: JSON.stringify({
      sessionId: request.sessionId || undefined,
      message: request.message,
    }),
  })

  if (!response.ok) {
    throw new ApiRequestError(
      await readErrorMessage(response, 'AI 助手暂时不可用，请稍后重试。'),
      {
        status: response.status,
        url: '/api/ai/chat',
        method: 'POST',
      },
    )
  }

  const reader = assertReadableStream(response)
  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  while (true) {
    const { done, value } = await reader.read()
    buffer += decoder.decode(value || new Uint8Array(), { stream: !done })

    const chunks = buffer.split(/\r?\n\r?\n/)
    buffer = chunks.pop() || ''

    for (const chunk of chunks) {
      const { eventName, dataText } = parseEventBlock(chunk)
      const payload = parseEventPayload(dataText)

      if (eventName === 'session') {
        handlers.onSession?.({
          sessionId: typeof payload.sessionId === 'string' ? payload.sessionId : undefined,
          requestId: typeof payload.requestId === 'string' ? payload.requestId : undefined,
        })
        continue
      }

      if (eventName === 'delta') {
        handlers.onDelta?.({
          content: typeof payload.content === 'string' ? payload.content : '',
        })
        continue
      }

      if (eventName === 'done') {
        handlers.onDone?.()
        continue
      }

      if (eventName === 'error') {
        const errorPayload = {
          code: typeof payload.code === 'number' ? payload.code : undefined,
          message: typeof payload.message === 'string' ? payload.message : 'AI 助手暂时不可用，请稍后重试。',
        }
        handlers.onError?.(errorPayload)
        throw new ApiRequestError(errorPayload.message, {
          code: errorPayload.code,
          status: response.status,
          url: '/api/ai/chat',
          method: 'POST',
        })
      }
    }

    if (done) {
      if (buffer.trim()) {
        const { eventName, dataText } = parseEventBlock(buffer)
        const payload = parseEventPayload(dataText)
        if (eventName === 'delta') {
          handlers.onDelta?.({
            content: typeof payload.content === 'string' ? payload.content : '',
          })
        } else if (eventName === 'done') {
          handlers.onDone?.()
        }
      }
      break
    }
  }
}

export function mapAiServiceContext(detail: ServiceDetail): AiServiceContext {
  return {
    serviceId: detail.id,
    merchantId: detail.merchantId,
    merchantName: detail.merchantName,
    name: detail.name,
    price: detail.price,
    durationMinutes: detail.durationMinutes,
    supportsHomeService: detail.supportsHomeService,
    shortDescription: detail.shortDescription,
    tags: detail.tags,
    coverUrl: detail.coverUrl,
  }
}
