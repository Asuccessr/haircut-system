export class NotImplementedApiError extends Error {
  readonly featureKey: string

  constructor(featureKey: string, message: string) {
    super(message)
    this.name = 'NotImplementedApiError'
    this.featureKey = featureKey
  }
}

interface ApiRequestErrorOptions {
  status?: number
  code?: number
  url?: string
  method?: string
}

export class ApiRequestError extends Error {
  readonly status?: number
  readonly code?: number
  readonly url?: string
  readonly method?: string

  constructor(message: string, options: ApiRequestErrorOptions = {}) {
    super(message)
    this.name = 'ApiRequestError'
    this.status = options.status
    this.code = options.code
    this.url = options.url
    this.method = options.method
  }
}

export function isApiRequestError(error: unknown): error is ApiRequestError {
  return error instanceof ApiRequestError
}
