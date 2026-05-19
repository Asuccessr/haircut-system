export interface AdminRegisterRequest {
  username?: string
  nickname?: string
  phone?: string
  email?: string
  passwordHash: string
  avatar?: string
  gender?: number
}

export interface AdminLoginRequest {
  username?: string
  phone?: string
  email?: string
  passwordHash: string
}

export interface AdminLoginResult {
  token: string
  userId?: number
  message: string
}

export interface AdminAuthSession {
  userId?: number
  nickname: string
  token: string
}

export interface AdminRegisterFormModel {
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

export interface AdminLoginFormModel {
  account: string
  password: string
}

export interface AdminRegisterFormErrors {
  username?: string
  nickname?: string
  phone?: string
  email?: string
  password?: string
  confirmPassword?: string
}

export interface AdminLoginFormErrors {
  account?: string
  password?: string
}
