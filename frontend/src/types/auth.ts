export interface RegisterRequest {
  username: string
  nickname: string
  phone?: string
  email?: string
  passwordHash: string
  avatar?: string
  gender?: number
}

export interface LoginRequest {
  username?: string
  phone?: string
  email?: string
  passwordHash: string
}

export interface LoginResult {
  token: string
  userId?: number
  message: string
}

export interface AuthSession {
  userId?: number
  nickname: string
  token: string
}

export interface AuthRouteRedirect {
  redirect: string
}

export interface RegisterFormModel {
  username: string
  nickname: string
  contactMode: 'phone' | 'email'
  phone: string
  email: string
  password: string
  confirmPassword: string
  avatar: string
  gender: number
}

export interface LoginFormModel {
  account: string
  password: string
}

export interface RegisterFormErrors {
  username?: string
  nickname?: string
  phone?: string
  email?: string
  password?: string
  confirmPassword?: string
}

export interface LoginFormErrors {
  account?: string
  password?: string
}
